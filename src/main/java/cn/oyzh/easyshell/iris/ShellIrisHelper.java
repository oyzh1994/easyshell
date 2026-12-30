package cn.oyzh.easyshell.iris;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.iris.object.IrisColumn;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.foreignKey.DBForeignKey;
import cn.oyzh.fx.db.index.DBIndex;
import cn.oyzh.fx.db.index.DBIndexColumn;
import cn.oyzh.fx.db.routine.DBRoutineParam;
import cn.oyzh.fx.db.trigger.DBTrigger;
import cn.oyzh.fx.db.util.DBUtil;
import java.sql.Blob;
import java.sql.Clob;
import java.sql.Connection;
import java.sql.Date;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Time;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * InterSystems IRIS SQL 辅助工具
 *
 * @author oyzh
 * @since 2026-12-30
 */
public class ShellIrisHelper {

    private ShellIrisHelper() {
    }

    /**
     * 默认环境变量文本（IRIS 使用专用 JDBC 连接，无附加环境变量）
     *
     * @return 默认环境变量文本
     */
    public static String defaultEnvironment() {
        return "";
    }

    /**
     * 双引号包裹标识符
     *
     * @param name 标识符
     * @return 包裹后标识符
     */
    public static String quote(String name) {
        return DBUtil.wrap(name, DBDialect.IRIS);
    }

    /**
     * 拼接两段限定对象名 "schema"."name"（IRIS 不使用三段式命名空间.模式.对象）
     *
     * @param schema 模式
     * @param name   对象名
     * @return 限定名
     */
    public static String qualify(String schema, String name) {
        if (StringUtil.isBlank(schema)) {
            return quote(name);
        }
        return quote(schema) + "." + quote(name);
    }

    /**
     * 转义单引号字符串
     *
     * @param value 原字符串
     * @return 转义后字符串
     */
    public static String escapeSql(String value) {
        return value == null ? null : value.replace("'", "''");
    }

    /**
     * IRIS 列注释片段（仅建表/加列内联有效）
     *
     * @param comment 注释
     * @return 片段或空串
     */
    public static String columnCommentSql(String comment) {
        if (StringUtil.isBlank(comment)) {
            return "";
        }
        return "%Description '" + escapeSql(comment) + "'";
    }

    /**
     * 忽略 IRIS 未设置注释时 getColumns.REMARKS 返回列名的行为
     *
     * @param columnName 列名
     * @param remarks    注释
     * @return 清洗后注释
     */
    public static String cleanColumnComment(String columnName, String remarks) {
        if (remarks == null) {
            return null;
        }
        String r = remarks.trim();
        if (r.isEmpty() || (columnName != null && r.equalsIgnoreCase(columnName))) {
            return null;
        }
        return r;
    }

    /**
     * 过滤 IDENTITY 计数器默认值表达式 $i(...) 并归一化 IRIS 内部默认表达式
     *
     * @param def 原始默认值
     * @return 清洗后默认值
     */
    public static Object cleanDefaultValue(Object def) {
        return cleanDefaultValue(def, null);
    }

    /**
     * 按列类型清洗默认值：IRIS JDBC 的 COLUMN_DEF 返回 ObjectScript 内部表达式（如 CurrentTimeStamp(0)、+$h、$p(...)），
     * DATE 字面量默认值会被回读为 $horolog 天数整数，需还原为标准 SQL 默认值或日期字面量，避免被当作字符串参数绑定
     *
     * @param def  原始默认值
     * @param type 列类型名（可空）
     * @return 清洗后默认值
     */
    public static Object cleanDefaultValue(Object def, String type) {
        if (def == null) {
            return null;
        }
        String s = def.toString().trim();
        if (s.isEmpty() || s.startsWith("$i(") || s.startsWith("$I(")) {
            return null;
        }
        String expr = s;
        while (expr.startsWith("(") && expr.endsWith(")") && expr.length() > 2) {
            expr = expr.substring(1, expr.length() - 1).trim();
        }
        if (expr.matches("(?i)##class\\(%Library\\.PosixTime\\)\\.CurrentTimeStamp\\(\\d*\\)")) {
            return "CURRENT_TIMESTAMP";
        }
        if (StringUtil.equalsAnyIgnoreCase(expr, "+$h", "+$horolog")) {
            return "CURRENT_DATE";
        }
        if (StringUtil.equalsAnyIgnoreCase(expr, "$p($h,\",\",2)", "$piece($h,\",\",2)",
                "$p($horolog,\",\",2)", "$piece($horolog,\",\",2)")) {
            return "CURRENT_TIME";
        }
        if (type != null && "DATE".equalsIgnoreCase(type.trim()) && s.matches("\\d{5,6}")) {
            LocalDate horolog = horologDate(Long.parseLong(s));
            if (horolog != null) {
                return "'" + horolog + "'";
            }
        }
        if (s.length() >= 2 && s.charAt(0) == '"' && s.charAt(s.length() - 1) == '"') {
            String inner = s.substring(1, s.length() - 1).replace("'", "''");
            return "'" + inner + "'";
        }
        return def;
    }

