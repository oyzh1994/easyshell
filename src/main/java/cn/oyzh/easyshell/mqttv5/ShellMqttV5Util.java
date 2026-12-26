package cn.oyzh.easyshell.mqttv5;

import cn.oyzh.common.util.ResourceUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.dto.mqttv5.ShellMqttV5BrokerInfo;
import cn.oyzh.easyshell.dto.mqttv5.ShellMqttV5Message;
import cn.oyzh.easyshell.dto.mqttv5.ShellMqttV5UserProperty;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.util.ClipboardUtil;
import cn.oyzh.fx.plus.util.FXUtil;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONWriter;
import com.alibaba.fastjson2.JSONObject;
import org.eclipse.paho.mqttv5.common.packet.MqttReturnCode;
import org.eclipse.paho.mqttv5.common.packet.UserProperty;
import javafx.scene.Node;
import javafx.scene.Parent;

import java.net.URL;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Locale;

/**
 * MQTT v5 工具类
 *
 * @author oyzh
 * @since 2026-12-26
 */
public final class ShellMqttV5Util {

    /**
     * 负载格式：普通文本
     */
    public static final String FORMAT_PLAIN = "Plain";

    /**
     * 负载格式：JSON
     */
    public static final String FORMAT_JSON = "JSON";

    /**
     * 负载格式：HEX
     */
    public static final String FORMAT_HEX = "Hex";

    /**
     * 负载格式：Base64
     */
    public static final String FORMAT_BASE64 = "Base64";

    /**
     * 保留消息处理：订阅时发送
     */
    public static final int RETAIN_HANDLING_SEND = 0;

    /**
     * 保留消息处理：仅新订阅时发送
     */
    public static final int RETAIN_HANDLING_SEND_NEW = 1;

    /**
     * 保留消息处理：不发送
     */
    public static final int RETAIN_HANDLING_DO_NOT_SEND = 2;

    /**
     * 系统主题前缀
     */
    public static final String SYS_PREFIX = "$SYS/";

    /**
     * 系统主题订阅过滤器
     */
    public static final String SYS_FILTER = "$SYS/#";

    /**
     * 共享订阅前缀
     */
    public static final String SHARED_PREFIX = "$share/";

    /**
     * 私有构造
     */
    private ShellMqttV5Util() {
    }

    /**
     * 校验发布主题是否合法
     *
     * @param topic 主题
     * @return 是否合法
     */
    public static boolean isValidTopicName(String topic) {
        if (topic == null || topic.isEmpty()) {
            return false;
        }
        if (topic.getBytes(StandardCharsets.UTF_8).length > 65535) {
            return false;
        }
        for (int i = 0; i < topic.length(); i++) {
            char c = topic.charAt(i);
            if (c == '+' || c == '#' || c == '\u0000') {
                return false;
            }
        }
        return true;
    }

    /**
     * 校验发布主题，非法时抛出异常
     *
     * @param topic 主题
     */
    public static void validateTopicName(String topic) {
        if (!isValidTopicName(topic)) {
            throw new IllegalArgumentException("Invalid MQTT topic name: " + topic);
        }
    }

    /**
     * 校验订阅过滤器是否合法
     *
     * @param filter 过滤器
     * @return 是否合法
     */
    public static boolean isValidTopicFilter(String filter) {
        if (filter == null || filter.isEmpty()) {
            return false;
        }
        if (filter.getBytes(StandardCharsets.UTF_8).length > 65535) {
            return false;
        }
        // 共享订阅：$share/{ShareName}/{filter}
        if (filter.startsWith(SHARED_PREFIX)) {
            String rest = filter.substring(SHARED_PREFIX.length());
            int idx = rest.indexOf('/');
            if (idx <= 0 || idx == rest.length() - 1) {
                return false;
            }
            String group = rest.substring(0, idx);
            if (group.indexOf('+') >= 0 || group.indexOf('#') >= 0) {
                return false;
            }
            String inner = rest.substring(idx + 1);
            if (inner.startsWith(SHARED_PREFIX)) {
                return false;
            }
            return isValidTopicFilter(inner);
        }
        for (int i = 0; i < filter.length(); i++) {
            char c = filter.charAt(i);
            if (c == '\u0000') {
                return false;
            }
            if (c == '#') {
                // '#' 只能作为最后一个字符，且必须独占一级
                if (i != filter.length() - 1) {
                    return false;
                }
                if (i > 0 && filter.charAt(i - 1) != '/') {
                    return false;
                }
            } else if (c == '+') {
                // '+' 必须独占一级
                boolean leftOk = i == 0 || filter.charAt(i - 1) == '/';
                boolean rightOk = i == filter.length() - 1 || filter.charAt(i + 1) == '/';
                if (!leftOk || !rightOk) {
                    return false;
                }
            }
        }
        return true;
    }

