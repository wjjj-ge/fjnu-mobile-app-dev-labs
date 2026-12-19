package com.example.lab4intent;

import android.content.ContentResolver;
import android.content.Intent;
import android.content.UriPermission;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.ImageDecoder;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.Process;
import android.provider.OpenableColumns;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;

import java.io.InputStream;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * 实验一：Photo Picker 图片选择与预览。
 *
 * <p>点「选择图片」→ ActivityResultContracts.PickVisualMedia 拉起系统照片选择器 → 选一张返回，
 * 页面用返回的 content:// URI 读出图片并显示；再点「重新选择」换一张，预览跟着更新。
 * 选中后调用 takePersistableUriPermission 把读权限持久化，所以 App 重启后仍能显示上次选的那张。</p>
 */
public class PhotoPickerActivity extends BaseDemoActivity {

    private static final String PREFS = "photo_picker";
    private static final String KEY_URI = "picked_uri";
    /** 预览图最长边：避免把一张几千万像素的原图整幅解码进内存。 */
    private static final int PREVIEW_MAX_PX = 1080;

    private final ExecutorService io = Executors.newSingleThreadExecutor();
    private final Handler main = new Handler(Looper.getMainLooper());

    private ImageView ivPreview;
    private TextView tvPlaceholder;
    private TextView tvBadge;
    private TextView tvMeta;
    private TextView tvUri;
    private TextView btnPick;

    private ActivityResultLauncher<PickVisualMediaRequest> picker;

