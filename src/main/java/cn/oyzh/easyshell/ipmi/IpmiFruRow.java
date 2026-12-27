package cn.oyzh.easyshell.ipmi;

import org.metricshub.ipmi.client.Fru;

import java.util.ArrayList;
import java.util.List;

/**
 * IPMI FRU 表格行。
 *
 * @author oyzh
 * @since 2026-12-17
 */
public class IpmiFruRow {

    /**
     * 原始 FRU 对象（详情展示使用）
     */
    private Fru fru;

    /**
     * FRU ID
     */
    private String id;

    /**
     * FRU 名称
     */
    private String name;

    /**
     * 所属实体
     */
    private String entity;

    /**
     * 厂商
     */
    private String vendor;

    /**
     * 型号
     */
    private String model;

    /**
     * 序列号
     */
    private String serialNumber;

    /**
     * 部件号
     */
    private String partNumber;

    /**
     * 转换 FRU 列表
     *
     * @param frus FRU 列表
     * @return 表格行列表
     */
    public static List<IpmiFruRow> from(List<Fru> frus) {
        List<IpmiFruRow> rows = new ArrayList<>();
        if (frus != null) {
            for (Fru fru : frus) {
                rows.add(from(fru));
            }
        }
        return rows;
    }

    /**
     * 转换单个 FRU
     *
     * @param fru FRU
     * @return 表格行
     */
    public static IpmiFruRow from(Fru fru) {
        IpmiFruRow row = new IpmiFruRow();
        row.fru = fru;
        row.id = String.valueOf(fru.id());
        row.name = value(fru.name());
        row.entity = fru.entity() == null ? "-" : fru.entity().name() + " " + fru.entityInstance();
        row.vendor = value(fru.manufacturer());
        row.model = value(fru.model());
        row.serialNumber = value(fru.serialNumber());
        row.partNumber = value(fru.partNumber());
        return row;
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
     * 获取Fru。
     *
     * @return 处理结果。
     */
    public Fru getFru() {
        return fru;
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
     * 获取名称。
     *
     * @return 处理结果。
     */
    public String getName() {
        return name;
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
     * 获取Vendor。
     *
     * @return 处理结果。
     */
    public String getVendor() {
        return vendor;
    }

    /**
     * 获取Model。
     *
     * @return 处理结果。
     */
    public String getModel() {
        return model;
    }

    /**
     * 获取SerialNumber。
     *
     * @return 处理结果。
     */
    public String getSerialNumber() {
        return serialNumber;
    }

    /**
     * 获取PartNumber。
     *
     * @return 处理结果。
     */
    public String getPartNumber() {
        return partNumber;
    }
}
