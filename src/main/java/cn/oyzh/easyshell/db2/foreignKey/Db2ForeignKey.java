package cn.oyzh.easyshell.db2.foreignKey;

import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.fx.db.DBForeignKey;
import cn.oyzh.fx.db.object.DBObject;

/**
 * Db2 外键。
 *
 * <p>公共属性、原始快照与变更判断由 {@link DBForeignKey} 统一维护。</p>
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class Db2ForeignKey extends DBObject implements DBForeignKey, ObjectCopier<Db2ForeignKey> {

    /**
     * 构造外键
     */
    public Db2ForeignKey() {
    }

    /**
     * 构造外键
     *
     * @param name 名称
     */
    public Db2ForeignKey(String name) {
        this.setName(name);
    }

    @Override
    public void copy(Db2ForeignKey foreignKey) {
        this.copyForeignKey(foreignKey);
    }
}
