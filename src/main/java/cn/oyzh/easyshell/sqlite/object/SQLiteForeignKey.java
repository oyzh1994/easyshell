package cn.oyzh.easyshell.sqlite.object;

import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.sqlite.generator.SQLiteGeneratorUtil;
import cn.oyzh.fx.db.foreignKey.DBForeignKey;
import cn.oyzh.fx.db.foreignKey.DBForeignKeyDeletePolicyComboBox;
import cn.oyzh.fx.db.foreignKey.DBForeignKeyUpdatePolicyComboBox;
import cn.oyzh.easyshell.db.ShellDBForeignKeyControlHelper;
import cn.oyzh.easyshell.db.base.ShellDBForeignKeyBase;
import javafx.scene.control.ComboBox;
import cn.oyzh.fx.db.DBDialect;

import java.util.List;
import java.util.stream.Collectors;

/**
 * SQLite外键。
 *
 * <p>公共字段与状态维护逻辑已提升至 {@link DBForeignKey}，
 * 此类仅保留 SQLite 特有的建表约束 SQL 生成能力。</p>
 *
 * @since 2026-11-03
 *
 * @author oyzh
 */
public class SQLiteForeignKey extends ShellDBForeignKeyBase implements DBForeignKey, ObjectCopier<SQLiteForeignKey> {

    /**
     * 构造SQLiteForeignKey实例
     */
    public SQLiteForeignKey() {
        super(DBDialect.SQLITE);
    }

    /**
     * 构造SQLiteForeignKey实例
     *
     * @param name 名称
     */
    public SQLiteForeignKey(String name) {
        this();
        this.setName(name);
    }

    @Override
    public String getReferencedDatabase() {
        return null;
    }

    @Override
    public void setReferencedDatabase(String referencedDatabase) {
        // SQLite 无引用库概念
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
            sql.append("CONSTRAINT ").append(SQLiteGeneratorUtil.quote(this.getName())).append(' ');
        }
        List<String> columns = this.getColumns();
        sql.append("FOREIGN KEY (");
        if (CollectionUtil.isNotEmpty(columns)) {
            sql.append(columns.stream().map(SQLiteGeneratorUtil::quote).collect(Collectors.joining(", ")));
        }
        sql.append(") REFERENCES ").append(SQLiteGeneratorUtil.quote(this.getReferencedTable()));
        List<String> referencedColumns = this.getReferencedColumns();
        if (CollectionUtil.isNotEmpty(referencedColumns)) {
            sql.append(" (").append(referencedColumns.stream().map(SQLiteGeneratorUtil::quote)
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
    public void copy(SQLiteForeignKey foreignKey) {
        this.copyForeignKey(foreignKey);
    }

    @Override
    protected String referencedSchema() {
        // SQLite 无模式概念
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
