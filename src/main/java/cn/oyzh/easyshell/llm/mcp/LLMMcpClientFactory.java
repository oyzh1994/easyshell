package cn.oyzh.easyshell.llm.mcp;

import cn.oyzh.common.dto.Project;
import cn.oyzh.common.util.StringUtil;
import dev.langchain4j.mcp.client.DefaultMcpClient;
import dev.langchain4j.mcp.client.McpClient;
import dev.langchain4j.mcp.client.transport.McpTransport;
import dev.langchain4j.mcp.client.transport.http.StreamableHttpMcpTransport;
import dev.langchain4j.mcp.client.transport.stdio.StdioMcpTransport;
import dev.langchain4j.mcp.client.transport.websocket.WebSocketMcpTransport;

import java.net.URI;
import java.nio.file.Path;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 根据持久化配置创建 MCP 客户端。
 *
 * @author oyzh
 * @since 2026-11-20
 */
public final class LLMMcpClientFactory {

    private static final String CLIENT_NAME = Project.load().getName();

    /**
     * 构造LLMMcpClientFactory实例
     */
    private LLMMcpClientFactory() {
    }

    /**
     * 创建客户端
     *
     * @param server 服务端
     * @return 处理结果
     */
    public static McpClient createClient(LLMMcpServer server) {
        if (server == null) {
            throw new IllegalArgumentException("MCP server is required");
        }
        validateConfiguration(server);
        McpTransport transport = createTransport(server);
        Duration timeout = Duration.ofSeconds(server.getTimeoutSeconds());
        try {
            return DefaultMcpClient.builder()
                    .transport(transport)
                    .key(clientKey(server))
                    .clientName(CLIENT_NAME)
                    .clientVersion(clientVersion())
                    .pingTimeout(timeout)
                    .promptsTimeout(timeout)
                    .resourcesTimeout(timeout)
                    .toolExecutionTimeout(timeout)
                    .initializationTimeout(timeout)
                    .cacheToolList(true)
                    .cachePromptList(true)
                    .cacheResourceList(true)
                    .build();
        } catch (RuntimeException ex) {
            closeQuietly(transport);
            throw ex;
        }
    }

    /**
     * 创建Transport
     *
     * @param server 服务端
     * @return 处理结果
     */
    public static McpTransport createTransport(LLMMcpServer server) {
        validateConfiguration(server);
        return switch (server.getTransport()) {
            case STDIO -> createStdioTransport(server);
            case STREAMABLE_HTTP -> createHttpTransport(server);
            case WEBSOCKET -> createWebSocketTransport(server);
        };
    }

    /**
     * 校验配置
     *
     * @param server 服务端
     */
    public static void validateConfiguration(LLMMcpServer server) {
        if (server == null) {
            throw new IllegalArgumentException("MCP server is required");
        }
        switch (server.getTransport()) {
            case STDIO -> {
                if (LLMMcpConfigParser.parseCommandLine(server.getCommandText()).isEmpty()) {
                    throw new IllegalArgumentException("MCP stdio command cannot be empty");
                }
                if (server.getWorkingDirectory() != null && !server.getWorkingDirectory().isBlank()) {
                    Path.of(server.getWorkingDirectory().trim());
                }
                LLMMcpConfigParser.parseEnvironment(server.getEnvironmentText());
            }
            case STREAMABLE_HTTP -> {
                requireUri(resolveUrl(server), "http", "https");
                LLMMcpConfigParser.parseHeaders(server.getHeadersText());
            }
            case WEBSOCKET -> {
                requireUri(resolveUrl(server), "ws", "wss");
                LLMMcpConfigParser.parseHeaders(server.getHeadersText());
            }
        }
    }

