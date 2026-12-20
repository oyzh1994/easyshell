package cn.oyzh.easyshell.ipmi;

import org.metricshub.ipmi.client.ChassisStatus;
import org.metricshub.ipmi.client.DeviceId;
import org.metricshub.ipmi.client.Fru;
import org.metricshub.ipmi.client.RawResponse;
import org.metricshub.ipmi.client.SelEntry;
import org.metricshub.ipmi.client.Sensor;

import java.util.List;

/**
 * IPMI 信息格式化工具，用于终端标签页的信息面板展示。
 *
 * @author oyzh
 * @since 2026-12-17
 */
public final class ShellIpmiFormatter {

    /**
     * 私有构造，禁止实例化
     */
    private ShellIpmiFormatter() {
    }

    /**
     * 格式化设备信息
     *
     * @param deviceId 设备信息
     * @return 文本
     */
    public static String formatDevice(DeviceId deviceId) {
        if (deviceId == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        sb.append("Device ID       : 0x").append(String.format("%02X", deviceId.id())).append('\n');
        sb.append("Device Revision : ").append(deviceId.revision()).append('\n');
        sb.append("Firmware        : ").append(deviceId.firmwareRevision()).append('\n');
        sb.append("IPMI Version    : ").append(deviceId.ipmiVersion()).append('\n');
        sb.append("Manufacturer ID : 0x").append(String.format("%04X", deviceId.manufacturerId())).append('\n');
        sb.append("Product ID      : 0x").append(String.format("%04X", deviceId.productId())).append('\n');
        sb.append("Functions       : ").append(deviceId.functions());
        return sb.toString();
    }

    /**
     * 格式化机箱状态
     *
     * @param status 机箱状态
     * @return 文本
     */
    public static String formatChassis(ChassisStatus status) {
        if (status == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        sb.append("Power On        : ").append(status.powerOn()).append('\n');
        sb.append("Restore Policy  : ").append(status.powerRestorePolicy()).append('\n');
        sb.append("Last Power Event: ").append(status.lastPowerEvents()).append('\n');
        sb.append("Power Fault     : ").append(status.powerFault()).append('\n');
        sb.append("Power Overload  : ").append(status.powerOverload()).append('\n');
        sb.append("Cooling Fault   : ").append(status.coolingFault()).append('\n');
        sb.append("Drive Fault     : ").append(status.driveFault()).append('\n');
        sb.append("Intrusion       : ").append(status.intrusion()).append('\n');
        sb.append("Panel Lockout   : ").append(status.frontPanelLockout()).append('\n');
        sb.append("Identify        : ").append(status.identifyState().map(Object::toString).orElse("-"));
        return sb.toString();
    }

    /**
     * 格式化传感器列表
     *
     * @param sensors 传感器列表
     * @return 文本
     */
    public static String formatSensors(List<Sensor> sensors) {
        if (sensors == null || sensors.isEmpty()) {
            return "No sensors";
        }
        StringBuilder sb = new StringBuilder();
        for (Sensor sensor : sensors) {
            if (sb.length() > 0) {
                sb.append('\n');
            }
            sb.append(sensor.toString());
        }
        return sb.toString();
    }

    /**
     * 格式化 FRU 列表
     *
     * @param frus FRU 列表
     * @return 文本
     */
    public static String formatFrus(List<Fru> frus) {
        if (frus == null || frus.isEmpty()) {
            return "No FRU";
        }
        StringBuilder sb = new StringBuilder();
        for (Fru fru : frus) {
            if (sb.length() > 0) {
                sb.append('\n');
            }
            sb.append(fru.toString());
        }
        return sb.toString();
    }

    /**
     * 格式化 SEL 列表
     *
     * @param entries SEL 列表
     * @return 文本
     */
    public static String formatSel(List<SelEntry> entries) {
        if (entries == null || entries.isEmpty()) {
            return "No SEL entries";
        }
        StringBuilder sb = new StringBuilder();
        for (SelEntry entry : entries) {
            if (sb.length() > 0) {
                sb.append('\n');
            }
            sb.append(entry.toString());
        }
        return sb.toString();
    }

    /**
     * 格式化原始命令响应
     *
     * @param response 响应
     * @return 文本
     */
    public static String formatRaw(RawResponse response) {
        if (response == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        sb.append("Completion Code : 0x").append(String.format("%02X", response.rawCompletionCode()))
                .append(" (").append(response.completionCode()).append(")\n");
        byte[] data = response.data();
        sb.append("Data            : ");
        if (data == null || data.length == 0) {
            sb.append("-");
        } else {
            for (int i = 0; i < data.length; i++) {
                if (i > 0) {
                    sb.append(' ');
                }
                sb.append(String.format("%02X", data[i]));
            }
        }
        return sb.toString();
    }
}
