package com.hybrilink.fikisha.natif;

import android.content.Context;
import android.webkit.WebResourceResponse;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.webkit.WebViewAssetLoader;

import java.io.IOException;
import java.io.InputStream;
import java.util.Locale;

/** Sert les fichiers de l'interface (dossier assets/www) depuis l'APK, sans hébergement. */
class PagesLocales implements WebViewAssetLoader.PathHandler {

    private final Context contexte;

    PagesLocales(Context c) {
        contexte = c.getApplicationContext();
    }

    @Nullable
    @Override
    public WebResourceResponse handle(@NonNull String chemin) {
        String p = chemin.isEmpty() || chemin.endsWith("/") ? chemin + "index.html" : chemin;
        if (p.contains("..")) return null;
        try {
            InputStream flux = contexte.getAssets().open("www/" + p);
            String type = typeMime(p);
            boolean texte = type.startsWith("text/") || type.contains("javascript") || type.contains("json");
            return new WebResourceResponse(type, texte ? "utf-8" : null, flux);
        } catch (IOException e) {
            return null;
        }
    }

    private static String typeMime(String p) {
        String n = p.toLowerCase(Locale.ROOT);
        if (n.endsWith(".html")) return "text/html";
        if (n.endsWith(".js")) return "application/javascript";
        if (n.endsWith(".css")) return "text/css";
        if (n.endsWith(".json")) return "application/json";
        if (n.endsWith(".webmanifest")) return "application/manifest+json";
        if (n.endsWith(".png")) return "image/png";
        if (n.endsWith(".jpg") || n.endsWith(".jpeg")) return "image/jpeg";
        if (n.endsWith(".webp")) return "image/webp";
        if (n.endsWith(".svg")) return "image/svg+xml";
        if (n.endsWith(".ico")) return "image/x-icon";
        if (n.endsWith(".woff2")) return "font/woff2";
        if (n.endsWith(".mp3")) return "audio/mpeg";
        return "application/octet-stream";
    }
}