    /**
     * 创建StdioTransport
     *
     * @param server 服务端
     * @return 处理结果
     */
    private static McpTransport createStdioTransport(LLMMcpServer server) {
        Map<String, String> environment = LLMMcpConfigParser.parseEnvironment(server.getEnvironmentText());
        List<String> command = LLMMcpConfigParser.parseCommandLine(server.getCommandText()).stream()
                .map(value -> LLMMcpConfigParser.expandVariables(value, environment))
                .toList();
        if (command.isEmpty()) {
            throw new IllegalArgumentException("MCP stdio command cannot be empty");
        }
        StdioMcpTransport.Builder builder = StdioMcpTransport.builder()
                .command(command)
                .logEvents(false);
        if (!environment.isEmpty()) {
            Map<String, String> expanded = new LinkedHashMap<>();
            environment.forEach((key, value) ->
                    expanded.put(key, LLMMcpConfigParser.expandVariables(value, environment)));
            builder.environment(expanded);
        }
        if (server.getWorkingDirectory() != null && !server.getWorkingDirectory().isBlank()) {
            builder.workingDirectory(Path.of(
                    LLMMcpConfigParser.expandVariables(server.getWorkingDirectory().trim(), environment)));
        }
        return builder.build();
    }

    /**
     * 创建HttpTransport
     *
     * @param server 服务端
     * @return 处理结果
     */
    private static McpTransport createHttpTransport(LLMMcpServer server) {
        URI uri = requireUri(resolveUrl(server), "http", "https");
        return StreamableHttpMcpTransport.builder()
                .url(uri.toString())
                .customHeaders(expandedHeaders(server))
                .timeout(Duration.ofSeconds(server.getTimeoutSeconds()))
                .build();
    }

    /**
     * 创建WebSocketTransport
     *
     * @param server 服务端
     * @return 处理结果
     */
    private static McpTransport createWebSocketTransport(LLMMcpServer server) {
        URI uri = requireUri(resolveUrl(server), "ws", "wss");
        return WebSocketMcpTransport.builder()
                .url(uri.toString())
                .headersSupplier(() -> expandedHeaders(server))
                .timeout(Duration.ofSeconds(server.getTimeoutSeconds()))
                .build();
    }

    /**
     * 获取expandedHeaders
     *
     * @param server 服务端
     * @return 结果字符串
     */
    private static Map<String, String> expandedHeaders(LLMMcpServer server) {
        Map<String, String> headers = LLMMcpConfigParser.parseHeaders(server.getHeadersText());
        if (headers.isEmpty()) {
            return headers;
        }
        Map<String, String> result = new LinkedHashMap<>();
        headers.forEach((key, value) ->
                result.put(key, LLMMcpConfigParser.expandVariables(value, null)));
        return result;
    }

    /**
     * 解析URL
     *
     * @param server 服务端
     * @return 结果字符串
     */
    private static String resolveUrl(LLMMcpServer server) {
        return LLMMcpConfigParser.expandVariables(server.getUrl(), null);
    }

    /**
     * 校验URI
     *
     * @param value 值
     * @param schemes 参数
     * @return 处理结果
     */
    private static URI requireUri(String value, String... schemes) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("MCP server URL cannot be empty");
        }
        URI uri;
        try {
            uri = URI.create(value.trim());
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Invalid MCP server URL: " + value, ex);
        }
        if (uri.getScheme() == null) {
            throw new IllegalArgumentException("MCP server URL must include a scheme");
        }
        for (String scheme : schemes) {
            if (scheme.equalsIgnoreCase(uri.getScheme())) {
                return uri;
            }
        }
        throw new IllegalArgumentException("Unsupported MCP URL scheme: " + uri.getScheme());
    }

    /**
     * 获取客户端键
     *
     * @param server 服务端
     * @return 结果字符串
     */
    static String clientKey(LLMMcpServer server) {
        if (StringUtil.isNotBlank(server.getUid())) {
            return server.getUid();
        }
        if (StringUtil.isNotBlank(server.getName())) {
            return server.getName().trim();
        }
        return "mcp-server";
    }

    /**
     * 获取客户端版本
     *
     * @return 结果字符串
     */
    private static String clientVersion() {
        String version = LLMMcpClientFactory.class.getPackage().getImplementationVersion();
        return version == null || version.isBlank() ? "dev" : version;
    }

    /**
     * 关闭Quietly
     *
     * @param transport 参数
     */
    private static void closeQuietly(McpTransport transport) {
        try {
            transport.close();
        } catch (Exception ignored) {
        }
    }
}
