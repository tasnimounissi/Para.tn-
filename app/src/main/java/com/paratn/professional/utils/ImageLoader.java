package com.paratn.professional.utils;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Handler;
import android.os.Looper;
import android.util.LruCache;
import android.widget.ImageView;

import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Mini chargeur d'images (évite d'ajouter Glide/Picasso pour une seule photo de profil).
 * Télécharge en arrière-plan, redimensionne, met en cache en mémoire.
 * Pour une application avec beaucoup d'images, préférez Glide.
 */
public final class ImageLoader {

    private static final ExecutorService EXECUTOR = Executors.newFixedThreadPool(2);
    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static final LruCache<String, Bitmap> CACHE = new LruCache<>(12);

    private ImageLoader() {
    }

    public interface Result {
        void onLoaded();

        void onFailed();
    }

    public static void load(final String url, final ImageView target, final Result result) {
        if (!Validators.isHttpsUrl(url)) {
            if (result != null) result.onFailed();
            return;
        }
        target.setTag(url);
        Bitmap cached = CACHE.get(url);
        if (cached != null) {
            target.setImageBitmap(cached);
            if (result != null) result.onLoaded();
            return;
        }
        EXECUTOR.execute(new Runnable() {
            @Override
            public void run() {
                final Bitmap bmp = download(url);
                MAIN.post(new Runnable() {
                    @Override
                    public void run() {
                        // La vue a pu être réutilisée pour une autre URL entre-temps.
                        if (!url.equals(target.getTag())) return;
                        if (bmp != null) {
                            CACHE.put(url, bmp);
                            target.setImageBitmap(bmp);
                            if (result != null) result.onLoaded();
                        } else if (result != null) {
                            result.onFailed();
                        }
                    }
                });
            }
        });
    }

    private static Bitmap download(String url) {
        HttpURLConnection conn = null;
        try {
            conn = (HttpURLConnection) new URL(url).openConnection();
            conn.setConnectTimeout(8000);
            conn.setReadTimeout(8000);
            // 1re passe : lire seulement les dimensions
            BitmapFactory.Options bounds = new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            try (InputStream in = conn.getInputStream()) {
                BitmapFactory.decodeStream(in, null, bounds);
            }
            conn.disconnect();
            int sample = 1;
            while (bounds.outWidth / sample > 512 || bounds.outHeight / sample > 512) sample *= 2;

            // 2e passe : décoder en version réduite
            conn = (HttpURLConnection) new URL(url).openConnection();
            conn.setConnectTimeout(8000);
            conn.setReadTimeout(8000);
            BitmapFactory.Options opts = new BitmapFactory.Options();
            opts.inSampleSize = sample;
            try (InputStream in = conn.getInputStream()) {
                return BitmapFactory.decodeStream(in, null, opts);
            }
        } catch (Exception e) {
            return null;
        } finally {
            if (conn != null) conn.disconnect();
        }
    }
}
