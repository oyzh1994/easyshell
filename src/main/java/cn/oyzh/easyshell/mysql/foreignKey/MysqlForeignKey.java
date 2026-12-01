package cn.oyzh.easyshell.mysql.foreignKey;

import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.fx.db.DBForeignKey;
import cn.oyzh.fx.db.object.DBObject;

/**
 * MySQL 外键。
 *
 * <p>公共属性、原始快照与变更判断由 {@link DBForeignKey} 统一维护。</p>
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class MysqlForeignKey extends DBObject implements DBForeignKey, ObjectCopier<MysqlForeignKey> {

    /**
     * 构造外键
     */
    public MysqlForeignKey() {
    }

    /**
     * 构造外键
     *
     * @param name 名称
     */
    public MysqlForeignKey(String name) {
        this.setName(name);
    }

    @Override
    public void copy(MysqlForeignKey foreignKey) {
        this.copyForeignKey(foreignKey);
    }
}