    /**
     * IRIS $horolog 天数序号转公历日期（第 1 天为 1841-01-01）
     *
     * @param day 天数序号
     * @return 公历日期，超出合理范围返回 null
     */
    public static LocalDate horologDate(long day) {
        if (day < 1 || day > 3000000L) {
            return null;
        }
        return LocalDate.of(1841, 1, 1).plusDays(day - 1L);
    }

    /**
     * 列数据类型 SQL（TIMESTAMP 不支持精度参数，BIT 不能带长度，TIME 精度取 size）
     *
     * @param type   类型名
     * @param size   长度/精度
     * @param digits 小数位
     * @return DDL 类型串
     */
    public static String columnType(String type, Integer size, Integer digits) {
        String t = StringUtil.isBlank(type) ? "VARCHAR" : type.trim().toUpperCase(Locale.ROOT);
        int idx = t.indexOf('(');
        if (idx >= 0) {
            t = t.substring(0, idx).trim();
        }
        switch (t) {
            case "TIMESTAMP", "DATETIME" -> {
                return "TIMESTAMP";
            }
            case "BIT" -> {
                return "BIT";
            }
            case "CLOB", "LONGVARCHAR" -> {
                return "LONGVARCHAR";
            }
            case "BLOB", "LONGVARBINARY" -> {
                return "LONGVARBINARY";
            }
            case "TIME" -> {
                return size != null && size > 0 ? "TIME(" + size + ")" : "TIME";
            }
            case "NUMERIC", "DECIMAL" -> {
                int p = size != null && size > 0 ? size : 19;
                int d = digits != null && digits >= 0 ? digits : 0;
                return t + "(" + p + "," + d + ")";
            }
            case "VARCHAR", "CHAR", "NCHAR", "VARBINARY" -> {
                int s = size != null && size > 0 ? size : (type.toUpperCase(Locale.ROOT).startsWith("CHAR") ? 1 : 255);
                return t + "(" + s + ")";
            }
            default -> {
                return t;
            }
        }
    }

    /**
     * 列默认值 SQL 片段（含 DEFAULT 前缀）
     *
     * @param column 字段
     * @return 片段或空串
     */
    public static String defaultValueSql(DBColumn column) {
        if (column == null || column.isAutoIncrement()) {
            return "";
        }
        Object raw = cleanDefaultValue(column.getDefaultValue());
        if (raw == null) {
            return "";
        }
        String val = raw.toString().trim();
        if (val.isEmpty()) {
            return "";
        }
        String upper = val.toUpperCase(Locale.ROOT);
        String type = column.getType() == null ? "" : column.getType().toUpperCase(Locale.ROOT);
        if ("NULL".equals(upper)) {
            return " DEFAULT NULL";
        }
        if (type.contains("BIT")) {
            if (val.startsWith("'")) {
                return " DEFAULT " + val;
            }
            boolean on = "1".equals(val) || "true".equalsIgnoreCase(val);
            return " DEFAULT " + (on ? "1" : "0");
        }
        if (val.startsWith("'") && val.endsWith("'") && val.length() >= 2) {
            return " DEFAULT " + val;
        }
        if (type.matches(".*(INT|NUMERIC|DECIMAL|DOUBLE|FLOAT|REAL).*")) {
            if (val.matches("-?\\d+(\\.\\d+)?")) {
                return " DEFAULT " + val;
            }
        }
        if (List.of("CURRENT_TIMESTAMP", "CURRENT_DATE", "CURRENT_TIME", "CURRENT_USER", "USER").contains(upper)) {
            return " DEFAULT " + upper;
        }
        return " DEFAULT '" + escapeSql(val) + "'";
    }

