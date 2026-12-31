package com.lazarus.app;

import android.content.Context;
import android.net.Uri;
import android.webkit.WebResourceResponse;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.security.GeneralSecurityException;
import java.util.Locale;

final class XoAssetLoader {
    private static final String PREFIX = "/__katrax__/";
    private final Context context;

    XoAssetLoader(Context context) {
        this.context = context.getApplicationContext();
    }

    WebResourceResponse intercept(Uri uri) {
        String path = uri.getPath();
        if (path == null) return null;

        // Reject unsafe paths before resolving anything inside APK assets.
        if (path.contains("..") || path.contains("\\")) return notFound();

        String assetPath;
        boolean encryptedHtml = false;

        if ("/".equals(path)) {
            assetPath = "web/Login.xo";
            encryptedHtml = true;
        } else if (path.startsWith(PREFIX)) {
            String relative = path.substring(PREFIX.length());

            // Relative CSS, JS, images and fonts resolve under /__katrax__/assets/.
            if (relative.startsWith("assets/")) {
                assetPath = "web/" + relative;
            } else {
                if (relative.isEmpty()) relative = "Login.html";
                if (relative.toLowerCase(Locale.ROOT).endsWith(".html")) {
                    String pageName = relative.substring(0, relative.length() - 5);
                    pageName = canonicalPageName(pageName);
                    assetPath = "web/" + pageName + ".xo";
                    encryptedHtml = true;
                } else {
                    assetPath = "web/" + relative;
                }
            }
        } else if ("/execution".equals(path) || "/execution/".equals(path)) {
            assetPath = "web/execution.xo";
            encryptedHtml = true;
        } else if ("/sender".equals(path) || "/sender/".equals(path)) {
            assetPath = "web/sender.xo";
            encryptedHtml = true;
        } else if (path.startsWith("/assets/")) {
            assetPath = "web" + path;
        } else {
            // API requests and unknown server routes must reach the backend.
            return null;
        }

        try {
            InputStream stream = context.getAssets().open(assetPath);
            String mime = encryptedHtml ? "text/html" : mimeType(assetPath);
            if (encryptedHtml) {
                byte[] clear = DecryptFile.decrypt(stream);
                stream = new ByteArrayInputStream(clear);
            }
            return new WebResourceResponse(mime, "UTF-8", stream);
        } catch (IOException | GeneralSecurityException error) {
            return notFound();
        }
    }

    // Keep compatibility with both underscore and hyphen URL spellings.
    private static String canonicalPageName(String name) {
        String lower = name.toLowerCase(Locale.ROOT);
        if ("info-dc".equals(lower) || "info_dc".equals(lower)) return "info_dc";
        if ("info-page".equals(lower) || "info_page".equals(lower)) return "info_page";
        if ("create_user".equals(lower) || "create-user".equals(lower)) return "create-user";
        return name;
    }

    private static WebResourceResponse notFound() {
        String message = "<!doctype html><meta charset='utf-8'><title>LAZARUS</title>"
                + "<body style='background:#090909;color:#fff;font:14px sans-serif;padding:24px'>"
                + "<h3>Halaman lokal gagal dimuat</h3><p>Periksa file .xo dan aset aplikasi.</p></body>";
        return new WebResourceResponse("text/html", "UTF-8",
                new ByteArrayInputStream(message.getBytes(java.nio.charset.StandardCharsets.UTF_8)));
    }

    private static String mimeType(String path) {
        String p = path.toLowerCase(Locale.ROOT);
        if (p.endsWith(".css")) return "text/css";
        if (p.endsWith(".js")) return "application/javascript";
        if (p.endsWith(".png")) return "image/png";
        if (p.endsWith(".jpg") || p.endsWith(".jpeg")) return "image/jpeg";
        if (p.endsWith(".gif")) return "image/gif";
        if (p.endsWith(".svg")) return "image/svg+xml";
        if (p.endsWith(".woff")) return "font/woff";
        if (p.endsWith(".woff2")) return "font/woff2";
        if (p.endsWith(".ttf")) return "font/ttf";
        if (p.endsWith(".otf")) return "font/otf";
        if (p.endsWith(".mp4")) return "video/mp4";
        return "application/octet-stream";
    }
}
