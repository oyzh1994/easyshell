package cn.oyzh.easyshell.ipmi;

import org.metricshub.ipmi.client.SelEntry;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * IPMI 系统事件日志（SEL）表格行。
 *
 * @author oyzh
 * @since 2026-12-17
 */
public class IpmiSelRow {

    /**
     * 时间格式
     */
    private static final DateTimeFormatter TIME_FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss").withZone(ZoneId.systemDefault());

    /**
     * 原始事件对象（详情/过滤使用）
     */
    private SelEntry entry;

    /**
     * 事件 ID
     */
    private String id;

    /**
     * 事件时间
     */
    private String time;

    /**
     * 记录类型
     */
    private String type;

    /**
     * 传感器来源
     */
    private String sensor;

    /**
     * 事件方向
     */
    private String direction;

    /**
     * 事件描述
     */
    private String description;

    /**
     * 转换事件列表
     *
     * @param entries 事件列表
     * @return 表格行列表
     */
    public static List<IpmiSelRow> from(List<SelEntry> entries) {
        List<IpmiSelRow> rows = new ArrayList<>();
        if (entries != null) {
            for (SelEntry entry : entries) {
                rows.add(from(entry));
            }
        }
        return rows;
    }

    /**
     * 转换单个事件
     *
     * @param entry 事件
     * @return 表格行
     */
    public static IpmiSelRow from(SelEntry entry) {
        IpmiSelRow row = new IpmiSelRow();
        row.entry = entry;
        row.id = String.valueOf(entry.id());
        Optional<Instant> timestamp = entry.timestamp();
        if (timestamp.isPresent()) {
            row.time = TIME_FORMATTER.format(timestamp.get());
        } else if (entry.preInitSeconds().isPresent()) {
            row.time = "+" + entry.preInitSeconds().getAsLong() + "s";
        } else {
            row.time = "-";
        }
        row.type = entry.type() == null ? "-" : entry.type().name();
        if (entry.sensorType().isPresent()) {
            String text = entry.sensorType().get().name();
            if (entry.sensorNumber().isPresent()) {
                text += " #" + entry.sensorNumber().getAsInt();
            }
            row.sensor = text;
        } else if (entry.manufacturerId().isPresent()) {
            row.sensor = String.format("OEM 0x%04X", entry.manufacturerId().getAsInt());
        } else {
            row.sensor = "-";
        }
        row.direction = entry.direction().map(Enum::name).orElse("-");
        String description = entry.description();
        row.description = description == null || description.isBlank() ? "-" : description;
        return row;
    }

    /**
     * 获取Entry。
     *
     * @return 处理结果。
     */
    public SelEntry getEntry() {
        return entry;
    }

    /**
     * 获取标识。
     *
     * @return 处理结果。
     */
    public String getId() {
        return id;
    }

    /**
     * 获取Time。
     *
     * @return 处理结果。
     */
    public String getTime() {
        return time;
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
     * 获取Sensor。
     *
     * @return 处理结果。
     */
    public String getSensor() {
        return sensor;
    }

    /**
     * 获取Direction。
     *
     * @return 处理结果。
     */
    public String getDirection() {
        return direction;
    }

    /**
     * 获取描述。
     *
     * @return 处理结果。
     */
    public String getDescription() {
        return description;
    }
}
