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

import java.util.ArrayList;
import java.util.List;

/** 已接收图片的宫格列表：按文件夹浏览、新建文件夹、设置默认接收文件夹。 */
public class GalleryActivity extends Activity {

    private static final String TAG_FOLDER = "folder:";

    private String currentFolder = "";
    private String searchTag = null; // 非空表示处于标签搜索结果模式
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
            if (searchTag != null) {
                searchTag = null;
                reload();
            } else if (currentFolder.isEmpty()) {
                finish();
            } else {
                currentFolder = "";
                reload();
            }
        });
        findViewById(R.id.newFolderButton).setOnClickListener(v -> showCreateFolderDialog());
        findViewById(R.id.defaultFolderButton).setOnClickListener(v -> showDefaultFolderDialog());
        findViewById(R.id.tagSearchButton).setOnClickListener(v -> showTagSearchDialog());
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
            List<String> folders = ImageStore.listFolders(this);
            if (currentFolder.isEmpty()) {
                for (String folder : folders) {
                    items.add(TAG_FOLDER + folder);
                }
            }
            currentImages = ImageStore.listImagesInFolder(this, currentFolder);
            items.addAll(currentImages);

            title.setText(currentFolder.isEmpty() ? getString(R.string.gallery_title) : currentFolder);
            int folderCount = currentFolder.isEmpty() ? folders.size() : 0;
            count.setText("文件夹 " + folderCount + " 个 · 图片 " + currentImages.size() + " 张");
            back.setText(currentFolder.isEmpty() ? R.string.back : R.string.gallery_parent);
        }

        TextView empty = findViewById(R.id.emptyText);
        empty.setText(searchTag != null ? R.string.tag_search_empty : R.string.empty_gallery);
        empty.setVisibility(items.isEmpty() ? View.VISIBLE : View.GONE);
        adapter.notifyDataSetChanged();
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
                    boolean ok = ImageStore.createFolder(this, name);
                    Toast.makeText(this, ok ? R.string.gallery_folder_created : R.string.gallery_folder_failed,
                            Toast.LENGTH_SHORT).show();
                    reload();
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private void showDefaultFolderDialog() {
        List<String> folders = ImageStore.listFolders(this);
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
            ImageView image;
            if (convertView instanceof ImageView) {
                image = (ImageView) convertView;
            } else {
                image = (ImageView) getLayoutInflater().inflate(R.layout.item_image, parent, false);
            }
            final String path = item;
            image.setTag(path);
            Bitmap cached = cache.get(path);
            if (cached != null) {
                image.setImageBitmap(cached);
            } else {
                image.setImageResource(android.R.color.darker_gray);
                loadThumb(path, image);
            }
            return image;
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
