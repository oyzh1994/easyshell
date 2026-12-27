package cn.oyzh.easyshell.ipmi;

/**
 * DCMI 温度读数（Get Temperature Readings，NetFn 0x2C / Cmd 0x10）。
 *
 * @author oyzh
 * @since 2026-12-18
 */
public class IpmiDcmiTemperature {

    /**
     * 实体 ID（0x40 进风口、0x41 CPU、0x42 主板）
     */
    private final int entityId;

    /**
     * 实体实例号
     */
    private final int instance;

    /**
     * 温度（摄氏度）
     */
    private final int temperature;

    /**
     * 构造温度读数
     *
     * @param entityId    实体 ID
     * @param instance    实例号
     * @param temperature 温度
     */
    public IpmiDcmiTemperature(int entityId, int instance, int temperature) {
        this.entityId = entityId;
        this.instance = instance;
        this.temperature = temperature;
    }

    /**
     * 解析单页温度读数响应。
     *
     * <p>响应布局：组扩展 0xDC、实例总数、本页组数，随后每组 2 字节
     * （温度字节：bit7 符号位、低 7 位摄氏温度；实例号）。</p>
     *
     * @param entityId 实体 ID
     * @param data     响应数据（不含完成码）
     * @return 温度读数列表
     */
    public static java.util.List<IpmiDcmiTemperature> parse(int entityId, byte[] data) {
        java.util.List<IpmiDcmiTemperature> list = new java.util.ArrayList<>();
        if (data == null || data.length < 3 || (data[0] & 0xFF) != IpmiDcmiCapabilities.GROUP_EXTENSION) {
            return list;
        }
        int sets = data[2] & 0xFF;
        for (int k = 0; k < sets; k++) {
            int tempIndex = 3 + k * 2;
            int instanceIndex = tempIndex + 1;
            if (instanceIndex >= data.length) {
                break;
            }
            int raw = data[tempIndex] & 0xFF;
            boolean negative = (raw & 0x80) != 0;
            int temperature = raw & 0x7F;
            if (negative) {
                temperature = -temperature;
            }
            list.add(new IpmiDcmiTemperature(entityId, data[instanceIndex] & 0xFF, temperature));
        }
        return list;
    }

    /**
     * 实体名称
     *
     * @return 名称
     */
    public static String entityName(int entityId) {
        return switch (entityId) {
            case 0x40 -> "Inlet";
            case 0x41 -> "CPU";
            case 0x42 -> "Baseboard";
            default -> String.format("0x%02X", entityId);
        };
    }

    /**
     * 获取Entity标识。
     *
     * @return 处理结果。
     */
    public int getEntityId() {
        return this.entityId;
    }

    /**
     * 获取Entity名称。
     *
     * @return 处理结果。
     */
    public String getEntityName() {
        return entityName(this.entityId);
    }

    /**
     * 获取Instance。
     *
     * @return 处理结果。
     */
    public int getInstance() {
        return this.instance;
    }

    /**
     * 获取Temperature。
     *
     * @return 处理结果。
     */
    public int getTemperature() {
        return this.temperature;
    }
}
