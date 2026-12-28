package cn.oyzh.easyshell.mqttv3;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.mqtt.ShellMqttProtocolVersion;

import java.util.UUID;

/**
 * MQTT v3 连接高级选项（extras 扩展字段存取，不新增连接表字段）
 *
 * @author oyzh
 * @since 2026-12-27
 */
public final class ShellMqttV3Options {

    /**
     * 客户端ID扩展键
     */
    public static final String EXTRA_CLIENT_ID = "mqttv3ClientId";

    /**
     * Clean Session扩展键
     */
    public static final String EXTRA_CLEAN_SESSION = "mqttv3CleanSession";

    /**
     * Keep Alive（秒）扩展键
     */
    public static final String EXTRA_KEEP_ALIVE = "mqttv3KeepAlive";

    /**
     * 自动重连扩展键
     */
    public static final String EXTRA_AUTO_RECONNECT = "mqttv3AutoReconnect";

    /**
     * 遗嘱消息启用扩展键
     */
    public static final String EXTRA_WILL_ENABLED = "mqttv3WillEnabled";

    /**
     * 遗嘱主题扩展键
     */
    public static final String EXTRA_WILL_TOPIC = "mqttv3WillTopic";

    /**
     * 遗嘱负载扩展键
     */
    public static final String EXTRA_WILL_PAYLOAD = "mqttv3WillPayload";

    /**
     * 遗嘱QoS扩展键
     */
    public static final String EXTRA_WILL_QOS = "mqttv3WillQos";

    /**
     * 遗嘱Retain扩展键
     */
    public static final String EXTRA_WILL_RETAIN = "mqttv3WillRetain";

    /**
     * 协议版本扩展键
     */
    public static final String EXTRA_PROTOCOL_VERSION = ShellMqttProtocolVersion.EXTRA_KEY;

    /**
     * 协议版本：3.1.1
     */
    public static final String PROTOCOL_VERSION_3_1_1 = "3.1.1";

    /**
     * 协议版本：3.1
     */
    public static final String PROTOCOL_VERSION_3_1 = "3.1";

    /**
     * 默认协议版本
     */
    public static final String DEFAULT_PROTOCOL_VERSION = PROTOCOL_VERSION_3_1_1;

    /**
     * 默认 Clean Session
     */
    public static final boolean DEFAULT_CLEAN_SESSION = true;

    /**
     * 默认 Keep Alive（秒）
     */
    public static final int DEFAULT_KEEP_ALIVE = 60;

    /**
     * 最小 Keep Alive（秒）
     */
    public static final int MIN_KEEP_ALIVE = 5;

    /**
     * 最大 Keep Alive（秒）
     */
    public static final int MAX_KEEP_ALIVE = 3600;

    /**
     * 私有构造
     */
    private ShellMqttV3Options() {
    }

    /**
     * 获取客户端ID（未配置返回空字符串）
     *
     * @param connect 连接
     * @return 客户端ID
     */
    public static String getClientId(ShellConnect connect) {
        Object value = connect == null ? null : connect.getExtra(EXTRA_CLIENT_ID);
        return value == null ? "" : value.toString().trim();
    }

    /**
     * 设置客户端ID
     *
     * @param connect  连接
     * @param clientId 客户端ID
     */
    public static void setClientId(ShellConnect connect, String clientId) {
        if (connect != null) {
            connect.putExtra(EXTRA_CLIENT_ID, clientId == null ? "" : clientId.trim());
        }
    }

    /**
     * 解析实际使用的客户端ID（未配置时自动生成）
     *
     * @param connect 连接
     * @return 客户端ID
     */
    public static String resolveClientId(ShellConnect connect) {
        String clientId = getClientId(connect);
        return clientId.isEmpty() ? generateClientId() : clientId;
    }

    /**
     * 生成客户端ID
     *
     * @return 客户端ID
     */
    public static String generateClientId() {
        String uuid = UUID.randomUUID().toString().replace("-", "");
        return "easyshell-" + uuid.substring(0, 12);
    }

    /**
     * 是否 Clean Session
     *
     * @param connect 连接
     * @return 结果
     */
    public static boolean isCleanSession(ShellConnect connect) {
        Object value = connect == null ? null : connect.getExtra(EXTRA_CLEAN_SESSION);
        if (value == null) {
            return DEFAULT_CLEAN_SESSION;
        }
        if (value instanceof Boolean bool) {
            return bool;
        }
        return Boolean.parseBoolean(value.toString().trim());
    }

    /**
     * 设置是否 Clean Session
     *
     * @param connect      连接
     * @param cleanSession 是否 Clean Session
     */
    public static void setCleanSession(ShellConnect connect, boolean cleanSession) {
        if (connect != null) {
            connect.putExtra(EXTRA_CLEAN_SESSION, cleanSession);
        }
    }

    /**
     * 获取 Keep Alive（秒）
     *
     * @param connect 连接
     * @return Keep Alive
     */
    public static int getKeepAlive(ShellConnect connect) {
        Integer value = toInteger(connect == null ? null : connect.getExtra(EXTRA_KEEP_ALIVE));
        if (value == null) {
            return DEFAULT_KEEP_ALIVE;
        }
        return Math.max(MIN_KEEP_ALIVE, Math.min(MAX_KEEP_ALIVE, value));
    }

    /**
     * 设置 Keep Alive（秒）
     *
     * @param connect 连接
     * @param seconds 秒
     */
    public static void setKeepAlive(ShellConnect connect, int seconds) {
        if (connect != null) {
            connect.putExtra(EXTRA_KEEP_ALIVE, Math.max(MIN_KEEP_ALIVE, Math.min(MAX_KEEP_ALIVE, seconds)));
        }
    }

