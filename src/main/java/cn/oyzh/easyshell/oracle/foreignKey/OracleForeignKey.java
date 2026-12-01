package cn.oyzh.easyshell.oracle.foreignKey;

import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.fx.db.DBForeignKey;
import cn.oyzh.fx.db.object.DBObject;

/**
 * Oracle 外键。
 *
 * <p>公共属性、原始快照与变更判断由 {@link DBForeignKey} 统一维护。</p>
 *
 * @author oyzh
 * @since 2026-09-02
 */
public class OracleForeignKey extends DBObject implements DBForeignKey, ObjectCopier<OracleForeignKey> {

    /**
     * 构造外键
     */
    public OracleForeignKey() {
    }

    /**
     * 构造外键
     *
     * @param name 名称
     */
    public OracleForeignKey(String name) {
        this.setName(name);
    }

    @Override
    public void copy(OracleForeignKey foreignKey) {
        this.copyForeignKey(foreignKey);
    }
}
