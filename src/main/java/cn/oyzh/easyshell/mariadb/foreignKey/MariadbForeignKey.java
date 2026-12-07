package cn.oyzh.easyshell.mariadb.foreignKey;

import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.fx.db.foreignKey.DBForeignKey;
import cn.oyzh.easyshell.db.base.ShellDBForeignKeyBase;
import cn.oyzh.fx.db.DBDialect;

/**
 * MariaDB 外键。
 *
 * <p>公共属性、原始快照与变更判断由 {@link DBForeignKey} 统一维护。</p>
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class MariadbForeignKey extends ShellDBForeignKeyBase implements DBForeignKey, ObjectCopier<MariadbForeignKey> {

    /**
     * 构造外键
     */
    public MariadbForeignKey() {
        super(DBDialect.MARIADB);
    }

    /**
     * 构造外键
     *
     * @param name 名称
     */
    public MariadbForeignKey(String name) {
        this();
        this.setName(name);
    }

    @Override
    public void copy(MariadbForeignKey foreignKey) {
        this.copyForeignKey(foreignKey);
    }
}