    /**
     * 校验订阅过滤器，非法时抛出异常
     *
     * @param filter 过滤器
     */
    public static void validateTopicFilter(String filter) {
        if (!isValidTopicFilter(filter)) {
            throw new IllegalArgumentException("Invalid MQTT topic filter: " + filter);
        }
    }

    /**
     * 是否共享订阅过滤器
     *
     * @param filter 过滤器
     * @return 结果
     */
    public static boolean isSharedFilter(String filter) {
        return filter != null && filter.startsWith(SHARED_PREFIX);
    }

    /**
     * 是否为具体主题过滤器（不含通配符、共享前缀且适合作为发布主题）
     *
     * @param filter 过滤器
     * @return 结果
     */
    public static boolean isConcreteTopicFilter(String filter) {
        if (filter == null || filter.isEmpty() || isSharedFilter(filter)) {
            return false;
        }
        for (int i = 0; i < filter.length(); i++) {
            char c = filter.charAt(i);
            if (c == '+' || c == '#' || c == '\u0000') {
                return false;
            }
        }
        return isValidTopicName(filter);
    }

    /**
     * 获取共享订阅组名
     *
     * @param filter 过滤器
     * @return 组名，非共享订阅返回 null
     */
    public static String sharedGroup(String filter) {
        if (!isSharedFilter(filter)) {
            return null;
        }
        String rest = filter.substring(SHARED_PREFIX.length());
        int idx = rest.indexOf('/');
        return idx <= 0 ? null : rest.substring(0, idx);
    }

    /**
     * 获取共享订阅去掉组名后的主题过滤器
     *
     * @param filter 过滤器
     * @return 内部主题过滤器
     */
    public static String sharedFilter(String filter) {
        if (!isSharedFilter(filter)) {
            return filter;
        }
        String rest = filter.substring(SHARED_PREFIX.length());
        int idx = rest.indexOf('/');
        return idx < 0 || idx == rest.length() - 1 ? filter : rest.substring(idx + 1);
    }

    /**
     * 按层级拆分主题
     *
     * @param topic 主题
     * @return 层级列表
     */
    public static List<String> topicLevels(String topic) {
        List<String> levels = new ArrayList<>();
        if (topic == null || topic.isEmpty()) {
            return levels;
        }
        int from = 0;
        while (true) {
            int idx = topic.indexOf('/', from);
            if (idx < 0) {
                levels.add(topic.substring(from));
                break;
            }
            levels.add(topic.substring(from, idx));
            from = idx + 1;
        }
        return levels;
    }

    /**
     * 判断主题是否匹配订阅过滤器（支持 +、# 与共享订阅，遵循 $ 前缀规则）
     *
     * @param filter 订阅过滤器
     * @param topic  主题
     * @return 是否匹配
     */
    public static boolean topicMatches(String filter, String topic) {
        if (filter == null || topic == null || topic.isEmpty()) {
            return false;
        }
        String realFilter = sharedFilter(filter);
        if (realFilter == null || realFilter.isEmpty()) {
            return false;
        }
        // 通配符开头的过滤器不匹配以 $ 开头的系统主题
        if (topic.startsWith("$") && (realFilter.startsWith("#") || realFilter.startsWith("+"))) {
            return false;
        }
        if (realFilter.equals(topic)) {
            return true;
        }
        List<String> filterLevels = topicLevels(realFilter);
        List<String> topicLevels = topicLevels(topic);
        int fi = 0;
        int ti = 0;
        while (fi < filterLevels.size()) {
            String flevel = filterLevels.get(fi);
            if ("#".equals(flevel)) {
                return true;
            }
            if (ti >= topicLevels.size()) {
                return false;
            }
            if (!"+".equals(flevel) && !flevel.equals(topicLevels.get(ti))) {
                return false;
            }
            fi++;
            ti++;
        }
        return ti == topicLevels.size();
    }

