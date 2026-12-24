package cn.oyzh.easyshell.data.sqlite.file;

import cn.oyzh.common.date.DateUtil;
import cn.oyzh.easyshell.data.db.file.ShellDBDataFormatter;
import cn.oyzh.easyshell.sqlite.generator.SQLiteGeneratorUtil;
import cn.oyzh.easyshell.sqlite.generator.record.SQLiteRecordSqlGenerator;
import cn.oyzh.easyshell.sqlite.object.SQLiteColumn;
import cn.oyzh.easyshell.util.sqlite.ShellSqliteDataUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.data.dto.DBDataExportConfig;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.Temporal;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * SQLite 数据格式化器。
 * <p>
 * SQL 使用 SQLite 标识符与字面量，文本值按 SQLite 数据工具规则规整。
 *
 * @author oyzh
 * @since 2026-12-24
 */
public class ShellSqliteDataFormatter extends ShellDBDataFormatter {

    @Override
    public DBDialect getDialect() {
        return DBDialect.SQLITE;
    }

    @Override
    public Object parameterized(DBColumn column, Object value, DBDataExportConfig config) {
        value = ShellSqliteDataUtil.valueStandardization((SQLiteColumn) column, value);
        if (value == null) {
            return null;
        }
        if (value instanceof byte[] bytes) {
            StringBuilder builder = new StringBuilder("X'");
            for (byte item : bytes) {
                builder.append(String.format(Locale.ROOT, "%02X", item));
            }
            return builder.append("'").toString();
        }
        String format = config == null ? null : config.getDateFormat();
        if (format == null) {
            return value;
        }
        if (value instanceof Date date) {
            return DateUtil.format(date, format);
        }
        if (value instanceof LocalDateTime date) {
            return DateUtil.format(date, format);
        }
        if (value instanceof Temporal temporal) {
            return DateTimeFormatter.ofPattern(format, Locale.ROOT).format(temporal);
        }
        return value;
    }

    @Override
    public Object parameterizedSql(DBColumn column, Object value, DBDataExportConfig config) {
        SQLiteColumn sqliteColumn = (SQLiteColumn) column;
        Map<String, Object> record = new HashMap<>();
        record.put(sqliteColumn.getName(), value);
        Map<String, Object> normalized = ShellSqliteDataUtil.normalize(List.of(sqliteColumn), record);
        return SQLiteGeneratorUtil.literal(normalized.get(sqliteColumn.getName()));
    }

    @Override
    public String insertSql(DBColumns<? extends DBColumn> columns, Map<String, Object> object, boolean includeTitle) {
        List<SQLiteColumn> columnList = new ArrayList<>();
        for (DBColumn column : columns) {
            columnList.add((SQLiteColumn) column);
        }
        Map<String, Object> normalized = ShellSqliteDataUtil.normalize(columnList, object);
        List<String> insertColumns = columnList.stream()
                .filter(column -> !column.isGenerated())
                .map(SQLiteColumn::getName)
                .toList();
        return SQLiteRecordSqlGenerator.insert(columns.tableName(), insertColumns, normalized);
    }
}