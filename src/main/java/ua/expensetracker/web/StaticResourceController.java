package ua.expensetracker.web;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.io.UncheckedIOException;
import java.util.HexFormat;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

/** Віддає обмежений набір ресурсів із classpath і не трактує URL як шляхи файлової системи. */
public final class StaticResourceController implements WebController {
    private static final Map<String, String> ASSETS = Map.of(
            "app.css", "web/static/app.css",
            "app.js", "web/static/app.js",
            "chart.js", "META-INF/resources/webjars/chart.js/4.4.7/dist/chart.umd.js");
    private static final ConcurrentMap<String, CachedAsset> CACHE = new ConcurrentHashMap<>();

    /** Віддає статичний ресурс із перевіркою методу, кешу та умовного ETag-запиту. */
    @Override public void handle(HttpServletRequest request, HttpServletResponse response) throws IOException {
        if (!"GET".equalsIgnoreCase(request.getMethod()) && !"HEAD".equalsIgnoreCase(request.getMethod())) {
            response.sendError(HttpServletResponse.SC_METHOD_NOT_ALLOWED);
            return;
        }
        String path = request.getRequestURI().substring(request.getContextPath().length());
        String name = path.startsWith("/static/") ? path.substring("/static/".length()) : "";
        CachedAsset asset = cachedAsset(name);
        if (asset == null) { response.sendError(HttpServletResponse.SC_NOT_FOUND); return; }
        byte[] body = asset.body();
        response.setHeader("ETag", asset.etag());
        response.setHeader("Cache-Control", "public, max-age=3600, must-revalidate");
        if (asset.etag().equals(request.getHeader("If-None-Match"))) { response.setStatus(HttpServletResponse.SC_NOT_MODIFIED); return; }
        response.setContentType(asset.contentType());
        response.setContentLength(body.length);
        if (!"HEAD".equalsIgnoreCase(request.getMethod())) response.getOutputStream().write(body);
    }

    /** Повертає ресурс із кешу або повідомляє, що його немає в дозволеному списку. */
    CachedAsset cachedAsset(String name) throws IOException {
        if (!ASSETS.containsKey(name)) return null;
        try { return CACHE.computeIfAbsent(name, this::loadAsset); }
        catch (UncheckedIOException exception) { throw exception.getCause(); }
    }

    /** Завантажує ресурс із classpath і готує його тип вмісту та ETag. */
    private CachedAsset loadAsset(String name) {
        String resource = ASSETS.get(name);
        try (var input = getClass().getClassLoader().getResourceAsStream(resource)) {
            if (input == null) throw new UncheckedIOException(new IOException("Static asset is missing: " + name));
            byte[] body = input.readAllBytes();
            String contentType = name.endsWith(".css") ? "text/css;charset=UTF-8" : "text/javascript;charset=UTF-8";
            return new CachedAsset(body, '"' + sha256(body) + '"', contentType);
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }

    /** Зберігає байти ресурсу, його ETag і тип вмісту. */
    record CachedAsset(byte[] body, String etag, String contentType) { }

    /** Обчислює SHA-256-хеш байтового масиву у шістнадцятковому форматі. */
    private static String sha256(byte[] bytes) {
        try { return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes)); }
        catch (NoSuchAlgorithmException exception) { throw new IllegalStateException("SHA-256 unavailable", exception); }
    }
}
