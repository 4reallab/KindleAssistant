package com.kindle.assistant;

import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.media.MediaScannerConnection;
import android.net.Uri;
import android.os.Environment;
import android.provider.DocumentsContract;
import android.provider.MediaStore;
import android.util.Log;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/** 负责把收到的文件永久写入公共「图片」目录，并列出已保存的图片。 */
final class ImageStore {

    // 目录名保持不变：这是公共相册里已有的用户图片目录，改名会导致旧图片从图库消失。
    static final String SUBDIR = "KindlePhotoDrop";
    static final String PREFIX = "KindleDrop_";
    private static final String TAG = "PhotoDrop";
    private static final String PREF_NAME = "image_folders";
    private static final String KEY_DEFAULT_FOLDER = "default_folder";
    private static final String[] IMAGE_EXT = {
            ".jpg", ".jpeg", ".png", ".gif", ".bmp", ".webp"
    };

    private ImageStore() {
    }

    /** 默认接收文件夹名（KindlePhotoDrop 下的子目录名），空表示根目录。 */
    static String getDefaultFolder(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        return safeFolderPath(prefs.getString(KEY_DEFAULT_FOLDER, ""));
    }

    static void setDefaultFolder(Context context, String folder) {
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE).edit()
                .putString(KEY_DEFAULT_FOLDER, safeFolderPath(folder)).apply();
    }

    static File getPicturesDir(Context context) {
        File publicDir = new File(
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES), SUBDIR);
        if (publicDir.exists() || publicDir.mkdirs()) {
            return publicDir;
        }
        File fallback = context.getExternalFilesDir(Environment.DIRECTORY_PICTURES);
        if (fallback == null) {
            fallback = context.getFilesDir();
        }
        if (!fallback.exists()) {
            fallback.mkdirs();
        }
        return fallback;
    }

    static File save(Context context, byte[] data, String originalName, String contentType) throws IOException {
        return save(context, data, originalName, contentType, getDefaultFolder(context));
    }

    /** folder 为 KindlePhotoDrop 下的子文件夹名，为空表示根目录。 */
    static File save(Context context, byte[] data, String originalName, String contentType,
                     String folder) throws IOException {
        String extension = extensionOf(originalName, contentType);
        String stamp = new SimpleDateFormat("yyyyMMdd_HHmmss_SSS", Locale.US).format(new Date());
        String name = stamp + "_" + safeBaseName(originalName) + extension;
        String mime = contentType == null || contentType.isEmpty() ? "image/*" : contentType;

        // 优先由系统媒体服务写入公共 Pictures：这台 Readom 的普通应用进程没有直接写公共目录的权限。
        File publicDir = ensurePublicDir(context);
        boolean inSubdir = publicDir != null;
        File picturesRoot = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES);
        File target;
        if (inSubdir) {
            File folderDir = ensureSubFolder(context, publicDir, folder);
            target = new File(folderDir != null ? folderDir : publicDir, name);
        } else {
            target = new File(picturesRoot, PREFIX + name);
        }
        Uri uri = insertViaMediaStore(context, target.getName(), target, mime, data);
        if (uri != null) {
            String realPath = queryDataPath(context, uri);
            File result = realPath != null ? new File(realPath) : target;
            Log.i(TAG, "saved via MediaStore: " + result.getAbsolutePath());
            return result;
        }

        // 媒体库不可用时退回应用自己的图片目录，保证不丢文件。
        File dir = getPicturesDir(context);
        File fallbackFile = uniqueFile(dir, name);
        try {
            writeDirect(fallbackFile, data);
            scan(context, fallbackFile, mime);
            Log.i(TAG, "saved directly: " + fallbackFile.getAbsolutePath());
            return fallbackFile;
        } catch (IOException e) {
            Log.e(TAG, "save failed: " + e.getMessage());
            throw e;
        }
    }

    private static File ensurePublicDir(Context context) {
        File dir = new File(
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES), SUBDIR);
        if (dir.exists() || dir.mkdirs()) {
            return dir;
        }
        try {
            Uri pictures = DocumentsContract.buildDocumentUri(
                    "com.android.externalstorage.documents", "primary:Pictures");
            Uri created = DocumentsContract.createDocument(context.getContentResolver(), pictures,
                    DocumentsContract.Document.MIME_TYPE_DIR, SUBDIR);
            if (created != null && dir.exists()) {
                return dir;
            }
        } catch (Exception e) {
            Log.w(TAG, "create public dir via DocumentsContract failed: " + e.getMessage());
        }
        return null;
    }

    /**
     * 规范化分层文件夹路径：允许 a/b/c，空表示根目录。
     * 每段单独清洗，斜杠统一为 /，去掉空段和 "."，".." 不会越界。
     */
    static String safeFolderPath(String folder) {
        if (folder == null) {
            return "";
        }
        StringBuilder result = new StringBuilder();
        for (String raw : folder.replace('\\', '/').split("/")) {
            String segment = raw.trim();
            if (segment.isEmpty() || ".".equals(segment)) {
                continue;
            }
            segment = segment.replaceAll("[\\\\/:*?\"<>|\\r\\n]", "_");
            if ("..".equals(segment)) {
                segment = "_";
            }
            if (segment.length() > 60) {
                segment = segment.substring(segment.length() - 60);
            }
            if (result.length() > 0) {
                result.append('/');
            }
            result.append(segment);
        }
        return result.toString();
    }

    private static String joinFolder(String parent, String child) {
        String p = safeFolderPath(parent);
        String c = safeFolderPath(child);
        if (p.isEmpty()) {
            return c;
        }
        return c.isEmpty() ? p : p + "/" + c;
    }

    /** 确保 KindlePhotoDrop 下 folder 相对路径的每一级目录都存在；空表示根目录。 */
    private static File ensureSubFolder(Context context, File root, String folder) {
        File current = root;
        String safe = safeFolderPath(folder);
        if (safe.isEmpty()) {
            return current;
        }
        String parentRel = "";
        for (String segment : safe.split("/")) {
            File child = new File(current, segment);
            if (child.exists() && child.isDirectory()) {
                current = child;
                parentRel = joinFolder(parentRel, segment);
                continue;
            }
            if (child.mkdirs()) {
                current = child;
                parentRel = joinFolder(parentRel, segment);
                continue;
            }
            try {
                String documentId = "primary:Pictures/" + SUBDIR
                        + (parentRel.isEmpty() ? "" : "/" + parentRel);
                Uri parentDoc = DocumentsContract.buildDocumentUri(
                        "com.android.externalstorage.documents", documentId);
                DocumentsContract.createDocument(context.getContentResolver(), parentDoc,
                        DocumentsContract.Document.MIME_TYPE_DIR, segment);
                if (child.exists() && child.isDirectory()) {
                    current = child;
                    parentRel = joinFolder(parentRel, segment);
                    continue;
                }
            } catch (Exception e) {
                Log.w(TAG, "create sub folder via DocumentsContract failed: " + e.getMessage());
            }
            return null;
        }
        return current;
    }

    /** 列出相对路径 parent 下的直接子文件夹名（不含更深层级）。 */
    static List<String> listFolders(Context context, String parent) {
        List<String> result = new ArrayList<>();
        File dir = new File(getPicturesDir(context), safeFolderPath(parent));
        File[] files = dir.listFiles();
        if (files != null) {
            for (File f : files) {
                if (f.isDirectory() && !f.getName().startsWith(".")) {
                    result.add(f.getName());
                }
            }
        }
        result.sort(String.CASE_INSENSITIVE_ORDER);
        return result;
    }

    static List<String> listFolders(Context context) {
        return listFolders(context, "");
    }

    /** 递归列出所有子文件夹的相对路径（含斜杠），用于选择/移动目标。 */
    static List<String> listAllFolders(Context context) {
        List<String> result = new ArrayList<>();
        collectFolders(getPicturesDir(context), "", result);
        result.sort(String.CASE_INSENSITIVE_ORDER);
        return result;
    }

    private static void collectFolders(File dir, String prefix, List<String> out) {
        File[] files = dir.listFiles();
        if (files == null) {
            return;
        }
        for (File f : files) {
            if (!f.isDirectory() || f.getName().startsWith(".")) {
                continue;
            }
            String relative = prefix.isEmpty() ? f.getName() : prefix + "/" + f.getName();
            out.add(relative);
            collectFolders(f, relative, out);
        }
    }

    /** 在 parent（相对路径）下新建子文件夹，name 可含斜杠一次创建多层，已存在视为成功。 */
    static boolean createFolder(Context context, String parent, String name) {
        String target = joinFolder(parent, name);
        if (target.isEmpty()) {
            return false;
        }
        File root = getPicturesDir(context);
        File dir = new File(root, target);
        if (dir.exists()) {
            return dir.isDirectory();
        }
        return ensureSubFolder(context, root, target) != null;
    }

    static boolean createFolder(Context context, String name) {
        return createFolder(context, "", name);
    }

    /** 列出指定子文件夹内的图片；folder 为空表示根目录（不含子文件夹及更深层的图片）。 */
    static List<String> listImagesInFolder(Context context, String folder) {
        List<String> all = listImages();
        File root = getPicturesDir(context);
        File targetDir = new File(root, safeFolderPath(folder));
        String targetPath = targetDir.getAbsolutePath();
        List<String> result = new ArrayList<>();
        for (String path : all) {
            File parent = new File(path).getParentFile();
            if (parent != null && targetPath.equals(parent.getAbsolutePath())) {
                result.add(path);
            }
        }
        return result;
    }

    /**
     * 把图片移动到指定子文件夹。直接用文件操作复制/重命名，再更新 MediaStore 的 DATA，
     * 确保文件实体与媒体库记录都指向新位置。返回移动后的新路径，失败返回 null。
     */
    static String moveImage(Context context, String path, String folder) {
        if (path == null || path.isEmpty()) {
            return null;
        }
        File source = new File(path);
        if (!source.exists() || !source.isFile()) {
            return null;
        }
        File root = getPicturesDir(context);
        File destDir = ensureSubFolder(context, root, folder == null ? "" : folder);
        if (destDir == null) {
            return null;
        }
        File dest = uniqueFile(destDir, source.getName());
        if (dest.getAbsolutePath().equals(source.getAbsolutePath())) {
            return dest.getAbsolutePath();
        }
        String mime = mimeOf(source.getName());
        try {
            // 优先整体重命名（同分区内原子操作），失败则复制后删除。
            boolean moved = source.renameTo(dest);
            if (!moved) {
                writeDirect(dest, readFile(source));
                if (!dest.exists() || dest.length() == 0) {
                    return null;
                }
                moved = source.delete();
                if (!moved) {
                    dest.delete();
                    return null;
                }
            }
            // 同步媒体库记录，使图库与文件管理器显示新路径。
            long id = findMediaId(context, path);
            if (id >= 0) {
                Uri uri = MediaStore.Images.Media.EXTERNAL_CONTENT_URI.buildUpon()
                        .appendEncodedPath(String.valueOf(id)).build();
                ContentValues values = new ContentValues();
                values.put(MediaStore.Images.Media.DATA, dest.getAbsolutePath());
                try {
                    context.getContentResolver().update(uri, values, null, null);
                } catch (Exception e) {
                    Log.w(TAG, "MediaStore update failed: " + e.getMessage());
                }
            }
            scan(context, dest, mime);
            Log.i(TAG, "moved: " + path + " -> " + dest.getAbsolutePath());
            return dest.getAbsolutePath();
        } catch (Exception e) {
            Log.e(TAG, "move failed: " + e.getMessage());
            return null;
        }
    }

    private static long findMediaId(Context context, String path) {
        Cursor cursor = null;
        try {
            cursor = context.getContentResolver().query(
                    MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                    new String[]{MediaStore.Images.Media._ID},
                    MediaStore.Images.Media.DATA + "=?",
                    new String[]{path}, null);
            if (cursor != null && cursor.moveToFirst()) {
                int column = cursor.getColumnIndex(MediaStore.Images.Media._ID);
                if (column >= 0) {
                    return cursor.getLong(column);
                }
            }
        } catch (Exception ignored) {
        } finally {
            if (cursor != null) {
                cursor.close();
            }
        }
        return -1;
    }

    private static void copyFile(File source, OutputStream out) throws IOException {
        InputStream in = new FileInputStream(source);
        try {
            byte[] buffer = new byte[64 * 1024];
            int n;
            while ((n = in.read(buffer)) > 0) {
                out.write(buffer, 0, n);
            }
        } finally {
            in.close();
            out.close();
        }
    }

    private static byte[] readFile(File file) throws IOException {
        InputStream in = new FileInputStream(file);
        try {
            java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
            byte[] buffer = new byte[64 * 1024];
            int n;
            while ((n = in.read(buffer)) > 0) {
                out.write(buffer, 0, n);
            }
            return out.toByteArray();
        } finally {
            in.close();
        }
    }

    static String mimeOf(String name) {
        String lower = name.toLowerCase(Locale.US);
        if (lower.endsWith(".png")) return "image/png";
        if (lower.endsWith(".gif")) return "image/gif";
        if (lower.endsWith(".webp")) return "image/webp";
        if (lower.endsWith(".bmp")) return "image/bmp";
        return "image/jpeg";
    }

    private static void writeDirect(File target, byte[] data) throws IOException {
        FileOutputStream out = new FileOutputStream(target);
        try {
            out.write(data);
        } finally {
            out.close();
        }
    }

    private static Uri insertViaMediaStore(Context context, String name, File target,
                                           String mime, byte[] data) {
        try {
            ContentResolver resolver = context.getContentResolver();
            ContentValues values = new ContentValues();
            values.put(MediaStore.Images.Media.DISPLAY_NAME, name);
            values.put(MediaStore.Images.Media.MIME_TYPE, mime);
            values.put(MediaStore.Images.Media.DATA, target.getAbsolutePath());
            values.put(MediaStore.Images.Media.DATE_ADDED, System.currentTimeMillis() / 1000);
            Uri uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values);
            if (uri == null) {
                return null;
            }
            OutputStream out = resolver.openOutputStream(uri);
            if (out == null) {
                return null;
            }
            try {
                out.write(data);
            } finally {
                out.close();
            }
            return uri;
        } catch (Exception e) {
            Log.e(TAG, "MediaStore save failed: " + e.getMessage());
            return null;
        }
    }

    private static String queryDataPath(Context context, Uri uri) {
        Cursor cursor = null;
        try {
            cursor = context.getContentResolver().query(uri,
                    new String[]{MediaStore.Images.Media.DATA}, null, null, null);
            if (cursor != null && cursor.moveToFirst()) {
                int index = cursor.getColumnIndex(MediaStore.Images.Media.DATA);
                if (index >= 0) {
                    return cursor.getString(index);
                }
            }
        } catch (Exception ignored) {
        } finally {
            if (cursor != null) {
                cursor.close();
            }
        }
        return null;
    }

    private static void scan(Context context, File file, String mime) {
        MediaScannerConnection.scanFile(
                context.getApplicationContext(),
                new String[]{file.getAbsolutePath()},
                new String[]{mime},
                null);
    }

    static List<String> listImages() {
        List<String> result = new ArrayList<>();
        Context context = App.instance();

        // 公共目录的文件通过媒体库查询，避开普通进程无直接读权限的问题。
        Cursor cursor = null;
        try {
            String selection = "(" + MediaStore.Images.Media.DISPLAY_NAME + " LIKE ? OR "
                    + MediaStore.Images.Media.DATA + " LIKE ?)";
            cursor = context.getContentResolver().query(
                    MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                    new String[]{MediaStore.Images.Media.DATA},
                    selection,
                    new String[]{PREFIX + "%", "%/" + SUBDIR + "/%"},
                    null);
            if (cursor != null) {
                int column = cursor.getColumnIndex(MediaStore.Images.Media.DATA);
                while (cursor.moveToNext()) {
                    if (column < 0) {
                        continue;
                    }
                    String path = cursor.getString(column);
                    if (path != null && !result.contains(path) && new File(path).exists()) {
                        result.add(path);
                    }
                }
            }
        } catch (Exception e) {
            Log.w(TAG, "MediaStore query failed: " + e.getMessage());
        } finally {
            if (cursor != null) {
                cursor.close();
            }
        }

        File fallback = context.getExternalFilesDir(Environment.DIRECTORY_PICTURES);
        if (fallback != null) {
            addImages(result, fallback, false);
        }
        result.sort(Comparator.comparingLong((String p) -> new File(p).lastModified()).reversed());
        return result;
    }

    /** 判断路径是否位于本应用管理的图片目录内，供 HTTP 看图/删除等接口做安全校验。 */
    static boolean isManagedPath(Context context, String path) {
        if (path == null || path.isEmpty()) {
            return false;
        }
        File file = new File(path);
        if (!file.isAbsolute()) {
            return false;
        }
        String absolute = file.getAbsolutePath();
        String managedDir = getPicturesDir(context).getAbsolutePath();
        if (absolute.startsWith(managedDir + File.separator)) {
            return true;
        }
        File fallback = context.getExternalFilesDir(Environment.DIRECTORY_PICTURES);
        return fallback != null
                && absolute.startsWith(fallback.getAbsolutePath() + File.separator);
    }

    /** 根据绝对路径返回相对 KindlePhotoDrop 的分层文件夹路径，根目录返回空字符串。 */
    static String folderOf(Context context, String path) {
        File parent = new File(path).getParentFile();
        if (parent == null) {
            return "";
        }
        String parentPath = parent.getAbsolutePath();
        File root = getPicturesDir(context);
        String relative = relativeTo(parentPath, root.getAbsolutePath());
        if (relative != null) {
            return relative;
        }
        File fallback = context.getExternalFilesDir(Environment.DIRECTORY_PICTURES);
        if (fallback != null) {
            relative = relativeTo(parentPath, fallback.getAbsolutePath());
            if (relative != null) {
                return relative;
            }
        }
        return parent.getName();
    }

    private static String relativeTo(String path, String root) {
        if (root.equals(path)) {
            return "";
        }
        if (path.startsWith(root + File.separator)) {
            return path.substring(root.length() + 1).replace(File.separatorChar, '/');
        }
        return null;
    }

    /** MCP 与手机网页删除图片：只允许删本应用管理的图片目录，优先走 MediaStore。 */
    static boolean delete(Context context, String path) {
        if (path == null || !isManagedPath(context, path)) {
            return false;
        }
        File file = new File(path);
        String absolute = file.getAbsolutePath();
        Cursor cursor = null;
        try {
            cursor = context.getContentResolver().query(
                    MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                    new String[]{MediaStore.Images.Media._ID},
                    MediaStore.Images.Media.DATA + "=?",
                    new String[]{absolute}, null);
            if (cursor != null && cursor.moveToFirst()) {
                int column = cursor.getColumnIndex(MediaStore.Images.Media._ID);
                if (column >= 0) {
                    long id = cursor.getLong(column);
                    Uri uri = MediaStore.Images.Media.EXTERNAL_CONTENT_URI.buildUpon()
                            .appendEncodedPath(String.valueOf(id)).build();
                    return context.getContentResolver().delete(uri, null, null) > 0;
                }
            }
        } catch (Exception e) {
            Log.w(TAG, "MediaStore delete failed: " + e.getMessage());
        } finally {
            if (cursor != null) {
                cursor.close();
            }
        }
        return file.delete();
    }

    /**
     * 删除 KindlePhotoDrop 下相对路径 folder 的文件夹：连同其中的图片、子文件夹、标签一起删除。
     * 返回删除的图片张数；folder 为空（根目录）、不存在、或不在管理目录内返回 -1。
     * 若默认接收文件夹指向被删目录或其子目录，会重置为空。
     */
    static int deleteFolder(Context context, String folder) {
        String safe = safeFolderPath(folder);
        if (safe.isEmpty()) {
            return -1;
        }
        File root = getPicturesDir(context);
        File dir = new File(root, safe);
        if (!dir.exists() || !dir.isDirectory() || !isManagedPath(context, dir.getAbsolutePath())) {
            return -1;
        }

        // 先删图片（同步清 MediaStore），再自底向上删空目录。
        List<String> images = new ArrayList<>();
        collectImagesRecursively(dir, images);
        int deleted = 0;
        for (String path : images) {
            if (delete(context, path)) {
                TagStore.removeImage(context, path);
                deleted++;
            }
        }
        if (!deleteDirRecursively(context, dir)) {
            return -1;
        }

        String def = getDefaultFolder(context);
        if (!def.isEmpty() && (def.equals(safe) || def.startsWith(safe + "/"))) {
            setDefaultFolder(context, "");
        }
        return deleted;
    }

    /**
     * 重命名 KindlePhotoDrop 下相对路径 folder 的最后一段。
     * newName 只允许单个名称（斜杠会被替换），不允许把文件夹移到自身内部。
     * 成功返回新的相对路径，失败返回 null；默认接收文件夹会同步更新。
     */
    static String renameFolder(Context context, String folder, String newName) {
        String safe = safeFolderPath(folder);
        if (safe.isEmpty()) {
            return null;
        }
        String clean = newName == null ? "" : newName.replace('\\', '/').replace('/', '_').trim();
        clean = clean.replaceAll("[\\\\/:*?\"<>|\\r\\n]", "_").trim();
        if (clean.isEmpty() || ".".equals(clean) || "..".equals(clean)) {
            return null;
        }
        if (clean.length() > 60) {
            clean = clean.substring(clean.length() - 60);
        }
        int slash = safe.lastIndexOf('/');
        String parent = slash < 0 ? "" : safe.substring(0, slash);
        String newRel = parent.isEmpty() ? clean : parent + "/" + clean;
        if (newRel.equals(safe)) {
            return safe;
        }
        if (newRel.startsWith(safe + "/")) {
            return null;
        }
        File root = getPicturesDir(context);
        File src = new File(root, safe);
        File dst = new File(root, newRel);
        if (!src.exists() || !src.isDirectory() || dst.exists()) {
            return null;
        }
        if (!src.renameTo(dst)) {
            try {
                String relative = relativeTo(src.getAbsolutePath(), root.getAbsolutePath());
                if (relative == null || relative.isEmpty()) {
                    return null;
                }
                String docId = "primary:Pictures/" + SUBDIR + "/" + relative;
                Uri docUri = DocumentsContract.buildDocumentUri(
                        "com.android.externalstorage.documents", docId);
                if (DocumentsContract.renameDocument(context.getContentResolver(), docUri, clean) == null) {
                    return null;
                }
            } catch (Exception e) {
                Log.w(TAG, "rename folder via DocumentsContract failed: " + e.getMessage());
                return null;
            }
        }
        String def = getDefaultFolder(context);
        if (!def.isEmpty()) {
            if (def.equals(safe)) {
                setDefaultFolder(context, newRel);
            } else if (def.startsWith(safe + "/")) {
                setDefaultFolder(context, newRel + def.substring(safe.length()));
            }
        }
        Log.i(TAG, "folder renamed: " + safe + " -> " + newRel);
        return newRel;
    }

    /**
     * 把 folder 子文件夹整体移动到 targetParent 下（相对路径，空表示根目录）。
     * 文件名不变，故标签键无需迁移；但内部图片的绝对路径变化，需要同步 MediaStore 的 DATA。
     * 拒绝移动到自身或其后代，避免循环嵌套。成功返回新的相对路径，失败返回 null。
     */
    static String moveFolder(Context context, String folder, String targetParent) {
        String safe = safeFolderPath(folder);
        if (safe.isEmpty()) {
            return null;
        }
        String parent = safeFolderPath(targetParent);
        String name = safe.substring(safe.lastIndexOf('/') + 1);
        String newRel = joinFolder(parent, name);
        if (newRel.equals(safe)) {
            return safe;
        }
        if (newRel.startsWith(safe + "/")) {
            return null;
        }
        File root = getPicturesDir(context);
        File src = new File(root, safe);
        if (!src.exists() || !src.isDirectory() || !isManagedPath(context, src.getAbsolutePath())) {
            return null;
        }
        File destDir = ensureSubFolder(context, root, parent);
        if (destDir == null) {
            return null;
        }
        File dst = new File(destDir, name);
        if (dst.exists()) {
            return null;
        }
        // 记录内部图片移动前的绝对路径，移动后用于修正 MediaStore.DATA。
        List<String> before = collectImagesRecursivelyPaths(src);
        if (!src.renameTo(dst)) {
            return null;
        }
        String oldPrefix = src.getAbsolutePath();
        String newPrefix = dst.getAbsolutePath();
        for (String oldPath : before) {
            String newPath = newPrefix + oldPath.substring(oldPrefix.length());
            long id = findMediaId(context, oldPath);
            if (id >= 0) {
                Uri uri = MediaStore.Images.Media.EXTERNAL_CONTENT_URI.buildUpon()
                        .appendEncodedPath(String.valueOf(id)).build();
                ContentValues values = new ContentValues();
                values.put(MediaStore.Images.Media.DATA, newPath);
                try {
                    context.getContentResolver().update(uri, values, null, null);
                } catch (Exception e) {
                    Log.w(TAG, "MediaStore folder move update failed: " + e.getMessage());
                }
            }
        }
        String def = getDefaultFolder(context);
        if (!def.isEmpty()) {
            if (def.equals(safe)) {
                setDefaultFolder(context, newRel);
            } else if (def.startsWith(safe + "/")) {
                setDefaultFolder(context, newRel + def.substring(safe.length()));
            }
        }
        Log.i(TAG, "folder moved: " + safe + " -> " + newRel);
        return newRel;
    }

    /** 递归收集 dir 下所有图片的绝对路径（与 collectImagesRecursively 相同，返回路径列表）。 */
    private static List<String> collectImagesRecursivelyPaths(File dir) {
        List<String> out = new ArrayList<>();
        collectImagesRecursively(dir, out);
        return out;
    }

    /**
     * 重命名本应用管理的图片，保留原扩展名（newName 已带合法扩展名时使用新的）。
     * 成功返回新绝对路径，失败返回 null；标签迁移由调用方用 TagStore.renameKey 完成。
     */
    static String renameImage(Context context, String path, String newName) {
        if (path == null || !isManagedPath(context, path)) {
            return null;
        }
        File source = new File(path);
        if (!source.exists() || !source.isFile()) {
            return null;
        }
        String requested = newName == null ? "" : newName.trim();
        // 新名字带合法扩展名时使用它，否则保留原文件扩展名。
        String ext = "";
        int dot = requested.lastIndexOf('.');
        if (dot > 0 && dot < requested.length() - 1) {
            String candidate = requested.substring(dot).toLowerCase(Locale.US);
            if (candidate.length() <= 8 && candidate.matches("\\.[a-z0-9]+")) {
                ext = candidate;
            }
        }
        if (ext.isEmpty()) {
            ext = extensionOf(source.getName(), null);
        }
        String base = safeBaseName(requested.isEmpty() ? source.getName() : requested);
        String targetName = base + ext;
        File dest = new File(source.getParentFile(), targetName);
        if (dest.getAbsolutePath().equals(source.getAbsolutePath())) {
            return source.getAbsolutePath();
        }
        if (dest.exists()) {
            return null;
        }
        String mime = mimeOf(targetName);
        if (!source.renameTo(dest)) {
            try {
                writeDirect(dest, readFile(source));
                if (!dest.exists() || dest.length() == 0 || !source.delete()) {
                    dest.delete();
                    return null;
                }
            } catch (Exception e) {
                Log.e(TAG, "rename image failed: " + e.getMessage());
                return null;
            }
        }
        long id = findMediaId(context, path);
        if (id >= 0) {
            Uri uri = MediaStore.Images.Media.EXTERNAL_CONTENT_URI.buildUpon()
                    .appendEncodedPath(String.valueOf(id)).build();
            ContentValues values = new ContentValues();
            values.put(MediaStore.Images.Media.DATA, dest.getAbsolutePath());
            values.put(MediaStore.Images.Media.DISPLAY_NAME, targetName);
            try {
                context.getContentResolver().update(uri, values, null, null);
            } catch (Exception e) {
                Log.w(TAG, "MediaStore rename update failed: " + e.getMessage());
            }
        }
        scan(context, dest, mime);
        Log.i(TAG, "image renamed: " + path + " -> " + dest.getAbsolutePath());
        return dest.getAbsolutePath();
    }

    private static void collectImagesRecursively(File dir, List<String> out) {
        File[] files = dir.listFiles();
        if (files == null) {
            return;
        }
        for (File f : files) {
            if (f.isDirectory()) {
                collectImagesRecursively(f, out);
            } else if (isImageName(f.getName()) && !out.contains(f.getAbsolutePath())) {
                out.add(f.getAbsolutePath());
            }
        }
    }

    private static boolean deleteDirRecursively(Context context, File dir) {
        File[] files = dir.listFiles();
        if (files != null) {
            for (File f : files) {
                if (f.isDirectory()) {
                    deleteDirRecursively(context, f);
                } else {
                    f.delete();
                }
            }
        }
        if (dir.delete()) {
            return true;
        }
        // 公共目录无直接删除权限时，用 DocumentsContract 兜底。
        try {
            String relative = relativeTo(dir.getAbsolutePath(), getPicturesDir(context).getAbsolutePath());
            if (relative != null && !relative.isEmpty()) {
                String docId = "primary:Pictures/" + SUBDIR + "/" + relative;
                Uri docUri = DocumentsContract.buildDocumentUri("com.android.externalstorage.documents", docId);
                return DocumentsContract.deleteDocument(context.getContentResolver(), docUri);
            }
        } catch (Exception e) {
            Log.w(TAG, "delete folder via DocumentsContract failed: " + e.getMessage());
        }
        return false;
    }

    private static void addImages(List<String> out, File dir, boolean requirePrefix) {
        File[] files = dir.listFiles();
        if (files == null) {
            return;
        }
        for (File f : files) {
            String name = f.getName();
            if (f.isFile() && isImageName(name) && (!requirePrefix || name.startsWith(PREFIX))
                    && !out.contains(f.getAbsolutePath())) {
                out.add(f.getAbsolutePath());
            }
        }
    }

    static boolean isImageName(String name) {
        if (name == null) {
            return false;
        }
        String lower = name.toLowerCase(Locale.US);
        for (String ext : IMAGE_EXT) {
            if (lower.endsWith(ext)) {
                return true;
            }
        }
        return false;
    }

    private static File uniqueFile(File dir, String name) {
        File target = new File(dir, name);
        int n = 2;
        while (target.exists()) {
            int dot = name.lastIndexOf('.');
            String base = dot > 0 ? name.substring(0, dot) : name;
            String ext = dot > 0 ? name.substring(dot) : "";
            target = new File(dir, base + "_" + n + ext);
            n++;
        }
        return target;
    }

    private static String safeBaseName(String originalName) {
        if (originalName == null || originalName.isEmpty()) {
            return "image";
        }
        String base = originalName;
        int slash = Math.max(base.lastIndexOf('/'), base.lastIndexOf('\\'));
        if (slash >= 0) {
            base = base.substring(slash + 1);
        }
        int dot = base.lastIndexOf('.');
        if (dot > 0) {
            base = base.substring(0, dot);
        }
        base = base.replaceAll("[\\\\/:*?\"<>|\\r\\n]", "_").trim();
        if (base.isEmpty()) {
            return "image";
        }
        if (base.length() > 40) {
            base = base.substring(base.length() - 40);
        }
        return base;
    }

    private static String extensionOf(String name, String contentType) {
        if (name != null) {
            int dot = name.lastIndexOf('.');
            if (dot >= 0 && dot < name.length() - 1) {
                String ext = name.substring(dot).toLowerCase(Locale.US);
                if (ext.length() <= 8 && ext.matches("\\.[a-z0-9]+")) {
                    return ext;
                }
            }
        }
        if (contentType != null) {
            String ct = contentType.toLowerCase(Locale.US);
            if (ct.contains("png")) return ".png";
            if (ct.contains("gif")) return ".gif";
            if (ct.contains("webp")) return ".webp";
            if (ct.contains("bmp")) return ".bmp";
        }
        return ".jpg";
    }
}
