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
        return prefs.getString(KEY_DEFAULT_FOLDER, "");
    }

    static void setDefaultFolder(Context context, String folder) {
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE).edit()
                .putString(KEY_DEFAULT_FOLDER, folder == null ? "" : folder).apply();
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

    /** 确保 KindlePhotoDrop 下名为 folder 的子文件夹存在；folder 为空返回根目录。 */
    private static File ensureSubFolder(Context context, File root, String folder) {
        if (folder == null || folder.trim().isEmpty()) {
            return root;
        }
        String safe = safeBaseName(folder);
        File dir = new File(root, safe);
        if (dir.exists() || dir.mkdirs()) {
            return dir;
        }
        try {
            Uri parentDoc = DocumentsContract.buildDocumentUri(
                    "com.android.externalstorage.documents",
                    "primary:Pictures/" + SUBDIR);
            Uri created = DocumentsContract.createDocument(context.getContentResolver(), parentDoc,
                    DocumentsContract.Document.MIME_TYPE_DIR, safe);
            if (created != null && dir.exists()) {
                return dir;
            }
        } catch (Exception e) {
            Log.w(TAG, "create sub folder via DocumentsContract failed: " + e.getMessage());
        }
        return null;
    }

    /** 列出 KindlePhotoDrop 下的所有子文件夹名。 */
    static List<String> listFolders(Context context) {
        List<String> result = new ArrayList<>();
        File root = getPicturesDir(context);
        File[] files = root.listFiles();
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

    /** 新建子文件夹，返回是否成功；已存在视为成功。 */
    static boolean createFolder(Context context, String name) {
        String safe = name == null ? "" : name.trim();
        if (safe.isEmpty()) {
            return false;
        }
        File root = getPicturesDir(context);
        File dir = new File(root, safeBaseName(safe));
        if (dir.exists()) {
            return dir.isDirectory();
        }
        return ensureSubFolder(context, root, safe) != null;
    }

    /** 列出指定子文件夹内的图片；folder 为空表示根目录（不含子文件夹内的图片）。 */
    static List<String> listImagesInFolder(Context context, String folder) {
        List<String> all = listImages();
        File root = getPicturesDir(context);
        File targetDir = (folder == null || folder.isEmpty()) ? root : new File(root, folder);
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

    private static String mimeOf(String name) {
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

    /** MCP 删除图片：只允许删本应用管理的图片目录，优先走 MediaStore。 */
    static boolean delete(Context context, String path) {
        if (path == null || path.isEmpty()) {
            return false;
        }
        File file = new File(path);
        if (!file.isAbsolute()) {
            return false;
        }
        String absolute = file.getAbsolutePath();
        String managedDir = getPicturesDir(context).getAbsolutePath();
        boolean managed = absolute.startsWith(managedDir + File.separator);
        File fallback = context.getExternalFilesDir(Environment.DIRECTORY_PICTURES);
        if (fallback != null) {
            managed = managed || absolute.startsWith(fallback.getAbsolutePath() + File.separator);
        }
        if (!managed) {
            return false;
        }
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