    /**
     * 建表/加列完整列定义（注释内联）
     *
     * @param column 字段
     * @return 列定义
     */
    public static String columnDefinition(DBColumn column) {
        return columnDefinition(column, true);
    }

    /**
     * 列定义
     *
     * @param column     字段
     * @param withComment 是否包含内联 %Description（ALTER COLUMN 不支持内联注释）
     * @return 列定义
     */
    public static String columnDefinition(DBColumn column, boolean withComment) {
        StringBuilder sb = new StringBuilder();
        sb.append(quote(column.getName())).append(' ');
        sb.append(columnType(column.getType(), column.getSize(), column.getDigits()));
        if (column.isAutoIncrement()) {
            sb.append(" AUTO_INCREMENT");
        } else {
            sb.append(defaultValueSql(column));
            if (!column.isNullable()) {
                sb.append(" NOT NULL");
            }
        }
        if (withComment && StringUtil.isNotBlank(column.getComment())) {
            String c = columnCommentSql(column.getComment());
            if (!c.isEmpty()) {
                sb.append(' ').append(c);
            }
        }
        return sb.toString();
    }

    /**
     * 清洗 IRIS INFORMATION_SCHEMA.VIEWS.VIEW_DEFINITION 中携带的前导列列表与 /*#OPTIONS 尾注
     *
     * @param raw 原始视图定义
     * @return 纯 SELECT 查询体
     */
    public static String cleanViewDefinition(String raw) {
        if (StringUtil.isBlank(raw)) {
            return raw;
        }
        String s = raw.trim();
        String upper = s.toUpperCase(Locale.ROOT);
        int sel = upper.indexOf("SELECT");
        if (sel < 0) {
            sel = upper.indexOf("WITH");
        }
        if (sel >= 0) {
            s = s.substring(sel);
        }
        int opt = s.indexOf("/*#OPTIONS");
        if (opt < 0) {
            opt = s.indexOf("/*#");
        }
        if (opt > 0) {
            s = s.substring(0, opt);
        }
        s = s.trim();
        while (s.endsWith(";")) {
            s = s.substring(0, s.length() - 1).trim();
        }
        return s;
    }

    /**
     * 构造例程参数声明（IN/OUT 方向 + 参数名不加引号 + 类型）
     *
     * @param param 参数
     * @return 声明片段
     */
    public static String routineParamSql(DBRoutineParam param) {
        String mode = param.getMode();
        StringBuilder sb = new StringBuilder();
        if (StringUtil.isNotBlank(mode)) {
            String m = mode.trim().toUpperCase(Locale.ROOT);
            if ("IN".equals(m) || "OUT".equals(m) || "INOUT".equals(m)) {
                sb.append(m).append(' ');
            }
        }
        String name = param.getName();
        if (StringUtil.isNotBlank(name)) {
            sb.append(name.replace("\"", "")).append(' ');
        }
        sb.append(columnType(param.getType(), param.getSize(), param.getDigits()));
        return sb.toString().trim();
    }

    /**
     * 根据元数据 ROUTINES 的返回类型拼类型字符串
     *
     * @param dataType  DATA_TYPE
     * @param precision NUMERIC_PRECISION
     * @param scale     NUMERIC_SCALE
     * @param length    CHARACTER_MAXIMUM_LENGTH
     * @return 类型字符串
     */
    public static String routineType(String dataType, int precision, int scale, int length) {
        String t = StringUtil.isBlank(dataType) ? "INTEGER" : dataType.toUpperCase(Locale.ROOT).trim();
        if ("NUMERIC".equals(t) || "DECIMAL".equals(t)) {
            return precision > 0 ? t + "(" + precision + "," + Math.max(0, scale) + ")" : t;
        }
        if (t.contains("CHAR") && length > 0 && length < 1073741824) {
            return t + "(" + length + ")";
        }
        return t;
    }

    /**
     * 规范化用户编辑的例程体：已带 BEGIN 或 LANGUAGE 的直接返回，纯 SQL 包 BEGIN...END
     *
     * @param definition 原始体
     * @return 可直接放在 RETURNS 后的代码体
     */
    public static String normalizeRoutineBody(String definition) {
        return normalizeRoutineBody(definition, false);
    }