    /**
     * 判断是否系统主题
     *
     * @param topic 主题
     * @return 结果
     */
    public static boolean isSystemTopic(String topic) {
        return topic != null && topic.startsWith("$SYS/");
    }

    /**
     * 判断是否文本负载
     *
     * @param data 负载
     * @return 结果
     */
    public static boolean isTextPayload(byte[] data) {
        if (data == null || data.length == 0) {
            return true;
        }
        for (byte b : data) {
            int c = b & 0xFF;
            if (c < 0x20 && c != '\n' && c != '\r' && c != '\t') {
                return false;
            }
            if (c == 0x7F) {
                return false;
            }
        }
        return true;
    }

    /**
     * 格式化负载
     *
     * @param data   负载
     * @param format 格式（Plain/JSON/Hex/Base64）
     * @return 文本
     */
    public static String formatPayload(byte[] data, String format) {
        byte[] bytes = data == null ? new byte[0] : data;
        if (FORMAT_HEX.equalsIgnoreCase(format)) {
            return toHex(bytes);
        }
        if (FORMAT_BASE64.equalsIgnoreCase(format)) {
            return Base64.getEncoder().encodeToString(bytes);
        }
        String text = new String(bytes, StandardCharsets.UTF_8);
        if (FORMAT_JSON.equalsIgnoreCase(format)) {
            return prettyJson(text);
        }
        return text;
    }

    /**
     * 解析负载文本
     *
     * @param text   文本
     * @param format 格式（Plain/JSON/Hex/Base64）
     * @return 负载字节
     */
    public static byte[] parsePayload(String text, String format) {
        String value = text == null ? "" : text;
        if (FORMAT_HEX.equalsIgnoreCase(format)) {
            return fromHex(value);
        }
        if (FORMAT_BASE64.equalsIgnoreCase(format)) {
            try {
                return Base64.getDecoder().decode(value.replaceAll("\\s", ""));
            } catch (IllegalArgumentException ex) {
                throw new IllegalArgumentException("Invalid Base64 payload", ex);
            }
        }
        if (FORMAT_JSON.equalsIgnoreCase(format)) {
            try {
                JSON.parse(value);
            } catch (Exception ex) {
                throw new IllegalArgumentException("Invalid JSON payload", ex);
            }
            return value.getBytes(StandardCharsets.UTF_8);
        }
        return value.getBytes(StandardCharsets.UTF_8);
    }

    /**
     * 美化 JSON 文本（解析失败时返回原文）
     *
     * @param text 文本
     * @return 美化后的文本
     */
    public static String prettyJson(String text) {
        if (text == null || text.isBlank()) {
            return text;
        }
        try {
            Object obj = JSON.parse(text);
            if (obj instanceof JSONObject || obj instanceof com.alibaba.fastjson2.JSONArray) {
                return JSON.toJSONString(obj, JSONWriter.Feature.PrettyFormat,
                        JSONWriter.Feature.WriteMapNullValue);
            }
        } catch (Exception ignore) {
            // 非 JSON 内容保持原文
        }
        return text;
    }

    /**
     * 检测负载格式
     *
     * @param data 负载
     * @return 格式
     */
    public static String detectFormat(byte[] data) {
        if (data == null || data.length == 0) {
            return FORMAT_PLAIN;
        }
        if (!isTextPayload(data)) {
            return FORMAT_HEX;
        }
        String text = new String(data, StandardCharsets.UTF_8).trim();
        if ((text.startsWith("{") && text.endsWith("}")) || (text.startsWith("[") && text.endsWith("]"))) {
            try {
                JSON.parse(text);
                return FORMAT_JSON;
            } catch (Exception ignore) {
                // 非合法 JSON
            }
        }
        return FORMAT_PLAIN;
    }

    /**
     * 转为十六进制字符串
     *
     * @param data 数据
     * @return 十六进制字符串
     */
    public static String toHex(byte[] data) {
        if (data == null || data.length == 0) {
            return "";
        }
        StringBuilder builder = new StringBuilder(data.length * 3);
        for (int i = 0; i < data.length; i++) {
            if (i > 0) {
                builder.append(' ');
            }
            builder.append(String.format("%02X", data[i] & 0xFF));
        }
        return builder.toString();
    }

