package cn.oyzh.easyshell.data.hsqldb.file;

import cn.oyzh.common.date.DateUtil;
import cn.oyzh.easyshell.data.db.file.ShellDBDataFormatter;
import cn.oyzh.easyshell.hsqldb.generator.HsqldbGeneratorUtil;
import cn.oyzh.easyshell.hsqldb.generator.record.HsqldbRecordSqlGenerator;
import cn.oyzh.easyshell.hsqldb.object.HsqldbColumn;
import cn.oyzh.easyshell.util.hsqldb.ShellHsqldbColumnUtil;
import cn.oyzh.easyshell.util.hsqldb.ShellHsqldbDataUtil;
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
 * Hsqldb 数据格式化器。
 * <p>
 * SQL 按字段类型生成 Hsqldb 字面量（JSON/UUID 等），文本值按 Hsqldb 数据工具规则规整。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class ShellHsqldbDataFormatter extends ShellDBDataFormatter {

    @Override
    public DBDialect getDialect() {
        return DBDialect.HSQLDB;
    }

    @Override
    public Object parameterized(DBColumn column, Object value, DBDataExportConfig config) {
        HsqldbColumn hsqldbColumn = (HsqldbColumn) column;
        value = ShellHsqldbDataUtil.valueStandardization(hsqldbColumn, value);
        if (value == null) {
            return null;
        }
        if (ShellHsqldbColumnUtil.isJsonType(hsqldbColumn.getType()) && value instanceof CharSequence text) {
            return this.unwrapJsonString(text.toString());
        }
        if (value instanceof byte[] bytes) {
            StringBuilder builder = new StringBuilder("X'");
            for (byte item : bytes) {
                builder.append(String.format(Locale.ROOT, "%02X", item));
            }
            return builder.append("'").toString();
        }
        if (DBColumnUtil.isDateType(DBDialect.HSQLDB, hsqldbColumn.getType())
                || DBColumnUtil.isTimeType(DBDialect.HSQLDB, hsqldbColumn.getType())) {
            return ShellHsqldbDataUtil.normalizeTemporalValue(hsqldbColumn, value);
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
        HsqldbColumn hsqldbColumn = (HsqldbColumn) column;
        Map<String, Object> record = new HashMap<>();
        record.put(hsqldbColumn.getName(), value);
        Map<String, Object> normalized = ShellHsqldbDataUtil.normalize(List.of(hsqldbColumn), record);
        Object result = normalized.get(hsqldbColumn.getName());
        if (result == null) {
            return "NULL";
        }
        if (ShellHsqldbColumnUtil.isJsonType(hsqldbColumn.getType())) {
            if (String.valueOf(result).isBlank()) {
                return "NULL";
            }
            return "JSON " + HsqldbGeneratorUtil.literal(String.valueOf(result));
        }
        if ("UUID".equals(ShellHsqldbColumnUtil.normalizeType(hsqldbColumn.getType()))) {
            return "UUID " + HsqldbGeneratorUtil.literal(String.valueOf(result));
        }
        return HsqldbGeneratorUtil.literal(result);
    }

    @Override
    public String insertSql(DBColumns<? extends DBColumn> columns, Map<String, Object> object, boolean includeTitle) {
        List<HsqldbColumn> columnList = new ArrayList<>();
        for (DBColumn column : columns) {
            columnList.add((HsqldbColumn) column);
        }
        Map<String, Object> normalized = ShellHsqldbDataUtil.normalize(columnList, object);
        List<HsqldbColumn> insertColumns = columnList.stream()
                .filter(column -> !column.isGenerated())
                .toList();
        return HsqldbRecordSqlGenerator.insertWithTypes(columns.tableName(), insertColumns, normalized);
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