    public static String normalizeRoutineBody(String definition, boolean procedure) {
        String emptyBody = procedure ? "BEGIN\n\tSELECT 1;\nEND" : "BEGIN\n\tRETURN 0;\nEND";
        if (StringUtil.isBlank(definition)) {
            return emptyBody;
        }
        String s = definition.trim();
        String up = s.toUpperCase(Locale.ROOT);
        if (up.startsWith("LANGUAGE")) {
            return s;
        }
        if (up.startsWith("BEGIN")) {
            return isEmptyRoutineBlock(s) ? emptyBody : s;
        }
        if (stripSqlComments(s).replace(";", "").trim().isEmpty()) {
            return emptyBody;
        }
        if (!s.endsWith(";")) {
            s = s + ";";
        }
        return "BEGIN\n\t" + s + "\nEND";
    }

    /**
     * 判断 BEGIN...END 块是否只有空白、注释或分号（IRIS 解析器要求块内至少一条可执行语句）
     *
     * @param block BEGIN 起始文本
     * @return 是空块或纯注释块返回 true
     */
    private static boolean isEmptyRoutineBlock(String block) {
        String inner = block.trim();
        if (inner.toUpperCase(Locale.ROOT).startsWith("BEGIN")) {
            inner = inner.substring(5);
        }
        String tail = inner.stripTrailing();
        while (tail.endsWith(";")) {
            tail = tail.substring(0, tail.length() - 1).stripTrailing();
        }
        if (tail.toUpperCase(Locale.ROOT).endsWith("END")) {
            int endIdx = tail.length() - 3;
            if (endIdx == 0 || !Character.isLetterOrDigit(tail.charAt(endIdx - 1))) {
                tail = tail.substring(0, endIdx);
            }
        }
        return stripSqlComments(tail).replace(";", "").trim().isEmpty();
    }

    /**
     * 去除 SQL 行注释与块注释（保留字符串与双引号标识符原文）
     *
     * @param sql 原始 SQL 文本
     * @return 去注释文本
     */
    private static String stripSqlComments(String sql) {
        StringBuilder sb = new StringBuilder(sql.length());
        int i = 0;
        int n = sql.length();
        boolean inSingle = false;
        boolean inDouble = false;
        while (i < n) {
            char c = sql.charAt(i);
            if (inSingle) {
                sb.append(c);
                if (c == '\'') {
                    if (i + 1 < n && sql.charAt(i + 1) == '\'') {
                        sb.append('\'');
                        i += 2;
                        continue;
                    }
                    inSingle = false;
                }
                i++;
                continue;
            }
            if (inDouble) {
                sb.append(c);
                if (c == '"') {
                    inDouble = false;
                }
                i++;
                continue;
            }
            if (c == '\'') {
                inSingle = true;
                sb.append(c);
                i++;
                continue;
            }
            if (c == '"') {
                inDouble = true;
                sb.append(c);
                i++;
                continue;
            }
            if (c == '-' && i + 1 < n && sql.charAt(i + 1) == '-') {
                while (i < n && sql.charAt(i) != '\n') {
                    i++;
                }
                continue;
            }
            if (c == '/' && i + 1 < n && sql.charAt(i + 1) == '*') {
                int end = sql.indexOf("*/", i + 2);
                i = end < 0 ? n : end + 2;
                continue;
            }
            sb.append(c);
            i++;
        }
        return sb.toString();
    }

