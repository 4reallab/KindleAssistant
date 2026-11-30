package com.kindle.assistant;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.Matrix;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.provider.MediaStore;
import android.text.InputType;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;

/** 全屏看图：左右滑动切换，边缘滑动返回；点击图片显示操作菜单，10 秒无操作自动隐藏。 */
public class ViewerActivity extends Activity {

    private static final long ROTATE_BUTTON_TIMEOUT = 10_000L;

    private List<String> paths = new ArrayList<>();
    private int index;
    private String folder = "";
    private ImageView fullImage;
    private Button rotateButton;
    private Button actionButton;
    private Button tagButton;
    private View actionBar;
    private TextView hint;
    private final Handler handler = new Handler();

    private Bitmap baseBitmap;
    private Bitmap shownBitmap;
    private int rotation;

    private float downX;
    private float downY;
    private boolean fromEdge;

    private final Runnable hideActions = () -> {
        if (actionBar != null) {
            actionBar.setVisibility(View.GONE);
        }
        if (rotateButton != null) {
            rotateButton.setVisibility(View.GONE);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN);
        setContentView(R.layout.activity_viewer);

        fullImage = findViewById(R.id.fullImage);
        rotateButton = findViewById(R.id.rotateButton);
        actionButton = findViewById(R.id.actionButton);
        tagButton = findViewById(R.id.tagButton);
        actionBar = findViewById(R.id.actionBar);
        hint = findViewById(R.id.viewerHint);

        Intent intent = getIntent();
        ArrayList<String> received = intent.getStringArrayListExtra("paths");
        if (received != null) {
            paths = received;
        }
        folder = intent.getStringExtra("folder");
        if (folder == null) {
            folder = "";
        }
        index = intent.getIntExtra("index", 0);

        // 支持从系统文件管理器等外部应用通过 ACTION_VIEW 打开图片。
        if (paths.isEmpty() && Intent.ACTION_VIEW.equals(intent.getAction()) && intent.getData() != null) {
            String path = resolvePath(intent.getData());
            if (path != null) {
                paths.add(path);
                index = 0;
            }
        }

        if (paths.isEmpty()) {
            Toast.makeText(this, "没有可显示的图片", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }
        if (index < 0 || index >= paths.size()) {
            index = 0;
        }

        rotateButton.setOnClickListener(v -> {
            rotation = (rotation + 90) % 360;
            applyRotation();
            scheduleHideActions();
        });
        actionButton.setOnClickListener(v -> {
            scheduleHideActions();
            showMoveDialog();
        });
        tagButton.setOnClickListener(v -> {
            scheduleHideActions();
            showTagDialog();
        });

        fullImage.setOnTouchListener(this::onTouch);
        showCurrent();
        handler.postDelayed(() -> hint.setVisibility(View.GONE), 3000);
    }

    /** 把 content:// 或 file:// Uri 解析成本地路径。 */
    private String resolvePath(Uri uri) {
        if ("file".equalsIgnoreCase(uri.getScheme())) {
            return uri.getPath();
        }
        Cursor cursor = null;
        try {
            String[] projection = {MediaStore.Images.Media.DATA};
            cursor = getContentResolver().query(uri, projection, null, null, null);
            if (cursor != null && cursor.moveToFirst()) {
                int column = cursor.getColumnIndex(MediaStore.Images.Media.DATA);
                if (column >= 0) {
                    return cursor.getString(column);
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

    private boolean onTouch(View view, MotionEvent event) {
        int action = event.getActionMasked();
        if (action == MotionEvent.ACTION_DOWN) {
            downX = event.getX();
            downY = event.getY();
            int width = view.getWidth();
            fromEdge = downX < width * 0.16f || downX > width * 0.84f;
            return true;
        }
        if (action != MotionEvent.ACTION_UP) {
            return true;
        }

        float dx = event.getX() - downX;
        float dy = event.getY() - downY;
        int width = view.getWidth();
        float absX = Math.abs(dx);
        float absY = Math.abs(dy);

        if (fromEdge && absX > 50 && absX > absY * 1.3f) {
            boolean inward = (downX < width / 2f && dx > 0) || (downX > width / 2f && dx < 0);
            if (inward) {
                finish();
                return true;
            }
        }

        if (absX > 80 && absX > absY * 1.5f) {
            if (dx < 0 && index < paths.size() - 1) {
                index++;
                showCurrent();
            } else if (dx > 0 && index > 0) {
                index--;
                showCurrent();
            }
            return true;
        }

        if (absX < 16 && absY < 16) {
            actionBar.setVisibility(View.VISIBLE);
            rotateButton.setVisibility(View.VISIBLE);
            scheduleHideActions();
        }
        return true;
    }

    private void scheduleHideActions() {
        handler.removeCallbacks(hideActions);
        handler.postDelayed(hideActions, ROTATE_BUTTON_TIMEOUT);
    }

    private void showCurrent() {
        int width = getResources().getDisplayMetrics().widthPixels;
        int height = getResources().getDisplayMetrics().heightPixels;
        Bitmap bitmap = BitmapLoader.decode(paths.get(index), width, height);
        if (bitmap == null) {
            Toast.makeText(this, "图片无法打开", Toast.LENGTH_SHORT).show();
            return;
        }
        if (shownBitmap != null && shownBitmap != baseBitmap) {
            shownBitmap.recycle();
        }
        baseBitmap = bitmap;
        shownBitmap = bitmap;
        rotation = 0;
        actionBar.setVisibility(View.GONE);
        rotateButton.setVisibility(View.GONE);
        handler.removeCallbacks(hideActions);
        fullImage.setImageBitmap(bitmap);
    }

    private void applyRotation() {
        if (baseBitmap == null) {
            return;
        }
        Matrix matrix = new Matrix();
        matrix.postRotate(rotation);
        Bitmap rotated = Bitmap.createBitmap(baseBitmap, 0, 0,
                baseBitmap.getWidth(), baseBitmap.getHeight(), matrix, true);
        if (shownBitmap != null && shownBitmap != baseBitmap) {
            shownBitmap.recycle();
        }
        shownBitmap = rotated;
        fullImage.setImageBitmap(rotated);
    }

    /** 编辑当前图片标签：勾选/取消已有标签，或新建标签。 */
    private void showTagDialog() {
        final String path = paths.get(index);
        List<String> currentTags = TagStore.getTags(this, path);
        List<String> allTags = TagStore.allTags(this);
        for (String tag : currentTags) {
            if (!allTags.contains(tag)) {
                allTags.add(tag);
            }
        }
        final String[] options = allTags.toArray(new String[0]);
        final boolean[] checked = new boolean[options.length];
        for (int i = 0; i < options.length; i++) {
            checked[i] = currentTags.contains(options[i]);
        }

        new AlertDialog.Builder(this)
                .setTitle(R.string.tag_dialog_title)
                .setMultiChoiceItems(options, checked, (dialog, which, isChecked) -> {
                    if (isChecked) {
                        TagStore.addTag(this, path, options[which]);
                    } else {
                        TagStore.removeTag(this, path, options[which]);
                    }
                })
                .setPositiveButton(R.string.tag_new, (dialog, which) -> showNewTagDialog(path))
                .setNegativeButton(R.string.tag_done, null)
                .show();
    }

    /** 新建标签并加到当前图片。 */
    private void showNewTagDialog(final String path) {
        EditText input = new EditText(this);
        input.setInputType(InputType.TYPE_CLASS_TEXT);
        input.setHint(R.string.tag_new_hint);
        new AlertDialog.Builder(this)
                .setTitle(R.string.tag_new)
                .setView(input)
                .setPositiveButton(R.string.save, (dialog, which) -> {
                    String tag = input.getText().toString().trim();
                    if (tag.isEmpty()) {
                        Toast.makeText(this, R.string.tag_new_hint, Toast.LENGTH_SHORT).show();
                        return;
                    }
                    TagStore.addTag(this, path, tag);
                    Toast.makeText(this, getString(R.string.tag_added, tag), Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    private void showMoveDialog() {
        List<String> folders = ImageStore.listFolders(this);
        final String[] options = new String[folders.size() + 1];
        options[0] = getString(R.string.gallery_folder_root);
        for (int i = 0; i < folders.size(); i++) {
            options[i + 1] = folders.get(i);
        }
        new AlertDialog.Builder(this)
                .setTitle(R.string.viewer_move_title)
                .setItems(options, (dialog, which) -> {
                    String target = which == 0 ? "" : options[which];
                    String oldPath = paths.get(index);
                    String newPath = ImageStore.moveImage(this, oldPath, target);
                    if (newPath != null) {
                        TagStore.renameKey(this, oldPath, newPath);
                        paths.set(index, newPath);
                        String label = target.isEmpty() ? getString(R.string.gallery_folder_root) : target;
                        Toast.makeText(this, getString(R.string.viewer_moved, label), Toast.LENGTH_SHORT).show();
                    } else {
                        Toast.makeText(this, R.string.viewer_move_failed, Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        super.onDestroy();
    }
}
