package cn.oyzh.easyshell.h2.object;

import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.h2.generator.H2GeneratorUtil;
import cn.oyzh.fx.db.foreignKey.DBForeignKey;
import cn.oyzh.fx.db.foreignKey.DBForeignKeyDeletePolicyComboBox;
import cn.oyzh.fx.db.foreignKey.DBForeignKeyUpdatePolicyComboBox;
import cn.oyzh.easyshell.db.ShellDBForeignKeyControlHelper;
import cn.oyzh.easyshell.db.base.ShellDBForeignKeyBase;
import cn.oyzh.easyshell.h2.ShellH2Client;
import javafx.scene.control.ComboBox;
import cn.oyzh.fx.db.DBDialect;

import java.util.List;
import java.util.stream.Collectors;

/**
 * H2外键。
 *
 * <p>公共字段与状态维护逻辑已提升至 {@link DBForeignKey}，
 * 此类仅保留 H2 特有的建表约束 SQL 生成能力。</p>
 *
 * @since 2026-11-03
 */
public class H2ForeignKey extends ShellDBForeignKeyBase implements DBForeignKey, ObjectCopier<H2ForeignKey> {

    /**
     * 构造H2ForeignKey实例
     */
    public H2ForeignKey() {
        super(DBDialect.H2);
    }

    /**
     * 构造H2ForeignKey实例
     *
     * @param name 名称
     */
    public H2ForeignKey(String name) {
        this();
        this.setName(name);
    }

    @Override
    public String getReferencedDatabase() {
        return null;
    }

    @Override
    public void setReferencedDatabase(String referencedDatabase) {
        // H2 无引用库概念
    }

    @Override
    public boolean isInvalid() {
        return StringUtil.isBlank(this.getName())
                || CollectionUtil.isEmpty(this.getColumns())
                || CollectionUtil.isEmpty(this.getReferencedColumns())
                || StringUtil.isBlank(this.getReferencedTable());
    }

    /**
     * 生成建表用的外键约束 SQL。
     *
     * @return 约束 SQL
     */
    public String toConstraintSql() {
        StringBuilder sql = new StringBuilder();
        if (StringUtil.isNotBlank(this.getName())) {
            sql.append("CONSTRAINT ").append(H2GeneratorUtil.quote(this.getName())).append(' ');
        }
        List<String> columns = this.getColumns();
        sql.append("FOREIGN KEY (");
        if (CollectionUtil.isNotEmpty(columns)) {
            sql.append(columns.stream().map(H2GeneratorUtil::quote).collect(Collectors.joining(", ")));
        }
        sql.append(") REFERENCES ").append(H2GeneratorUtil.quote(this.getReferencedTable()));
        List<String> referencedColumns = this.getReferencedColumns();
        if (CollectionUtil.isNotEmpty(referencedColumns)) {
            sql.append(" (").append(referencedColumns.stream().map(H2GeneratorUtil::quote)
                    .collect(Collectors.joining(", "))).append(')');
        }
        if (StringUtil.isNotBlank(this.getDeletePolicy())) {
            sql.append(" ON DELETE ").append(this.getDeletePolicy());
        }
        if (StringUtil.isNotBlank(this.getUpdatePolicy())) {
            sql.append(" ON UPDATE ").append(this.getUpdatePolicy());
        }
        return sql.toString();
    }

    @Override
    public void copy(H2ForeignKey foreignKey) {
        this.copyForeignKey(foreignKey);
    }

    @Override
    protected String referencedSchema() {
        return this.dbClient instanceof ShellH2Client client ? client.schema() : null;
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
