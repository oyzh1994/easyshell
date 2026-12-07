package cn.oyzh.easyshell.sqlserver.foreignKey;

import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.fx.db.foreignKey.DBForeignKey;
import cn.oyzh.easyshell.db.base.ShellDBForeignKeyBase;
import cn.oyzh.fx.db.DBDialect;

/**
 * SqlServer 外键。
 *
 * <p>公共属性、原始快照与变更判断由 {@link DBForeignKey} 统一维护。</p>
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class SqlServerForeignKey extends ShellDBForeignKeyBase implements DBForeignKey, ObjectCopier<SqlServerForeignKey> {

    /**
     * 构造外键
     */
    public SqlServerForeignKey() {
        super(DBDialect.SQLSERVER);
    }

    /**
     * 构造外键
     *
     * @param name 名称
     */
    public SqlServerForeignKey(String name) {
        this();
        this.setName(name);
    }

    @Override
    public void copy(SqlServerForeignKey foreignKey) {
        this.copyForeignKey(foreignKey);
    }

    @Override
    public String getReferencedDatabase() {
        return super.getReferencedDatabase() == null ? this.getSchema() : super.getReferencedDatabase();
    }
}
