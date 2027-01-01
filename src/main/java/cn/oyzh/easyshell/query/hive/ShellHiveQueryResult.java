package cn.oyzh.easyshell.query.hive;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.hive.ShellHiveHelper;
import cn.oyzh.easyshell.hive.object.HiveColumn;
import cn.oyzh.easyshell.hive.object.HiveRecord;
import cn.oyzh.easyshell.util.hive.ShellHiveColumnUtil;
import cn.oyzh.easyshell.util.hive.ShellHiveDataUtil;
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
 * Hive 查询结果。
 * <p>
 * 字段信息来自 {@link ResultSetMetaData}；Hive JDBC 在 {@code SELECT *} 等场景返回带表限定的列标签
 * （如 {@code t.a}），这里统一清理为列名。Hive 默认（非 ACID 事务表）不支持行级 UPDATE/DELETE，
 * 查询结果按只读处理。
 *
 * @author oyzh
 * @since 2027-01-01
 */
public abstract class ShellHiveQueryResult extends DBExecuteResult<DBColumn, HiveRecord> {

    @Override
    public DBColumns<DBColumn> getColumns() {
        return (DBColumns<DBColumn>) super.getColumns();
    }

    @Override
    public List<HiveRecord> getRecords() {
        return (List<HiveRecord>) super.getRecords();
    }

    @Override
    public boolean isUpdatable() {
        return false;
    }

    @Override
    protected DBColumns<DBColumn> parseColumns(ResultSet resultSet) throws Exception {
        DBColumns<DBColumn> columns = new DBColumns<>();
        ResultSetMetaData metaData = resultSet.getMetaData();
        int count = metaData.getColumnCount();
        for (int index = 1; index <= count; index++) {
            HiveColumn column = new HiveColumn();
            String label = metaData.getColumnLabel(index);
            if (StringUtil.isBlank(label)) {
                label = metaData.getColumnName(index);
            }
            label = ShellHiveHelper.cleanColumnLabel(label);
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
            ShellHiveColumnUtil.applyType(column, ShellHiveColumnUtil.resolveType(typeName, jdbcType));
            int precision = this.safePrecision(metaData, index);
            int scale = this.safeScale(metaData, index);
            column.setTypeCode(String.valueOf(jdbcType));
            if (StringUtil.isNotBlank(typeName)) {
                String base = ShellHiveColumnUtil.normalizeType(typeName);
                if (ShellHiveColumnUtil.isComplexType(base)) {
                    column.setFullType(typeName.trim());
                    column.setSize(null);
                    column.setDigits(null);
                } else {
                    Integer size = ShellHiveColumnUtil.parseSize(typeName);
                    if (size == null && precision > 0
                            && !ShellHiveColumnUtil.isIntegerType(base)
                            && !ShellHiveColumnUtil.isBooleanType(base)) {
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
    protected HiveRecord createRecord(DBColumns<DBColumn> columns, boolean readonly) {
        return new HiveRecord(columns, true);
    }

    @Override
    protected Object normalizeValue(Connection connection, DBColumn column, Object value) {
        return ShellHiveDataUtil.valueStandardization(value);
    }
}
