package cn.oyzh.easyshell.mqttv5;

import cn.oyzh.easyshell.dto.mqtt.ShellMqttUserProperty;
import cn.oyzh.easyshell.mqtt.ShellMqttUtil;
import org.eclipse.paho.mqttv5.common.packet.MqttReturnCode;
import org.eclipse.paho.mqttv5.common.packet.UserProperty;

import java.util.ArrayList;
import java.util.List;

/**
 * MQTT v5 工具类（仅保留 Paho MQTTv5 专属转换，通用能力继承自 {@link ShellMqttUtil}）
 *
 * @author oyzh
 * @since 2026-12-26
 */
public final class ShellMqttV5Util extends ShellMqttUtil {

    /**
     * 私有构造
     */
    private ShellMqttV5Util() {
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
     * 转换用户属性
     *
     * @param properties 用户属性
     * @return Paho 用户属性列表
     */
    public static List<UserProperty> toPahoUserProperties(List<ShellMqttUserProperty> properties) {
        List<UserProperty> result = new ArrayList<>();
        if (properties != null) {
            for (ShellMqttUserProperty property : properties) {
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
    public static List<ShellMqttUserProperty> fromPahoUserProperties(List<UserProperty> properties) {
        List<ShellMqttUserProperty> result = new ArrayList<>();
        if (properties != null) {
            for (UserProperty property : properties) {
                if (property != null) {
                    result.add(new ShellMqttUserProperty(property.getKey(), property.getValue()));
                }
            }
        }
        return result;
    }
}