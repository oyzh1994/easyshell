package cn.oyzh.easyshell.h2.foreignKey;

import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.h2.generator.H2GeneratorUtil;
import cn.oyzh.fx.db.DBForeignKey;
import cn.oyzh.fx.db.object.DBObject;

import java.util.List;
import java.util.stream.Collectors;

/**
 * H2外键。
 *
 * <p>公共字段与状态维护逻辑已提升至 {@link DBForeignKey}，
 * 此类仅保留 H2 特有的建表约束 SQL 生成能力。</p>
 *
 * @since 2026-11-02
 */
public class H2ForeignKey extends DBObject implements DBForeignKey, ObjectCopier<H2ForeignKey> {

    public H2ForeignKey() {
    }

    public H2ForeignKey(String name) {
        this.setName(name);
    }

    /**
     * H2 没有引用库的概念。
     *
     * @return 始终为 {@code null}
     */
    @Override
    public String getReferencedDatabase() {
        return null;
    }

    /**
     * H2 没有引用库的概念，设置操作不生效。
     *
     * @param referencedDatabase 引用库名称
     */
    @Override
    public void setReferencedDatabase(String referencedDatabase) {
        // H2 无引用库概念
    }

    /**
     * 是否无效。
     *
     * <p>H2 不校验引用库。</p>
     *
     * @return 结果
     */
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
}
