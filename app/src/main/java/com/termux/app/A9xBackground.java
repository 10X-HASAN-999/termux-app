package com.termux.app;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.view.View;
import android.widget.ImageView;
import android.widget.Toast;

import com.termux.R;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;

public final class A9xBackground {

    public static final int MENU_CHANGE = 20;
    public static final int MENU_REMOVE = 21;
    private static final int REQUEST_PICK = 9001;
    private static final String FILE_NAME = "a9x_bg_image";

    private A9xBackground() {}

    public static void init(Activity activity) {
        load(activity);
    }

    public static void pick(Activity activity) {
        Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
        intent.setType("image/*");
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        activity.startActivityForResult(Intent.createChooser(intent, "Select background"), REQUEST_PICK);
    }

    public static void remove(Activity activity) {
        new File(activity.getFilesDir(), FILE_NAME).delete();
        load(activity);
    }

    public static void onResult(final Activity activity, int requestCode, int resultCode, Intent data) {
        if (requestCode != REQUEST_PICK || resultCode != Activity.RESULT_OK
            || data == null || data.getData() == null) return;
        final Uri uri = data.getData();
        new Thread(() -> {
            boolean ok = false;
            try (InputStream in = activity.getContentResolver().openInputStream(uri);
                 OutputStream out = new FileOutputStream(new File(activity.getFilesDir(), FILE_NAME))) {
                byte[] buf = new byte[8192];
                int n;
                while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
                ok = true;
            } catch (Exception ignored) {
            }
            final boolean success = ok;
            activity.runOnUiThread(() -> {
                if (success) load(activity);
                else Toast.makeText(activity, "Failed to set background", Toast.LENGTH_SHORT).show();
            });
        }).start();
    }

    private static void load(Activity activity) {
        ImageView image = activity.findViewById(R.id.a9x_bg_image);
        View dim = activity.findViewById(R.id.a9x_bg_dim);
        if (image == null || dim == null) return;
        File file = new File(activity.getFilesDir(), FILE_NAME);
        Bitmap bitmap = file.exists() ? decode(file) : null;
        if (bitmap == null) {
            image.setImageDrawable(null);
            image.setVisibility(View.GONE);
            dim.setVisibility(View.GONE);
        } else {
            image.setImageBitmap(bitmap);
            image.setVisibility(View.VISIBLE);
            dim.setVisibility(View.VISIBLE);
        }
    }

    private static Bitmap decode(File file) {
        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(file.getAbsolutePath(), bounds);
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null;
        int sample = 1;
        while (bounds.outWidth / sample > 1600 || bounds.outHeight / sample > 2800) sample *= 2;
        BitmapFactory.Options opts = new BitmapFactory.Options();
        opts.inSampleSize = sample;
        return BitmapFactory.decodeFile(file.getAbsolutePath(), opts);
    }
  }
