package cn.oyzh.easyshell.query.phoenix;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.phoenix.object.PhoenixRecord;
import cn.oyzh.easyshell.util.phoenix.ShellPhoenixColumnUtil;
import cn.oyzh.easyshell.util.phoenix.ShellPhoenixDataUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.column.DBColumnBase;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.query.DBExecuteResult;
import cn.oyzh.fx.db.query.DBQuerySource;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.Types;
import java.util.List;

/**
 * Phoenix 查询结果。
 * <p>
 * 字段信息全部来自 {@link ResultSetMetaData}。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public abstract class ShellPhoenixQueryResult extends DBExecuteResult<DBColumn, PhoenixRecord> {

    @Override
    public DBColumns<DBColumn> getColumns() {
        return (DBColumns<DBColumn>) super.getColumns();
    }

    @Override
    public List<PhoenixRecord> getRecords() {
        return (List<PhoenixRecord>) super.getRecords();
    }

    @Override
    protected DBColumns<DBColumn> parseColumns(ResultSet resultSet) throws Exception {
        DBColumns<DBColumn> columns = new DBColumns<>();
        ResultSetMetaData metaData = resultSet.getMetaData();
        for (int index = 1; index <= metaData.getColumnCount(); index++) {
            DBColumnBase column = new DBColumnBase(DBDialect.PHOENIX);
            String label = metaData.getColumnLabel(index);
            if (StringUtil.isBlank(label)) {
                label = metaData.getColumnName(index);
            }
            String typeName = metaData.getColumnTypeName(index);
            int jdbcType = metaData.getColumnType(index);
            column.setName(label);
            if (StringUtil.isBlank(typeName)) {
                typeName = ShellPhoenixColumnUtil.normalizeJdbcType(jdbcType);
            }
            column.setType(ShellPhoenixColumnUtil.normalizeDriverType(typeName));
            column.setTypeCode(String.valueOf(jdbcType));
            Integer size = ShellPhoenixColumnUtil.parseSize(typeName);
            if (size == null && metaData.getPrecision(index) > 0) {
                size = metaData.getPrecision(index);
            }
            column.setSize(size);
            int scale = metaData.getScale(index);
            if (scale > 0) {
                column.setDigits(scale);
            }
            column.setPosition(index);
            column.setDbName(metaData.getCatalogName(index));
            // Phoenix Thin 驱动的 ResultSetMetaData#getTableName 会返回 "SCHEMA.TABLE" 形式，
            // 需拆分为模式与表名，否则记录编辑时会被再次拼上模式导致 "SCHEMA"."SCHEMA.TABLE"
            String schemaName = metaData.getSchemaName(index);
            String tableName = metaData.getTableName(index);
            if (StringUtil.isNotBlank(tableName)) {
                int dot = tableName.indexOf('.');
                while (dot >= 0) {
                    if (StringUtil.isBlank(schemaName)) {
                        schemaName = unquoteIdentifier(tableName.substring(0, dot));
                    }
                    tableName = tableName.substring(dot + 1);
                    dot = tableName.indexOf('.');
                }
                tableName = unquoteIdentifier(tableName);
            }
            if (StringUtil.isNotBlank(schemaName)) {
                schemaName = unquoteIdentifier(schemaName);
            }
            column.setTableName(tableName);
            column.setSchema(schemaName);
            column.setNullable(metaData.isNullable(index) != ResultSetMetaData.columnNoNulls);
            column.setAutoIncrement(metaData.isAutoIncrement(index));
            if (jdbcType == Types.BLOB || jdbcType == Types.BINARY || jdbcType == Types.VARBINARY
                    || jdbcType == Types.LONGVARBINARY) {
                column.setSize(size);
            }
            columns.add(column);
        }
        return columns;
    }

    @Override
    protected DBQuerySource readSource(ResultSetMetaData metaData) throws Exception {
        if (metaData.getColumnCount() == 0) {
            return new DBQuerySource(null, null);
        }
        String schema = metaData.getSchemaName(1);
        String tableName = metaData.getTableName(1);
        if (StringUtil.isBlank(tableName)) {
            String catalog = metaData.getCatalogName(1);
            return new DBQuerySource(StringUtil.isBlank(catalog) ? null : catalog, null);
        }
        // Phoenix Thin 驱动的 ResultSetMetaData#getTableName 会返回 "SCHEMA.TABLE" 形式
        int dot = tableName.indexOf('.');
        while (dot >= 0) {
            if (StringUtil.isBlank(schema)) {
                schema = unquoteIdentifier(tableName.substring(0, dot));
            }
            tableName = tableName.substring(dot + 1);
            dot = tableName.indexOf('.');
        }
        tableName = unquoteIdentifier(tableName);
        if (StringUtil.isBlank(schema)) {
            schema = metaData.getCatalogName(1);
        }
        return new DBQuerySource(StringUtil.isBlank(schema) ? null : unquoteIdentifier(schema), tableName);
    }

    private static String unquoteIdentifier(String value) {
        if (value == null) {
            return null;
        }
        String text = value.trim();
        if (text.length() >= 2
                && ((text.startsWith("\"") && text.endsWith("\""))
                || (text.startsWith("`") && text.endsWith("`")))) {
            return text.substring(1, text.length() - 1).replace("\"\"", "\"");
        }
        return text;
    }

    @Override
    protected PhoenixRecord createRecord(DBColumns<DBColumn> columns, boolean readonly) {
        return new PhoenixRecord(columns, readonly);
    }

    @Override
    protected boolean initPrimaryKeys(Connection connection, String schema, String tableName) throws Exception {
        if (connection == null || StringUtil.isBlank(tableName)) {
            return false;
        }
        DatabaseMetaData metaData = connection.getMetaData();
        String catalog = null;
        try {
            catalog = connection.getCatalog();
        } catch (Exception ignored) {
        }
        int found = this.markPrimaryKeys(metaData, catalog, null, tableName);
        if (found == 0 && StringUtil.isNotBlank(schema) && !StringUtil.equals(schema, catalog)) {
            // 部分驱动以 catalog 为库维度：结果来源里拿到的是 catalog，
            // DBExecuteResult 会把它当作 schema 传入，因此这里按 catalog 再试一次
            found = this.markPrimaryKeys(metaData, schema, null, tableName);
        }
        if (found == 0 && StringUtil.isNotBlank(schema) && !StringUtil.equals(schema, catalog)) {
            found = this.markPrimaryKeys(metaData, null, schema, tableName);
        }
        if (found == 0 && StringUtil.isNotBlank(catalog) && StringUtil.isNotBlank(schema)) {
            found = this.markPrimaryKeys(metaData, catalog, schema, tableName);
        }
        if (found == 0 && StringUtil.isNotBlank(schema)) {
            // Phoenix Query Server 的 DatabaseMetaData#getPrimaryKeys 返回空，
            // 改从 SYSTEM.CATALOG 的 KEY_SEQ 读取主键列。
            found = this.markPrimaryKeysFromCatalog(connection, schema, tableName);
        }
        return found > 0;
    }

    /**
     * 从 Phoenix 系统目录读取主键字段
     *
     * @param connection 连接
     * @param schema     模式
     * @param tableName  表名称
     * @return 命中数量
     */
    private int markPrimaryKeysFromCatalog(Connection connection, String schema, String tableName) {
        int found = 0;
        String sql = "SELECT COLUMN_NAME FROM SYSTEM.CATALOG WHERE TABLE_SCHEM = ? AND TABLE_NAME = ? "
                + "AND COLUMN_NAME IS NOT NULL AND KEY_SEQ IS NOT NULL ORDER BY KEY_SEQ";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, schema);
            statement.setString(2, tableName);
            try (ResultSet keys = statement.executeQuery()) {
                while (keys.next()) {
                    String columnName = keys.getString(1);
                    DBColumn column = this.getColumns() == null ? null : this.getColumns().column(columnName);
                    if (column != null) {
                        column.setPrimaryKey(true);
                        found++;
                    }
                }
            }
        } catch (Exception ignored) {
        }
        return found;
    }

    /**
     * 按指定 catalog/schema 查询并标记主键字段
     *
     * @param metaData  元数据
     * @param catalog   catalog
     * @param schema    schema
     * @param tableName 表名称
     * @return 命中数量
     */
    private int markPrimaryKeys(DatabaseMetaData metaData, String catalog, String schema, String tableName) {
        int found = 0;
        try (ResultSet keys = metaData.getPrimaryKeys(catalog, schema, tableName)) {
            while (keys.next()) {
                String columnName = keys.getString("COLUMN_NAME");
                DBColumn column = this.getColumns() == null ? null : this.getColumns().column(columnName);
                if (column != null) {
                    column.setPrimaryKey(true);
                    found++;
                }
            }
        } catch (Exception ignored) {
        }
        return found;
    }

    @Override
    protected Object normalizeValue(Connection connection, DBColumn column, Object value) {
        return ShellPhoenixDataUtil.valueStandardization(value);
    }
}