    /**
     * 从 INFORMATION_SCHEMA.ROUTINES.ROUTINE_DEFINITION 还原可编辑的代码体
     * <p>
     * SQL 体若是包装代码，提取 &sql(...) 语句与末尾 RETURN 还原 BEGIN...END；
     * 若是单语句无包装（以 SELECT 开头且无 SQLCOMPILE），直接包 BEGIN...END；
     * 否则为 ObjectScript 原始代码，包装为 LANGUAGE OBJECTSCRIPT { ... }。
     *
     * @param raw       ROUTINE_DEFINITION
     * @param isRoutine 是否过程
     * @return 规范化代码体
     */
    public static String routineBodyFromMetadata(String raw, boolean isRoutine) {
        if (StringUtil.isBlank(raw)) {
            return isRoutine ? "BEGIN\n\t-- Routine body goes here...\n\tSELECT 1;\nEND" : "BEGIN\n\tRETURN 0;\nEND";
        }
        String s = raw.trim();
        if (s.toUpperCase(Locale.ROOT).startsWith("BEGIN") || s.toUpperCase(Locale.ROOT).startsWith("LANGUAGE")) {
            return s;
        }
        if (s.contains("&sql(") || s.contains("#SQLCOMPILE")) {
            List<String> stmts = extractEmbeddedSql(raw);
            String returnClause = null;
            String[] lines = raw.split("\\r?\\n");
            for (String line : lines) {
                String l = line.trim();
                if (l.toUpperCase(Locale.ROOT).startsWith("RETURN ") && !l.contains("%sqlcontext") && !l.startsWith("RETURN $")) {
                    String target = l.substring(7).trim();
                    if (target.matches("[A-Za-z_][A-Za-z0-9_]*")) {
                        returnClause = "RETURN :" + target;
                    } else if (target.startsWith(":")) {
                        returnClause = "RETURN " + target;
                    }
                }
            }
            StringBuilder body = new StringBuilder("BEGIN\n");
            for (String st : stmts) {
                String clean = st.trim();
                while (clean.endsWith(";")) {
                    clean = clean.substring(0, clean.length() - 1).trim();
                }
                if (!clean.isEmpty()) {
                    body.append("\t").append(clean).append(";\n");
                }
            }
            if (returnClause != null) {
                body.append("\t").append(returnClause).append(";\n");
            }
            body.append("END");
            String built = body.toString();
            return isEmptyRoutineBlock(built) ? (isRoutine ? "BEGIN\n\tSELECT 1;\nEND" : "BEGIN\n\tRETURN 0;\nEND") : built;
        }
        String up = s.toUpperCase(Locale.ROOT);
        boolean looksSql = up.startsWith("SELECT ") || up.startsWith("INSERT ") || up.startsWith("UPDATE ") || up.startsWith("DELETE ");
        if (looksSql && !up.contains(" QUIT ") && !s.contains("\n\t")) {
            return normalizeRoutineBody(s);
        }
        StringBuilder osb = new StringBuilder("LANGUAGE OBJECTSCRIPT {\n");
        for (String line : s.split("\\r?\\n")) {
            String l = line.trim();
            if (l.isEmpty()) {
                continue;
            }
            osb.append("\t").append(l).append('\n');
        }
        osb.append("}");
        return osb.toString();
    }

    /**
     * 从含 &sql(...) 的 ObjectScript 包装文本中提取所有嵌入 SQL（括号配平、兼容字符串字面量）
     *
     * @param text 原始文本
     * @return SQL 列表
     */
    public static List<String> extractEmbeddedSql(String text) {
        List<String> result = new ArrayList<>();
        if (text == null) {
            return result;
        }
        String lower = text.toLowerCase(Locale.ROOT);
        int pos = 0;
        while (true) {
            int idx = lower.indexOf("&sql(", pos);
            if (idx < 0) {
                break;
            }
            int start = idx + 5;
            int i = start;
            int depth = 1;
            boolean inQuote = false;
            while (i < text.length() && depth > 0) {
                char c = text.charAt(i);
                if (inQuote) {
                    if (c == '\'') {
                        if (i + 1 < text.length() && text.charAt(i + 1) == '\'') {
                            i += 2;
                            continue;
                        }
                        inQuote = false;
                    }
                } else {
                    if (c == '\'') {
                        inQuote = true;
                    } else if (c == '(') {
                        depth++;
                    } else if (c == ')') {
                        depth--;
                    }
                }
                if (depth == 0) {
                    break;
                }
                i++;
            }
            if (depth == 0) {
                result.add(text.substring(start, i).trim());
                pos = i + 1;
            } else {
                break;
            }
        }
        return result;
    }

    /**
     * 从触发器 ACTION_STATEMENT 还原 SQL 体并生成可编辑触发器定义（BEGIN...END）
     *
     * @param actionStatement 元数据 ACTION_STATEMENT
     * @return SQL 体（不含 BEGIN/END）
     */
    public static String triggerSqlBodyFromMetadata(String actionStatement) {
        List<String> stmts = extractEmbeddedSql(actionStatement);
        if (stmts.isEmpty()) {
            String s = actionStatement == null ? "" : actionStatement.trim();
            while (s.endsWith(";")) {
                s = s.substring(0, s.length() - 1).trim();
            }
            return s;
        }
        StringBuilder sb = new StringBuilder();
        for (String st : stmts) {
            String clean = st.trim();
            while (clean.endsWith(";")) {
                clean = clean.substring(0, clean.length() - 1).trim();
            }
            if (!clean.isEmpty()) {
                sb.append("\t").append(clean).append(";\n");
            }
        }
        return sb.toString().stripTrailing();
    }