    /**
     * 解析十六进制字符串
     *
     * @param hex 十六进制字符串
     * @return 字节数据
     */
    public static byte[] fromHex(String hex) {
        String value = hex == null ? "" : hex.replaceAll("\\s", "");
        if (value.startsWith("0x") || value.startsWith("0X")) {
            value = value.substring(2);
        }
        if (value.length() % 2 != 0) {
            throw new IllegalArgumentException("Invalid hex payload: odd length");
        }
        byte[] data = new byte[value.length() / 2];
        for (int i = 0; i < data.length; i++) {
            String pair = value.substring(i * 2, i * 2 + 2);
            try {
                data[i] = (byte) Integer.parseInt(pair, 16);
            } catch (NumberFormatException ex) {
                throw new IllegalArgumentException("Invalid hex payload: " + pair, ex);
            }
        }
        return data;
    }

    /**
     * 获取负载预览文本（单行截断）
     *
     * @param data 负载
     * @param max  最大长度
     * @return 预览文本
     */
    public static String payloadPreview(byte[] data, int max) {
        if (data == null || data.length == 0) {
            return "";
        }
        String text;
        if (isTextPayload(data)) {
            text = new String(data, StandardCharsets.UTF_8);
        } else {
            text = toHex(data);
        }
        text = text.replaceAll("[\\r\\n\\t]+", " ").trim();
        if (text.length() > max) {
            text = text.substring(0, Math.max(0, max)) + "...";
        }
        return text;
    }

    /**
     * 获取消息属性摘要
     *
     * @param message 消息
     * @return 摘要文本
     */
    public static String propertiesSummary(ShellMqttV5Message message) {
        if (message == null || !message.hasProperties()) {
            return "";
        }
        StringBuilder builder = new StringBuilder();
        if (message.getPayloadFormat() != ShellMqttV5Message.PAYLOAD_FORMAT_UNSPECIFIED) {
            appendLine(builder, "Payload Format", message.getPayloadFormat() == ShellMqttV5Message.PAYLOAD_FORMAT_UTF8 ? "UTF-8" : "Bytes");
        }
        if (message.getContentType() != null && !message.getContentType().isEmpty()) {
            appendLine(builder, "Content Type", message.getContentType());
        }
        if (message.getResponseTopic() != null && !message.getResponseTopic().isEmpty()) {
            appendLine(builder, "Response Topic", message.getResponseTopic());
        }
        if (message.getCorrelationData() != null && message.getCorrelationData().length > 0) {
            appendLine(builder, "Correlation Data", new String(message.getCorrelationData(), StandardCharsets.UTF_8));
        }
        if (message.getMessageExpiryInterval() != null) {
            appendLine(builder, "Message Expiry Interval", message.getMessageExpiryInterval() + "s");
        }
        if (message.getSubscriptionIdentifiers() != null && !message.getSubscriptionIdentifiers().isEmpty()) {
            appendLine(builder, "Subscription Identifiers", message.getSubscriptionIdentifiers().toString());
        }
        if (message.getTopicAlias() != null) {
            appendLine(builder, "Topic Alias", message.getTopicAlias().toString());
        }
        if (message.getUserProperties() != null) {
            for (ShellMqttV5UserProperty property : message.getUserProperties()) {
                appendLine(builder, "User Property", property.toString());
            }
        }
        return builder.toString().trim();
    }

    /**
     * 追加一行
     *
     * @param builder 构建器
     * @param key     键
     * @param value   值
     */
    private static void appendLine(StringBuilder builder, String key, String value) {
        if (builder.length() > 0) {
            builder.append('\n');
        }
        builder.append(key).append(": ").append(value == null ? "" : value);
    }

    /**
     * 获取QoS文本
     *
     * @param qos QoS
     * @return 文本
     */
    public static String qosLabel(int qos) {
        return "QoS " + Math.max(0, Math.min(2, qos));
    }

    /**
     * 获取保留消息处理方式文本
     *
     * @param retainHandling 保留消息处理方式
     * @return 文本
     */
    public static String retainHandlingLabel(int retainHandling) {
        return switch (retainHandling) {
            case RETAIN_HANDLING_SEND -> "Send retained at subscribe";
            case RETAIN_HANDLING_SEND_NEW -> "Send retained if new subscription";
            case RETAIN_HANDLING_DO_NOT_SEND -> "Do not send retained";
            default -> "Unknown";
        };
    }

