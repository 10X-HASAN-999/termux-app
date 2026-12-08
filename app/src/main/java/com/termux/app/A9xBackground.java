package com.termux.app;

import android.app.Activity;
import android.app.Application;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Matrix;
import android.graphics.SurfaceTexture;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.Bundle;
import android.view.Surface;
import android.view.TextureView;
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
    private static final String IMAGE_FILE = "a9x_bg_image";
    private static final String VIDEO_FILE = "a9x_bg_video";
    private static final String PREFS = "a9x_bg_prefs";
    private static final String KEY_TYPE = "type";

    private static MediaPlayer sPlayer;
    private static Surface sSurface;
    private static boolean sReady;
    private static int sVideoW;
    private static int sVideoH;

    private A9xBackground() {}

    public static void init(final Activity activity) {
        load(activity);
        activity.getApplication().registerActivityLifecycleCallbacks(new Application.ActivityLifecycleCallbacks() {
            @Override public void onActivityCreated(Activity a, Bundle b) {}
            @Override public void onActivityResumed(Activity a) {}
            @Override public void onActivityPaused(Activity a) {}
            @Override public void onActivitySaveInstanceState(Activity a, Bundle b) {}

            @Override
            public void onActivityStarted(Activity a) {
                if (a == activity && sPlayer != null && sReady) {
                    try { sPlayer.start(); } catch (Exception ignored) {}
                }
            }

            @Override
            public void onActivityStopped(Activity a) {
                if (a == activity && sPlayer != null && sReady) {
                    try { if (sPlayer.isPlaying()) sPlayer.pause(); } catch (Exception ignored) {}
                }
            }

            @Override
            public void onActivityDestroyed(Activity a) {
                if (a == activity) {
                    releasePlayer();
                    activity.getApplication().unregisterActivityLifecycleCallbacks(this);
                }
            }
        });
    }

    public static void pick(Activity activity) {
        Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
        intent.setType("*/*");
        intent.putExtra(Intent.EXTRA_MIME_TYPES, new String[]{"image/*", "video/*"});
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        activity.startActivityForResult(Intent.createChooser(intent, "Select background"), REQUEST_PICK);
    }

    public static void remove(Activity activity) {
        releasePlayer();
        new File(activity.getFilesDir(), IMAGE_FILE).delete();
        new File(activity.getFilesDir(), VIDEO_FILE).delete();
        prefs(activity).edit().remove(KEY_TYPE).apply();
        load(activity);
    }

    public static void onResult(final Activity activity, int requestCode, int resultCode, Intent data) {
        if (requestCode != REQUEST_PICK || resultCode != Activity.RESULT_OK
            || data == null || data.getData() == null) return;
        final Uri uri = data.getData();
        String mime = activity.getContentResolver().getType(uri);
        final boolean isVideo = mime != null && mime.startsWith("video/");
        final File target = new File(activity.getFilesDir(), isVideo ? VIDEO_FILE : IMAGE_FILE);
        final File other = new File(activity.getFilesDir(), isVideo ? IMAGE_FILE : VIDEO_FILE);
        releasePlayer();
        new Thread(() -> {
            boolean ok = false;
            try (InputStream in = activity.getContentResolver().openInputStream(uri);
                 OutputStream out = new FileOutputStream(target)) {
                byte[] buf = new byte[65536];
                int n;
                while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
                ok = true;
            } catch (Exception ignored) {
            }
            final boolean success = ok;
            activity.runOnUiThread(() -> {
                if (success) {
                    other.delete();
                    prefs(activity).edit().putString(KEY_TYPE, isVideo ? "video" : "image").apply();
                    load(activity);
                } else {
                    Toast.makeText(activity, "Failed to set background", Toast.LENGTH_SHORT).show();
                }
            });
        }).start();
    }

    private static SharedPreferences prefs(Activity activity) {
        return activity.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    private static void load(Activity activity) {
        ImageView image = activity.findViewById(R.id.a9x_bg_image);
        View dim = activity.findViewById(R.id.a9x_bg_dim);
        TextureView video = activity.findViewById(R.id.a9x_bg_video);
        if (image == null || dim == null || video == null) return;

        releasePlayer();
        File imageFile = new File(activity.getFilesDir(), IMAGE_FILE);
        File videoFile = new File(activity.getFilesDir(), VIDEO_FILE);
        String type = prefs(activity).getString(KEY_TYPE, "");

        if ("video".equals(type) && videoFile.exists()) {
            image.setImageDrawable(null);
            image.setVisibility(View.GONE);
            video.setVisibility(View.VISIBLE);
            dim.setVisibility(View.VISIBLE);
            startVideo(video, videoFile);
            return;
        }

        video.setSurfaceTextureListener(null);
        video.setVisibility(View.GONE);
        Bitmap bitmap = imageFile.exists() ? decode(imageFile) : null;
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

    private static void startVideo(final TextureView view, final File file) {
        view.setSurfaceTextureListener(new TextureView.SurfaceTextureListener() {
            @Override
            public void onSurfaceTextureAvailable(SurfaceTexture st, int w, int h) {
                play(view, st, file);
            }

            @Override
            public void onSurfaceTextureSizeChanged(SurfaceTexture st, int w, int h) {
                fit(view);
            }

            @Override
            public boolean onSurfaceTextureDestroyed(SurfaceTexture st) {
                releasePlayer();
                return true;
            }

            @Override
            public void onSurfaceTextureUpdated(SurfaceTexture st) {}
        });
        if (view.isAvailable()) play(view, view.getSurfaceTexture(), file);
    }

    private static void play(final TextureView view, SurfaceTexture st, File file) {
        releasePlayer();
        try {
            final MediaPlayer mp = new MediaPlayer();
            sPlayer = mp;
            sSurface = new Surface(st);
            mp.setSurface(sSurface);
            mp.setDataSource(file.getAbsolutePath());
            mp.setLooping(true);
            mp.setVolume(0f, 0f);
            mp.setOnVideoSizeChangedListener((p, w, h) -> {
                sVideoW = w;
                sVideoH = h;
                fit(view);
            });
            mp.setOnPreparedListener(p -> {
                sReady = true;
                fit(view);
                p.start();
            });
            mp.setOnErrorListener((p, what, extra) -> {
                releasePlayer();
                return true;
            });
            mp.prepareAsync();
        } catch (Exception e) {
            releasePlayer();
        }
    }

    private static void fit(TextureView view) {
        int vw = view.getWidth();
        int vh = view.getHeight();
        if (vw == 0 || vh == 0 || sVideoW == 0 || sVideoH == 0) return;
        float videoAspect = (float) sVideoW / sVideoH;
        float viewAspect = (float) vw / vh;
        float sx = 1f;
        float sy = 1f;
        if (videoAspect > viewAspect) sx = videoAspect / viewAspect;
        else sy = viewAspect / videoAspect;
        Matrix m = new Matrix();
        m.setScale(sx, sy, vw / 2f, vh / 2f);
        view.setTransform(m);
    }

    private static void releasePlayer() {
        sReady = false;
        sVideoW = 0;
        sVideoH = 0;
        if (sPlayer != null) {
            try { sPlayer.release(); } catch (Exception ignored) {}
            sPlayer = null;
        }
        if (sSurface != null) {
            sSurface.release();
            sSurface = null;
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
