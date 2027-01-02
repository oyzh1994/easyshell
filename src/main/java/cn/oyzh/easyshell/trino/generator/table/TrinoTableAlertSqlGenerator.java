package cn.oyzh.easyshell.trino.generator.table;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.trino.ShellTrinoHelper;
import cn.oyzh.easyshell.trino.generator.TrinoDdlUtil;
import cn.oyzh.easyshell.trino.object.TrinoColumn;
import cn.oyzh.easyshell.trino.object.TrinoTable;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.generator.DBTableAlertSqlGenerator;
import cn.oyzh.fx.db.param.DBTableAlertParam;

import java.util.List;

/**
 * Trino 修改表 SQL 生成器。
 * <p>
 * 改名使用 {@code ALTER TABLE ... RENAME TO}，新增列 {@code ADD COLUMN}，删除列 {@code DROP COLUMN}，
 * 改类型 {@code ALTER COLUMN ... SET DATA TYPE}，改列名 {@code RENAME COLUMN}，注释通过 {@code COMMENT ON}。
 * 各类 connector 是否支持列结构变更由服务端决定（memory connector 不支持列结构变更与 truncate）。
 *
 * @author oyzh
 * @since 2027-01-02
 */
public class TrinoTableAlertSqlGenerator extends DBTableAlertSqlGenerator {

    /**
     * 构造 TrinoTableAlertSqlGenerator 实例
     */
    public TrinoTableAlertSqlGenerator() {
        super(DBDialect.TRINO);
    }

    @Override
    protected void generateInner(DBTableAlertParam<?> param) {
        TrinoTable table = param.getTable() instanceof TrinoTable trinoTable ? trinoTable : null;
        String originalName = table == null ? param.tableName()
                : StringUtil.blankToDefault(table.originalName(), param.tableName());
        String newName = StringUtil.blankToDefault(param.tableName(), table == null ? null : table.getName());
        String inputDb = StringUtil.blankToDefault(param.getDbName(),
                StringUtil.blankToDefault(param.dbName(), table == null ? null : table.getDbName()));
        String catalog = StringUtil.blankToDefault(ShellTrinoHelper.catalogOf(inputDb), inputDb);
        String schema = StringUtil.blankToDefault(param.getSchema(),
                StringUtil.blankToDefault(table == null ? null : table.getSchema(), ShellTrinoHelper.schemaOf(inputDb)));
        List<? extends DBColumn> columns = param.getColumns();
        if ((columns == null || columns.isEmpty()) && table != null) {
            columns = table.getColumns();
        }
        TrinoTable original = table == null ? null : originalOf(table);
        List<TrinoColumn> originalColumns;
        if (table != null && table.getColumns() != null) {
            originalColumns = TrinoDdlUtil.snapshotColumns(table.getColumns());
        } else {
            originalColumns = TrinoDdlUtil.snapshotColumns(columns);
        }
        List<String> statements = TrinoDdlUtil.alterTableStatements(catalog, schema, originalName, newName,
                original, table, originalColumns, columns);
        StringBuilder builder = new StringBuilder();
        for (String statement : statements) {
            String sql = TrinoDdlUtil.stripSemicolon(statement);
            if (StringUtil.isBlank(sql)) {
                continue;
            }
            if (!builder.isEmpty()) {
                builder.append(";\n");
            }
            builder.append(sql);
        }
        if (!builder.isEmpty()) {
            builder.append(';');
        }
        this.sqlBuilder.append(builder);
    }

    /**
     * 从表对象的原始数据快照还原原始模型
     *
     * @param table 表对象
     * @return 原始模型
     */
    private static TrinoTable originalOf(TrinoTable table) {
        TrinoTable original = new TrinoTable();
        original.setName(StringUtil.blankToDefault(table.originalName(), table.getName()));
        original.setDbName(table.getDbName());
        original.setSchema(table.getSchema());
        original.setComment(table.originalComment());
        return original;
    }
}
