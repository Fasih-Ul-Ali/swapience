package com.swapience.web;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import com.swapience.entity.User;
import com.swapience.pattern.facade.SwapienceFacade;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Serves the Swapience web interface on localhost.
 *
 * <p>Built on the HTTP server that ships inside the JDK, so the application still has no
 * runtime dependency outside the standard library and the jar still runs on a plain Java
 * installation. The alternative was a servlet container or a framework, which would have
 * meant the team could not explain what they had committed.</p>
 *
 * <p>This class is the only one in the project that knows about HTTP. It reads the
 * request, resolves the session, hands the work to {@link HttpApi} and writes the answer
 * back. Every rule the web interface enforces lives in the controllers underneath it,
 * which are the same objects the Swing screens call.</p>
 *
 * <p><b>Sessions.</b> A signed in browser gets a random token in a cookie, and the server
 * keeps a token to user id map. The map is a {@link ConcurrentHashMap} because the HTTP
 * server answers requests on a pool of threads, so two browsers can be signed in at once.
 * This is why the web interface does not use the facade's single current user: that one
 * belongs to the desktop application, where there is only ever one person at the
 * keyboard.</p>
 */
public class WebServer {

    /** Logger for this class. */
    private static final Logger LOG = Logger.getLogger(WebServer.class.getName());

    /** The name of the session cookie. */
    private static final String COOKIE = "swapience_session";

    /** How many bytes of randomness a session token carries. */
    private static final int TOKEN_BYTES = 24;

    /** How many threads answer requests. */
    private static final int THREADS = 8;

    /** The platform. */
    private final SwapienceFacade facade;

    /** The API, which holds everything except the HTTP handling. */
    private final HttpApi api;

    /** Session token to user id. */
    private final Map<String, Integer> sessions = new ConcurrentHashMap<>();

    /** Source of session tokens. */
    private final SecureRandom random = new SecureRandom();

    /** The running server, or null before start. */
    private HttpServer server;

    /** The pool answering requests, or null before start. */
    private ExecutorService pool;

    /** The port actually bound. */
    private int port;

    /**
     * Creates the server over a platform.
     *
     * @param facade the platform, already started
     */
    public WebServer(final SwapienceFacade facade) {
        this.facade = facade;
        this.api = new HttpApi(facade);
    }

    /**
     * Starts listening on localhost.
     *
     * @param wanted the port to bind, or 0 to let the operating system choose one
     * @return the port actually bound
     * @throws IOException when the port cannot be bound
     */
    public int start(final int wanted) throws IOException {
        // The loopback address, so the server is reachable from this machine only and
        // never from the campus network.
        server = HttpServer.create(
                new InetSocketAddress(InetAddress.getLoopbackAddress(), wanted), 0);
        pool = Executors.newFixedThreadPool(THREADS);
        server.setExecutor(pool);
        server.createContext("/api", this::handleApi);
        server.createContext("/", this::handleStatic);
        server.start();
        port = server.getAddress().getPort();
        LOG.log(Level.INFO, "Swapience is on http://localhost:{0}", String.valueOf(port));
        return port;
    }

    /** Stops listening and releases the port. */
    public void stop() {
        if (server != null) {
            server.stop(0);
        }
        if (pool != null) {
            pool.shutdownNow();
        }
        LOG.info("The web interface has stopped.");
    }

    /**
     * Returns the port the server bound.
     *
     * @return the port, or 0 before start
     */
    public int getPort() {
        return port;
    }

    // HttpExchange only became AutoCloseable in Java 18 and this project targets 17,
    // so the exchange is closed in a finally block instead.
    @SuppressWarnings("PMD.UseTryWithResources")
    private void handleApi(final HttpExchange exchange) throws IOException {
        try {
            final String method = exchange.getRequestMethod().toUpperCase(java.util.Locale.ROOT);
            final Map<String, String> query = parse(exchange.getRequestURI().getRawQuery());
            final Map<String, String> form = parse(readBody(exchange));
            final String token = cookie(exchange);
            final int userId = sessions.getOrDefault(token, 0);

            final String path = exchange.getRequestURI().getPath();
            if ("/api/logout".equals(path)) {
                sessions.remove(token);
                write(exchange, ApiResult.ok(new Json().put("signedOut", true)), null);
                return;
            }

            final ApiResult result = api.handle(method, path, query, form, userId);

            String issued = null;
            if ("/api/login".equals(path) && result.isOk()) {
                issued = newToken();
                sessions.put(issued, signedInId(form.get("email")));
            }
            write(exchange, result, issued);
        } catch (final RuntimeException broken) {
            // One failed request must not take the server down, and the browser needs an
            // answer rather than a dropped connection.
            LOG.log(Level.SEVERE, "A request failed: " + exchange.getRequestURI(), broken);
            write(exchange, ApiResult.refused("Something went wrong handling that."), null);
        } finally {
            exchange.close();
        }
    }

