package com.kindle.assistant;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;

/**
 * 图片标签存储：把每张图片的标签列表持久化在 SharedPreferences 中。
 * 以「文件名」为键（图片在 KindlePhotoDrop 各子文件夹间移动时文件名不变），标签不会因移动而丢失。
 */
final class TagStore {

    private static final String PREF_NAME = "image_tags";
    private static final String KEY_MAP = "map";

    private TagStore() {
    }

    private static JSONObject load(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        String raw = prefs.getString(KEY_MAP, null);
        if (raw != null) {
            try {
                return new JSONObject(raw);
            } catch (Exception ignored) {
            }
        }
        return new JSONObject();
    }

    private static void save(Context context, JSONObject map) {
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE).edit()
                .putString(KEY_MAP, map.toString()).apply();
    }

    private static String keyOf(String path) {
        if (path == null || path.isEmpty()) {
            return "";
        }
        return new File(path).getName();
    }

    /** 获取指定图片的标签列表。 */
    static List<String> getTags(Context context, String path) {
        List<String> result = new ArrayList<>();
        String key = keyOf(path);
        if (key.isEmpty()) {
            return result;
        }
        JSONArray arr = load(context).optJSONArray(key);
        if (arr != null) {
            for (int i = 0; i < arr.length(); i++) {
                String tag = arr.optString(i, "").trim();
                if (!tag.isEmpty() && !result.contains(tag)) {
                    result.add(tag);
                }
            }
        }
        return result;
    }

    /** 覆盖设置指定图片的标签列表。 */
    static void setTags(Context context, String path, List<String> tags) {
        String key = keyOf(path);
        if (key.isEmpty()) {
            return;
        }
        try {
            JSONArray arr = new JSONArray();
            if (tags != null) {
                for (String tag : tags) {
                    if (tag != null && !tag.trim().isEmpty()) {
                        arr.put(tag.trim());
                    }
                }
            }
            JSONObject map = load(context);
            map.put(key, arr);
            save(context, map);
        } catch (Exception ignored) {
        }
    }

    /** 给图片增加一个标签（忽略大小写重复）。 */
    static void addTag(Context context, String path, String tag) {
        String clean = tag == null ? "" : tag.trim();
        if (clean.isEmpty()) {
            return;
        }
        List<String> tags = getTags(context, path);
        for (String existing : tags) {
            if (existing.equalsIgnoreCase(clean)) {
                return;
            }
        }
        tags.add(clean);
        setTags(context, path, tags);
    }

    /** 移除图片的一个标签（忽略大小写）。 */
    static void removeTag(Context context, String path, String tag) {
        List<String> kept = new ArrayList<>();
        for (String existing : getTags(context, path)) {
            if (tag == null || !existing.equalsIgnoreCase(tag)) {
                kept.add(existing);
            }
        }
        setTags(context, path, kept);
    }

    /**
     * 汇总所有仍存在的图片上的标签，去重并按字母序排列。
     * 过滤掉已删除图片的历史标签，避免搜索候选中出现无效项。
     */
    static List<String> allTags(Context context) {
        List<String> existingNames = new ArrayList<>();
        for (String path : ImageStore.listImages()) {
            existingNames.add(new File(path).getName());
        }
        List<String> result = new ArrayList<>();
        JSONObject map = load(context);
        Iterator<String> keys = map.keys();
        while (keys.hasNext()) {
            String name = keys.next();
            if (!existingNames.contains(name)) {
                continue;
            }
            JSONArray arr = map.optJSONArray(name);
            if (arr == null) {
                continue;
            }
            for (int i = 0; i < arr.length(); i++) {
                String tag = arr.optString(i, "").trim();
                if (!tag.isEmpty() && !result.contains(tag)) {
                    result.add(tag);
                }
            }
        }
        Collections.sort(result, String.CASE_INSENSITIVE_ORDER);
        return result;
    }

    /**
     * 按标签关键字查找图片（跨所有文件夹），支持部分匹配、大小写不敏感。
     */
    static List<String> findByTag(Context context, String query) {
        List<String> result = new ArrayList<>();
        String q = query == null ? "" : query.trim().toLowerCase(Locale.US);
        if (q.isEmpty()) {
            return result;
        }
        JSONObject map = load(context);
        List<String> matchedNames = new ArrayList<>();
        Iterator<String> keys = map.keys();
        while (keys.hasNext()) {
            String name = keys.next();
            JSONArray arr = map.optJSONArray(name);
            if (arr == null) {
                continue;
            }
            for (int i = 0; i < arr.length(); i++) {
                if (arr.optString(i, "").toLowerCase(Locale.US).contains(q)) {
                    matchedNames.add(name);
                    break;
                }
            }
        }
        if (matchedNames.isEmpty()) {
            return result;
        }
        for (String path : ImageStore.listImages()) {
            if (matchedNames.contains(new File(path).getName())) {
                result.add(path);
            }
        }
        return result;
    }

    /** 删除图片时同步清除标签记录，避免搜索候选中残留已删除图片。 */
    static void removeImage(Context context, String path) {
        String key = keyOf(path);
        if (key.isEmpty()) {
            return;
        }
        JSONObject map = load(context);
        if (map.has(key)) {
            map.remove(key);
            save(context, map);
        }
    }

    /** 图片移动/改名后迁移标签键；文件名未变时无需处理。 */
    static void renameKey(Context context, String oldPath, String newPath) {
        String oldKey = keyOf(oldPath);
        String newKey = keyOf(newPath);
        if (oldKey.isEmpty() || newKey.isEmpty() || oldKey.equals(newKey)) {
            return;
        }
        JSONObject map = load(context);
        JSONArray arr = map.optJSONArray(oldKey);
        if (arr == null) {
            return;
        }
        try {
            map.put(newKey, arr);
            map.remove(oldKey);
            save(context, map);
        } catch (Exception ignored) {
        }
    }
}
