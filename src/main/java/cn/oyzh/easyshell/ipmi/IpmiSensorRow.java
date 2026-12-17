package cn.oyzh.easyshell.ipmi;

import org.metricshub.ipmi.client.Sensor;
import org.metricshub.ipmi.core.coding.commands.sdr.record.SensorUnit;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.OptionalDouble;

/**
 * IPMI 传感器表格行。
 *
 * @author oyzh
 * @since 2026-12-17
 */
public class IpmiSensorRow {

    /**
     * 传感器名称
     */
    private String name;

    /**
     * 传感器类型
     */
    private String type;

    /**
     * 所属实体
     */
    private String entity;

    /**
     * 读数文本
     */
    private String reading;

    /**
     * 状态文本
     */
    private String status;

    /**
     * 问题描述
     */
    private String problem;

    /**
     * 转换传感器列表
     *
     * @param sensors 传感器列表
     * @return 表格行列表
     */
    public static List<IpmiSensorRow> from(List<Sensor> sensors) {
        List<IpmiSensorRow> rows = new ArrayList<>();
        if (sensors != null) {
            for (Sensor sensor : sensors) {
                rows.add(from(sensor));
            }
        }
        return rows;
    }

    /**
     * 转换单个传感器
     *
     * @param sensor 传感器
     * @return 表格行
     */
    public static IpmiSensorRow from(Sensor sensor) {
        IpmiSensorRow row = new IpmiSensorRow();
        row.name = value(sensor.name());
        row.type = sensor.type() == null ? "-" : sensor.type().name();
        row.entity = sensor.entity() == null ? "-" : sensor.entity().name() + " " + sensor.entityInstance();
        row.reading = formatReading(sensor);
        row.status = sensor.status() == null ? "-" : sensor.status().name();
        row.problem = sensor.problem().orElse("-");
        return row;
    }

    /**
     * 格式化读数
     *
     * @param sensor 传感器
     * @return 读数文本
     */
    private static String formatReading(Sensor sensor) {
        OptionalDouble reading = sensor.reading();
        if (reading.isPresent()) {
            double value = reading.getAsDouble();
            String number = Math.abs(value - Math.rint(value)) < 0.005
                    ? String.format(Locale.ROOT, "%.0f", value)
                    : String.format(Locale.ROOT, "%.1f", value);
            String unit = unitText(sensor.unit());
            if (sensor.percentage()) {
                if (sensor.unit() == SensorUnit.Unspecified || unit.isEmpty()) {
                    return number + "%";
                }
                return number + "% " + unit;
            }
            return unit.isEmpty() ? number : number + " " + unit;
        }
        List<String> states = sensor.states();
        if (states != null && !states.isEmpty()) {
            return String.join(", ", states);
        }
        return "-";
    }

    /**
     * 格式化单位
     *
     * @param unit 单位
     * @return 单位文本
     */
    private static String unitText(SensorUnit unit) {
        if (unit == null) {
            return "";
        }
        String name = unit.name();
        return switch (name) {
            case "DegreesC" -> "°C";
            case "DegreesF" -> "°F";
            case "DegreesK" -> "K";
            case "Volts" -> "V";
            case "Amps" -> "A";
            case "Watts" -> "W";
            case "Rpm" -> "RPM";
            case "mm" -> "mm";
            case "cm" -> "cm";
            case "kPa" -> "kPa";
            case "Unspecified" -> "";
            default -> name;
        };
    }

    /**
     * 空值兜底
     *
     * @param text 文本
     * @return 文本
     */
    private static String value(String text) {
        return text == null || text.isBlank() ? "-" : text;
    }

    public String getName() {
        return name;
    }

    public String getType() {
        return type;
    }

    public String getEntity() {
        return entity;
    }

    public String getReading() {
        return reading;
    }

    public String getStatus() {
        return status;
    }

    public String getProblem() {
        return problem;
    }
}
