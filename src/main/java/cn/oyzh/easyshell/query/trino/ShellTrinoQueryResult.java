package cn.oyzh.easyshell.query.trino;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.trino.ShellTrinoHelper;
import cn.oyzh.easyshell.trino.object.TrinoColumn;
import cn.oyzh.easyshell.trino.object.TrinoRecord;
import cn.oyzh.easyshell.trino.object.TrinoViewUpdateMapping;
import cn.oyzh.easyshell.util.trino.ShellTrinoColumnUtil;
import cn.oyzh.easyshell.util.trino.ShellTrinoDataUtil;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.query.DBExecuteResult;
import cn.oyzh.fx.db.query.DBQuerySource;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.Types;
import java.util.List;

/**
 * Trino 查询结果。
 * <p>
 * 字段信息来自 {@link ResultSetMetaData}；Trino JDBC 在 {@code SELECT *} 等场景返回带表限定的列标签
 * （如 {@code t.a}），这里统一清理为列名。Trino 默认（非 ACID 事务表）不支持行级 UPDATE/DELETE，
 * 查询结果已有记录按只读处理；完整字段的单表或简单单表投影视图查询支持追加记录。
 *
 * @author oyzh
 * @since 2027-01-01
 */
public abstract class ShellTrinoQueryResult extends DBExecuteResult<DBColumn, TrinoRecord> {

    /**
     * 可写入的目标表名（单表为表名本身，简单视图为映射的基表）
     */
    private String updatableTable;

    /**
     * 视图查询结果到基表的写入映射
     */
    private TrinoViewUpdateMapping updateMapping;

    @Override
    public DBColumns<DBColumn> getColumns() {
        return (DBColumns<DBColumn>) super.getColumns();
    }

    @Override
    public List<TrinoRecord> getRecords() {
        return (List<TrinoRecord>) super.getRecords();
    }

    /**
     * 获取可写入的目标表名
     *
     * @return 目标表名，不可追加时为 null
     */
    public String getUpdatableTable() {
        return this.updatableTable;
    }

    /**
     * 获取视图查询结果到基表的写入映射
     *
     * @return 写入映射，非视图或不可写入时为 null
     */
    public TrinoViewUpdateMapping getUpdateMapping() {
        return this.updateMapping;
    }

    /**
     * 设置查询结果的可写入目标
     *
     * @param tableName 目标表名
     * @param mapping   视图写入映射，单表查询为 null
     */
    public void setUpdatableTarget(String tableName, TrinoViewUpdateMapping mapping) {
        this.updatableTable = tableName;
        this.updateMapping = mapping;
    }

    @Override
    public boolean isUpdatable() {
        // Trino 非 ACID 表 append-only：仅完整字段的单表/简单视图查询支持追加记录，已有记录仍只读
        return !this.readonly && this.isFullColumn()
                && StringUtil.isNotBlank(this.tableName())
                && StringUtil.isNotBlank(this.updatableTable);
    }

    @Override
    protected DBColumns<DBColumn> parseColumns(ResultSet resultSet) throws Exception {
        DBColumns<DBColumn> columns = new DBColumns<>();
        ResultSetMetaData metaData = resultSet.getMetaData();
        int count = metaData.getColumnCount();
        for (int index = 1; index <= count; index++) {
            TrinoColumn column = new TrinoColumn();
            String label = metaData.getColumnLabel(index);
            if (StringUtil.isBlank(label)) {
                label = metaData.getColumnName(index);
            }
            label = ShellTrinoHelper.cleanColumnLabel(label);
            column.setName(label);
            String typeName = null;
            int jdbcType = Types.OTHER;
            try {
                typeName = metaData.getColumnTypeName(index);
            } catch (Exception ignored) {
            }
            try {
                jdbcType = metaData.getColumnType(index);
            } catch (Exception ignored) {
            }
            String schemaName = this.safeSchemaName(metaData, index);
            String tableName = this.safeTableName(metaData, index);
            ShellTrinoColumnUtil.applyType(column, ShellTrinoColumnUtil.resolveType(typeName, jdbcType));
            int precision = this.safePrecision(metaData, index);
            int scale = this.safeScale(metaData, index);
            column.setTypeCode(String.valueOf(jdbcType));
            if (StringUtil.isNotBlank(typeName)) {
                String base = ShellTrinoColumnUtil.normalizeType(typeName);
                if (ShellTrinoColumnUtil.isComplexType(base)) {
                    column.setFullType(typeName.trim());
                    column.setSize(null);
                    column.setDigits(null);
                } else {
                    Integer size = ShellTrinoColumnUtil.parseSize(typeName);
                    if (size == null && precision > 0
                            && !ShellTrinoColumnUtil.isIntegerType(base)
                            && !ShellTrinoColumnUtil.isBooleanType(base)) {
                        size = precision;
                    }
                    if ("DECIMAL".equals(base)) {
                        if (size == null && precision > 0) {
                            size = precision;
                        }
                        column.setSize(size);
                        if (scale >= 0) {
                            column.setDigits(scale);
                        }
                    } else if ("VARCHAR".equals(base) || "CHAR".equals(base)) {
                        column.setSize(size);
                    }
                }
            }
            column.setPosition(index);
            column.setDbName(schemaName);
            if (StringUtil.isNotBlank(tableName)) {
                column.setTableName(tableName);
            }
            column.setSchema(schemaName);
            try {
                column.setNullable(metaData.isNullable(index) != ResultSetMetaData.columnNoNulls);
            } catch (Exception ignored) {
            }
            columns.add(column);
        }
        return columns;
    }

    private String safeSchemaName(ResultSetMetaData metaData, int index) {
        try {
            String schemaName = metaData.getSchemaName(index);
            if (StringUtil.isBlank(schemaName)) {
                schemaName = metaData.getCatalogName(index);
            }
            return StringUtil.blankToDefault(schemaName, null);
        } catch (Exception ex) {
            return null;
        }
    }

    private String safeTableName(ResultSetMetaData metaData, int index) {
        try {
            return StringUtil.blankToDefault(metaData.getTableName(index), null);
        } catch (Exception ex) {
            return null;
        }
    }

    private int safePrecision(ResultSetMetaData metaData, int index) {
        try {
            return metaData.getPrecision(index);
        } catch (Exception ex) {
            return 0;
        }
    }

    private int safeScale(ResultSetMetaData metaData, int index) {
        try {
            return metaData.getScale(index);
        } catch (Exception ex) {
            return -1;
        }
    }

    @Override
    protected DBQuerySource readSource(ResultSetMetaData metaData) throws Exception {
        int count;
        try {
            count = metaData.getColumnCount();
        } catch (Exception ex) {
            count = 0;
        }
        if (count == 0) {
            return new DBQuerySource(null, null);
        }
        return new DBQuerySource(this.safeSchemaName(metaData, 1), this.safeTableName(metaData, 1));
    }

    @Override
    protected TrinoRecord createRecord(DBColumns<DBColumn> columns, boolean readonly) {
        return new TrinoRecord(columns, true);
    }

    @Override
    protected Object normalizeValue(Connection connection, DBColumn column, Object value) {
        return ShellTrinoDataUtil.valueStandardization(value);
    }
}
