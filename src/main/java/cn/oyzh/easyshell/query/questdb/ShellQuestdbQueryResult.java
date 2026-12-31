package cn.oyzh.easyshell.query.questdb;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.questdb.ShellQuestdbHelper;
import cn.oyzh.easyshell.questdb.object.QuestdbRecord;
import cn.oyzh.easyshell.util.questdb.ShellQuestdbColumnUtil;
import cn.oyzh.easyshell.util.questdb.ShellQuestdbDataUtil;
import cn.oyzh.easyshell.util.questdb.ShellQuestdbViewUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.column.DBColumnBase;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.query.DBExecuteResult;
import cn.oyzh.fx.db.query.DBQuerySource;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.Statement;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.ZoneOffset;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * QuestDB 查询结果。
 * <p>
 * 字段信息全部来自 {@link ResultSetMetaData}。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public abstract class ShellQuestdbQueryResult extends DBExecuteResult<DBColumn, QuestdbRecord> {

    @Override
    public DBColumns<DBColumn> getColumns() {
        return (DBColumns<DBColumn>) super.getColumns();
    }

    @Override
    public List<QuestdbRecord> getRecords() {
        return (List<QuestdbRecord>) super.getRecords();
    }

    /**
     * 可写入的基础表名（单表查询为表名本身，简单单表查询视图为映射的基础表）
     */
    private String updatableTable;

    /**
     * 获取可写入的基础表名
     *
     * @return 基础表名，不可写入时为 null
     */
    public String getUpdatableTable() {
        return this.updatableTable;
    }

    @Override
    public boolean isUpdatable() {
        // QuestDB 无主键，记录页按全部原值条件更新，仅完整字段的单表/简单视图查询支持编辑
        return !this.readonly && this.isFullColumn()
                && StringUtil.isNotBlank(this.tableName())
                && StringUtil.isNotBlank(this.updatableTable);
    }

    @Override
    protected void enrichColumnMetadata(Connection connection, String schema, String tableName) throws Exception {
        if (connection == null || StringUtil.isBlank(tableName) || this.getColumns() == null) {
            return;
        }
        this.updatableTable = tableName;
        // 视图：简单单表查询视图写入映射回基础表，复杂查询视图保持只读
        try (Statement statement = connection.createStatement();
             ResultSet resultSet = statement.executeQuery("SELECT view_name, view_sql FROM views()")) {
            while (resultSet.next()) {
                String viewName = resultSet.getString("view_name");
                if (StringUtil.equalsIgnoreCase(viewName, tableName)) {
                    this.updatableTable = ShellQuestdbViewUtil.updatableTable(resultSet.getString("view_sql"));
                    break;
                }
            }
        } catch (Exception ex) {
            JulLog.debug("Load QuestDB query result view info failed: {}", ex.getMessage());
        }
        // pgjdbc 只返回 PostgreSQL 类型名，无法区分 BYTE/SHORT、STRING/SYMBOL/VARCHAR 等；
        // 查询来源为单表或视图时，用 table_columns 的真实 QuestDB 类型纠正查询结果字段类型
        String sql = "SELECT \"column\", \"type\" FROM table_columns('"
                + ShellQuestdbHelper.escapeLiteral(tableName) + "')";
        Map<String, String> sourceTypes = new HashMap<>();
        try (Statement statement = connection.createStatement();
             ResultSet resultSet = statement.executeQuery(sql)) {
            while (resultSet.next()) {
                sourceTypes.put(resultSet.getString("column"), resultSet.getString("type"));
            }
        } catch (Exception ex) {
            JulLog.debug("Load QuestDB query result column types failed: {}", ex.getMessage());
            return;
        }
        for (DBColumn column : this.getColumns()) {
            String sourceType = sourceTypes.entrySet().stream()
                    .filter(entry -> StringUtil.equalsIgnoreCase(entry.getKey(), column.getName()))
                    .map(Map.Entry::getValue)
                    .findFirst().orElse(null);
            if (StringUtil.isBlank(sourceType)) {
                continue;
            }
            column.setType(ShellQuestdbColumnUtil.normalizeType(sourceType));
            if ("DECIMAL".equals(column.getType())) {
                column.setSize(ShellQuestdbColumnUtil.parseSize(sourceType));
                column.setDigits(ShellQuestdbColumnUtil.parseDigits(sourceType));
            } else if ("VARCHAR".equals(column.getType()) || "STRING".equals(column.getType())) {
                column.setSize(ShellQuestdbColumnUtil.parseSize(sourceType));
            } else {
                column.setSize(null);
                column.setDigits(0);
            }
        }
    }

    @Override
    protected DBColumns<DBColumn> parseColumns(ResultSet resultSet) throws Exception {
        DBColumns<DBColumn> columns = new DBColumns<>();
        ResultSetMetaData metaData = resultSet.getMetaData();
        for (int index = 1; index <= metaData.getColumnCount(); index++) {
            DBColumnBase column = new DBColumnBase(DBDialect.QUESTDB);
            String label = metaData.getColumnLabel(index);
            if (StringUtil.isBlank(label)) {
                label = metaData.getColumnName(index);
            }
            String typeName = metaData.getColumnTypeName(index);
            int jdbcType = metaData.getColumnType(index);
            column.setName(label);
            String type;
            if (StringUtil.isBlank(typeName)) {
                type = ShellQuestdbColumnUtil.normalizeJdbcType(jdbcType);
            } else {
                type = ShellQuestdbColumnUtil.normalizePgTypeName(typeName, jdbcType);
            }
            column.setType(type);
            column.setTypeCode(String.valueOf(jdbcType));
            Integer size = ShellQuestdbColumnUtil.parseSize(typeName);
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
        String catalog = metaData.getCatalogName(1);
        String tableName = metaData.getTableName(1);
        return new DBQuerySource(StringUtil.isBlank(catalog) ? null : catalog,
                StringUtil.isBlank(tableName) ? null : tableName);
    }

    @Override
    protected QuestdbRecord createRecord(DBColumns<DBColumn> columns, boolean readonly) {
        return new QuestdbRecord(columns, readonly);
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
            // MySQL 等以 catalog 为库维度的驱动：结果来源里拿到的是 catalog，
            // DBExecuteResult 会把它当作 schema 传入，因此这里按 catalog 再试一次
            found = this.markPrimaryKeys(metaData, schema, null, tableName);
        }
        if (found == 0 && StringUtil.isNotBlank(schema) && !StringUtil.equals(schema, catalog)) {
            found = this.markPrimaryKeys(metaData, null, schema, tableName);
        }
        if (found == 0 && StringUtil.isNotBlank(catalog) && StringUtil.isNotBlank(schema)) {
            found = this.markPrimaryKeys(metaData, catalog, schema, tableName);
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
    protected Object normalizeValue(Connection connection, DBColumn column, Object value) {
        Object standardized = ShellQuestdbDataUtil.valueStandardization(value);
        if (standardized instanceof Timestamp timestamp
                && column != null && ShellQuestdbColumnUtil.isDateTimeType(column.getType())) {
            // 与记录页一致：QuestDB 的 TIMESTAMP 为 UTC 时间，pgjdbc 以无时区的原始字段返回；
            // 按 UTC 字段还原为真实时刻，避免查询结果按原值条件更新时带本地时区偏移而匹配不到行
            standardized = Timestamp.from(timestamp.toLocalDateTime().toInstant(ZoneOffset.UTC));
        }
        return standardized;
    }
}
