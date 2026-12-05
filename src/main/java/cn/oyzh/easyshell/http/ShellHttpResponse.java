package cn.oyzh.easyshell.http;

import java.net.URI;
import java.nio.charset.Charset;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * HTTP 响应结果。
 *
 * @author oyzh
 * @since 2026-11-08
 */
public class ShellHttpResponse {

    /**
     * 状态码
     */
    private int statusCode;

    /**
     * 状态描述
     */
    private String statusText;

    /**
     * 最终请求地址
     */
    private URI uri;

    /**
     * 响应头
     */
    private Map<String, List<String>> headers;

    /**
     * 响应正文原始字节
     */
    private byte[] data;

    /**
     * 响应正文
     */
    private String body;

    /**
     * 内容类型
     */
    private String contentType;

    /**
     * 字符集
     */
    private Charset charset;

    /**
     * 耗时，毫秒
     */
    private long durationMs;

    /**
     * 正文大小，字节
     */
    private long size;

    /**
     * 是否二进制响应
     */
    private boolean binary;

    /**
     * 响应体是否超过限制
     */
    private boolean bodyTooLarge;

    /**
     * 临时文件
     */
    private String tempFile;

    /**
     * 获取状态代码
     *
     * @return 获取到的状态代码
     */
    public int getStatusCode() {
        return statusCode;
    }

    /**
     * 设置状态代码
     *
     * @param statusCode 状态代码
     */
    public void setStatusCode(int statusCode) {
        this.statusCode = statusCode;
    }

    /**
     * 获取状态文本
     *
     * @return 获取到的状态文本
     */
    public String getStatusText() {
        return statusText;
    }

    /**
     * 设置状态文本
     *
     * @param statusText 状态文本
     */
    public void setStatusText(String statusText) {
        this.statusText = statusText;
    }

    /**
     * 获取URI
     *
     * @return 获取到的URI
     */
    public URI getUri() {
        return uri;
    }

    /**
     * 设置URI
     *
     * @param uri URI
     */
    public void setUri(URI uri) {
        this.uri = uri;
    }

    /**
     * 获取Headers
     *
     * @return 获取到的Headers
     */
    public Map<String, List<String>> getHeaders() {
        return headers;
    }

    /**
     * 设置Headers
     *
     * @param headers 参数
     */
    public void setHeaders(Map<String, List<String>> headers) {
        this.headers = headers;
    }

    /**
     * 获取数据
     *
     * @return 获取到的数据
     */
    public byte[] getData() {
        return data;
    }

    /**
     * 设置数据
     *
     * @param data 数据
     */
    public void setData(byte[] data) {
        this.data = data;
    }

    /**
     * 获取内容
     *
     * @return 获取到的内容
     */
    public String getBody() {
        return body;
    }

    /**
     * 设置内容
     *
     * @param body 内容
     */
    public void setBody(String body) {
        this.body = body;
    }

    /**
     * 获取Content类型
     *
     * @return 获取到的Content类型
     */
    public String getContentType() {
        return contentType;
    }

    /**
     * 设置Content类型
     *
     * @param contentType content类型
     */
    public void setContentType(String contentType) {
        this.contentType = contentType;
    }

    /**
     * 获取字符集
     *
     * @return 获取到的字符集
     */
    public Charset getCharset() {
        return charset;
    }

    /**
     * 设置字符集
     *
     * @param charset 字符集
     */
    public void setCharset(Charset charset) {
        this.charset = charset;
    }

    /**
     * 获取时长Ms
     *
     * @return 获取到的时长Ms
     */
    public long getDurationMs() {
        return durationMs;
    }

    /**
     * 设置时长Ms
     *
     * @param durationMs 时长Ms
     */
    public void setDurationMs(long durationMs) {
        this.durationMs = durationMs;
    }

    /**
     * 获取大小
     *
     * @return 获取到的大小
     */
    public long getSize() {
        return size;
    }

    /**
     * 设置大小
     *
     * @param size 大小
     */
    public void setSize(long size) {
        this.size = size;
    }

    /**
     * 判断是否为Binary
     *
     * @return 是否满足条件
     */
    public boolean isBinary() {
        return binary;
    }

    /**
     * 设置Binary
     *
     * @param binary 参数
     */
    public void setBinary(boolean binary) {
        this.binary = binary;
    }

    /**
     * 判断是否为内容Too大型
     *
     * @return 是否满足条件
     */
    public boolean isBodyTooLarge() {
        return bodyTooLarge;
    }

    /**
     * 设置内容Too大型
     *
     * @param bodyTooLarge 内容Too大型
     */
    public void setBodyTooLarge(boolean bodyTooLarge) {
        this.bodyTooLarge = bodyTooLarge;
    }

    /**
     * 获取临时文件
     *
     * @return 获取到的临时文件
     */
    public String getTempFile() {
        return tempFile;
    }

    /**
     * 设置临时文件
     *
     * @param tempFile 临时文件
     */
    public void setTempFile(String tempFile) {
        this.tempFile = tempFile;
    }

    /**
     * 是否 HTML 响应
     *
     * @return 结果
     */
    public boolean isHtml() {
        return this.contentType != null
                && (this.contentType.toLowerCase(Locale.ROOT).contains("text/html")
                || this.contentType.toLowerCase(Locale.ROOT).contains("application/xhtml"));
    }

    /**
     * 是否 JSON 响应
     *
     * @return 结果
     */
    public boolean isJson() {
        if (this.contentType == null) {
            return false;
        }
        String type = this.contentType.toLowerCase(Locale.ROOT);
        return type.contains("application/json") || type.contains("+json");
    }

    /**
     * 是否 CSS 响应
     *
     * @return 结果
     */
    public boolean isCss() {
        return this.contentType != null
                && this.contentType.toLowerCase(Locale.ROOT).contains("text/css");
    }

    /**
     * 是否 JavaScript 响应
     *
     * @return 结果
     */
    public boolean isJavaScript() {
        if (this.contentType == null) {
            return false;
        }
        String type = this.contentType.toLowerCase(Locale.ROOT);
        return type.contains("javascript") || type.contains("ecmascript");
    }

    /**
     * 是否 Markdown 响应
     *
     * @return 结果
     */
    public boolean isMarkdown() {
        return this.contentType != null
                && this.contentType.toLowerCase(Locale.ROOT).contains("markdown");
    }

    /**
     * 是否成功状态码
     *
     * @return 结果
     */
    public boolean isSuccessful() {
        return this.statusCode >= 200 && this.statusCode < 300;
    }
}