    /**
     * 是否自动重连
     *
     * @param connect 连接
     * @return 结果
     */
    public static boolean isAutoReconnect(ShellConnect connect) {
        Object value = connect == null ? null : connect.getExtra(EXTRA_AUTO_RECONNECT);
        if (value == null) {
            return false;
        }
        if (value instanceof Boolean bool) {
            return bool;
        }
        return Boolean.parseBoolean(value.toString().trim());
    }

    /**
     * 设置是否自动重连
     *
     * @param connect       连接
     * @param autoReconnect 是否自动重连
     */
    public static void setAutoReconnect(ShellConnect connect, boolean autoReconnect) {
        if (connect != null) {
            connect.putExtra(EXTRA_AUTO_RECONNECT, autoReconnect);
        }
    }

    /**
     * 是否启用遗嘱消息
     *
     * @param connect 连接
     * @return 结果
     */
    public static boolean isWillEnabled(ShellConnect connect) {
        Object value = connect == null ? null : connect.getExtra(EXTRA_WILL_ENABLED);
        if (value == null) {
            return false;
        }
        if (value instanceof Boolean bool) {
            return bool;
        }
        return Boolean.parseBoolean(value.toString().trim());
    }

    /**
     * 设置是否启用遗嘱消息
     *
     * @param connect     连接
     * @param willEnabled 是否启用
     */
    public static void setWillEnabled(ShellConnect connect, boolean willEnabled) {
        if (connect != null) {
            connect.putExtra(EXTRA_WILL_ENABLED, willEnabled);
        }
    }

    /**
     * 获取遗嘱主题
     *
     * @param connect 连接
     * @return 遗嘱主题
     */
    public static String getWillTopic(ShellConnect connect) {
        Object value = connect == null ? null : connect.getExtra(EXTRA_WILL_TOPIC);
        return value == null ? "" : value.toString().trim();
    }

    /**
     * 设置遗嘱主题
     *
     * @param connect 连接
     * @param topic   主题
     */
    public static void setWillTopic(ShellConnect connect, String topic) {
        if (connect != null) {
            connect.putExtra(EXTRA_WILL_TOPIC, topic == null ? "" : topic.trim());
        }
    }

    /**
     * 获取遗嘱负载
     *
     * @param connect 连接
     * @return 遗嘱负载
     */
    public static String getWillPayload(ShellConnect connect) {
        Object value = connect == null ? null : connect.getExtra(EXTRA_WILL_PAYLOAD);
        return value == null ? "" : value.toString();
    }

    /**
     * 设置遗嘱负载
     *
     * @param connect 连接
     * @param payload 负载
     */
    public static void setWillPayload(ShellConnect connect, String payload) {
        if (connect != null) {
            connect.putExtra(EXTRA_WILL_PAYLOAD, payload == null ? "" : payload);
        }
    }

    /**
     * 获取遗嘱QoS
     *
     * @param connect 连接
     * @return 遗嘱QoS
     */
    public static int getWillQos(ShellConnect connect) {
        Integer value = toInteger(connect == null ? null : connect.getExtra(EXTRA_WILL_QOS));
        if (value == null) {
            return 0;
        }
        return Math.max(0, Math.min(2, value));
    }

    /**
     * 设置遗嘱QoS
     *
     * @param connect 连接
     * @param qos     QoS
     */
    public static void setWillQos(ShellConnect connect, int qos) {
        if (connect != null) {
            connect.putExtra(EXTRA_WILL_QOS, Math.max(0, Math.min(2, qos)));
        }
    }

    /**
     * 遗嘱是否保留
     *
     * @param connect 连接
     * @return 结果
     */
    public static boolean isWillRetain(ShellConnect connect) {
        Object value = connect == null ? null : connect.getExtra(EXTRA_WILL_RETAIN);
        if (value == null) {
            return false;
        }
        if (value instanceof Boolean bool) {
            return bool;
        }
        return Boolean.parseBoolean(value.toString().trim());
    }

    /**
     * 设置遗嘱是否保留
     *
     * @param connect 连接
     * @param retain  是否保留
     */
    public static void setWillRetain(ShellConnect connect, boolean retain) {
        if (connect != null) {
            connect.putExtra(EXTRA_WILL_RETAIN, retain);
        }
    }

    /**
     * 获取协议版本
     *
     * @param connect 连接
     * @return 协议版本
     */
    public static String getProtocolVersion(ShellConnect connect) {
        Object value = connect == null ? null : connect.getExtra(EXTRA_PROTOCOL_VERSION);
        String version = value == null ? "" : value.toString().trim();
        return PROTOCOL_VERSION_3_1.equals(version) ? PROTOCOL_VERSION_3_1 : PROTOCOL_VERSION_3_1_1;
    }

    /**
     * 设置协议版本
     *
     * @param connect 连接
     * @param version 协议版本
     */
    public static void setProtocolVersion(ShellConnect connect, String version) {
        if (connect != null) {
            connect.putExtra(EXTRA_PROTOCOL_VERSION,
                    PROTOCOL_VERSION_3_1.equals(version) ? PROTOCOL_VERSION_3_1 : PROTOCOL_VERSION_3_1_1);
        }
    }

    /**
     * 解析整数（兼容 JSON 数字与字符串）
     *
     * @param value 原始值
     * @return 整数，无法解析返回 null
     */
    private static Integer toInteger(Object value) {
        if (value instanceof Number number) {
            return number.intValue();
        }
        if (value != null) {
            try {
                return Integer.parseInt(value.toString().trim());
            } catch (NumberFormatException ignore) {
                return null;
            }
        }
        return null;
    }
}