    /** 当前正在显示的图片 URI；后台解码完成时用它判断结果是否已经过期。 */
    @Nullable
    private Uri currentUri;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_photo_picker);
        bindHeader(R.string.nav_01_title, R.string.sub_01);

        ivPreview = findViewById(R.id.ivPreview);
        tvPlaceholder = findViewById(R.id.tvPlaceholder);
        tvBadge = findViewById(R.id.tvBadge);
        tvMeta = findViewById(R.id.tvMeta);
        tvUri = findViewById(R.id.tvUri);
        btnPick = findViewById(R.id.btnPick);

        picker = registerForActivityResult(new ActivityResultContracts.PickVisualMedia(), uri -> {
            if (uri == null) {
                return; // 没选就返回（取消）：保留原来的预览
            }
            onPicked(uri);
        });

        btnPick.setOnClickListener(v -> picker.launch(
                new PickVisualMediaRequest.Builder()
                        .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                        .build()));

        restoreLastPick();
    }

    /** 恢复上次选的图片：URI 读权限已经持久化，重启后还能读。 */
    private void restoreLastPick() {
        String saved = getSharedPreferences(PREFS, MODE_PRIVATE).getString(KEY_URI, null);
        if (saved == null) {
            showEmpty();
            return;
        }
        Uri uri = Uri.parse(saved);
        if (!canRead(uri)) {
            getSharedPreferences(PREFS, MODE_PRIVATE).edit().remove(KEY_URI).apply();
            showEmpty();
            return;
        }
        render(uri);
    }

    private void onPicked(Uri uri) {
        try {
            getContentResolver().takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
        } catch (SecurityException e) {
            // 个别照片来源不支持持久化授权：本次会话仍能显示，重启后重新选即可
        }
        getSharedPreferences(PREFS, MODE_PRIVATE).edit().putString(KEY_URI, uri.toString()).apply();
        render(uri);
    }

    private boolean canRead(Uri uri) {
        if (checkUriPermission(uri, Process.myPid(), Process.myUid(),
                Intent.FLAG_GRANT_READ_URI_PERMISSION) == PackageManager.PERMISSION_GRANTED) {
            return true;
        }
        for (UriPermission p : getContentResolver().getPersistedUriPermissions()) {
            if (p.isReadPermission() && uri.equals(p.getUri())) {
                return true;
            }
        }
        return false;
    }

    /** 切到「有图」状态，后台线程解出 Bitmap 后回主线程上屏。 */
    private void render(Uri uri) {
        currentUri = uri;
        ivPreview.setImageDrawable(null);
        ivPreview.setVisibility(View.VISIBLE);
        tvPlaceholder.setVisibility(View.GONE);
        tvBadge.setVisibility(View.VISIBLE);
        tvMeta.setVisibility(View.VISIBLE);
        tvUri.setVisibility(View.VISIBLE);
        tvMeta.setText(R.string.picker_loading);
        tvUri.setText(uri.toString());
        btnPick.setText(R.string.picker_reselect);

        io.execute(() -> {
            Decoded decoded = decode(uri);
            String meta = decoded == null ? null : describe(uri, decoded.width, decoded.height);
            main.post(() -> {
                if (isFinishing() || isDestroyed() || !uri.equals(currentUri)) {
                    return;
                }
                if (decoded == null) {
                    getSharedPreferences(PREFS, MODE_PRIVATE).edit().remove(KEY_URI).apply();
                    showEmpty();
                    Toast.makeText(this, R.string.picker_load_failed, Toast.LENGTH_SHORT).show();
                    return;
                }
                ivPreview.setImageBitmap(decoded.bitmap);
                tvMeta.setText(meta);
            });
        });
    }

    private void showEmpty() {
        currentUri = null;
        ivPreview.setImageDrawable(null);
        ivPreview.setVisibility(View.GONE);
        tvPlaceholder.setVisibility(View.VISIBLE);
        tvBadge.setVisibility(View.GONE);
        tvMeta.setVisibility(View.GONE);
        tvUri.setVisibility(View.GONE);
        btnPick.setText(R.string.picker_choose);
    }

    @Nullable
    private Decoded decode(Uri uri) {
        ContentResolver cr = getContentResolver();
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                int[] original = new int[2];
                ImageDecoder.Source source = ImageDecoder.createSource(cr, uri);
                Bitmap bitmap = ImageDecoder.decodeBitmap(source, (decoder, info, s) -> {
                    int width = info.getSize().getWidth();
                    int height = info.getSize().getHeight();
                    original[0] = width;
                    original[1] = height;
                    int longest = Math.max(width, height);
                    if (longest > PREVIEW_MAX_PX) {
                        float scale = (float) PREVIEW_MAX_PX / longest;
                        decoder.setTargetSize(Math.max(1, Math.round(width * scale)),
                                Math.max(1, Math.round(height * scale)));
                    }
                    decoder.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);
                });
                return new Decoded(bitmap, original[0], original[1]);
            }

            // API 24–27 没有 ImageDecoder：先读边界，再按 2 的幂 inSampleSize 采样解码
            BitmapFactory.Options boundsOnly = new BitmapFactory.Options();
            boundsOnly.inJustDecodeBounds = true;
            try (InputStream in = cr.openInputStream(uri)) {
                BitmapFactory.decodeStream(in, null, boundsOnly);
            }
            int width = boundsOnly.outWidth;
            int height = boundsOnly.outHeight;
            if (width <= 0 || height <= 0) {
                return null;
            }
            int sample = 1;
            int longest = Math.max(width, height);
            while (longest / sample > PREVIEW_MAX_PX) {
                sample *= 2;
            }
            BitmapFactory.Options opts = new BitmapFactory.Options();
            opts.inSampleSize = sample;
            try (InputStream in = cr.openInputStream(uri)) {
                Bitmap bitmap = BitmapFactory.decodeStream(in, null, opts);
                return bitmap == null ? null : new Decoded(bitmap, width, height);
            }
        } catch (Exception e) {
            return null;
        }
    }

    /** 元数据行：文件名 · 原图宽 × 高 · 文件大小。 */
    private String describe(Uri uri, int width, int height) {
        String name = null;
        long size = -1;
        try (Cursor c = getContentResolver().query(uri,
                new String[]{OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE}, null, null, null)) {
            if (c != null && c.moveToFirst()) {
                int nameIdx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                int sizeIdx = c.getColumnIndex(OpenableColumns.SIZE);
                if (nameIdx >= 0 && !c.isNull(nameIdx)) {
                    name = c.getString(nameIdx);
                }
                if (sizeIdx >= 0 && !c.isNull(sizeIdx)) {
                    size = c.getLong(sizeIdx);
                }
            }
        } catch (Exception ignored) {
            // 个别照片来源不暴露 OpenableColumns：退化为只显示尺寸和大小
        }
        String sizeText = size >= 0 ? formatSize(size) : getString(R.string.picker_size_unknown);
        if (name == null || name.trim().isEmpty()) {
            return getString(R.string.picker_meta_noname, width, height, sizeText);
        }
        return getString(R.string.picker_meta, name, width, height, sizeText);
    }

    private static String formatSize(long bytes) {
        if (bytes < 1024) {
            return bytes + " B";
        }
        if (bytes < 1024 * 1024) {
            return String.format(Locale.CHINA, "%.0f KB", bytes / 1024.0);
        }
        return String.format(Locale.CHINA, "%.1f MB", bytes / 1024.0 / 1024.0);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        main.removeCallbacksAndMessages(null);
        io.shutdownNow();
    }

    /** 一次解码的结果：缩放后的预览位图 + 原图宽高。 */
    private static final class Decoded {
        final Bitmap bitmap;
        final int width;
        final int height;

        Decoded(Bitmap bitmap, int width, int height) {
            this.bitmap = bitmap;
            this.width = width;
            this.height = height;
        }
    }
}