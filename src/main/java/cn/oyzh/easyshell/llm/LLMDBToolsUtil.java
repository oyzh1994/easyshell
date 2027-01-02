package cn.oyzh.easyshell.llm;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.json.JSONUtil;
import cn.oyzh.common.util.HexUtil;
import cn.oyzh.easyshell.query.firebird.ShellFirebirdQueryResult;
import cn.oyzh.easyshell.query.hsqldb.ShellHsqldbQueryResult;
import cn.oyzh.easyshell.query.influxdb.ShellInfluxdbQueryResult;
import cn.oyzh.easyshell.query.questdb.ShellQuestdbQueryResult;
import cn.oyzh.easyshell.query.iris.ShellIrisExecuteResult;
import cn.oyzh.easyshell.query.h2.ShellH2QueryResult;
import cn.oyzh.easyshell.query.derby.ShellDerbyQueryResult;
import cn.oyzh.easyshell.query.dameng.ShellDamengQueryResult;
import cn.oyzh.easyshell.query.oracle.ShellOracleQueryResult;
import cn.oyzh.easyshell.query.postgresql.ShellPostgresqlQueryResult;
import cn.oyzh.easyshell.query.opengauss.ShellOpenGaussQueryResult;
import cn.oyzh.easyshell.query.kingbase.ShellKingbaseQueryResult;
import cn.oyzh.easyshell.query.cockroachdb.ShellCockroachDBQueryResult;
import cn.oyzh.easyshell.query.jdbc.ShellJdbcQueryResult;
import cn.oyzh.easyshell.query.mongo.ShellMongoQueryResult;
import cn.oyzh.easyshell.query.mariadb.ShellMariadbQueryResult;
import cn.oyzh.easyshell.query.oceanbase.ShellOceanbaseQueryResult;
import cn.oyzh.easyshell.query.polardbx.ShellPolardbxQueryResult;
import cn.oyzh.easyshell.query.mysql.ShellMysqlQueryResult;
import cn.oyzh.easyshell.query.tidb.ShellTidbQueryResult;
import cn.oyzh.easyshell.query.clickhouse.ShellClickhouseQueryResult;
import cn.oyzh.easyshell.query.hive.ShellHiveQueryResult;
import cn.oyzh.easyshell.query.trino.ShellTrinoExecuteResult;
import cn.oyzh.easyshell.query.tdengine.ShellTdengineQueryResult;
import cn.oyzh.easyshell.query.cratedb.ShellCrateDBQueryResult;
import cn.oyzh.easyshell.query.phoenix.ShellPhoenixQueryResult;
import cn.oyzh.easyshell.query.dolt.ShellDoltQueryResult;
import cn.oyzh.easyshell.query.greatsql.ShellGreatsqlQueryResult;
import cn.oyzh.easyshell.query.sqlite.ShellSQLiteExecuteResult;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.record.DBRecord;
import cn.oyzh.fx.db.DBRawQueryResults;
import cn.oyzh.fx.db.query.DBQueryResult;
import cn.oyzh.fx.db.query.DBQueryResults;

import java.lang.reflect.Array;
import java.sql.Blob;
import java.sql.Clob;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.SQLXML;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.List;
import java.util.Map;

/**
 * Formats database execution results for LLM tools.
 *
 * @author oyzh
 * @since 2026-11-01
 */
public final class LLMDBToolsUtil {

    private static final int MAX_ROWS = 1000;

    private static final int MAX_RESULT_SETS = 20;

    private static final int MAX_CELL_CHARS = 4096;

    private static final int MAX_BINARY_BYTES = 1024;

    private static final int MAX_SERIALIZED_CHARS = 64 * 1024;

    /**
     * 构造LLMDBToolsUtil实例
     */
    private LLMDBToolsUtil() {
    }