    /**
     * 获取MQTT原因码文本
     *
     * @param reasonCode 原因码
     * @return 文本
     */
    public static String reasonCodeText(int reasonCode) {
        return switch (reasonCode) {
            case MqttReturnCode.RETURN_CODE_SUCCESS -> "Success";
            case MqttReturnCode.RETURN_CODE_MAX_QOS_1 -> "Granted QoS 1";
            case MqttReturnCode.RETURN_CODE_MAX_QOS_2 -> "Granted QoS 2";
            case MqttReturnCode.RETURN_CODE_NO_MATCHING_SUBSCRIBERS -> "No matching subscribers";
            case MqttReturnCode.RETURN_CODE_NO_SUBSCRIPTION_EXISTED -> "No subscription existed";
            case MqttReturnCode.RETURN_CODE_UNSPECIFIED_ERROR -> "Unspecified error";
            case MqttReturnCode.RETURN_CODE_MALFORMED_CONTROL_PACKET -> "Malformed control packet";
            case MqttReturnCode.RETURN_CODE_PROTOCOL_ERROR -> "Protocol error";
            case MqttReturnCode.RETURN_CODE_IMPLEMENTATION_SPECIFIC_ERROR -> "Implementation specific error";
            case MqttReturnCode.RETURN_CODE_UNSUPPORTED_PROTOCOL_VERSION -> "Unsupported protocol version";
            case MqttReturnCode.RETURN_CODE_IDENTIFIER_NOT_VALID -> "Client identifier not valid";
            case MqttReturnCode.RETURN_CODE_BAD_USERNAME_OR_PASSWORD -> "Bad username or password";
            case MqttReturnCode.RETURN_CODE_NOT_AUTHORIZED -> "Not authorized";
            case MqttReturnCode.RETURN_CODE_SERVER_UNAVAILABLE -> "Server unavailable";
            case MqttReturnCode.RETURN_CODE_SERVER_BUSY -> "Server busy";
            case MqttReturnCode.RETURN_CODE_BANNED -> "Banned";
            case MqttReturnCode.RETURN_CODE_SERVER_SHUTTING_DOWN -> "Server shutting down";
            case MqttReturnCode.RETURN_CODE_BAD_AUTHENTICATION -> "Bad authentication method";
            case MqttReturnCode.RETURN_CODE_KEEP_ALIVE_TIMEOUT -> "Keep alive timeout";
            case MqttReturnCode.RETURN_CODE_SESSION_TAKEN_OVER -> "Session taken over";
            case MqttReturnCode.RETURN_CODE_TOPIC_FILTER_NOT_VALID -> "Topic filter invalid";
            case MqttReturnCode.RETURN_CODE_TOPIC_NAME_INVALID -> "Topic name invalid";
            case MqttReturnCode.RETURN_CODE_PACKET_ID_IN_USE -> "Packet identifier in use";
            case MqttReturnCode.RETURN_CODE_PACKET_ID_NOT_FOUND -> "Packet identifier not found";
            case MqttReturnCode.RETURN_CODE_RECEIVE_MAXIMUM_EXCEEDED -> "Receive maximum exceeded";
            case MqttReturnCode.RETURN_CODE_TOPIC_ALIAS_NOT_ACCEPTED -> "Topic alias not accepted";
            case MqttReturnCode.RETURN_CODE_PACKET_TOO_LARGE -> "Packet too large";
            case MqttReturnCode.RETURN_CODE_MESSAGE_RATE_TOO_HIGH -> "Message rate too high";
            case MqttReturnCode.RETURN_CODE_QUOTA_EXCEEDED -> "Quota exceeded";
            case MqttReturnCode.RETURN_CODE_ADMINISTRITIVE_ACTION -> "Administrative action";
            case MqttReturnCode.RETURN_CODE_PAYLOAD_FORMAT_INVALID -> "Payload format invalid";
            case MqttReturnCode.RETURN_CODE_RETAIN_NOT_SUPPORTED -> "Retain not supported";
            case MqttReturnCode.RETURN_CODE_QOS_NOT_SUPPORTED -> "QoS not supported";
            case MqttReturnCode.RETURN_CODE_USE_ANOTHER_SERVER -> "Use another server";
            case MqttReturnCode.RETURN_CODE_SERVER_MOVED -> "Server moved";
            case MqttReturnCode.RETURN_CODE_SHARED_SUB_NOT_SUPPORTED -> "Shared subscriptions not supported";
            case MqttReturnCode.RETURN_CODE_CONNECTION_RATE_EXCEEDED -> "Connection rate exceeded";
            case MqttReturnCode.RETURN_CODE_MAXIMUM_CONNECT_TIME -> "Maximum connect time";
            case MqttReturnCode.RETURN_CODE_SUB_IDENTIFIERS_NOT_SUPPORTED -> "Subscription identifiers not supported";
            case MqttReturnCode.RETURN_CODE_WILDCARD_SUB_NOT_SUPPORTED -> "Wildcard subscriptions not supported";
            default -> String.format("Reason code 0x%02X", reasonCode);
        };
    }