    /**
     * 解析触发器 policy（如 "AFTER INSERT,UPDATE" 或 "BEFORE DELETE"）
     *
     * @param trigger 触发器
     * @return policy 字符串
     */
    public static String triggerTiming(DBTrigger trigger) {
        String policy = trigger.getPolicy();
        if (StringUtil.isNotBlank(policy)) {
            String p = policy.trim().toUpperCase(Locale.ROOT);
            if (p.startsWith("BEFORE")) {
                return "BEFORE";
            }
        }
        return "AFTER";
    }

    /**
     * 提取触发器事件列表字符串（INSERT, UPDATE 形式）
     *
     * @param trigger 触发器
     * @return 事件字符串
     */
    public static String triggerEvents(DBTrigger trigger) {
        String policy = trigger.getPolicy();
        if (StringUtil.isNotBlank(policy)) {
            String p = policy.trim();
            int space = p.indexOf(' ');
            String ev = space >= 0 ? p.substring(space + 1).trim() : p;
            if (ev.toUpperCase(Locale.ROOT).startsWith("INSERT") || ev.toUpperCase(Locale.ROOT).startsWith("UPDATE") || ev.toUpperCase(Locale.ROOT).startsWith("DELETE")) {
                return ev.replace(" ", "").toUpperCase(Locale.ROOT).replace(",", ", ");
            }
        }
        return "INSERT";
    }

    /**
     * 清洗触发器用户输入体为纯 SQL 语句序列（去外层 BEGIN/END 或 LANGUAGE 包装）
     *
     * @param body 原始定义体
     * @return 触发器 BEGIN...END 内代码
     */
    public static String normalizeTriggerInnerBody(String body) {
        if (StringUtil.isBlank(body)) {
            return "";
        }
        String s = body.trim();
        String up = s.toUpperCase(Locale.ROOT);
        if (up.startsWith("CREATE ")) {
            int b = up.indexOf("BEGIN");
            int e = up.lastIndexOf("END");
            if (b >= 0 && e > b) {
                s = s.substring(b + 5, e).trim();
            }
        } else if (up.startsWith("BEGIN")) {
            int e = up.lastIndexOf("END");
            s = e >= 5 ? s.substring(5, e).trim() : s.substring(5).trim();
        }
        return s;
    }

    /**
     * 生成完整触发器 DDL（CREATE OR REPLACE TRIGGER 单条执行）
     *
     * @param name       触发器名（可含 schema）
     * @param schema     模式
     * @param tableName  表名
     * @param policy     policy（如 AFTER INSERT,UPDATE）
     * @param body       代码体（BEGIN...END 或 SQL 序列）
     * @return CREATE OR REPLACE TRIGGER DDL（不带末尾分号）
     */
    public static String buildTriggerCreateSql(String schema, String name, String tableName, String timing, String events, String body) {
        String inner = normalizeTriggerInnerBody(body);
        StringBuilder sb = new StringBuilder();
        sb.append("CREATE OR REPLACE TRIGGER ").append(qualify(schema, name));
        sb.append(' ').append(StringUtil.isBlank(timing) ? "AFTER" : timing.toUpperCase(Locale.ROOT));
        sb.append(' ').append(StringUtil.isBlank(events) ? "INSERT" : normalizeEvents(events));
        sb.append(" ON ").append(qualify(schema, tableName));
        sb.append(" BEGIN\n").append(inner).append("\nEND");
        return sb.toString();
    }

