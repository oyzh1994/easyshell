package cn.oyzh.easyshell.data.h2.file;

import cn.oyzh.common.date.DateUtil;
import cn.oyzh.easyshell.data.db.file.ShellDBDataFormatter;
import cn.oyzh.easyshell.h2.generator.H2GeneratorUtil;
import cn.oyzh.easyshell.h2.generator.record.H2RecordSqlGenerator;
import cn.oyzh.easyshell.h2.object.H2Column;
import cn.oyzh.easyshell.util.h2.ShellH2ColumnUtil;
import cn.oyzh.easyshell.util.h2.ShellH2DataUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.data.dto.DBDataExportConfig;
import cn.oyzh.fx.db.util.DBColumnUtil;
import com.alibaba.fastjson2.JSON;

import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.Temporal;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * H2 数据格式化器。
 * <p>
 * SQL 按字段类型生成 H2 字面量（JSON/UUID 等），文本值按 H2 数据工具规则规整。
 *
 * @author oyzh
 * @since 2026-12-24
 */
public class ShellH2DataFormatter extends ShellDBDataFormatter {

    @Override
    public DBDialect getDialect() {
        return DBDialect.H2;
    }

    @Override
    public Object parameterized(DBColumn column, Object value, DBDataExportConfig config) {
        H2Column h2Column = (H2Column) column;
        value = ShellH2DataUtil.valueStandardization(h2Column, value);
        if (value == null) {
            return null;
        }
        if (ShellH2ColumnUtil.isJsonType(h2Column.getType()) && value instanceof CharSequence text) {
            return this.unwrapJsonString(text.toString());
        }
        if (value instanceof byte[] bytes) {
            StringBuilder builder = new StringBuilder("X'");
            for (byte item : bytes) {
                builder.append(String.format(Locale.ROOT, "%02X", item));
            }
            return builder.append("'").toString();
        }
        if (DBColumnUtil.isDateType(DBDialect.H2, h2Column.getType())
                || DBColumnUtil.isTimeType(DBDialect.H2, h2Column.getType())) {
            return ShellH2DataUtil.normalizeTemporalValue(h2Column, value);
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
        if (value instanceof OffsetDateTime date) {
            return DateTimeFormatter.ofPattern(format + "XXX", Locale.ROOT).format(date);
        }
        if (value instanceof Temporal temporal) {
            return DateTimeFormatter.ofPattern(format, Locale.ROOT).format(temporal);
        }
        return value;
    }

    @Override
    public Object parameterizedSql(DBColumn column, Object value, DBDataExportConfig config) {
        H2Column h2Column = (H2Column) column;
        Map<String, Object> record = new HashMap<>();
        record.put(h2Column.getName(), value);
        Map<String, Object> normalized = ShellH2DataUtil.normalize(List.of(h2Column), record);
        Object result = normalized.get(h2Column.getName());
        if (result == null) {
            return "NULL";
        }
        if (ShellH2ColumnUtil.isJsonType(h2Column.getType())) {
            if (String.valueOf(result).isBlank()) {
                return "NULL";
            }
            return "JSON " + H2GeneratorUtil.literal(String.valueOf(result));
        }
        if ("UUID".equals(ShellH2ColumnUtil.normalizeType(h2Column.getType()))) {
            return "UUID " + H2GeneratorUtil.literal(String.valueOf(result));
        }
        return H2GeneratorUtil.literal(result);
    }

    @Override
    public String insertSql(DBColumns<? extends DBColumn> columns, Map<String, Object> object, boolean includeTitle) {
        List<H2Column> columnList = new ArrayList<>();
        for (DBColumn column : columns) {
            columnList.add((H2Column) column);
        }
        Map<String, Object> normalized = ShellH2DataUtil.normalize(columnList, object);
        List<H2Column> insertColumns = columnList.stream()
                .filter(column -> !column.isGenerated())
                .toList();
        return H2RecordSqlGenerator.insertWithTypes(columns.tableName(), insertColumns, normalized);
    }

    /**
     * 解包JSON字符串
     *
     * @param value 值
     * @return 处理结果
     */
    private Object unwrapJsonString(String value) {
        if (!value.startsWith("\"") || !value.endsWith("\"")) {
            return value;
        }
        try {
            Object parsed = JSON.parse(value);
            return parsed instanceof String ? parsed : value;
        } catch (Exception ignore) {
            return value;
        }
    }
}