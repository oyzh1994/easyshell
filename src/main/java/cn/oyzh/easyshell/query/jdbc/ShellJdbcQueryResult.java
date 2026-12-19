package cn.oyzh.easyshell.query.jdbc;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.jdbc.object.JdbcColumn;
import cn.oyzh.easyshell.jdbc.object.JdbcRecord;
import cn.oyzh.easyshell.util.jdbc.ShellJdbcColumnUtil;
import cn.oyzh.easyshell.util.jdbc.ShellJdbcDataUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.query.DBExecuteResult;
import cn.oyzh.fx.db.query.DBQuerySource;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * 通用 JDBC 查询结果。
 * <p>
 * 字段信息全部来自 {@link ResultSetMetaData}，不依赖任何方言元数据表。
 *
 * @author oyzh
 * @since 2026-12-15
 */
public abstract class ShellJdbcQueryResult extends DBExecuteResult<DBColumn, JdbcRecord> {

    @Override
    public DBColumns<DBColumn> getColumns() {
        return (DBColumns<DBColumn>) super.getColumns();
    }

    @Override
    public List<JdbcRecord> getRecords() {
        return (List<JdbcRecord>) super.getRecords();
    }

    @Override
    protected DBColumns<DBColumn> parseColumns(ResultSet resultSet) throws Exception {
        DBColumns<DBColumn> columns = new DBColumns<>();
        ResultSetMetaData metaData = resultSet.getMetaData();
        for (int index = 1; index <= metaData.getColumnCount(); index++) {
            int jdbcType = metaData.getColumnType(index);
            JdbcColumn column = new JdbcColumn();
            String label = metaData.getColumnLabel(index);
            if (StringUtil.isBlank(label)) {
                label = metaData.getColumnName(index);
            }
            String typeName = metaData.getColumnTypeName(index);
            column.setName(label);
            if (StringUtil.isBlank(typeName)) {
                typeName = ShellJdbcColumnUtil.normalizeJdbcType(jdbcType);
            }
            column.setType(ShellJdbcColumnUtil.normalizeType(typeName));
            column.setJdbcType(jdbcType);
            Integer size = ShellJdbcColumnUtil.parseSize(typeName);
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
            column.setTableName(metaData.getTableName(index));
            column.setSchema(metaData.getSchemaName(index));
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
        String catalog = metaData.getCatalogName(1);
        String tableName = metaData.getTableName(1);
        // PostgreSQL/Kingbase/openGauss 的 ResultSetMetaData 不返回 schema/catalog，
        // 需从 SQL 解析显式模式；解析不到时由 currentSchema 回落到连接当前模式
        DBQuerySource parsed = DBQuerySource.parse(this.content, null);
        if (StringUtil.isBlank(schema) && parsed != null && StringUtil.isNotBlank(parsed.schema())) {
            schema = parsed.schema();
        }
        if (StringUtil.isBlank(schema) && StringUtil.isBlank(tableName) && StringUtil.isNotBlank(catalog)) {
            schema = catalog;
        }
        if (StringUtil.isBlank(tableName) && parsed != null) {
            tableName = parsed.name();
        }
        return new DBQuerySource(StringUtil.isBlank(schema) ? null : schema,
                StringUtil.isBlank(tableName) ? null : tableName);
    }

    /**
     * 只回填模式与表名，不把模式镜像进库名。
     * <p>
     * 基类默认用同一个「模式」同时补 dbName 与 schema；PostgreSQL 系驱动的结果元数据
     * 不返回 catalog，会把模式名误当成库名，保存记录时按错误库名建立连接。
     */
    @Override
    public void fillColumnSource(String schema, String tableName) {
        if (this.columns == null) {
            return;
        }
        for (DBColumn column : this.getColumns()) {
            if (StringUtil.isNotBlank(schema) && StringUtil.isBlank(column.getSchema())) {
                column.setSchema(schema);
            }
            if (StringUtil.isNotBlank(tableName) && StringUtil.isBlank(column.getTableName())) {
                column.setTableName(tableName);
            }
        }
    }

    @Override
    protected void enrichColumnMetadata(Connection connection, String schema,
                                        String tableName) throws Exception {
        // 结果集元数据未返回 catalog 时，库名取实际连接的 catalog
        String catalog = null;
        if (connection != null) {
            try {
                catalog = connection.getCatalog();
            } catch (Exception ignored) {
            }
        }
        if (StringUtil.isNotBlank(catalog)) {
            for (DBColumn column : this.getColumns()) {
                if (StringUtil.isBlank(column.getDbName())) {
                    column.setDbName(catalog);
                }
            }
        }
        this.markGeneratedColumns(connection, catalog, schema, tableName);
    }

    /**
     * 按标准 JDBC 元数据标记结果字段中的生成列。
     * <p>
     * {@link ResultSetMetaData} 不区分普通列与生成列；查询结果页编辑数据时若未标记，
     * 新增会把生成列值写入 INSERT、修改会尝试 SET 生成列，PostgreSQL 等数据库会报
     * {@code cannot insert a non-DEFAULT value into column ... is a generated column}。
     * 这里通过 {@link DatabaseMetaData#getColumns} 的 {@code IS_GENERATEDCOLUMN} 标记生成列，
     * 使记录属性和 DML 自动跳过这些字段。
     *
     * @param connection 当前连接
     * @param catalog    库名
     * @param schema     模式名
     * @param tableName  表名
     */
    private void markGeneratedColumns(Connection connection, String catalog,
                                      String schema, String tableName) {
        if (connection == null || this.columns == null || StringUtil.isBlank(tableName)) {
            return;
        }
        Map<String, Boolean> generated = this.readGeneratedColumns(connection, catalog, schema, tableName);
        if (generated.isEmpty()) {
            return;
        }
        for (DBColumn column : this.getColumns()) {
            // 联合查询时只处理来源表匹配的字段
            if (StringUtil.isNotBlank(column.getTableName())
                    && !StringUtil.equalsIgnoreCase(column.getTableName(), tableName)) {
                continue;
            }
            if (Boolean.TRUE.equals(generated.get(column.getName()))) {
                column.setGenerated(true);
            }
        }
    }

    /**
     * 读取来源表的生成列标记。
     *
     * @param connection 当前连接
     * @param catalog    库名
     * @param schema     模式名
     * @param tableName  表名
     * @return 字段名到是否生成列的映射，无法读取时返回空映射
     */
    private Map<String, Boolean> readGeneratedColumns(Connection connection, String catalog,
                                                      String schema, String tableName) {
        Map<String, Boolean> result = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        DatabaseMetaData metaData;
        try {
            metaData = connection.getMetaData();
        } catch (Exception ex) {
            return result;
        }
        List<String[]> scopes = new ArrayList<>();
        if (StringUtil.isNotBlank(schema)) {
            scopes.add(new String[]{catalog, schema});
        }
        if (StringUtil.isNotBlank(catalog)) {
            scopes.add(new String[]{catalog, null});
        }
        if (StringUtil.isNotBlank(schema)) {
            scopes.add(new String[]{null, schema});
        }
        scopes.add(new String[]{null, null});
        for (String[] scope : scopes) {
            try (ResultSet resultSet = metaData.getColumns(scope[0], scope[1], tableName, "%")) {
                boolean supported = false;
                while (resultSet.next()) {
                    if (!supported) {
                        supported = hasColumn(resultSet, "IS_GENERATEDCOLUMN");
                        if (!supported) {
                            break;
                        }
                    }
                    String rowTable = getString(resultSet, "TABLE_NAME");
                    if (StringUtil.isNotBlank(rowTable)
                            && !StringUtil.equalsIgnoreCase(rowTable, tableName)) {
                        continue;
                    }
                    String rowSchema = getString(resultSet, "TABLE_SCHEM");
                    if (StringUtil.isNotBlank(schema) && StringUtil.isNotBlank(rowSchema)
                            && !StringUtil.equalsIgnoreCase(rowSchema, schema)) {
                        continue;
                    }
                    String name = getString(resultSet, "COLUMN_NAME");
                    if (StringUtil.isBlank(name)) {
                        continue;
                    }
                    String flag = getString(resultSet, "IS_GENERATEDCOLUMN");
                    result.put(name, "YES".equalsIgnoreCase(flag));
                }
            } catch (Exception ignored) {
            }
            if (!result.isEmpty()) {
                return result;
            }
        }
        return result;
    }

    /**
     * 读取可空字符串列
     *
     * @param resultSet 结果集
     * @param column    列名
     * @return 值
     */
    private static String getString(ResultSet resultSet, String column) {
        try {
            return resultSet.getString(column);
        } catch (Exception ignored) {
            return null;
        }
    }

    /**
     * 判断结果集是否包含指定列标签。
     *
     * @param resultSet 结果集
     * @param label     列标签
     * @return 包含返回 {@code true}
     */
    private static boolean hasColumn(ResultSet resultSet, String label) {
        try {
            ResultSetMetaData metaData = resultSet.getMetaData();
            for (int index = 1; index <= metaData.getColumnCount(); index++) {
                String columnLabel = metaData.getColumnLabel(index);
                if (StringUtil.isBlank(columnLabel)) {
                    columnLabel = metaData.getColumnName(index);
                }
                if (StringUtil.equalsIgnoreCase(columnLabel, label)) {
                    return true;
                }
            }
        } catch (Exception ignored) {
        }
        return false;
    }

    @Override
    protected String currentSchema(Connection connection) {
        String schema = super.currentSchema(connection);
        if (StringUtil.isBlank(schema) && connection != null) {
            try {
                schema = connection.getCatalog();
            } catch (Exception ignored) {
            }
        }
        return StringUtil.isBlank(schema) ? null : schema;
    }

    @Override
    protected JdbcRecord createRecord(DBColumns<DBColumn> columns, boolean readonly) {
        return new JdbcRecord(columns, readonly);
    }

    /**
     * 初始化主键字段。
     * <p>
     * 优先按来源 schema 查询（同名表不同模式时避免误标），未命中再依次回退
     * catalog、catalog 当 schema（MySQL 等）、schema 作为 catalog 等组合。
     */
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
        int found = 0;
        if (StringUtil.isNotBlank(schema)) {
            found = this.markPrimaryKeys(metaData, catalog, schema, tableName);
            if (found == 0) {
                found = this.markPrimaryKeys(metaData, null, schema, tableName);
            }
            if (found == 0 && !StringUtil.equalsIgnoreCase(schema, catalog)) {
                // MySQL 等以 catalog 为库维度的驱动：schema 入参实际可能是 catalog
                found = this.markPrimaryKeys(metaData, schema, null, tableName);
            }
        }
        if (found == 0) {
            found = this.markPrimaryKeys(metaData, catalog, null, tableName);
        }
        return found > 0;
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
    protected Object normalizeValue(java.sql.Connection connection, DBColumn column, Object value) {
        return ShellJdbcDataUtil.valueStandardization(value);
    }
}