    /**
     * 生成外键定义 SQL 片段
     *
     * @param fk       外键
     * @param curSchema 当前模式（引用表未指定模式时默认当前模式）
     * @return 约束片段
     */
    public static String foreignKeyDefinitionSql(DBForeignKey fk, String curSchema) {
        StringBuilder sb = new StringBuilder();
        if (StringUtil.isNotBlank(fk.getName())) {
            sb.append("CONSTRAINT ").append(quote(fk.getName())).append(' ');
        }
        sb.append("FOREIGN KEY (").append(joinQuoted(fk.getColumns())).append(')');
        sb.append(" REFERENCES ");
        String refSchema = StringUtil.isNotBlank(fk.getReferencedDatabase()) ? fk.getReferencedDatabase() : curSchema;
        sb.append(qualify(refSchema, fk.getReferencedTable())).append(" (").append(joinQuoted(fk.getReferencedColumns())).append(')');
        sb.append(fkActionSql(fk.getDeletePolicy(), " ON DELETE "));
        sb.append(fkActionSql(fk.getUpdatePolicy(), " ON UPDATE "));
        return sb.toString();
    }

    private static String fkActionSql(String policy, String prefix) {
        if (StringUtil.isBlank(policy)) {
            return "";
        }
        String p = policy.trim().toUpperCase(Locale.ROOT);
        if (List.of("CASCADE", "SET NULL", "SET DEFAULT", "NO ACTION").contains(p)) {
            return prefix + p;
        }
        return "";
    }

    /**
     * 拼接双引号列名列表
     *
     * @param names 名称列表
     * @return 逗号分隔字符串
     */
    public static String joinQuoted(List<String> names) {
        List<String> list = new ArrayList<>();
        if (names != null) {
            for (String n : names) {
                list.add(quote(n));
            }
        }
        return String.join(", ", list);
    }

    /**
     * 提取索引列名列表
     *
     * @param index 索引
     * @return 列名列表
     */
    public static List<String> indexColumnNames(DBIndex index) {
        List<String> names = new ArrayList<>();
        if (index.getColumns() != null) {
            for (Object obj : index.getColumns()) {
                if (obj instanceof DBIndexColumn ic) {
                    names.add(ic.getColumnName());
                } else if (obj instanceof DBColumn dc) {
                    names.add(dc.getName());
                } else if (obj != null) {
                    names.add(obj.toString());
                }
            }
        }
        return names;
    }

    public static String normalizeEvents(String events) {
        String[] parts = events.split("[/,]");
        List<String> list = new ArrayList<>();
        for (String p : parts) {
            if (!p.trim().isEmpty()) {
                list.add(p.trim().toUpperCase(Locale.ROOT));
            }
        }
        return String.join(", ", list);
    }

    /**
     * IRIS 无十六进制二进制字面量，将字节按 ISO-8859-1 单字节字符映射写入单引号字面量
     *
     * @param bytes 字节数组
     * @return 单引号字面量
     */
    public static String binaryLiteral(byte[] bytes) {
        if (bytes == null) {
            return "NULL";
        }
        StringBuilder sb = new StringBuilder(bytes.length + 2);
        sb.append('\'');
        for (byte b : bytes) {
            char c = (char) (b & 0xFF);
            if (c == '\'') {
                sb.append("''");
            } else {
                sb.append(c);
            }
        }
        sb.append('\'');
        return sb.toString();
    }

    /**
     * 通用 SQL 字面量（不带末尾分号）
     *
     * @param value 值
     * @return SQL 字面量
     */
    public static String sqlLiteral(Object value) {
        if (value == null) {
            return "NULL";
        }
        Object std = value;
        if (std instanceof Clob clob) {
            try {
                std = clob.getSubString(1, Math.toIntExact(clob.length()));
            } catch (SQLException ex) {
                throw new IllegalStateException("Failed to read CLOB value", ex);
            }
        } else if (std instanceof Blob blob) {
            try {
                std = blob.getBytes(1, Math.toIntExact(blob.length()));
            } catch (SQLException ex) {
                throw new IllegalStateException("Failed to read BLOB value", ex);
            }
        }
        if (std instanceof byte[] bytes) {
            return binaryLiteral(bytes);
        }
        if (std instanceof Boolean b) {
            return b ? "1" : "0";
        }
        if (std instanceof Number) {
            return std.toString();
        }
        if (std instanceof Timestamp || std instanceof Date || std instanceof Time
                || std instanceof LocalDateTime || std instanceof LocalDate || std instanceof LocalTime) {
            return "'" + std.toString() + "'";
        }
        String s = std.toString();
        if ("CURRENT_TIMESTAMP".equalsIgnoreCase(s) || "CURRENT_DATE".equalsIgnoreCase(s) || "CURRENT_TIME".equalsIgnoreCase(s)) {
            return s.toUpperCase(Locale.ROOT);
        }
        return "'" + escapeSql(s) + "'";
    }

