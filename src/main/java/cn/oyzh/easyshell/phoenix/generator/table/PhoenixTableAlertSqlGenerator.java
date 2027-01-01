package cn.oyzh.easyshell.phoenix.generator.table;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.phoenix.generator.PhoenixDdlUtil;
import cn.oyzh.easyshell.phoenix.object.PhoenixTable;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.generator.DBTableAlertSqlGenerator;
import cn.oyzh.fx.db.index.DBIndex;
import cn.oyzh.fx.db.param.DBTableAlertParam;

import java.util.ArrayList;
import java.util.List;

/**
 * Phoenix 修改表 SQL 生成器。
 * <p>
 * Phoenix 不支持修改列类型、默认值、主键或表选项，也不支持重命名表；因此只生成
 * {@code ALTER TABLE ... ADD col type[, col type...]} 与 {@code ALTER TABLE ... DROP COLUMN col}
 * 两类实际可执行的语句，其余变更直接给出明确的不支持提示。
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class PhoenixTableAlertSqlGenerator extends DBTableAlertSqlGenerator {

    /**
     * 构造 PhoenixTableAlertSqlGenerator 实例
     */
    public PhoenixTableAlertSqlGenerator() {
        super(DBDialect.PHOENIX);
    }

    @Override
    protected void generateInner(DBTableAlertParam<?> param) {
        String originalName = StringUtil.blankToDefault(param.getTable().originalName(), param.tableName());
        String tableName = StringUtil.blankToDefault(param.tableName(), param.getTable().getName());
        String schema = param.getSchema();
        if (!StringUtil.equals(originalName, tableName)) {
            throw new UnsupportedOperationException("Phoenix does not support renaming tables");
        }
        if (param.isExistPrimaryKey() || param.primaryKeyChanged()) {
            throw new UnsupportedOperationException("Phoenix does not support changing primary key after table creation");
        }
        if (param.getTable() instanceof PhoenixTable phoenixTable && phoenixTable.isTableOptionsChanged()) {
            throw new UnsupportedOperationException("Phoenix does not support altering table options after table creation");
        }
        List<DBColumn> added = new ArrayList<>();
        List<DBColumn> dropped = new ArrayList<>();
        if (param.getColumns() != null) {
            for (DBColumn column : param.getColumns()) {
                if (column == null) {
                    continue;
                }
                if (column.isDeleted()) {
                    if (column.isPrimaryKey()) {
                        throw new UnsupportedOperationException("Phoenix does not support dropping primary key columns");
                    }
                    dropped.add(column);
                    continue;
                }
                if (column.isCreated()) {
                    if (column.isPrimaryKey()) {
                        throw new UnsupportedOperationException("Phoenix does not support adding primary key columns to an existing table");
                    }
                    added.add(column);
                    continue;
                }
                if (column.isNameChanged() || column.isColumnChanged() || column.isPrimaryKeyChanged()) {
                    throw new UnsupportedOperationException("Phoenix does not support modifying existing column definitions");
                }
            }
        }
        if (!added.isEmpty() && !dropped.isEmpty()) {
            throw new UnsupportedOperationException("Phoenix does not support combining column additions and drops in one design change");
        }
        // Phoenix 索引独立维护：先删除被删除或修改的旧索引，字段变更后再创建新增或重建的索引
        List<String> dropIndexes = new ArrayList<>();
        List<String> createIndexes = new ArrayList<>();
        if (param.getIndexes() != null) {
            for (DBIndex index : param.getIndexes()) {
                if (index == null) {
                    continue;
                }
                boolean changed = !index.isCreated() && (index.isChanged() || index.isChangedDefinition());
                if (index.isDeleted() || changed) {
                    String indexName = StringUtil.blankToDefault(index.originalName(), index.getName());
                    if (StringUtil.isNotBlank(indexName)) {
                        dropIndexes.add("DROP INDEX " + PhoenixDdlUtil.quote(indexName)
                                + " ON " + PhoenixDdlUtil.qualified(schema, originalName));
                    }
                }
                if (!index.isDeleted() && (index.isCreated() || changed)) {
                    String indexSql = PhoenixDdlUtil.indexStatement(index, schema, tableName);
                    if (StringUtil.isNotBlank(indexSql)) {
                        createIndexes.add(PhoenixDdlUtil.stripSemicolon(indexSql));
                    }
                }
            }
        }
        List<String> statements = new ArrayList<>(dropIndexes);
        if (!added.isEmpty()) {
            List<String> definitions = new ArrayList<>();
            for (DBColumn column : added) {
                definitions.add(PhoenixDdlUtil.quote(column.getName()) + " " + PhoenixDdlUtil.ddlType(column));
            }
            statements.add("ALTER TABLE " + PhoenixDdlUtil.qualified(schema, originalName)
                    + " ADD " + String.join(", ", definitions));
        }
        for (DBColumn column : dropped) {
            String sourceName = StringUtil.blankToDefault(column.originalName(), column.getName());
            statements.add("ALTER TABLE " + PhoenixDdlUtil.qualified(schema, originalName)
                    + " DROP COLUMN " + PhoenixDdlUtil.quote(sourceName));
        }
        statements.addAll(createIndexes);
        this.sqlBuilder.append(String.join(";\n", statements));
        if (!statements.isEmpty()) {
            this.sqlBuilder.append(';');
        }
    }
}
