package cn.oyzh.easyshell.tdengine.generator.table;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.tdengine.generator.TdengineDdlUtil;
import cn.oyzh.easyshell.tdengine.object.TdengineColumn;
import cn.oyzh.easyshell.tdengine.object.TdengineTable;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.generator.DBTableAlertSqlGenerator;
import cn.oyzh.fx.db.index.DBIndex;
import cn.oyzh.fx.db.param.DBTableAlertParam;

import java.util.ArrayList;
import java.util.List;

/**
 * TDengine 修改表语句生成器。
 * <p>
 * 数据列通过 ALTER TABLE 增删改，标签列通过 ALTER STABLE ADD/DROP/MODIFY/RENAME TAG 维护，
 * 数据列与标签列互转通过 DROP + ADD 实现；超级表注释使用 ALTER STABLE；TDengine 不支持表重命名，
 * 列重命名仅普通表支持。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class TdengineTableAlertSqlGenerator extends DBTableAlertSqlGenerator {

    public TdengineTableAlertSqlGenerator() {
        super(DBDialect.TDENGINE);
    }

    @Override
    protected void generateInner(DBTableAlertParam<?> param) {
        String database = param.dbName();
        String originalName = StringUtil.blankToDefault(param.getTable().originalName(), param.tableName());
        String tableName = StringUtil.blankToDefault(param.tableName(), param.getTable().getName());
        String qualified = TdengineDdlUtil.qualified(database, originalName);
        TdengineTable table = param.getTable() instanceof TdengineTable value ? value : null;
        boolean stable = table != null && table.isStable();
        List<String> statements = new ArrayList<>();
        List<String> postStatements = new ArrayList<>();
        List<? extends DBColumn> columns = param.getColumns();
        if (columns != null) {
            for (DBColumn column : columns) {
                if (column == null) {
                    continue;
                }
                TdengineColumn tdengineColumn = column instanceof TdengineColumn value ? value : null;
                boolean tag = tdengineColumn != null && tdengineColumn.isTag();
                if (column.isDeleted()) {
                    if (tag) {
                        if (!stable) {
                            throw new IllegalArgumentException("TDengine tags are only supported by stable");
                        }
                        statements.add("ALTER STABLE " + qualified + " DROP TAG " + TdengineDdlUtil.quote(column.getName()));
                    } else {
                        statements.add("ALTER TABLE " + qualified + " DROP COLUMN " + TdengineDdlUtil.quote(column.getName()));
                    }
                    continue;
                }
                if (column.isCreated()) {
                    if (tag) {
                        if (!stable) {
                            throw new IllegalArgumentException("TDengine tags are only supported by stable");
                        }
                        statements.add("ALTER STABLE " + qualified + " ADD TAG " + TdengineDdlUtil.columnDefinition(column));
                    } else {
                        statements.add("ALTER TABLE " + qualified + " ADD COLUMN " + TdengineDdlUtil.columnDefinition(column));
                    }
                    continue;
                }
                boolean tagChanged = tdengineColumn != null && tdengineColumn.isTagChanged();
                if (column.isColumnChanged() || tagChanged) {
                    String originalColumn = StringUtil.blankToDefault(column.originalName(), column.getName());
                    if (tagChanged) {
                        if (!stable) {
                            throw new IllegalArgumentException("TDengine tags are only supported by stable");
                        }
                        if (tag) {
                            if (column.isPrimaryKey()) {
                                throw new IllegalArgumentException("TDengine timestamp column cannot be converted to tag");
                            }
                            if (countDataColumns(columns) < 2) {
                                throw new IllegalArgumentException("TDengine table requires at least one data column besides the timestamp column");
                            }
                            statements.add("ALTER STABLE " + qualified + " DROP COLUMN " + TdengineDdlUtil.quote(originalColumn));
                            statements.add("ALTER STABLE " + qualified + " ADD TAG " + TdengineDdlUtil.columnDefinition(column));
                        } else {
                            if (countTags(columns) < 1) {
                                throw new IllegalArgumentException("TDengine stable requires at least one tag column");
                            }
                            postStatements.add("ALTER STABLE " + qualified + " DROP TAG " + TdengineDdlUtil.quote(originalColumn));
                            postStatements.add("ALTER STABLE " + qualified + " ADD COLUMN " + TdengineDdlUtil.columnDefinition(column));
                        }
                        continue;
                    }
                    boolean rename = !StringUtil.equals(originalColumn, column.getName());
                    boolean typeChanged = column.isTypeChanged() || column.isSizeChanged() || column.isPrimaryKeyChanged();
                    if (rename) {
                        if (tag) {
                            if (!stable) {
                                throw new IllegalArgumentException("TDengine tags are only supported by stable");
                            }
                            statements.add("ALTER STABLE " + qualified + " RENAME TAG "
                                    + TdengineDdlUtil.quote(originalColumn) + " " + TdengineDdlUtil.quote(column.getName()));
                        } else {
                            if (table != null && !table.isNormal()) {
                                throw new IllegalArgumentException("TDengine column rename is only supported by normal table");
                            }
                            statements.add("ALTER TABLE " + qualified + " RENAME COLUMN "
                                    + TdengineDdlUtil.quote(originalColumn) + " " + TdengineDdlUtil.quote(column.getName()));
                        }
                    }
                    if (typeChanged) {
                        if (tag) {
                            if (!stable) {
                                throw new IllegalArgumentException("TDengine tags are only supported by stable");
                            }
                            statements.add("ALTER STABLE " + qualified + " MODIFY TAG "
                                    + TdengineDdlUtil.quote(column.getName()) + " " + TdengineDdlUtil.tagTypeDefinition(column));
                        } else {
                            statements.add("ALTER TABLE " + qualified + " MODIFY COLUMN "
                                    + TdengineDdlUtil.columnDefinition(column));
                        }
                    }
                }
            }
        }
        statements.addAll(postStatements);
        if (param.hasIndex() && param.getIndexes() != null) {
            TdengineDdlUtil.validateIndexes(table, param.getIndexes(), columns);
            for (DBIndex index : param.getIndexes()) {
                if (index == null) {
                    continue;
                }
                if (index.isDeleted()) {
                    String sql = TdengineDdlUtil.dropIndexDefinition(database, originalName, index.originalName());
                    if (StringUtil.isBlank(sql)) {
                        sql = TdengineDdlUtil.dropIndexDefinition(database, originalName, index.getName());
                    }
                    if (StringUtil.isNotBlank(sql)) {
                        statements.add(sql);
                    }
                } else if (index.isCreated() || index.isNameChanged() || index.isColumnsChanged()) {
                    TdengineDdlUtil.validateIndex(table, index, columns);
                    if (!index.isCreated()) {
                        String oldIndexName = StringUtil.blankToDefault(index.originalName(), index.getName());
                        String drop = TdengineDdlUtil.dropIndexDefinition(database, originalName, oldIndexName);
                        if (StringUtil.isNotBlank(drop)) {
                            statements.add(drop);
                        }
                    }
                    String add = TdengineDdlUtil.addIndexDefinition(database, originalName, index);
                    if (StringUtil.isNotBlank(add)) {
                        statements.add(add);
                    }
                }
            }
        }
        if (!StringUtil.equals(originalName, tableName)) {
            throw new IllegalArgumentException("TDengine does not support renaming tables");
        }
        if (table != null && table.isCommentChanged()) {
            statements.add(TdengineDdlUtil.commentDefinition(database, tableName, stable, table.getComment()));
        }
        StringBuilder script = new StringBuilder();
        for (String statement : statements) {
            if (StringUtil.isNotBlank(statement)) {
                script.append(TdengineDdlUtil.stripSemicolon(statement)).append(";\n");
            }
        }
        this.sqlBuilder.append(script.toString().trim());
    }

    /**
     * 统计最终状态的数据列数量（包含时间戳列）
     *
     * @param columns 字段列表
     * @return 数据列数量
     */
    private static int countDataColumns(List<? extends DBColumn> columns) {
        int count = 0;
        for (DBColumn column : columns) {
            if (column == null || column.isDeleted()) {
                continue;
            }
            if (column instanceof TdengineColumn tdengineColumn && tdengineColumn.isTag()) {
                continue;
            }
            count++;
        }
        return count;
    }

    /**
     * 统计最终状态的标签列数量
     *
     * @param columns 字段列表
     * @return 标签列数量
     */
    private static int countTags(List<? extends DBColumn> columns) {
        int count = 0;
        for (DBColumn column : columns) {
            if (column == null || column.isDeleted()) {
                continue;
            }
            if (column instanceof TdengineColumn tdengineColumn && tdengineColumn.isTag()) {
                count++;
            }
        }
        return count;
    }
}
