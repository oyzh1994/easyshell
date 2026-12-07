package cn.oyzh.easyshell.postgresql.foreignKey;

import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.fx.db.foreignKey.DBForeignKey;
import cn.oyzh.easyshell.db.base.ShellDBForeignKeyBase;
import cn.oyzh.fx.db.DBDialect;

/**
 * PostgreSQL 外键。
 *
 * <p>公共属性、原始快照与变更判断由 {@link DBForeignKey} 统一维护。</p>
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class PostgresqlForeignKey extends ShellDBForeignKeyBase implements DBForeignKey, ObjectCopier<PostgresqlForeignKey> {

    /**
     * 构造外键
     */
    public PostgresqlForeignKey() {
        super(DBDialect.POSTGRESQL);
    }

    /**
     * 构造外键
     *
     * @param name 名称
     */
    public PostgresqlForeignKey(String name) {
        this();
        this.setName(name);
    }

    @Override
    public void copy(PostgresqlForeignKey foreignKey) {
        this.copyForeignKey(foreignKey);
    }
}
