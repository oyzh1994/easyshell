package cn.oyzh.easyshell.query.db2;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db2.ShellDb2Helper;
import cn.oyzh.easyshell.db2.column.Db2Column;
import cn.oyzh.easyshell.db2.record.Db2Record;
import cn.oyzh.easyshell.util.db2.Db2ComplexValueUtil;
import cn.oyzh.easyshell.util.db2.ShellDb2DataUtil;
import cn.oyzh.fx.db.util.DBDataUtil;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Db2执行结果
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class ShellDb2ExecuteResult extends ShellDb2QueryResult {

    private static final Pattern FROM_SOURCE = Pattern.compile(
            "\\bFROM\\s+((?:\"[^\"]+\"|[A-Za-z][A-Za-z0-9_$#]*)(?:\\s*\\.\\s*(?:\"[^\"]+\"|[A-Za-z][A-Za-z0-9_$#]*))?)",
            Pattern.CASE_INSENSITIVE);

    /**
     * 是否全字段
     */
    private boolean fullColumn;

    @Override
    public void parseResult(ResultSet resultSet, Connection connection, boolean readonly) throws Exception {
        // 获取列数
        this.records = new ArrayList<>();
        this.columns = ShellDb2Helper.parseColumns(resultSet);
        ResultSetMetaData resultSetMetaData = resultSet.getMetaData();
        String schema = resultSetMetaData.getSchemaName(1);
        String tableName = resultSetMetaData.getTableName(1);
        List<Object[]> rows = new ArrayList<>();
        while (resultSet.next()) {
            int colIndex = 1;
            Object[] row = new Object[this.columns.size()];
            for (Db2Column dbColumn : this.columns) {
                Object data;
                if (dbColumn.isObjectType() || dbColumn.isCollectionType()) {
                    data = resultSet.getObject(colIndex++);
                } else {
                    data = ShellDb2DataUtil.materialize(resultSet, dbColumn);
                    colIndex++;
                }
                row[colIndex - 2] = data;
            }
            rows.add(row);
        }
        // Db2 JDBC只允许同一连接同时存在一个活动结果流。
        // 结果集读完后再查询当前schema和主键，避免ORA-17027。
        if (tableName == null || tableName.isBlank()) {
            SourceName sourceName = this.resolveSourceName(this.content, null);
            if (sourceName != null) {
                tableName = sourceName.name();
                if (schema == null || schema.isBlank()) {
                    schema = sourceName.schema();
                    if (schema == null || schema.isBlank()) {
                        schema = this.currentSchema(connection);
                    }
                }
            }
        }
        this.fillColumnSource(schema, tableName);
        this.enrichColumnMetadata(connection, schema, tableName);
        this.initPrimaryKeys(connection, schema, tableName);
        for (Object[] row : rows) {
            Db2Record record = new Db2Record(this.columns, readonly);
            for (int i = 0; i < this.columns.size(); i++) {
                Db2Column column = this.columns.get(i);
                record.putValue(column, this.normalizeValue(connection, column, row[i]));
            }
            this.records.add(record);
        }
    }

    private Object normalizeValue(Connection connection, Db2Column column, Object data) throws SQLException {
        if (column.supportJson() && data instanceof CharSequence sequence) {
            data = DBDataUtil.normalizeJson(sequence.toString());
        }
        if (column.isObjectType() || column.isCollectionType()) {
            return Db2ComplexValueUtil.toJsonValue(connection, data);
        }
        return ShellDb2DataUtil.valueStandardization(connection, data);
    }

    /**
     * 回填结果字段所属的表和模式。
     * Db2 JDBC对查询结果通常不返回表名，而查询编辑依赖列上的表信息生成UPDATE/DELETE。
     *
     * @param schema    模式
     * @param tableName 表名
     */
    void fillColumnSource(String schema, String tableName) {
        if (this.columns == null || tableName == null || tableName.isBlank()) {
            return;
        }
        for (Db2Column column : this.columns) {
            if (column.getTableName() == null || column.getTableName().isBlank()) {
                column.setTableName(tableName);
            }
            if ((column.getSchema() == null || column.getSchema().isBlank())
                    && schema != null && !schema.isBlank()) {
                column.setSchema(schema);
            }
        }
    }

    /**
     * 使用来源表元数据补齐ResultSetMetaData缺少的虚拟列和默认值信息。
     *
     * @param connection 连接
     * @param schema     模式
     * @param tableName  表名
     * @throws SQLException 异常
     */
    void enrichColumnMetadata(Connection connection, String schema, String tableName) throws SQLException {
        if (connection == null || this.columns == null
                || schema == null || schema.isBlank()
                || tableName == null || tableName.isBlank()) {
            return;
        }
        // DB2 LUW 使用 SYSCAT.COLUMNS：没有 ALL_TAB_COLS/DATA_TYPE_OWNER 这套 Oracle 视图；
        // 普通列的 HIDDEN 为空格，只有隐藏列才是 'Y'，隐式隐藏列是 'A'
        String sql = """
                SELECT
                    C.COLNAME AS COLUMN_NAME,
                    C.TYPENAME AS DATA_TYPE,
                    C.TYPESCHEMA AS DATA_TYPE_OWNER,
                    C.GENERATED,
                    C.IDENTITY,
                    C.DEFAULT AS DATA_DEFAULT,
                    C.TEXT AS GENERATED_EXPRESSION
                FROM SYSCAT.COLUMNS C
                WHERE C.TABSCHEMA = ?
                  AND C.TABNAME = ?
                  AND C.HIDDEN <> 'Y'
                  AND C.HIDDEN <> 'A'
                """;
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, schema);
            statement.setString(2, tableName);
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    Db2Column column = this.columns.column(resultSet.getString("COLUMN_NAME"));
                    if (column == null) {
                        continue;
                    }
                    String dataType = resultSet.getString("DATA_TYPE");
                    if (dataType != null && !dataType.isBlank()) {
                        column.setType(dataType);
                    }
                    String typeOwner = resultSet.getString("DATA_TYPE_OWNER");
                    if (typeOwner != null && !typeOwner.isBlank()) {
                        column.setTypeOwner(typeOwner);
                    }
                    String defaultValue = resultSet.getString("DATA_DEFAULT");
                    String generatedExpression = ShellDb2Helper.generatedExpression(
                            resultSet.getString("GENERATED_EXPRESSION"));
                    // GENERATED = 'A' 且非自增列即为生成列
                    boolean virtual = StringUtil.equalsIgnoreCase("A", resultSet.getString("GENERATED"))
                            && !StringUtil.equalsIgnoreCase("Y", resultSet.getString("IDENTITY"));
                    column.setVirtual(virtual);
                    if (column.isGenerated()) {
                        column.setGeneratedExpression(generatedExpression);
                        column.setDefaultValue(null);
                    } else {
                        column.setDefaultValue(defaultValue);
                    }
                }
            }
        }
    }

    private void initPrimaryKeys(Connection connection, String schema, String tableName) throws SQLException {
        if (connection == null || this.columns == null || schema == null || schema.isBlank()
                || tableName == null || tableName.isBlank()) {
            return;
        }
        DatabaseMetaData metaData = connection.getMetaData();
        boolean found = false;
        try (ResultSet keys = metaData.getPrimaryKeys(null, schema, tableName)) {
            while (keys.next()) {
                found = true;
                Db2Column column = this.columns.column(keys.getString("COLUMN_NAME"));
                if (column != null) {
                    column.setPrimaryKey(true);
                }
            }
        }
        if (found) {
            return;
        }
        // DB2 LUW 没有 Oracle 的 ALL_DEPENDENCIES，视图依赖关系通过
        // SYSCAT.VIEWDEP 记录，基表的模式和名称分别在 BSCHEMA/BNAME 中
        String dependencySql = """
                SELECT DISTINCT D.BSCHEMA, D.BNAME
                FROM SYSCAT.VIEWDEP D
                WHERE D.VIEWSCHEMA = ?
                  AND D.VIEWNAME = ?
                  AND D.BTYPE = 'T'
                """;
        try (PreparedStatement statement = connection.prepareStatement(dependencySql)) {
            statement.setString(1, schema);
            statement.setString(2, tableName);
            try (ResultSet dependencies = statement.executeQuery()) {
                while (dependencies.next()) {
                    String owner = dependencies.getString(1);
                    String referencedTable = dependencies.getString(2);
                    if (owner == null || owner.isBlank() || referencedTable == null || referencedTable.isBlank()) {
                        continue;
                    }
                    try (ResultSet keys = metaData.getPrimaryKeys(null, owner, referencedTable)) {
                        while (keys.next()) {
                            Db2Column column = this.columns.column(keys.getString("COLUMN_NAME"));
                            if (column != null) {
                                column.setPrimaryKey(true);
                            }
                        }
                    }
                }
            }
        }
    }

    SourceName resolveSourceName(String sql, String defaultSchema) {
        SourceName sourceName = this.findSourceName(sql);
        if (sourceName == null) {
            return null;
        }
        String schema = sourceName.schema() == null || sourceName.schema().isBlank()
                ? defaultSchema
                : sourceName.schema();
        return new SourceName(schema, sourceName.name());
    }

    private SourceName findSourceName(String sql) {
        if (sql == null || sql.isBlank()) {
            return null;
        }
        Matcher matcher = FROM_SOURCE.matcher(sql);
        if (!matcher.find()) {
            return null;
        }
        String source = matcher.group(1).trim();
        int dot = source.lastIndexOf('.');
        if (dot < 0) {
            return new SourceName(null, unquote(source));
        }
        return new SourceName(unquote(source.substring(0, dot)), unquote(source.substring(dot + 1)));
    }

    private String currentSchema(Connection connection) {
        if (connection == null) {
            return null;
        }
        try {
            String schema = connection.getSchema();
            if (schema != null && !schema.isBlank()) {
                return schema;
            }
        } catch (SQLException ignored) {
        }
        try (Statement statement = connection.createStatement();
             ResultSet resultSet = statement.executeQuery("VALUES CURRENT SCHEMA")) {
            return resultSet.next() ? resultSet.getString(1) : null;
        } catch (SQLException ignored) {
            return null;
        }
    }

    private String unquote(String value) {
        String result = value.trim();
        if (result.length() >= 2 && result.startsWith("\"") && result.endsWith("\"")) {
            result = result.substring(1, result.length() - 1);
        }
        return result.toUpperCase(Locale.ROOT);
    }

    record SourceName(String schema, String name) {
    }

    /**
     * 设置是否全字段
     *
     * @param fullColumn 是否全字段
     */
    public void setFullColumn(boolean fullColumn) {
        this.fullColumn = fullColumn;
    }

    /**
     * 是否全字段
     *
     * @return 结果
     */
    public boolean isFullColumn() {
        return fullColumn;
    }
}