    /**
     * Formats database server version metadata for LLM tool responses.
     *
     * @param metadata JDBC database metadata
     * @return server version information
     * @throws SQLException metadata read failure
     */
    public static String formatServerVersion(DatabaseMetaData metadata) throws SQLException {
        if (metadata == null) {
            return "Server version metadata is unavailable.";
        }
        return "productName: " + metadata.getDatabaseProductName()
                + "\nproductVersion: " + metadata.getDatabaseProductVersion()
                + "\nmajorVersion: " + metadata.getDatabaseMajorVersion()
                + "\nminorVersion: " + metadata.getDatabaseMinorVersion();
    }

    /**
     * 格式化列表
     *
     * @param label 参数
     * @param values 值列表
     * @param filter 参数
     * @param maxResults 最大值Results
     * @return 结果字符串
     */
    public static String formatList(String label, Collection<String> values, String filter, int maxResults) {
        String query = filter == null ? "" : filter.trim().toLowerCase(Locale.ROOT);
        List<String> matched = new ArrayList<>();
        if (values != null) {
            for (String value : values) {
                if (value == null) {
                    continue;
                }
                if (query.isBlank() || value.toLowerCase(Locale.ROOT).contains(query)) {
                    matched.add(value);
                }
            }
        }
        matched.sort(String.CASE_INSENSITIVE_ORDER);
        int limit = maxResults <= 0 ? 200 : Math.min(maxResults, 1000);
        int shown = Math.min(matched.size(), limit);
        StringBuilder output = new StringBuilder();
        output.append("count: ").append(matched.size()).append('\n');
        output.append("shown: ").append(shown).append('\n');
        for (int index = 0; index < shown; index++) {
            if (StringUtil.isNotBlank(label)) {
                output.append(label).append(": ");
            }
            output.append(matched.get(index)).append('\n');
        }
        return output.toString();
    }

    /**
     * 格式化
     *
     * @param results 参数
     * @return 结果字符串
     */
    public static String format(DBQueryResults<? extends DBQueryResult> results) {
        if (results == null) {
            return "No execution result.";
        }
        if (!results.isSuccess()) {
            return "Execution failed: " + results.getErrMsg();
        }
        if (results.isEmpty()) {
            return "OK";
        }
        StringBuilder output = new StringBuilder();
        for (DBQueryResult result : results.getResults()) {
            if (!output.isEmpty()) {
                output.append('\n');
            }
            output.append(formatResult(result));
        }
        return output.toString();
    }

    /**
     * 将原始JDBC结果集安全序列化为JSON，避免模型序列化器遍历JDBC内部对象图。
     *
     * @param results 原始结果集
     * @return 安全的JSON文本
     */
    public static String formatRaw(DBRawQueryResults results) {
        if (results == null) {
            return "No execution result.";
        }
        List<ResultSet> resultSets = results.getResultSets();
        if (CollectionUtil.isEmpty(resultSets)) {
            return "OK";
        }

        Map<String, Object> root = new LinkedHashMap<>();
        List<Object> serializedResultSets = new ArrayList<>();
        int resultSetLimit = Math.min(resultSets.size(), MAX_RESULT_SETS);
        boolean truncated = resultSets.size() > resultSetLimit;
        for (int index = 0; index < resultSetLimit; index++) {
            Map<String, Object> serialized = formatResultSet(resultSets.get(index), index + 1);
            serializedResultSets.add(serialized);
            if (Boolean.TRUE.equals(serialized.get("truncated"))) {
                truncated = true;
            }
        }
        root.put("resultSetCount", resultSets.size());
        root.put("returnedResultSets", serializedResultSets.size());
        root.put("truncated", truncated);
        root.put("resultSets", serializedResultSets);

        String json = JSONUtil.toJson(root);
        return json.length() <= MAX_SERIALIZED_CHARS ? json : truncateJson(json);
    }

