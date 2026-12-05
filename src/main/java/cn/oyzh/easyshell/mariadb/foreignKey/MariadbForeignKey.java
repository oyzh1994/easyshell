package cn.oyzh.easyshell.mariadb.foreignKey;

import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.fx.db.DBForeignKey;
import cn.oyzh.fx.db.object.DBObject;

/**
 * MariaDB 外键。
 *
 * <p>公共属性、原始快照与变更判断由 {@link DBForeignKey} 统一维护。</p>
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class MariadbForeignKey extends DBObject implements DBForeignKey, ObjectCopier<MariadbForeignKey> {

    /**
     * 构造外键
     */
    public MariadbForeignKey() {
    }

    /**
     * 构造外键
     *
     * @param name 名称
     */
    public MariadbForeignKey(String name) {
        this.setName(name);
    }

    @Override
    public void copy(MariadbForeignKey foreignKey) {
        this.copyForeignKey(foreignKey);
    }
}
