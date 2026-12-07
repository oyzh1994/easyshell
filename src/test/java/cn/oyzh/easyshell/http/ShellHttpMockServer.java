package cn.oyzh.easyshell.http;

import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.sun.net.httpserver.Headers;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.io.ByteArrayOutputStream;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import java.util.zip.GZIPOutputStream;
import java.util.Map;
import java.util.concurrent.Executors;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 小型 HTTP 测试服务，可通过 main 方法独立启动。
 *
 * @author oyzh
 * @since 2026-11-08
 */
public class ShellHttpMockServer implements AutoCloseable {

    private final HttpServer server;

    private final int port;

    /**
     * 构造ShellHttpMockServer实例
     *
     * @throws IOException 异常
     */
    public ShellHttpMockServer() throws IOException {
        this(0);
    }

    /**
     * 构造ShellHttpMockServer实例
     *
     * @param port 端口
     * @throws IOException 异常
     */
    public ShellHttpMockServer(int port) throws IOException {
        this.server = HttpServer.create(new InetSocketAddress("127.0.0.1", port), 0);
        this.port = this.server.getAddress().getPort();
        this.server.setExecutor(Executors.newCachedThreadPool());
        this.server.createContext("/api/hello", this::hello);
        this.server.createContext("/api/echo", this::echo);
        this.server.createContext("/api/json", this::jsonData);
        this.server.createContext("/api/headers", this::headers);
        this.server.createContext("/api/method", this::method);
        this.server.createContext("/api/slow", this::slow);
        this.server.createContext("/api/large", this::large);
        this.server.createContext("/upload", this::upload);
        this.server.createContext("/upload/form", this::uploadForm);
        this.server.createContext("/download", this::download);
        this.server.createContext("/api/status", this::status);
        this.server.createContext("/api/no-content", this::noContent);
        this.server.createContext("/api/cookie", this::cookie);
        this.server.createContext("/api/api-key", this::apiKey);
        this.server.createContext("/api/xml", this::xml);
        this.server.createContext("/api/charset/gbk", this::gbk);
        this.server.createContext("/auth/basic", this::basicAuth);
        this.server.createContext("/auth/bearer", this::bearer);
        this.server.createContext("/auth/digest", this::digest);
        this.server.createContext("/oauth/token", this::oauthToken);
        this.server.createContext("/auth/oauth2", this::oauth2);
        this.server.createContext("/html", this::html);
        this.server.createContext("/css", this::css);
        this.server.createContext("/javascript", this::javascript);
        this.server.createContext("/markdown", this::markdown);
        this.server.createContext("/gzip", this::gzip);
        this.server.createContext("/brotli", this::brotli);
        this.server.createContext("/redirect", this::redirect);
        this.server.createContext("/error", this::error);
    }

    /**
     * 启动
     */
    public void start() {
        this.server.start();
    }

    /**
     * 获取baseURL
     *
     * @return 结果字符串
     */
    public String baseUrl() {
        return "http://127.0.0.1:" + this.port;
    }

    /**
     * 获取端口
     *
     * @return 处理结果
     */
    public int port() {
        return port;
    }

    @Override
    public void close() {
        this.server.stop(0);
    }

    /**
     * 执行hello处理
     *
     * @param exchange 参数
     * @throws IOException 异常
     */
    private void hello(HttpExchange exchange) throws IOException {
        JSONObject body = new JSONObject();
        body.put("message", "hello");
        body.put("method", exchange.getRequestMethod());
        body.put("query", exchange.getRequestURI().getRawQuery());
        body.put("xTest", first(exchange.getRequestHeaders(), "X-Test"));
        this.json(exchange, 200, body);
    }

    /**
     * 执行echo处理
     *
     * @param exchange 参数
     * @throws IOException 异常
     */
    private void echo(HttpExchange exchange) throws IOException {
        String requestBody = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
        JSONObject body = new JSONObject();
        body.put("method", exchange.getRequestMethod());
        body.put("contentType", first(exchange.getRequestHeaders(), "Content-Type"));
        body.put("body", requestBody);
        this.json(exchange, 200, body);
    }