    /**
     * 格式化结果Set
     *
     * @param resultSet 结果Set
     * @param index 索引
     * @return 结果字符串
     */
    private static Map<String, Object> formatResultSet(ResultSet resultSet, int index) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("index", index);
        if (resultSet == null) {
            result.put("error", "Result set is unavailable.");
            return result;
        }
        try {
            ResultSetMetaData metadata = resultSet.getMetaData();
            int columnCount = metadata.getColumnCount();
            List<String> columns = new ArrayList<>(columnCount);
            List<String> columnTypes = new ArrayList<>(columnCount);
            for (int columnIndex = 1; columnIndex <= columnCount; columnIndex++) {
                String label = metadata.getColumnLabel(columnIndex);
                columns.add(StringUtil.isBlank(label) ? "column" + columnIndex : label);
                columnTypes.add(metadata.getColumnTypeName(columnIndex));
            }

            List<Object> rows = new ArrayList<>();
            boolean truncated = false;
            int usedChars = 0;
            while (rows.size() < MAX_ROWS && resultSet.next()) {
                List<Object> row = new ArrayList<>(columnCount);
                int rowChars = 0;
                for (int columnIndex = 1; columnIndex <= columnCount; columnIndex++) {
                    Object value = safeResultValue(resultSet, columnIndex);
                    row.add(value);
                    rowChars += estimateLength(value) + 4;
                }
                if (usedChars + rowChars > MAX_SERIALIZED_CHARS && !rows.isEmpty()) {
                    truncated = true;
                    break;
                }
                rows.add(row);
                usedChars += rowChars;
                if (usedChars >= MAX_SERIALIZED_CHARS) {
                    truncated = true;
                    break;
                }
            }
            if (rows.size() >= MAX_ROWS) {
                truncated = true;
            }
            result.put("columns", columns);
            result.put("columnTypes", columnTypes);
            result.put("rowCount", rows.size());
            result.put("truncated", truncated);
            result.put("rows", rows);
        } catch (SQLException ex) {
            result.put("error", "Failed to serialize result set: " + ex.getMessage());
        }
        return result;
    }

    /**
     * 获取safe结果值
     *
     * @param resultSet 结果Set
     * @param columnIndex 列索引
     * @return 处理结果
     */
    private static Object safeResultValue(ResultSet resultSet, int columnIndex) {
        try {
            return safeValue(resultSet.getObject(columnIndex));
        } catch (Exception ex) {
            Map<String, Object> error = new LinkedHashMap<>();
            error.put("type", "unserializable");
            error.put("columnIndex", columnIndex);
            error.put("error", ex.getMessage());
            return error;
        }
    }

    /**
     * 获取safe值
     *
     * @param value 值
     * @return 处理结果
     */
    private static Object safeValue(Object value) {
        if (value == null) {
            return null;
        }
        try {
            if (value instanceof byte[] bytes) {
                return binaryValue(bytes, bytes.length);
            }
            if (value instanceof Blob blob) {
                long length = blob.length();
                int readLength = (int) Math.min(length, MAX_BINARY_BYTES);
                byte[] bytes = readLength == 0 ? new byte[0] : blob.getBytes(1, readLength);
                return binaryValue(bytes, length);
            }
            if (value instanceof Clob clob) {
                long length = clob.length();
                int readLength = (int) Math.min(length, MAX_CELL_CHARS);
                String text = readLength == 0 ? "" : clob.getSubString(1, readLength);
                return textValue(text, length, readLength < length);
            }
            if (value instanceof SQLXML sqlxml) {
                return textValue(sqlxml.getString(), -1, false);
            }
            if (value instanceof java.sql.Array array) {
                return safeValue(array.getArray());
            }
            if (value instanceof String text) {
                return textValue(text, text.length(), text.length() > MAX_CELL_CHARS);
            }
            if (value instanceof Number || value instanceof Boolean) {
                return value;
            }
            if (value instanceof java.time.temporal.TemporalAccessor
                    || value instanceof java.util.Date
                    || value instanceof java.time.Duration) {
                return value.toString();
            }
            Class<?> valueClass = value.getClass();
            if (valueClass.isArray()) {
                int length = Array.getLength(value);
                List<Object> values = new ArrayList<>(length);
                for (int index = 0; index < length; index++) {
                    values.add(safeValue(Array.get(value, index)));
                }
                return values;
            }
            return textValue(String.valueOf(value), -1, false);
        } catch (Exception ex) {
            Map<String, Object> error = new LinkedHashMap<>();
            error.put("type", "unserializable");
            error.put("valueType", value.getClass().getName());
            error.put("error", ex.getMessage());
            return error;
        }
    }

    /**
     * 获取文本值
     *
     * @param text 文本
     * @param originalLength 原始值长度
     * @param truncated 参数
     * @return 处理结果
     */
    private static Object textValue(String text, long originalLength, boolean truncated) {
        if (text == null) {
            return null;
        }
        if (!truncated && text.length() <= MAX_CELL_CHARS) {
            return text;
        }
        Map<String, Object> value = new LinkedHashMap<>();
        value.put("type", "text");
        value.put("truncated", true);
        value.put("length", originalLength < 0 ? text.length() : originalLength);
        value.put("preview", text.substring(0, Math.min(text.length(), MAX_CELL_CHARS)));
        return value;
    }

    /**
     * 获取binary值
     *
     * @param bytes 字节数组
     * @param totalLength 总数长度
     * @return 处理结果
     */
    private static Object binaryValue(byte[] bytes, long totalLength) {
        int length = Math.min(bytes.length, MAX_BINARY_BYTES);
        Map<String, Object> value = new LinkedHashMap<>();
        value.put("type", "binary");
        value.put("encoding", "base64");
        value.put("length", totalLength);
        value.put("truncated", totalLength > length);
        value.put("data", Base64.getEncoder().encodeToString(
                java.util.Arrays.copyOf(bytes, length)));
        return value;
    }

    /**
     * 获取estimate长度
     *
     * @param value 值
     * @return 处理结果
     */
    private static int estimateLength(Object value) {
        if (value == null) {
            return 4;
        }
        if (value instanceof String text) {
            return text.length() + 2;
        }
        if (value instanceof Map<?, ?> map) {
            int length = 2;
            for (Map.Entry<?, ?> entry : map.entrySet()) {
                length += estimateLength(entry.getKey()) + estimateLength(entry.getValue()) + 4;
            }
            return length;
        }
        if (value instanceof List<?> list) {
            int length = 2;
            for (Object item : list) {
                length += estimateLength(item) + 2;
            }
            return length;
        }
        return String.valueOf(value).length() + 2;
    }

    /**
     * 截断JSON
     *
     * @param json JSON
     * @return 结果字符串
     */
    private static String truncateJson(String json) {
        Map<String, Object> value = new LinkedHashMap<>();
        value.put("truncated", true);
        value.put("originalLength", json.length());
        value.put("preview", json.substring(0, MAX_SERIALIZED_CHARS));
        return JSONUtil.toJson(value);
    }

    /**
     * 格式化结果
     *
     * @param result 结果
     * @return 结果字符串
     */
    private static String formatResult(DBQueryResult result) {
        if (result == null) {
            return "OK";
        }
        if (!result.isSuccess()) {
            return "ERROR: " + result.getMsg();
        }
        if (result.getUpdateCount() > 0) {
            StringBuilder output = new StringBuilder("OK, ")
                    .append(result.getUpdateCount())
                    .append(" rows affected");
            if (result.getUsedMs() > 0) {
                output.append(" (").append(result.getUsedMs()).append(" ms)");
            }
            return output.toString();
        }
        if (result instanceof ShellMysqlQueryResult mysqlResult
                && mysqlResult.getRecords() != null
                && !mysqlResult.getRecords().isEmpty()) {
            return formatRows(mysqlResult.columnList(), mysqlResult.getRecords(), result);
        }
        if (result instanceof ShellMariadbQueryResult mariadbResult
                && mariadbResult.getRecords() != null
                && !mariadbResult.getRecords().isEmpty()) {
            return formatRows(mariadbResult.columnList(), mariadbResult.getRecords(), result);
        }
        if (result instanceof ShellTidbQueryResult tidbResult
                && tidbResult.getRecords() != null
                && !tidbResult.getRecords().isEmpty()) {
            return formatRows(tidbResult.columnList(), tidbResult.getRecords(), result);
        }
        if (result instanceof ShellDoltQueryResult doltResult
                && doltResult.getRecords() != null
                && !doltResult.getRecords().isEmpty()) {
            return formatRows(doltResult.columnList(), doltResult.getRecords(), result);
        }
        if (result instanceof ShellGreatsqlQueryResult greatsqlResult
                && greatsqlResult.getRecords() != null
                && !greatsqlResult.getRecords().isEmpty()) {
            return formatRows(greatsqlResult.columnList(), greatsqlResult.getRecords(), result);
        }
        if (result instanceof ShellHiveQueryResult hiveResult
                && hiveResult.getRecords() != null
                && !hiveResult.getRecords().isEmpty()) {
            return formatRows(hiveResult.columnList(), hiveResult.getRecords(), result);
        }
        if (result instanceof ShellTrinoExecuteResult trinoResult
                && trinoResult.getRecords() != null
                && !trinoResult.getRecords().isEmpty()) {
            return formatRows(trinoResult.columnList(), trinoResult.getRecords(), result);
        }
        if (result instanceof ShellClickhouseQueryResult clickhouseResult
                && clickhouseResult.getRecords() != null
                && !clickhouseResult.getRecords().isEmpty()) {
            return formatRows(clickhouseResult.columnList(), clickhouseResult.getRecords(), result);
        }
        if (result instanceof ShellTdengineQueryResult tdengineResult
                && tdengineResult.getRecords() != null
                && !tdengineResult.getRecords().isEmpty()) {
            return formatRows(tdengineResult.columnList(), tdengineResult.getRecords(), result);
        }
        if (result instanceof ShellPhoenixQueryResult phoenixResult
                && phoenixResult.getRecords() != null
                && !phoenixResult.getRecords().isEmpty()) {
            return formatRows(phoenixResult.columnList(), phoenixResult.getRecords(), result);
        }
        if (result instanceof ShellCrateDBQueryResult cratedbResult
                && cratedbResult.getRecords() != null
                && !cratedbResult.getRecords().isEmpty()) {
            return formatRows(cratedbResult.columnList(), cratedbResult.getRecords(), result);
        }
        if (result instanceof ShellOceanbaseQueryResult oceanbaseResult
                && oceanbaseResult.getRecords() != null
                && !oceanbaseResult.getRecords().isEmpty()) {
            return formatRows(oceanbaseResult.columnList(), oceanbaseResult.getRecords(), result);
        }
        if (result instanceof ShellPolardbxQueryResult polardbxResult
                && polardbxResult.getRecords() != null
                && !polardbxResult.getRecords().isEmpty()) {
            return formatRows(polardbxResult.columnList(), polardbxResult.getRecords(), result);
        }
        if (result instanceof ShellFirebirdQueryResult firebirdResult
                && firebirdResult.getRecords() != null
                && !firebirdResult.getRecords().isEmpty()) {
            return formatRows(firebirdResult.columnList(), firebirdResult.getRecords(), result);
        }
        if (result instanceof ShellHsqldbQueryResult hsqldbResult
                && hsqldbResult.getRecords() != null
                && !hsqldbResult.getRecords().isEmpty()) {
            return formatRows(hsqldbResult.columnList(), hsqldbResult.getRecords(), result);
        }
        if (result instanceof ShellQuestdbQueryResult questdbResult
                && questdbResult.getRecords() != null
                && !questdbResult.getRecords().isEmpty()) {
            return formatRows(questdbResult.columnList(), questdbResult.getRecords(), result);
        }
        if (result instanceof ShellInfluxdbQueryResult influxdbResult
                && influxdbResult.getRecords() != null
                && !influxdbResult.getRecords().isEmpty()) {
            return formatRows(influxdbResult.columnList(), influxdbResult.getRecords(), result);
        }
        if (result instanceof ShellIrisExecuteResult irisResult
                && irisResult.getRecords() != null
                && !irisResult.getRecords().isEmpty()) {
            return formatRows(irisResult.columnList(), irisResult.getRecords(), result);
        }
        if (result instanceof ShellDamengQueryResult damengResult
                && damengResult.getRecords() != null
                && !damengResult.getRecords().isEmpty()) {
            return formatRows(damengResult.columnList(), damengResult.getRecords(), result);
        }
        if (result instanceof ShellOracleQueryResult oracleResult
                && oracleResult.getRecords() != null
                && !oracleResult.getRecords().isEmpty()) {
            return formatRows(oracleResult.columnList(), oracleResult.getRecords(), result);
        }
        if (result instanceof ShellPostgresqlQueryResult postgresqlResult
                && postgresqlResult.getRecords() != null
                && !postgresqlResult.getRecords().isEmpty()) {
            return formatRows(postgresqlResult.columnList(), postgresqlResult.getRecords(), result);
        }
        if (result instanceof ShellOpenGaussQueryResult opengaussResult
                && opengaussResult.getRecords() != null
                && !opengaussResult.getRecords().isEmpty()) {
            return formatRows(opengaussResult.columnList(), opengaussResult.getRecords(), result);
        }
        if (result instanceof ShellKingbaseQueryResult kingbaseResult
                && kingbaseResult.getRecords() != null
                && !kingbaseResult.getRecords().isEmpty()) {
            return formatRows(kingbaseResult.columnList(), kingbaseResult.getRecords(), result);
        }
        if (result instanceof ShellCockroachDBQueryResult cockroachDBResult
                && cockroachDBResult.getRecords() != null
                && !cockroachDBResult.getRecords().isEmpty()) {
            return formatRows(cockroachDBResult.columnList(), cockroachDBResult.getRecords(), result);
        }
        if (result instanceof ShellMongoQueryResult mongoResult
                && mongoResult.getRecords() != null
                && !mongoResult.getRecords().isEmpty()) {
            return formatRows(mongoResult.columnList(), mongoResult.getRecords(), result);
        }
        if (result instanceof ShellSQLiteExecuteResult sqliteResult
                && !sqliteResult.getRecords().isEmpty()) {
            return formatRows(sqliteResult.columnList(), sqliteResult.getRecords(), result);
        }
        if (result instanceof ShellJdbcQueryResult jdbcResult
                && jdbcResult.getRecords() != null
                && !jdbcResult.getRecords().isEmpty()) {
            return formatRows(jdbcResult.columnList(), jdbcResult.getRecords(), result);
        }
        return "OK";
    }

    /**
     * 格式化Rows
     *
     * @param columns 参数
     * @param records 参数
     * @param result 结果
     * @return 结果字符串
     */
    private static String formatRows(
            List<? extends DBColumn> columns,
            List<? extends DBRecord> records,
            DBQueryResult result) {
        if (CollectionUtil.isEmpty(columns) || CollectionUtil.isEmpty(records)) {
            return "OK";
        }
        StringBuilder output = new StringBuilder();
        output.append(columns.stream().map(DBColumn::getName).reduce((left, right) -> left + " | " + right).orElse(""));
        output.append('\n');
        int shownRows = Math.min(records.size(), MAX_ROWS);
        for (int rowIndex = 0; rowIndex < shownRows; rowIndex++) {
            DBRecord record = records.get(rowIndex);
            for (int columnIndex = 0; columnIndex < columns.size(); columnIndex++) {
                if (columnIndex > 0) {
                    output.append(" | ");
                }
                output.append(formatValue(record.getValue(columns.get(columnIndex).getName())));
            }
            output.append('\n');
        }
        if (records.size() > shownRows) {
            output.append("... ").append(records.size() - shownRows).append(" more rows omitted");
        } else {
            output.append(records.size()).append(" row(s)");
        }
        if (result.getUsedMs() > 0) {
            output.append(" (").append(result.getUsedMs()).append(" ms)");
        }
        return output.toString();
    }

    /**
     * 格式化值
     *
     * @param value 值
     * @return 结果字符串
     */
    private static String formatValue(Object value) {
        if (value == null) {
            return "NULL";
        }
        if (value instanceof byte[] bytes) {
            return "\\x" + HexUtil.encodeHexStr(bytes, true);
        }
        return value.toString()
                .replace("\\", "\\\\")
                .replace("\r", "\\r")
                .replace("\n", "\\n")
                .replace("|", "\\|");
    }
}