    private int signedInId(final String email) {
        return facade.store().users().findByEmail(email).map(User::getUserId).orElse(0);
    }

    private String newToken() {
        final byte[] bytes = new byte[TOKEN_BYTES];
        random.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    // HttpExchange only became AutoCloseable in Java 18 and this project targets 17,
    // so the exchange is closed in a finally block instead.
    @SuppressWarnings("PMD.UseTryWithResources")
    private void handleStatic(final HttpExchange exchange) throws IOException {
        String path = exchange.getRequestURI().getPath();
        if ("/".equals(path)) {
            path = "/index.html";
        }
        // Only files the jar carries are served, so a crafted path cannot reach the disk.
        final String resource = "/web" + path.replace("..", "");
        try (InputStream in = WebServer.class.getResourceAsStream(resource)) {
            if (in == null) {
                final byte[] missing = "Not found".getBytes(StandardCharsets.UTF_8);
                exchange.sendResponseHeaders(404, missing.length);
                exchange.getResponseBody().write(missing);
                exchange.close();
                return;
            }
            final byte[] body = in.readAllBytes();
            exchange.getResponseHeaders().add("Content-Type", contentType(path));
            exchange.sendResponseHeaders(200, body.length);
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(body);
            }
        } finally {
            exchange.close();
        }
    }

    private static String contentType(final String path) {
        if (path.endsWith(".html")) {
            return "text/html; charset=utf-8";
        }
        if (path.endsWith(".css")) {
            return "text/css; charset=utf-8";
        }
        if (path.endsWith(".js")) {
            return "application/javascript; charset=utf-8";
        }
        return "text/plain; charset=utf-8";
    }

    private void write(final HttpExchange exchange, final ApiResult result, final String token)
            throws IOException {
        final byte[] body = result.getBody().getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().add("Content-Type", "application/json; charset=utf-8");
        if (token != null) {
            // HttpOnly so a script on the page cannot read the token, and SameSite so a
            // another site cannot make a request that carries it.
            exchange.getResponseHeaders().add("Set-Cookie",
                    COOKIE + "=" + token + "; Path=/; HttpOnly; SameSite=Strict");
        }
        exchange.sendResponseHeaders(result.getStatus(), body.length);
        try (OutputStream out = exchange.getResponseBody()) {
            out.write(body);
        }
    }

    private static String cookie(final HttpExchange exchange) {
        final List<String> headers = exchange.getRequestHeaders().get("Cookie");
        if (headers == null) {
            return "";
        }
        for (final String header : headers) {
            for (final String part : header.split(";")) {
                final String trimmed = part.trim();
                if (trimmed.startsWith(COOKIE + "=")) {
                    return trimmed.substring(COOKIE.length() + 1);
                }
            }
        }
        return "";
    }

    private static String readBody(final HttpExchange exchange) throws IOException {
        try (InputStream in = exchange.getRequestBody()) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    /**
     * Reads an encoded form body or query string into fields.
     *
     * @param raw the encoded text, which may be null
     * @return the fields, never null
     */
    static Map<String, String> parse(final String raw) {
        final Map<String, String> fields = new HashMap<>();
        if (raw == null || raw.isBlank()) {
            return fields;
        }
        for (final String pair : raw.split("&")) {
            final int equals = pair.indexOf('=');
            if (equals < 0) {
                fields.put(decode(pair), "");
            } else {
                fields.put(decode(pair.substring(0, equals)), decode(pair.substring(equals + 1)));
            }
        }
        return fields;
    }

    private static String decode(final String raw) {
        return java.net.URLDecoder.decode(raw, StandardCharsets.UTF_8);
    }
}
