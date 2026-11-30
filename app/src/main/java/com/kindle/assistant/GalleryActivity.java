package com.kindle.assistant;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.Bitmap;
import android.os.AsyncTask;
import android.os.Bundle;
import android.text.InputType;
import android.util.LruCache;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.GridView;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** 已接收图片的宫格列表：按文件夹浏览、新建文件夹、设置默认接收文件夹。 */
public class GalleryActivity extends Activity {

    private static final String TAG_FOLDER = "folder:";

    private String currentFolder = "";
    private String searchTag = null; // 非空表示处于标签搜索结果模式
    private boolean multiSelect = false;
    private final Set<String> selected = new HashSet<>();
    private ImageAdapter adapter;
    private final List<String> items = new ArrayList<>(); // folder:xxx 或图片路径
    private List<String> currentImages = new ArrayList<>();

    private final BroadcastReceiver receiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            if (UploadService.BROADCAST_IMAGE.equals(intent.getAction())) {
                reload();
            }
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_gallery);
        GridView grid = findViewById(R.id.gridView);
        adapter = new ImageAdapter();
        grid.setAdapter(adapter);
        grid.setOnItemClickListener((AdapterView<?> parent, View view, int position, long id) -> {
            String item = items.get(position);
            if (multiSelect) {
                if (item.startsWith(TAG_FOLDER)) {
                    return; // 多选模式不进入文件夹
                }
                if (selected.contains(item)) {
                    selected.remove(item);
                } else {
                    selected.add(item);
                }
                updateSelectionUi();
                return;
            }
            if (item.startsWith(TAG_FOLDER)) {
                currentFolder = item.substring(TAG_FOLDER.length());
                reload();
            } else {
                Intent intent = new Intent(this, ViewerActivity.class);
                intent.putStringArrayListExtra("paths", new ArrayList<>(currentImages));
                intent.putExtra("index", currentImages.indexOf(item));
                intent.putExtra("folder", currentFolder);
                startActivity(intent);
            }
        });

        findViewById(R.id.backButton).setOnClickListener(v -> {
            if (multiSelect) {
                exitMultiSelect();
            } else if (searchTag != null) {
                searchTag = null;
                reload();
            } else if (currentFolder.isEmpty()) {
                finish();
            } else {
                int slash = currentFolder.lastIndexOf('/');
                currentFolder = slash < 0 ? "" : currentFolder.substring(0, slash);
                reload();
            }
        });
        findViewById(R.id.newFolderButton).setOnClickListener(v -> showCreateFolderDialog());
        findViewById(R.id.deleteFolderButton).setOnClickListener(v -> showDeleteFolderDialog());
        findViewById(R.id.defaultFolderButton).setOnClickListener(v -> showDefaultFolderDialog());
        findViewById(R.id.tagSearchButton).setOnClickListener(v -> showTagSearchDialog());
        findViewById(R.id.multiSelectButton).setOnClickListener(v -> {
            if (multiSelect) {
                exitMultiSelect();
            } else {
                multiSelect = true;
                selected.clear();
                updateSelectionUi();
            }
        });
        findViewById(R.id.selectAllButton).setOnClickListener(v -> {
            if (selected.size() == currentImages.size()) {
                selected.clear();
            } else {
                selected.addAll(currentImages);
            }
            updateSelectionUi();
        });
        findViewById(R.id.batchTagButton).setOnClickListener(v -> showBatchTagDialog());
    }

    @Override
    protected void onStart() {
        super.onStart();
        registerReceiver(receiver, new IntentFilter(UploadService.BROADCAST_IMAGE));
        reload();
    }

    @Override
    protected void onStop() {
        unregisterReceiver(receiver);
        super.onStop();
    }

    private void exitMultiSelect() {
        multiSelect = false;
        selected.clear();
        updateSelectionUi();
    }

    /** 同步多选模式下的按钮文字、底部操作栏与选中数量。 */
    private void updateSelectionUi() {
        Button multi = findViewById(R.id.multiSelectButton);
        multi.setText(multiSelect ? R.string.gallery_exit_multi : R.string.gallery_multi_select);
        findViewById(R.id.multiSelectBar).setVisibility(multiSelect ? View.VISIBLE : View.GONE);
        ((Button) findViewById(R.id.selectAllButton)).setText(
                multiSelect && selected.size() == currentImages.size() && !currentImages.isEmpty()
                        ? R.string.gallery_deselect_all : R.string.gallery_select_all);
        ((TextView) findViewById(R.id.selectedCountText)).setText(
                getString(R.string.gallery_selected_count, selected.size()));
        adapter.notifyDataSetChanged();
    }

    /** 批量为选中图片打标签：勾选已有标签或新建标签，应用到所有选中项。 */
    private void showBatchTagDialog() {
        if (selected.isEmpty()) {
            Toast.makeText(this, R.string.gallery_no_selection, Toast.LENGTH_SHORT).show();
            return;
        }
        final List<String> paths = new ArrayList<>(selected);
        List<String> allTags = TagStore.allTags(this);
        final String[] options = allTags.toArray(new String[0]);
        final boolean[] checked = new boolean[options.length];
        for (int i = 0; i < options.length; i++) {
            checked[i] = true;
            for (String path : paths) {
                if (!TagStore.getTags(this, path).contains(options[i])) {
                    checked[i] = false;
                    break;
                }
            }
        }
        new AlertDialog.Builder(this)
                .setTitle(R.string.gallery_batch_tag_title)
                .setMultiChoiceItems(options, checked, (dialog, which, isChecked) -> {
                    for (String path : paths) {
                        if (isChecked) {
                            TagStore.addTag(this, path, options[which]);
                        } else {
                            TagStore.removeTag(this, path, options[which]);
                        }
                    }
                })
                .setPositiveButton(R.string.tag_new, (dialog, which) -> showBatchNewTagDialog(paths))
                .setNegativeButton(R.string.tag_done, null)
                .show();
    }

    private void showBatchNewTagDialog(final List<String> paths) {
        EditText input = new EditText(this);
        input.setInputType(InputType.TYPE_CLASS_TEXT);
        input.setHint(R.string.tag_new_hint);
        new AlertDialog.Builder(this)
                .setTitle(R.string.gallery_batch_tag_title)
                .setView(input)
                .setPositiveButton(R.string.save, (dialog, which) -> {
                    String tag = input.getText().toString().trim();
                    if (tag.isEmpty()) {
                        Toast.makeText(this, R.string.tag_new_hint, Toast.LENGTH_SHORT).show();
                        return;
                    }
                    for (String path : paths) {
                        TagStore.addTag(this, path, tag);
                    }
                    Toast.makeText(this, getString(R.string.gallery_batch_tag_done, paths.size(), tag),
                            Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    /** 删除当前文件夹：先统计图片张数，二次确认后连同图片、标签、子文件夹一起删除。 */
    private void showDeleteFolderDialog() {
        if (currentFolder.isEmpty() || searchTag != null) {
            return;
        }
        String folder = currentFolder;
        int imageCount = countImagesRecursively(folder);
        new AlertDialog.Builder(this)
                .setTitle(R.string.gallery_delete_folder)
                .setMessage(getString(R.string.gallery_delete_folder_confirm, folder, imageCount))
                .setPositiveButton(R.string.gallery_delete_folder, (dialog, which) -> {
                    int deleted = ImageStore.deleteFolder(this, folder);
                    if (deleted >= 0) {
                        currentFolder = "";
                        reload();
                        Toast.makeText(this, getString(R.string.gallery_folder_deleted, deleted),
                                Toast.LENGTH_SHORT).show();
                    } else {
                        Toast.makeText(this, R.string.gallery_delete_folder_failed, Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private int countImagesRecursively(String folder) {
        int count = 0;
        File dir = new File(ImageStore.getPicturesDir(this), folder);
        File[] files = dir.listFiles();
        if (files != null) {
            for (File f : files) {
                if (f.isDirectory()) {
                    count += countImagesRecursively(folder + "/" + f.getName());
                } else if (ImageStore.isImageName(f.getName())) {
                    count++;
                }
            }
        }
        return count;
    }

    private void reload() {
        items.clear();
        TextView title = findViewById(R.id.folderTitle);
        TextView count = findViewById(R.id.countText);
        Button back = findViewById(R.id.backButton);

        if (searchTag != null) {
            // 标签搜索结果：跨所有文件夹，按标签关键字匹配。
            currentImages = TagStore.findByTag(this, searchTag);
            items.addAll(currentImages);
            title.setText(getString(R.string.tag_search_result, searchTag));
            count.setText(getString(R.string.tag_search_count, currentImages.size()));
            back.setText(R.string.tag_search_exit);
        } else {
            List<String> folders = ImageStore.listFolders(this, currentFolder);
            for (String folder : folders) {
                String path = currentFolder.isEmpty() ? folder : currentFolder + "/" + folder;
                items.add(TAG_FOLDER + path);
            }
            currentImages = ImageStore.listImagesInFolder(this, currentFolder);
            items.addAll(currentImages);

            title.setText(currentFolder.isEmpty() ? getString(R.string.gallery_title) : currentFolder);
            count.setText("文件夹 " + folders.size() + " 个 · 图片 " + currentImages.size() + " 张");
            back.setText(currentFolder.isEmpty() ? R.string.back : R.string.gallery_parent);
        }

        // 根目录和搜索结果下不提供删除文件夹入口。
        Button deleteFolder = findViewById(R.id.deleteFolderButton);
        deleteFolder.setVisibility(searchTag == null && !currentFolder.isEmpty() ? View.VISIBLE : View.GONE);

        TextView empty = findViewById(R.id.emptyText);
        empty.setText(searchTag != null ? R.string.tag_search_empty : R.string.empty_gallery);
        empty.setVisibility(items.isEmpty() ? View.VISIBLE : View.GONE);
        adapter.notifyDataSetChanged();
        updateSelectionUi();
    }

    /** 标签搜索：优先列出已有标签供选择，也可手动输入关键字。 */
    private void showTagSearchDialog() {
        List<String> tags = TagStore.allTags(this);
        if (tags.isEmpty()) {
            showTagInputDialog();
            return;
        }
        final String[] options = new String[tags.size() + 1];
        options[0] = getString(R.string.tag_search_input);
        for (int i = 0; i < tags.size(); i++) {
            options[i + 1] = tags.get(i);
        }
        new AlertDialog.Builder(this)
                .setTitle(R.string.tag_search_title)
                .setItems(options, (dialog, which) -> {
                    if (which == 0) {
                        showTagInputDialog();
                    } else {
                        searchTag = options[which];
                        reload();
                    }
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private void showTagInputDialog() {
        EditText input = new EditText(this);
        input.setInputType(InputType.TYPE_CLASS_TEXT);
        input.setHint(R.string.tag_search_hint);
        new AlertDialog.Builder(this)
                .setTitle(R.string.tag_search_title)
                .setView(input)
                .setPositiveButton(R.string.tag_search_action, (dialog, which) -> {
                    String query = input.getText().toString().trim();
                    if (query.isEmpty()) {
                        Toast.makeText(this, R.string.tag_search_hint, Toast.LENGTH_SHORT).show();
                        return;
                    }
                    searchTag = query;
                    reload();
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private void showCreateFolderDialog() {
        EditText input = new EditText(this);
        input.setInputType(InputType.TYPE_CLASS_TEXT);
        input.setHint(R.string.gallery_folder_name_hint);
        new AlertDialog.Builder(this)
                .setTitle(R.string.gallery_new_folder)
                .setView(input)
                .setPositiveButton(R.string.save, (dialog, which) -> {
                    String name = input.getText().toString().trim();
                    if (name.isEmpty()) {
                        Toast.makeText(this, R.string.gallery_folder_name_hint, Toast.LENGTH_SHORT).show();
                        return;
                    }
                    boolean ok = ImageStore.createFolder(this, currentFolder, name);
                    Toast.makeText(this, ok ? R.string.gallery_folder_created : R.string.gallery_folder_failed,
                            Toast.LENGTH_SHORT).show();
                    if (ok) {
                        String created = ImageStore.safeFolderPath(name);
                        currentFolder = currentFolder.isEmpty()
                                ? created : currentFolder + "/" + created;
                    }
                    reload();
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private void showDefaultFolderDialog() {
        List<String> folders = ImageStore.listAllFolders(this);
        String current = ImageStore.getDefaultFolder(this);
        final String[] options = new String[folders.size() + 1];
        options[0] = getString(R.string.gallery_folder_root);
        for (int i = 0; i < folders.size(); i++) {
            options[i + 1] = folders.get(i);
        }
        int checked = 0;
        for (int i = 0; i < options.length; i++) {
            if (options[i].equals(current)) {
                checked = i;
                break;
            }
        }
        new AlertDialog.Builder(this)
                .setTitle(R.string.gallery_default_folder)
                .setSingleChoiceItems(options, checked, (dialog, which) -> {
                    String chosen = which == 0 ? "" : options[which];
                    ImageStore.setDefaultFolder(this, chosen);
                    Toast.makeText(this, getString(R.string.gallery_default_set, chosen.isEmpty()
                            ? getString(R.string.gallery_folder_root) : chosen), Toast.LENGTH_SHORT).show();
                    dialog.dismiss();
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private final class ImageAdapter extends BaseAdapter {

        private final LruCache<String, Bitmap> cache = new LruCache<>(36);

        @Override
        public int getCount() {
            return items.size();
        }

        @Override
        public Object getItem(int position) {
            return items.get(position);
        }

        @Override
        public long getItemId(int position) {
            return position;
        }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            String item = items.get(position);
            if (item.startsWith(TAG_FOLDER)) {
                TextView view;
                if (convertView instanceof TextView && !(convertView instanceof ImageView)) {
                    view = (TextView) convertView;
                } else {
                    view = (TextView) getLayoutInflater().inflate(R.layout.item_folder, parent, false);
                }
                view.setText("📁 " + item.substring(TAG_FOLDER.length()));
                return view;
            }
            View cell = convertView;
            if (cell == null || !(cell.findViewById(R.id.thumb) instanceof ImageView)) {
                cell = getLayoutInflater().inflate(R.layout.item_image, parent, false);
            }
            final ImageView image = (ImageView) cell.findViewById(R.id.thumb);
            TextView check = (TextView) cell.findViewById(R.id.checkMark);
            check.setVisibility(multiSelect && selected.contains(item) ? View.VISIBLE : View.GONE);
            final String path = item;
            image.setTag(path);
            Bitmap cached = cache.get(path);
            if (cached != null) {
                image.setImageBitmap(cached);
            } else {
                image.setImageResource(android.R.color.darker_gray);
                loadThumb(path, image);
            }
            return cell;
        }

        private void loadThumb(final String path, final ImageView target) {
            new AsyncTask<Void, Void, Bitmap>() {
                @Override
                protected Bitmap doInBackground(Void... ignored) {
                    return BitmapLoader.decode(path, 300, 300);
                }

                @Override
                protected void onPostExecute(Bitmap bitmap) {
                    if (bitmap == null) {
                        return;
                    }
                    cache.put(path, bitmap);
                    if (path.equals(target.getTag())) {
                        target.setImageBitmap(bitmap);
                    }
                }
            }.execute();
        }
    }
}
