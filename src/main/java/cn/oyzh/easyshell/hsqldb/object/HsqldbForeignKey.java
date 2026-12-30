package cn.oyzh.easyshell.hsqldb.object;

import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.hsqldb.generator.HsqldbGeneratorUtil;
import cn.oyzh.fx.db.foreignKey.DBForeignKey;
import cn.oyzh.fx.db.foreignKey.DBForeignKeyDeletePolicyComboBox;
import cn.oyzh.fx.db.foreignKey.DBForeignKeyUpdatePolicyComboBox;
import cn.oyzh.easyshell.db.ShellDBForeignKeyControlHelper;
import cn.oyzh.easyshell.db.base.ShellDBForeignKeyBase;
import cn.oyzh.easyshell.hsqldb.ShellHsqldbClient;
import javafx.scene.control.ComboBox;
import cn.oyzh.fx.db.DBDialect;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Hsqldb外键。
 *
 * <p>公共字段与状态维护逻辑已提升至 {@link DBForeignKey}，
 * 此类仅保留 Hsqldb 特有的建表约束 SQL 生成能力。</p>
 *
 * @since 2026-12-31
 *
 * @author oyzh
 */
public class HsqldbForeignKey extends ShellDBForeignKeyBase implements DBForeignKey, ObjectCopier<HsqldbForeignKey> {

    /**
     * 构造HsqldbForeignKey实例
     */
    public HsqldbForeignKey() {
        super(DBDialect.HSQLDB);
    }

    /**
     * 构造HsqldbForeignKey实例
     *
     * @param name 名称
     */
    public HsqldbForeignKey(String name) {
        this();
        this.setName(name);
    }

    /**
     * 显式记录的引用模式。
     *
     * <p>Hsqldb 没有“引用库”，外键控件中的“引用库/模式”列实际承载引用表所属模式。
     * 设计页隐藏了该列，因此新增外键时必须由当前设计表所在模式补写，否则引用表
     * 下拉会一直落在连接默认模式（通常为 PUBLIC），非默认模式下的表全部看不见。</p>
     *
     * @return 引用模式，未显式设置时返回 null
     */
    public String explicitReferencedSchema() {
        return super.getReferencedDatabase();
    }

    @Override
    public String getReferencedDatabase() {
        String schema = this.explicitReferencedSchema();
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
        return this.dbClient instanceof ShellHsqldbClient client ? client.schema() : null;
    }

    @Override
    public void setReferencedDatabase(String referencedDatabase) {
        // 这里不是“引用库”，而是引用表所属模式；必须保留，引用表下拉按它查询。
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
     * 生成建表用的外键约束 SQL。
     *
     * @return 约束 SQL
     */
    public String toConstraintSql() {
        StringBuilder sql = new StringBuilder();
        if (StringUtil.isNotBlank(this.getName())) {
            sql.append("CONSTRAINT ").append(HsqldbGeneratorUtil.quote(this.getName())).append(' ');
        }
        List<String> columns = this.getColumns();
        sql.append("FOREIGN KEY (");
        if (CollectionUtil.isNotEmpty(columns)) {
            sql.append(columns.stream().map(HsqldbGeneratorUtil::quote).collect(Collectors.joining(", ")));
        }
        sql.append(") REFERENCES ").append(HsqldbGeneratorUtil.qualified(
                this.referencedSchema(), this.getReferencedTable()));
        List<String> referencedColumns = this.getReferencedColumns();
        if (CollectionUtil.isNotEmpty(referencedColumns)) {
            sql.append(" (").append(referencedColumns.stream().map(HsqldbGeneratorUtil::quote)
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
    public void copy(HsqldbForeignKey foreignKey) {
        this.copyForeignKey(foreignKey);
    }

    @Override
    protected String referencedSchema() {
        return this.getReferencedDatabase();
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
