package cn.oyzh.easyshell.duckdb.object;

import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.duckdb.ShellDuckdbClient;
import cn.oyzh.easyshell.duckdb.generator.DuckdbDdlUtil;
import cn.oyzh.easyshell.db.ShellDBForeignKeyControlHelper;
import cn.oyzh.easyshell.db.base.ShellDBForeignKeyBase;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.foreignKey.DBForeignKey;
import cn.oyzh.fx.db.foreignKey.DBForeignKeyDeletePolicyComboBox;
import cn.oyzh.fx.db.foreignKey.DBForeignKeyUpdatePolicyComboBox;
import cn.oyzh.fx.plus.gui.text.field.ClearableTextField;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Tooltip;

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
        // DuckDB 无独立“引用库”，外键控件中的“引用库/模式”实际承载引用表所属模式：
        // 显式设置的模式 > 外键所属模式 > 所属库名 > 连接当前模式
        String schema = super.getReferencedDatabase();
        if (StringUtil.isNotBlank(schema)) {
            return schema;
        }
        schema = this.getSchema();
        if (StringUtil.isNotBlank(schema)) {
            return schema;
        }
        schema = this.getDbName();
        if (StringUtil.isNotBlank(schema)) {
            return schema;
        }
        return this.dbClient instanceof ShellDuckdbClient client ? client.schema() : null;
    }

    @Override
    public void setReferencedDatabase(String referencedDatabase) {
        // 这里不是“引用库”，而是引用表所属模式；必须保留，引用表/引用字段下拉按它查询
        super.setReferencedDatabase(referencedDatabase);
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
        // DuckDB 外键引用表与当前表位于同一模式（或控件显式选择的模式）
        return this.getReferencedDatabase();
    }

    @Override
    public ClearableTextField getNameControl() {
        ClearableTextField nameControl = super.getNameControl();
        if (nameControl != null) {
            // DuckDB 2.0 不保留外键约束名：CREATE 时的 CONSTRAINT 名称会被忽略，
            // 也不支持 ALTER TABLE RENAME/DROP CONSTRAINT，名称只能由数据库自动生成。
            // 必须整体禁用；仅 setEditable(false) 时清除按钮仍可操作，界面上会表现为名称可被清空。
            nameControl.setDisable(true);
            nameControl.setFocusTraversable(false);
            Tooltip tooltip = new Tooltip(ShellI18nHelper.duckdbForeignKeyNameTooltip());
            Tooltip.install(nameControl, tooltip);
        }
        return nameControl;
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
