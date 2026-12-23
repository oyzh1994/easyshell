package cn.oyzh.easyshell.duckdb.object;

import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.duckdb.generator.DuckdbDdlUtil;
import cn.oyzh.easyshell.db.ShellDBForeignKeyControlHelper;
import cn.oyzh.easyshell.db.base.ShellDBForeignKeyBase;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.foreignKey.DBForeignKey;
import cn.oyzh.fx.db.foreignKey.DBForeignKeyDeletePolicyComboBox;
import cn.oyzh.fx.db.foreignKey.DBForeignKeyUpdatePolicyComboBox;
import javafx.scene.control.ComboBox;

/**
 * DuckDB 外键。
 *
 * @author oyzh
 * @since 2026-12-19
 */
public class DuckdbForeignKey extends ShellDBForeignKeyBase implements DBForeignKey, ObjectCopier<DuckdbForeignKey> {

    /**
     * 构造 DuckdbForeignKey 实例
     */
    public DuckdbForeignKey() {
        super(DBDialect.DUCKDB);
    }

    /**
     * 构造 DuckdbForeignKey 实例
     *
     * @param name 名称
     */
    public DuckdbForeignKey(String name) {
        this();
        this.setName(name);
    }

    @Override
    public String getReferencedDatabase() {
        return null;
    }

    @Override
    public void setReferencedDatabase(String referencedDatabase) {
        // Duckdb 无引用库概念
    }

    @Override
    public boolean isInvalid() {
        return StringUtil.isBlank(this.getName())
                || CollectionUtil.isEmpty(this.getColumns())
                || CollectionUtil.isEmpty(this.getReferencedColumns())
                || StringUtil.isBlank(this.getReferencedTable());
    }

    /**
     * 生成建表用的外键约束 SQL
     *
     * @return 约束 SQL
     */
    public String toConstraintSql() {
        // 统一走 DuckdbDdlUtil，确保外键动作策略与建表/重建 DDL 保持一致（Duckdb 仅输出 CASCADE）
        return DuckdbDdlUtil.foreignKeyDefinition(this);
    }

    @Override
    public void copy(DuckdbForeignKey foreignKey) {
        if (foreignKey != null) {
            this.copyForeignKey(foreignKey);
        }
    }

    @Override
    protected String referencedSchema() {
        return null;
    }

    @Override
    public ComboBox<String> getDeletePolicyControl() {
        return ShellDBForeignKeyControlHelper.deletePolicyControl(
                new DBForeignKeyDeletePolicyComboBox(this.getDialect()), this);
    }

    @Override
    public ComboBox<String> getUpdatePolicyControl() {
        return ShellDBForeignKeyControlHelper.updatePolicyControl(
                new DBForeignKeyUpdatePolicyComboBox(this.getDialect()), this);
    }
}