    /**
     * 格式化字节大小
     *
     * @param bytes 字节数
     * @return 文本
     */
    public static String formatBytes(long bytes) {
        if (bytes < 1024) {
            return bytes + " B";
        }
        double value = bytes;
        String[] units = {"KB", "MB", "GB", "TB"};
        int idx = -1;
        do {
            value /= 1024.0;
            idx++;
        } while (value >= 1024 && idx < units.length - 1);
        return String.format(Locale.ROOT, "%.1f %s", value, units[idx]);
    }

    /**
     * 转换用户属性
     *
     * @param properties 用户属性
     * @return Paho 用户属性列表
     */
    public static List<UserProperty> toPahoUserProperties(List<ShellMqttV5UserProperty> properties) {
        List<UserProperty> result = new ArrayList<>();
        if (properties != null) {
            for (ShellMqttV5UserProperty property : properties) {
                if (property != null && property.isValid()) {
                    result.add(new UserProperty(property.getKey(), property.getValue() == null ? "" : property.getValue()));
                }
            }
        }
        return result;
    }

    /**
     * 转换用户属性
     *
     * @param properties Paho 用户属性
     * @return 用户属性列表
     */
    public static List<ShellMqttV5UserProperty> fromPahoUserProperties(List<UserProperty> properties) {
        List<ShellMqttV5UserProperty> result = new ArrayList<>();
        if (properties != null) {
            for (UserProperty property : properties) {
                if (property != null) {
                    result.add(new ShellMqttV5UserProperty(property.getKey(), property.getValue()));
                }
            }
        }
        return result;
    }

    /**
     * 应用 $SYS 主题数据到 Broker 信息
     *
     * @param info  Broker 信息
     * @param topic 主题
     * @param value 值
     */
    public static void applySystemTopic(ShellMqttV5BrokerInfo info, String topic, String value) {
        if (info == null || topic == null || !topic.startsWith(SYS_PREFIX)) {
            return;
        }
        info.putRaw(topic, value);
        info.setUpdatedAt(System.currentTimeMillis());
        String t = topic.toLowerCase(Locale.ROOT);
        String v = value == null ? "" : value.trim();
        if (t.endsWith("/version")) {
            applyVersion(info, v);
        } else if (t.endsWith("/uptime")) {
            info.setUptime(v);
        } else if (t.endsWith("/sysdescr")) {
            if (StringUtil.isBlank(info.getName())) {
                info.setName(v);
            }
        } else if (t.endsWith("/clients/connected") || t.endsWith("/stats/connections.count")
                || t.endsWith("/clients/active")) {
            Long num = parseLong(v);
            if (num != null) {
                info.setClientsConnected(num);
            }
        } else if (t.endsWith("/clients/total") || t.endsWith("/stats/sessions.count")) {
            Long num = parseLong(v);
            if (num != null) {
                info.setClientsTotal(num);
            }
        } else if (t.endsWith("/subscriptions/count") || t.endsWith("/stats/subscriptions.count")) {
            Long num = parseLong(v);
            if (num != null) {
                info.setSubscriptionsCount(num);
            }
        } else if (t.endsWith("/retained messages/count") || t.endsWith("/stats/retained.count")
                || t.endsWith("/retained/count")) {
            Long num = parseLong(v);
            if (num != null) {
                info.setRetainedMessages(num);
            }
        } else if (t.endsWith("/messages/sent") || t.endsWith("/metrics/messages.sent")) {
            Long num = parseLong(v);
            if (num != null) {
                info.setMessagesSent(num);
            }
        } else if (t.endsWith("/messages/received") || t.endsWith("/metrics/messages.received")) {
            Long num = parseLong(v);
            if (num != null) {
                info.setMessagesReceived(num);
            }
        } else if (t.endsWith("/bytes/sent") || t.endsWith("/metrics/bytes.sent")) {
            Long num = parseLong(v);
            if (num != null) {
                info.setBytesSent(num);
            }
        } else if (t.endsWith("/bytes/received") || t.endsWith("/metrics/bytes.received")) {
            Long num = parseLong(v);
            if (num != null) {
                info.setBytesReceived(num);
            }
        } else if (t.endsWith("/messages/inflight") || t.endsWith("/stats/messages.inflight")) {
            Long num = parseLong(v);
            if (num != null) {
                info.setMessagesInflight(num);
            }
        } else if (t.endsWith("/publish/messages/dropped") || t.endsWith("/metrics/messages.dropped")) {
            Long num = parseLong(v);
            if (num != null) {
                info.setMessagesDropped(num);
            }
        }
    }

