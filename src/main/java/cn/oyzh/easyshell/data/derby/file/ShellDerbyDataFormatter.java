package cn.oyzh.easyshell.data.derby.file;

import cn.oyzh.common.date.DateUtil;
import cn.oyzh.easyshell.data.db.file.ShellDBDataFormatter;
import cn.oyzh.easyshell.derby.generator.DerbyGeneratorUtil;
import cn.oyzh.easyshell.derby.generator.record.DerbyRecordSqlGenerator;
import cn.oyzh.easyshell.derby.object.DerbyColumn;
import cn.oyzh.easyshell.util.derby.ShellDerbyColumnUtil;
import cn.oyzh.easyshell.util.derby.ShellDerbyDataUtil;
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
 * Derby 数据格式化器。
 * <p>
 * SQL 按字段类型生成 Derby 字面量（JSON/UUID 等），文本值按 Derby 数据工具规则规整。
 *
 * @author oyzh
 * @since 2026-12-24
 */
public class ShellDerbyDataFormatter extends ShellDBDataFormatter {

    @Override
    public DBDialect getDialect() {
        return DBDialect.DERBY;
    }

    @Override
    public Object parameterized(DBColumn column, Object value, DBDataExportConfig config) {
        DerbyColumn derbyColumn = (DerbyColumn) column;
        value = ShellDerbyDataUtil.valueStandardization(derbyColumn, value);
        if (value == null) {
            return null;
        }
        if (ShellDerbyColumnUtil.isJsonType(derbyColumn.getType()) && value instanceof CharSequence text) {
            return this.unwrapJsonString(text.toString());
        }
        if (value instanceof byte[] bytes) {
            StringBuilder builder = new StringBuilder("X'");
            for (byte item : bytes) {
                builder.append(String.format(Locale.ROOT, "%02X", item));
            }
            return builder.append("'").toString();
        }
        if (DBColumnUtil.isDateType(DBDialect.DERBY, derbyColumn.getType())
                || DBColumnUtil.isTimeType(DBDialect.DERBY, derbyColumn.getType())) {
            return ShellDerbyDataUtil.normalizeTemporalValue(derbyColumn, value);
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
        DerbyColumn derbyColumn = (DerbyColumn) column;
        Map<String, Object> record = new HashMap<>();
        record.put(derbyColumn.getName(), value);
        Map<String, Object> normalized = ShellDerbyDataUtil.normalize(List.of(derbyColumn), record);
        Object result = normalized.get(derbyColumn.getName());
        if (result == null) {
            return "NULL";
        }
        if (ShellDerbyColumnUtil.isJsonType(derbyColumn.getType())) {
            if (String.valueOf(result).isBlank()) {
                return "NULL";
            }
            return "JSON " + DerbyGeneratorUtil.literal(String.valueOf(result));
        }
        if ("UUID".equals(ShellDerbyColumnUtil.normalizeType(derbyColumn.getType()))) {
            return "UUID " + DerbyGeneratorUtil.literal(String.valueOf(result));
        }
        return DerbyGeneratorUtil.literal(result);
    }

    @Override
    public String insertSql(DBColumns<? extends DBColumn> columns, Map<String, Object> object, boolean includeTitle) {
        List<DerbyColumn> columnList = new ArrayList<>();
        for (DBColumn column : columns) {
            columnList.add((DerbyColumn) column);
        }
        Map<String, Object> normalized = ShellDerbyDataUtil.normalize(columnList, object);
        List<DerbyColumn> insertColumns = columnList.stream()
                .filter(column -> !column.isGenerated())
                .toList();
        return DerbyRecordSqlGenerator.insertWithTypes(columns.tableName(), insertColumns, normalized);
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