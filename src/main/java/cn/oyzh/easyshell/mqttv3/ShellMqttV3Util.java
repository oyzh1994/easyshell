package cn.oyzh.easyshell.mqttv3;

import org.eclipse.paho.client.mqttv3.MqttException;

/**
 * MQTT v3 工具类
 *
 * @author oyzh
 * @since 2026-12-27
 */
public final class ShellMqttV3Util {

    /**
     * 私有构造
     */
    private ShellMqttV3Util() {
    }

    /**
     * 获取MQTT v3原因码文本
     *
     * @param reasonCode 原因码
     * @return 文本
     */
    public static String reasonCodeText(int reasonCode) {
        return switch (reasonCode) {
            case 0 -> "Success";
            case MqttException.REASON_CODE_INVALID_PROTOCOL_VERSION -> "Invalid protocol version";
            case MqttException.REASON_CODE_INVALID_CLIENT_ID -> "Invalid client ID";
            case MqttException.REASON_CODE_BROKER_UNAVAILABLE -> "Broker unavailable";
            case MqttException.REASON_CODE_FAILED_AUTHENTICATION -> "Bad username or password";
            case MqttException.REASON_CODE_NOT_AUTHORIZED -> "Not authorized";
            case MqttException.REASON_CODE_UNEXPECTED_ERROR -> "Unexpected error";
            case MqttException.REASON_CODE_SUBSCRIBE_FAILED -> "Subscribe failed";
            case MqttException.REASON_CODE_CLIENT_TIMEOUT -> "Client timeout";
            case MqttException.REASON_CODE_NO_MESSAGE_IDS_AVAILABLE -> "No message IDs available";
            case MqttException.REASON_CODE_WRITE_TIMEOUT -> "Write timeout";
            case MqttException.REASON_CODE_CLIENT_CONNECTED -> "Client connected";
            case MqttException.REASON_CODE_CLIENT_ALREADY_DISCONNECTED -> "Client already disconnected";
            case MqttException.REASON_CODE_CLIENT_DISCONNECTING -> "Client disconnecting";
            case MqttException.REASON_CODE_SERVER_CONNECT_ERROR -> "Server connect error";
            case MqttException.REASON_CODE_CLIENT_NOT_CONNECTED -> "Client not connected";
            case MqttException.REASON_CODE_SOCKET_FACTORY_MISMATCH -> "Socket factory mismatch";
            case MqttException.REASON_CODE_SSL_CONFIG_ERROR -> "SSL config error";
            case MqttException.REASON_CODE_CLIENT_DISCONNECT_PROHIBITED -> "Client disconnect prohibited";
            case MqttException.REASON_CODE_INVALID_MESSAGE -> "Invalid message";
            case MqttException.REASON_CODE_CONNECTION_LOST -> "Connection lost";
            case MqttException.REASON_CODE_CONNECT_IN_PROGRESS -> "Connect in progress";
            case MqttException.REASON_CODE_CLIENT_CLOSED -> "Client closed";
            case MqttException.REASON_CODE_TOKEN_INUSE -> "Token in use";
            case MqttException.REASON_CODE_MAX_INFLIGHT -> "Max inflight";
            case MqttException.REASON_CODE_DISCONNECTED_BUFFER_FULL -> "Disconnected buffer full";
            default -> String.format("Reason code 0x%02X", reasonCode);
        };
    }
}