    /**
     * 解析并应用 Broker 版本信息（兼容 "mosquitto version 2.0.21"、"EMQX 5.8.0" 等格式）
     *
     * @param info  Broker信息
     * @param value 版本文本
     */
    private static void applyVersion(ShellMqttV5BrokerInfo info, String value) {
        if (StringUtil.isBlank(value)) {
            return;
        }
        String text = value.trim();
        int idx = text.toLowerCase(Locale.ROOT).indexOf(" version ");
        if (idx > 0) {
            if (StringUtil.isBlank(info.getName())) {
                info.setName(text.substring(0, idx).trim());
            }
            info.setVersion(text.substring(idx + " version ".length()).trim());
            return;
        }
        int space = text.lastIndexOf(' ');
        if (space > 0) {
            String candidate = text.substring(space + 1);
            if (candidate.matches("[vV]?\\d+(\\.\\d+)+.*")) {
                if (StringUtil.isBlank(info.getName())) {
                    info.setName(text.substring(0, space).trim());
                }
                info.setVersion(candidate);
                return;
            }
        }
        info.setVersion(text);
    }

    /**
     * 解析长整数
     *
     * @param text 文本
     * @return 长整数，解析失败返回 null
     */
    private static Long parseLong(String text) {
        if (text == null || text.isEmpty()) {
            return null;
        }
        try {
            return Long.parseLong(text);
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    /**
     * 复制文本并提示
     *
     * @param text 文本
     */
    public static void copyAndTip(String text) {
        ClipboardUtil.setStringAndTip(text == null ? "" : text);
    }

    /**
     * 异步提示消息
     *
     * @param runnable 逻辑
     */
    public static void runLater(Runnable runnable) {
        FXUtil.runLater(runnable);
    }

    /**
     * 异步弹出异常
     *
     * @param ex 异常
     */
    public static void showException(Throwable ex) {
        FXUtil.runLater(() -> MessageBox.exception(ex));
    }

    /**
     * 为节点应用 MQTT v5 样式表
     *
     * @param node 节点
     */
    public static void applyStyle(Node node) {
        if (node instanceof Parent parent) {
            URL css = ResourceUtil.getResource("/css/mqttv5/shell-mqttv5.css");
            if (css != null) {
                String url = css.toExternalForm();
                if (!parent.getStylesheets().contains(url)) {
                    parent.getStylesheets().add(url);
                }
            }
        }
    }

    /**
     * 仅时间格式
     */
    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("HH:mm:ss.SSS");

    /**
     * 日期时间格式
     */
    private static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSS");

    /**
     * 格式化时间（仅时分秒）
     *
     * @param timestamp 毫秒时间戳（小于等于0返回空字符串）
     * @return 文本
     */
    public static String formatTime(long timestamp) {
        if (timestamp <= 0) {
            return "";
        }
        return TIME_FORMATTER.format(Instant.ofEpochMilli(timestamp).atZone(ZoneId.systemDefault()));
    }

    /**
     * 格式化日期时间
     *
     * @param timestamp 毫秒时间戳（小于等于0返回空字符串）
     * @return 文本
     */
    public static String formatDateTime(long timestamp) {
        if (timestamp <= 0) {
            return "";
        }
        return DATE_TIME_FORMATTER.format(Instant.ofEpochMilli(timestamp).atZone(ZoneId.systemDefault()));
    }
}