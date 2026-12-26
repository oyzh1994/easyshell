package cn.oyzh.easyshell.mqttv5;

import cn.oyzh.easyshell.domain.ShellConnect;

import java.util.UUID;

/**
 * MQTT v5 连接高级选项（extras 扩展字段存取，不新增连接表字段）
 *
 * <p>保存客户端ID、Clean Start、会话过期时间、Keep Alive、自动重连与遗嘱消息等参数。</p>
 *
 * @author oyzh
 * @since 2026-12-26
 */
public final class ShellMqttV5Options {

    /**
     * 客户端ID扩展键
     */
    public static final String EXTRA_CLIENT_ID = "mqttv5ClientId";

    /**
     * Clean Start扩展键
     */
    public static final String EXTRA_CLEAN_START = "mqttv5CleanStart";

    /**
     * 会话过期时间（秒）扩展键
     */
    public static final String EXTRA_SESSION_EXPIRY = "mqttv5SessionExpiry";

    /**
     * Keep Alive（秒）扩展键
     */
    public static final String EXTRA_KEEP_ALIVE = "mqttv5KeepAlive";

    /**
     * 自动重连扩展键
     */
    public static final String EXTRA_AUTO_RECONNECT = "mqttv5AutoReconnect";

    /**
     * 遗嘱消息启用扩展键
     */
    public static final String EXTRA_WILL_ENABLED = "mqttv5WillEnabled";

    /**
     * 遗嘱主题扩展键
     */
    public static final String EXTRA_WILL_TOPIC = "mqttv5WillTopic";

    /**
     * 遗嘱负载扩展键
     */
    public static final String EXTRA_WILL_PAYLOAD = "mqttv5WillPayload";

    /**
     * 遗嘱QoS扩展键
     */
    public static final String EXTRA_WILL_QOS = "mqttv5WillQos";

    /**
     * 遗嘱Retain扩展键
     */
    public static final String EXTRA_WILL_RETAIN = "mqttv5WillRetain";

    /**
     * 遗嘱延迟间隔（秒）扩展键
     */
    public static final String EXTRA_WILL_DELAY = "mqttv5WillDelay";

    /**
     * 默认 Clean Start
     */
    public static final boolean DEFAULT_CLEAN_START = true;

    /**
     * 默认会话过期时间（秒）
     */
    public static final int DEFAULT_SESSION_EXPIRY = 0;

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
     * 最大会话过期时间（秒）
     */
    public static final int MAX_SESSION_EXPIRY = 86400 * 30;

    /**
     * 默认遗嘱延迟（秒）
     */
    public static final int DEFAULT_WILL_DELAY = 0;

    /**
     * 最大遗嘱延迟（秒）
     */
    public static final int MAX_WILL_DELAY = 86400;

    /**
     * 私有构造
     */
    private ShellMqttV5Options() {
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
     * 是否 Clean Start
     *
     * @param connect 连接
     * @return 结果
     */
    public static boolean isCleanStart(ShellConnect connect) {
        Object value = connect == null ? null : connect.getExtra(EXTRA_CLEAN_START);
        if (value == null) {
            return DEFAULT_CLEAN_START;
        }
        if (value instanceof Boolean bool) {
            return bool;
        }
        return Boolean.parseBoolean(value.toString().trim());
    }

    /**
     * 设置是否 Clean Start
     *
     * @param connect    连接
     * @param cleanStart 是否 Clean Start
     */
    public static void setCleanStart(ShellConnect connect, boolean cleanStart) {
        if (connect != null) {
            connect.putExtra(EXTRA_CLEAN_START, cleanStart);
        }
    }

    /**
     * 获取会话过期时间（秒）
     *
     * @param connect 连接
     * @return 会话过期时间
     */
    public static int getSessionExpiry(ShellConnect connect) {
        Integer value = toInteger(connect == null ? null : connect.getExtra(EXTRA_SESSION_EXPIRY));
        if (value == null) {
            return DEFAULT_SESSION_EXPIRY;
        }
        return Math.max(0, Math.min(MAX_SESSION_EXPIRY, value));
    }

    /**
     * 设置会话过期时间（秒）
     *
     * @param connect 连接
     * @param seconds 秒
     */
    public static void setSessionExpiry(ShellConnect connect, int seconds) {
        if (connect != null) {
            connect.putExtra(EXTRA_SESSION_EXPIRY, Math.max(0, Math.min(MAX_SESSION_EXPIRY, seconds)));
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
     * 获取遗嘱延迟间隔（秒）
     *
     * @param connect 连接
     * @return 遗嘱延迟间隔
     */
    public static int getWillDelay(ShellConnect connect) {
        Integer value = toInteger(connect == null ? null : connect.getExtra(EXTRA_WILL_DELAY));
        if (value == null) {
            return DEFAULT_WILL_DELAY;
        }
        return Math.max(0, Math.min(MAX_WILL_DELAY, value));
    }

    /**
     * 设置遗嘱延迟间隔（秒）
     *
     * @param connect 连接
     * @param seconds 秒
     */
    public static void setWillDelay(ShellConnect connect, int seconds) {
        if (connect != null) {
            connect.putExtra(EXTRA_WILL_DELAY, Math.max(0, Math.min(MAX_WILL_DELAY, seconds)));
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