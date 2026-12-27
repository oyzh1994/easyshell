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
     * 原始传感器对象（详情展示使用）
     */
    private Sensor sensor;

    /**
     * 传感器编号
     */
    private String number;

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
     * 阈值摘要（LNR/LC/LNC/UNC/UC/UNR）
     */
    private String threshold;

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
        row.sensor = sensor;
        row.number = String.valueOf(sensor.number());
        row.name = value(sensor.name());
        row.type = sensor.type() == null ? "-" : sensor.type().name();
        row.entity = sensor.entity() == null ? "-" : sensor.entity().name() + " " + sensor.entityInstance();
        row.reading = formatReading(sensor);
        row.status = sensor.status() == null ? "-" : sensor.status().name();
        row.problem = sensor.problem().orElse("-");
        row.threshold = formatThresholds(sensor);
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
     * 格式化阈值摘要（仅展示已配置的阈值）。
     *
     * @param sensor 传感器
     * @return 阈值文本
     */
    public static String formatThresholds(Sensor sensor) {
        if (sensor == null) {
            return "-";
        }
        List<String> parts = new ArrayList<>();
        addThreshold(parts, "LNR", sensor.lowerNonRecoverable());
        addThreshold(parts, "LC", sensor.lowerCritical());
        addThreshold(parts, "LNC", sensor.lowerNonCritical());
        addThreshold(parts, "UNC", sensor.upperNonCritical());
        addThreshold(parts, "UC", sensor.upperCritical());
        addThreshold(parts, "UNR", sensor.upperNonRecoverable());
        return parts.isEmpty() ? "-" : String.join(" / ", parts);
    }

    /**
     * 追加单个阈值
     *
     * @param parts 结果列表
     * @param label 标签
     * @param value 阈值
     */
    private static void addThreshold(List<String> parts, String label, OptionalDouble value) {
        if (value != null && value.isPresent()) {
            parts.add(label + " " + formatNumber(value.getAsDouble()));
        }
    }

    /**
     * 格式化数值（整数不显示小数，其余保留一位小数）
     *
     * @param value 数值
     * @return 文本
     */
    public static String formatNumber(double value) {
        if (Math.abs(value - Math.rint(value)) < 0.005) {
            return String.format(Locale.ROOT, "%.0f", value);
        }
        return String.format(Locale.ROOT, "%.1f", value);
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

    /**
     * 获取Sensor。
     *
     * @return 处理结果。
     */
    public Sensor getSensor() {
        return sensor;
    }

    /**
     * 获取Number。
     *
     * @return 处理结果。
     */
    public String getNumber() {
        return number;
    }

    /**
     * 获取名称。
     *
     * @return 处理结果。
     */
    public String getName() {
        return name;
    }

    /**
     * 获取Threshold。
     *
     * @return 处理结果。
     */
    public String getThreshold() {
        return threshold;
    }

    /**
     * 获取类型。
     *
     * @return 处理结果。
     */
    public String getType() {
        return type;
    }

    /**
     * 获取Entity。
     *
     * @return 处理结果。
     */
    public String getEntity() {
        return entity;
    }

    /**
     * 获取Reading。
     *
     * @return 处理结果。
     */
    public String getReading() {
        return reading;
    }

    /**
     * 获取状态。
     *
     * @return 处理结果。
     */
    public String getStatus() {
        return status;
    }

    /**
     * 获取Problem。
     *
     * @return 处理结果。
     */
    public String getProblem() {
        return problem;
    }
}