    /**
     * 执行JSON数据处理
     *
     * @param exchange 参数
     * @throws IOException 异常
     */
    private void jsonData(HttpExchange exchange) throws IOException {
        JSONObject data = new JSONObject();
        data.put("id", 1);
        data.put("name", "EasyShell");
        JSONObject body = new JSONObject();
        body.put("code", 0);
        body.put("message", "ok");
        body.put("data", data);
        this.json(exchange, 200, body);
    }

    /**
     * 上传Form
     *
     * @param exchange 参数
     * @throws IOException 异常
     */
    private void uploadForm(HttpExchange exchange) throws IOException {
        String contentType = first(exchange.getRequestHeaders(), "Content-Type");
        if (contentType == null || !contentType.toLowerCase(Locale.ROOT).contains("multipart/form-data")) {
            this.json(exchange, 400, Map.of("message", "multipart/form-data required"));
            return;
        }
        String boundary = null;
        for (String part : contentType.split(";")) {
            String value = part.trim();
            if (value.startsWith("boundary=")) {
                boundary = value.substring("boundary=".length()).replace("\"", "");
                break;
            }
        }
        if (boundary == null || boundary.isBlank()) {
            this.json(exchange, 400, Map.of("message", "boundary required"));
            return;
        }
        String raw = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.ISO_8859_1);
        JSONObject fields = new JSONObject();
        JSONArray files = new JSONArray();
        Pattern namePattern = Pattern.compile("name=\"([^\"]*)\"");
        Pattern fileNamePattern = Pattern.compile("filename=\"([^\"]*)\"");
        for (String part : raw.split(Pattern.quote("--" + boundary))) {
            if (part.isBlank() || part.startsWith("--")) {
                continue;
            }
            while (part.startsWith("\r\n")) {
                part = part.substring(2);
            }
            int index = part.indexOf("\r\n\r\n");
            if (index < 0) {
                continue;
            }
            String headers = part.substring(0, index);
            String content = part.substring(index + 4);
            if (content.endsWith("\r\n")) {
                content = content.substring(0, content.length() - 2);
            }
            Matcher nameMatcher = namePattern.matcher(headers);
            if (!nameMatcher.find()) {
                continue;
            }
            String name = nameMatcher.group(1);
            Matcher fileMatcher = fileNamePattern.matcher(headers);
            if (fileMatcher.find()) {
                JSONObject file = new JSONObject();
                file.put("name", name);
                file.put("filename", fileMatcher.group(1));
                file.put("size", content.getBytes(StandardCharsets.ISO_8859_1).length);
                String fileType = null;
                for (String line : headers.split("\r\n")) {
                    if (line.toLowerCase(Locale.ROOT).startsWith("content-type:")) {
                        fileType = line.substring("content-type:".length()).trim();
                    }
                }
                file.put("contentType", fileType);
                files.add(file);
            } else {
                fields.put(name, new String(content.getBytes(StandardCharsets.ISO_8859_1),
                        StandardCharsets.UTF_8));
            }
        }
        JSONObject body = new JSONObject();
        body.put("fields", fields);
        body.put("files", files);
        this.json(exchange, 200, body);
    }

    /**
     * 执行状态处理
     *
     * @param exchange 参数
     * @throws IOException 异常
     */
    private void status(HttpExchange exchange) throws IOException {
        int code = 200;
        String query = exchange.getRequestURI().getQuery();
        if (query != null) {
            for (String part : query.split("&")) {
                if (part.startsWith("code=")) {
                    try {
                        code = Integer.parseInt(part.substring(5));
                    } catch (NumberFormatException ignored) {
                    }
                }
            }
        }
        this.json(exchange, code, Map.of("status", code));
    }

    /**
     * 执行noContent处理
     *
     * @param exchange 参数
     * @throws IOException 异常
     */
    private void noContent(HttpExchange exchange) throws IOException {
        exchange.getResponseHeaders().set("X-Method", exchange.getRequestMethod());
        exchange.sendResponseHeaders(204, -1);
        exchange.close();
    }

    /**
     * 执行cookie处理
     *
     * @param exchange 参数
     * @throws IOException 异常
     */
    private void cookie(HttpExchange exchange) throws IOException {
        exchange.getResponseHeaders().add("Set-Cookie",
                "session=mock; Path=/; HttpOnly; SameSite=Lax; "
                        + "Expires=Wed, 09 Jun 2027 10:18:14 GMT");
        this.json(exchange, 200, Map.of("cookie", "session=mock"));
    }

    /**
     * 执行api键处理
     *
     * @param exchange 参数
     * @throws IOException 异常
     */
    private void apiKey(HttpExchange exchange) throws IOException {
        boolean accepted = "test-api-key".equals(first(exchange.getRequestHeaders(), "X-API-Key"));
        this.json(exchange, accepted ? 200 : 401,
                Map.of("authenticated", accepted, "scheme", "apiKey"));
    }

    /**
     * 执行XML处理
     *
     * @param exchange 参数
     * @throws IOException 异常
     */
    private void xml(HttpExchange exchange) throws IOException {
        this.text(exchange, 200, "application/xml; charset=UTF-8",
                "<?xml version=\"1.0\" encoding=\"UTF-8\"?><root><message>hello</message></root>");
    }

    /**
     * 执行gbk处理
     *
     * @param exchange 参数
     * @throws IOException 异常
     */
    private void gbk(HttpExchange exchange) throws IOException {
        byte[] bytes = "中文 GBK 响应".getBytes(Charset.forName("GBK"));
        exchange.getResponseHeaders().set("Content-Type", "text/plain; charset=GBK");
        exchange.getResponseHeaders().set("X-Method", exchange.getRequestMethod());
        exchange.sendResponseHeaders(200, bytes.length);
        exchange.getResponseBody().write(bytes);
        exchange.close();
    }

    /**
     * 执行方法处理
     *
     * @param exchange 参数
     * @throws IOException 异常
     */
    private void method(HttpExchange exchange) throws IOException {
        JSONObject body = new JSONObject();
        body.put("method", exchange.getRequestMethod());
        body.put("query", exchange.getRequestURI().getRawQuery());
        body.put("bodySize", exchange.getRequestBody().readAllBytes().length);
        this.json(exchange, 200, body);
    }

    /**
     * 上传
     *
     * @param exchange 参数
     * @throws IOException 异常
     */
    private void upload(HttpExchange exchange) throws IOException {
        byte[] bytes = exchange.getRequestBody().readAllBytes();
        JSONObject body = new JSONObject();
        body.put("size", bytes.length);
        body.put("contentType", first(exchange.getRequestHeaders(), "Content-Type"));
        this.json(exchange, 200, body);
    }

    /**
     * 下载
     *
     * @param exchange 参数
     * @throws IOException 异常
     */
    private void download(HttpExchange exchange) throws IOException {
        byte[] bytes = "EasyShell binary download".getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/octet-stream");
        exchange.getResponseHeaders().set("Content-Disposition", "attachment; filename=\"easyshell.bin\"");
        exchange.sendResponseHeaders(200, bytes.length);
        exchange.getResponseBody().write(bytes);
        exchange.close();
    }

    /**
     * 执行headers处理
     *
     * @param exchange 参数
     * @throws IOException 异常
     */
    private void headers(HttpExchange exchange) throws IOException {
        JSONObject headers = new JSONObject();
        exchange.getRequestHeaders().forEach((key, values) ->
                headers.put(key, values.size() == 1 ? values.getFirst() : values));
        this.json(exchange, 200, Map.of("headers", headers));
    }

    /**
     * 执行大型处理
     *
     * @param exchange 参数
     * @throws IOException 异常
     */
    private void large(HttpExchange exchange) throws IOException {
        int bytes = 2 * 1024 * 1024;
        String query = exchange.getRequestURI().getQuery();
        if (query != null) {
            for (String part : query.split("&")) {
                if (part.startsWith("bytes=")) {
                    try {
                        bytes = Math.max(0, Integer.parseInt(part.substring(6)));
                    } catch (NumberFormatException ignored) {
                    }
                }
            }
        }
        byte[] data = new byte[bytes];
        java.util.Arrays.fill(data, (byte) 'a');
        exchange.getResponseHeaders().set("Content-Type", "text/plain; charset=UTF-8");
        exchange.getResponseHeaders().set("X-Method", exchange.getRequestMethod());
        exchange.sendResponseHeaders(200, data.length);
        exchange.getResponseBody().write(data);
        exchange.close();
    }

    /**
     * 执行slow处理
     *
     * @param exchange 参数
     * @throws IOException 异常
     */
    private void slow(HttpExchange exchange) throws IOException {
        try {
            Thread.sleep(1500);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
        }
        this.json(exchange, 200, Map.of("message", "slow response"));
    }

    /**
     * 用户名 user
     * 密码 pass
     *
     * @param exchange 参数
     * @throws IOException
     */
    private void basicAuth(HttpExchange exchange) throws IOException {
        boolean accepted = "Basic dXNlcjpwYXNz".equals(first(exchange.getRequestHeaders(), "Authorization"));
        this.json(exchange, accepted ? 200 : 401,
                Map.of("authenticated", accepted, "scheme", "basic"));
    }

    /**
     * 执行oauth令牌处理
     *
     * @param exchange 参数
     * @throws IOException 异常
     */
    private void oauthToken(HttpExchange exchange) throws IOException {
        boolean accepted = "Basic Y2xpZW50OnNlY3JldA==".equals(
                first(exchange.getRequestHeaders(), "Authorization"));
        if (!accepted) {
            this.json(exchange, 401, Map.of("error", "invalid_client"));
            return;
        }
        JSONObject body = new JSONObject();
        body.put("access_token", "oauth-access-token");
        body.put("token_type", "Bearer");
        body.put("expires_in", 3600);
        this.json(exchange, 200, body);
    }

    /**
     * 执行oauth2处理
     *
     * @param exchange 参数
     * @throws IOException 异常
     */
    private void oauth2(HttpExchange exchange) throws IOException {
        boolean accepted = "Bearer oauth-access-token".equals(
                first(exchange.getRequestHeaders(), "Authorization"));
        this.json(exchange, accepted ? 200 : 401,
                Map.of("authenticated", accepted, "scheme", "oauth2"));
    }

    /**
     * 计算摘要
     *
     * @param exchange 参数
     * @throws IOException 异常
     */
    private void digest(HttpExchange exchange) throws IOException {
        String authorization = first(exchange.getRequestHeaders(), "Authorization");
        if (authorization == null || !authorization.regionMatches(true, 0, "Digest ", 0, 7)) {
            exchange.getResponseHeaders().set("WWW-Authenticate",
                    "Digest realm=\"easyshell\", nonce=\"mock-nonce\", "
                            + "qop=\"auth\", algorithm=MD5, opaque=\"mock-opaque\"");
            exchange.sendResponseHeaders(401, -1);
            exchange.close();
            return;
        }
        java.util.Map<String, String> params = new java.util.HashMap<>();
        java.util.regex.Matcher matcher = java.util.regex.Pattern
                .compile("(\\w+)=(?:\"([^\"]*)\"|([^, ]+))")
                .matcher(authorization);
        while (matcher.find()) {
            params.put(matcher.group(1).toLowerCase(java.util.Locale.ROOT),
                    matcher.group(2) != null ? matcher.group(2) : matcher.group(3));
        }
        String realm = params.getOrDefault("realm", "easyshell");
        String nonce = params.getOrDefault("nonce", "mock-nonce");
        String uri = params.getOrDefault("uri", exchange.getRequestURI().toString());
        String qop = params.getOrDefault("qop", "auth");
        String nc = params.getOrDefault("nc", "00000001");
        String cnonce = params.getOrDefault("cnonce", "");
        String ha1 = md5("user:" + realm + ":pass");
        String ha2 = md5(exchange.getRequestMethod() + ":" + uri);
        String expected = md5(ha1 + ":" + nonce + ":" + nc + ":" + cnonce + ":" + qop + ":" + ha2);
        boolean accepted = expected.equalsIgnoreCase(params.get("response"));
        this.json(exchange, accepted ? 200 : 401,
                Map.of("authenticated", accepted, "scheme", "digest"));
    }

    /**
     * 获取md5
     *
     * @param value 值
     * @return 结果字符串
     */
    private static String md5(String value) {
        try {
            byte[] bytes = java.security.MessageDigest.getInstance("MD5")
                    .digest(value.getBytes(StandardCharsets.UTF_8));
            StringBuilder builder = new StringBuilder();
            for (byte b : bytes) {
                builder.append(String.format(Locale.ROOT, "%02x", b & 0xff));
            }
            return builder.toString();
        } catch (Exception ex) {
            throw new RuntimeException(ex);
        }
    }

    /**
     * 执行bearer处理
     *
     * @param exchange 参数
     * @throws IOException 异常
     */
    private void bearer(HttpExchange exchange) throws IOException {
        boolean accepted = "Bearer test-token".equals(first(exchange.getRequestHeaders(), "Authorization"));
        this.json(exchange, accepted ? 200 : 401,
                Map.of("authenticated", accepted, "scheme", "bearer"));
    }

    /**
     * 执行html处理
     *
     * @param exchange 参数
     * @throws IOException 异常
     */
    private void html(HttpExchange exchange) throws IOException {
        String html = "<!doctype html><html><head><title>Mock</title></head>"
                + "<body><h1>EasyShell HTTP Preview</h1><a href=\"/api/hello\">Hello</a></body></html>";
        this.text(exchange, 200, "text/html; charset=UTF-8", html);
    }

    /**
     * 执行css处理
     *
     * @param exchange 参数
     * @throws IOException 异常
     */
    private void css(HttpExchange exchange) throws IOException {
        this.text(exchange, 200, "text/css; charset=UTF-8",
                "body { color: #336699; }\n.card { padding: 12px; }");
    }

    /**
     * 执行javascript处理
     *
     * @param exchange 参数
     * @throws IOException 异常
     */
    private void javascript(HttpExchange exchange) throws IOException {
        this.text(exchange, 200, "text/javascript; charset=UTF-8",
                "function greet(name) {\n  return 'Hello, ' + name;\n}\nconsole.log(greet('EasyShell'));");
    }

    /**
     * 执行markdown处理
     *
     * @param exchange 参数
     * @throws IOException 异常
     */
    private void markdown(HttpExchange exchange) throws IOException {
        this.text(exchange, 200, "text/markdown; charset=UTF-8",
                "# EasyShell\n\n**Markdown** response\n\n- css\n- javascript\n- markdown");
    }

    /**
     * 执行brotli处理
     *
     * @param exchange 参数
     * @throws IOException 异常
     */
    private void brotli(HttpExchange exchange) throws IOException {
        // "Brotli compressed response" 的 Brotli 压缩结果
        byte[] bytes = java.util.Base64.getDecoder().decode(
                "jwyAQnJvdGxpIGNvbXByZXNzZWQgcmVzcG9uc2UD");
        exchange.getResponseHeaders().set("Content-Type", "text/plain; charset=UTF-8");
        exchange.getResponseHeaders().set("Content-Encoding", "br");
        exchange.getResponseHeaders().set("X-Method", exchange.getRequestMethod());
        exchange.sendResponseHeaders(200, bytes.length);
        exchange.getResponseBody().write(bytes);
        exchange.close();
    }

    /**
     * 执行gzip处理
     *
     * @param exchange 参数
     * @throws IOException 异常
     */
    private void gzip(HttpExchange exchange) throws IOException {
        String html = "<!doctype html><html><head><meta charset=\"UTF-8\"><title>Gzip</title></head>"
                + "<body><h1>压缩响应</h1><p>gzip compressed html</p></body></html>";
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        try (GZIPOutputStream gzip = new GZIPOutputStream(output)) {
            gzip.write(html.getBytes(StandardCharsets.UTF_8));
        }
        byte[] bytes = output.toByteArray();
        exchange.getResponseHeaders().set("Content-Type", "text/html; charset=UTF-8");
        exchange.getResponseHeaders().set("Content-Encoding", "gzip");
        exchange.sendResponseHeaders(200, bytes.length);
        exchange.getResponseBody().write(bytes);
        exchange.close();
    }

    /**
     * 执行redirect处理
     *
     * @param exchange 参数
     * @throws IOException 异常
     */
    private void redirect(HttpExchange exchange) throws IOException {
        exchange.getResponseHeaders().add("Location", "/api/hello?redirected=true");
        exchange.sendResponseHeaders(302, -1);
        exchange.close();
    }

    /**
     * 执行错误处理
     *
     * @param exchange 参数
     * @throws IOException 异常
     */
    private void error(HttpExchange exchange) throws IOException {
        this.json(exchange, 500, Map.of("message", "mock error"));
    }

    /**
     * 执行JSON处理
     *
     * @param exchange 参数
     * @param status 状态
     * @param body 内容
     * @throws IOException 异常
     */
    private void json(HttpExchange exchange, int status, Object body) throws IOException {
        this.text(exchange, status, "application/json; charset=UTF-8", JSONObject.toJSONString(body));
    }

    /**
     * 执行文本处理
     *
     * @param exchange 参数
     * @param status 状态
     * @param contentType content类型
     * @param body 内容
     * @throws IOException 异常
     */
    private void text(HttpExchange exchange, int status, String contentType, String body)
            throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", contentType);
        // HEAD 响应不允许有响应体，通过响应头返回请求方法便于验证
        exchange.getResponseHeaders().set("X-Method", exchange.getRequestMethod());
        boolean head = "HEAD".equalsIgnoreCase(exchange.getRequestMethod());
        exchange.sendResponseHeaders(status, head ? -1 : bytes.length);
        if (!head) {
            exchange.getResponseBody().write(bytes);
        }
        exchange.close();
    }

    /**
     * 获取first
     *
     * @param headers 参数
     * @param name 名称
     * @return 结果字符串
     */
    private static String first(Headers headers, String name) {
        List<String> values = headers.get(name);
        return values == null || values.isEmpty() ? null : values.getFirst();
    }

    /**
     * 程序入口
     *
     * @param args 参数
     * @throws Exception 异常
     */
    public static void main(String[] args) throws Exception {
        ShellHttpMockServer server = new ShellHttpMockServer(18081);
        server.start();
        System.out.println("Mock HTTP server: " + server.baseUrl());
        System.out.println("Endpoints: /api/hello /api/echo /api/json /api/headers /api/method /api/slow "
                + "/api/status /api/no-content /api/cookie /api/api-key /api/xml /api/charset/gbk /api/large "
                + "/upload /upload/form /download /auth/basic /auth/bearer /auth/digest "
                + "/oauth/token /auth/oauth2 /html /css /javascript /markdown "
                + "/gzip /brotli /redirect /error");
        Runtime.getRuntime().addShutdownHook(new Thread(server::close));
    }
}