    /**
     * 查询结果字段解析（物化类型元数据）
     *
     * @param resultSet 结果集
     * @return 字段列表
     */
    public static DBColumns<IrisColumn> parseColumns(ResultSet resultSet) throws SQLException {
        ResultSetMetaData md = resultSet.getMetaData();
        DBColumns<IrisColumn> columns = new DBColumns<>();
        for (int i = 1; i <= md.getColumnCount(); i++) {
            IrisColumn column = new IrisColumn();
            String label = md.getColumnLabel(i);
            String typeName = md.getColumnTypeName(i);
            int scale = md.getScale(i);
            Integer size = md.getPrecision(i);
            String type = StringUtil.isBlank(typeName) ? "" : typeName.toUpperCase(Locale.ROOT);
            if ("TIME".equals(type)) {
                column.setSize(scale > 0 ? scale : null);
            } else if ("TIMESTAMP".equals(type) || "DATETIME".equals(type)) {
                size = null;
            } else if ("LONGVARCHAR".equals(type) || "LONGVARBINARY".equals(type)) {
                size = null;
            }
            column.parseKey("");
            column.setName(label);
            column.setType(type);
            column.setSize(size);
            column.setDigits(scale);
            column.setTableName(md.getTableName(i));
            column.setSchema(md.getSchemaName(i));
            column.setAutoIncrement(md.isAutoIncrement(i));
            column.setNullable(md.isNullable(i) == ResultSetMetaData.columnNullable);
            columns.add(column);
        }
        return columns;
    }

    /**
     * 补齐查询结果字段注释、自增和主键信息
     *
     * @param connection 连接
     * @param schema     模式
     * @param tableName  表名
     * @param columns    查询字段
     */
    public static void enrichColumnMetadata(Connection connection, String schema, String tableName,
                                            DBColumns<IrisColumn> columns) throws SQLException {
        if (connection == null || StringUtil.isBlank(tableName) || columns == null || columns.isEmpty()) {
            return;
        }
        String effectiveSchema = StringUtil.isNotBlank(schema) ? schema : "SQLUser";
        try (ResultSet rs = connection.getMetaData().getColumns(null, effectiveSchema, tableName, null)) {
            while (rs.next()) {
                IrisColumn col = columns.column(rs.getString("COLUMN_NAME"));
                if (col == null) {
                    continue;
                }
                String typeName = rs.getString("TYPE_NAME");
                if (StringUtil.isNotBlank(typeName)) {
                    col.setType(typeName.toUpperCase(Locale.ROOT));
                }
                int digits = rs.getInt("DECIMAL_DIGITS");
                int size = rs.getInt("COLUMN_SIZE");
                if ("TIME".equalsIgnoreCase(col.getType())) {
                    col.setSize(digits > 0 ? digits : null);
                } else if ("TIMESTAMP".equalsIgnoreCase(col.getType())) {
                    col.setSize(null);
                }
                col.setDigits(digits);
                col.setNullable(rs.getInt("NULLABLE") != 0);
                col.setComment(cleanColumnComment(rs.getString("COLUMN_NAME"), rs.getString("REMARKS")));
                boolean ai = "YES".equalsIgnoreCase(rs.getString("IS_AUTOINCREMENT"));
                col.setAutoIncrement(ai);
                if (ai) {
                    String rawDef = rs.getString("COLUMN_DEF");
                    col.setAutoIncrementType(StringUtil.isNotBlank(rawDef) ? "IDENTITY" : "AUTO_INCREMENT");
                }
            }
        }
        try (ResultSet rs = connection.getMetaData().getPrimaryKeys(null, effectiveSchema, tableName)) {
            while (rs.next()) {
                IrisColumn col = columns.column(rs.getString("COLUMN_NAME"));
                if (col != null) {
                    col.setPrimaryKey(true);
                }
            }
        }
        for (IrisColumn col : columns) {
            if (StringUtil.isBlank(col.getSchema())) {
                col.setSchema(effectiveSchema);
            }
        }
    }

    /**
     * 例程参数类型字符串
     *
     * @param param 参数
     * @return 类型 SQL
     */
    public static String routineType(DBRoutineParam param) {
        return columnType(param.getType(), param.getSize(), param.getDigits());
    }

}
