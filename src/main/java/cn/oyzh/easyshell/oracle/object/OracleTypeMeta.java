package cn.oyzh.easyshell.oracle.object;

import java.util.List;

/**
 * Oracle对象/集合类型元数据。
 *
 * @author oyzh
 * @since 2026-12-07
 */
public record OracleTypeMeta(String owner, String name, String typeCode,
                             List<Attribute> attributes, OracleTypeMeta element) {

    /**
     * 判断是否为对象
     *
     * @return 是否满足条件
     */
    public boolean isObject() {
        return "OBJECT".equalsIgnoreCase(typeCode);
    }

    /**
     * 判断是否为Collection
     *
     * @return 是否满足条件
     */
    public boolean isCollection() {
        return "COLLECTION".equalsIgnoreCase(typeCode);
    }

    public record Attribute(String name, OracleTypeMeta type) {
    }
}
