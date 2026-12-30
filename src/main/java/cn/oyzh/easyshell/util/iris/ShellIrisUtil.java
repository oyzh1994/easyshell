package cn.oyzh.easyshell.util.iris;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.fx.db.data.handler.DataHandler;
import cn.oyzh.easyshell.iris.ShellIrisClient;
import cn.oyzh.easyshell.iris.object.IrisColumn;
import cn.oyzh.easyshell.iris.ShellIrisHelper;
import cn.oyzh.easyshell.iris.object.IrisForeignKey;
import cn.oyzh.easyshell.iris.object.IrisRecord;
import cn.oyzh.easyshell.iris.object.IrisRecordPrimaryKey;
import cn.oyzh.easyshell.iris.object.IrisTable;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.param.DBForeignKeySelectParam;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import cn.oyzh.common.function.ExceptionConsumer;

/**
 * InterSystems IRIS工具类
 *
 * @author oyzh
 * @since 2026-12-30
 */
public class ShellIrisUtil {

    private static final Pattern INSERT_TARGET_PATTERN = Pattern.compile("(?is)^\\s*INSERT\\s+INTO\\s+(?:\"([^\"]+)\"|([A-Za-z0-9_$]+))(?:\\s*\\.\\s*(?:\"([^\"]+)\"|([A-Za-z0-9_$]+)))?");

    private ShellIrisUtil() {
    }

    /**
     * 生成删除例程SQL（IRIS DROP FUNCTION/PROCEDURE 不带参数签名）
     */
    public static String dropRoutineSql(String schema, String name, List<?> params, boolean procedure) {
        return (procedure ? "DROP PROCEDURE IF EXISTS " : "DROP FUNCTION IF EXISTS ") + ShellIrisHelper.qualify(schema, name);
    }

    /**
     * IRIS 无外键 NOCHECK/ENABLE 语法，返回空列表由调用方跳过
     */
    public static List<String> constraintDdl(String schema, String tableName, List<String> constraints, boolean enable) {
        return List.of();
    }

    public static List<String> selectSelfReferenceConstraintNames(ShellIrisClient client, String database, String schema, String tableName) {
        List<String> names = new ArrayList<>();
        if (client == null || StringUtil.isBlank(schema) || StringUtil.isBlank(tableName)) {
            return names;
        }
        List<IrisForeignKey> fks = client.selectForeignKeys(new DBForeignKeySelectParam(database, schema, tableName));
        if (CollectionUtil.isNotEmpty(fks)) {
            for (IrisForeignKey fk : fks) {
                if (fk != null && StringUtil.isNotBlank(fk.getName()) && StringUtil.equalsIgnoreCase(fk.getReferencedTable(), tableName)) {
                    names.add(fk.getName());
                }
            }
        }
        return names;
    }

    private static String unquoteIdentifier(String s) {
        if (s == null) {
            return null;
        }
        String t = s.trim();
        if (t.length() >= 2 && t.charAt(0) == '"' && t.charAt(t.length() - 1) == '"') {
            return t.substring(1, t.length() - 1).replace("\"\"", "\"");
        }
        if (t.length() >= 2 && t.charAt(0) == '[' && t.charAt(t.length() - 1) == ']') {
            return t.substring(1, t.length() - 1);
        }
        return t;
    }

    public static String[] parseInsertTarget(String sql) {
        if (StringUtil.isBlank(sql)) {
            return null;
        }
        Matcher m = INSERT_TARGET_PATTERN.matcher(stripLeadingSqlComments(sql).trim());
        if (!m.find()) {
            return null;
        }
        String p1 = firstNonNull(m.group(1), m.group(2), null);
        String p2 = firstNonNull(m.group(3), m.group(4), null);
        return p2 == null ? new String[]{null, unquoteIdentifier(p1)} : new String[]{unquoteIdentifier(p1), unquoteIdentifier(p2)};
    }

    private static String firstNonNull(String a, String b, String c) {
        if (a != null) {
            return a;
        }
        if (b != null) {
            return b;
        }
        return c;
    }

    public static String replaceSchemaForDdl(String sql, String source, String target) {
        if (StringUtil.isBlank(sql) || StringUtil.isBlank(source) || StringUtil.isBlank(target)
                || StringUtil.equalsIgnoreCase(source, target)) {
            return sql;
        }
        String r = sql.replace("\"" + source + "\".", "\"" + target + "\".");
        Pattern unquoted = Pattern.compile("(?i)(?<![A-Za-z0-9_$\"']) " + Pattern.quote(source) + "\\s*\\.".replace(" ", ""));
        Matcher m = unquoted.matcher(r);
        StringBuffer sb = new StringBuffer();
        while (m.find()) {
            m.appendReplacement(sb, Matcher.quoteReplacement(target) + ".");
        }
        m.appendTail(sb);
        return sb.toString();
    }

    public static String stripLeadingSqlComments(String sql) {
        if (sql == null) {
            return null;
        }
        String s = sql;
        boolean changed = true;
        while (changed) {
            changed = false;
            s = s.stripLeading();
            if (s.startsWith("--")) {
                int nl = s.indexOf('\n');
                s = nl >= 0 ? s.substring(nl + 1) : "";
                changed = true;
            } else if (s.startsWith("/*")) {
                int end = s.indexOf("*/");
                if (end >= 0) {
                    s = s.substring(end + 2);
                    changed = true;
                }
            }
        }
        return s;
    }

    /**
     * 按 IRIS SQL 语法切分脚本：支持单/双引号字符串、-- 和 block comments 注释、BEGIN...END 块深度与 LANGUAGE OBJECTSCRIPT {...} 花括号深度。
     * 返回语句不带末尾分号。
     */
    public static List<String> splitSqlBatches(String sql) {
        List<String> result = new ArrayList<>();
        if (StringUtil.isBlank(sql)) {
            return result;
        }
        int start = 0;
        List<String> blockStack = new ArrayList<>();
        int braceDepth = 0;
        boolean inSingle = false;
        boolean inDouble = false;
        boolean inLineComment = false;
        boolean inBlockComment = false;
        int len = sql.length();
        for (int i = 0; i < len; i++) {
            char c = sql.charAt(i);
            char next = i + 1 < len ? sql.charAt(i + 1) : '\0';
            if (inLineComment) {
                if (c == '\n') {
                    inLineComment = false;
                }
                continue;
            }
            if (inBlockComment) {
                if (c == '*' && next == '/') {
                    inBlockComment = false;
                    i++;
                }
                continue;
            }
            if (inSingle) {
                if (c == '\'') {
                    if (next == '\'') {
                        i++;
                    } else {
                        inSingle = false;
                    }
                }
                continue;
            }
            if (inDouble) {
                if (c == '"') {
                    if (next == '"') {
                        i++;
                    } else {
                        inDouble = false;
                    }
                }
                continue;
            }
            if (c == '-' && next == '-') {
                inLineComment = true;
                i++;
                continue;
            }
            if (c == '/' && next == '*') {
                inBlockComment = true;
                i++;
                continue;
            }
            if (c == '\'') {
                inSingle = true;
                continue;
            }
            if (c == '"') {
                inDouble = true;
                continue;
            }
            if (c == '{') {
                braceDepth++;
                continue;
            }
            if (c == '}' && braceDepth > 0) {
                braceDepth--;
                continue;
            }
            if (c == ';' && blockStack.isEmpty() && braceDepth == 0) {
                addBatch(result, sql.substring(start, i));
                start = i + 1;
                continue;
            }
            if (Character.isLetter(c) || c == '_') {
                int end = i + 1;
                while (end < len && (Character.isLetterOrDigit(sql.charAt(end)) || sql.charAt(end) == '_')) {
                    end++;
                }
                String word = sql.substring(i, end).toUpperCase(Locale.ROOT);
                if ("BEGIN".equals(word)) {
                    String rest = sql.substring(end, Math.min(len, end + 16)).stripLeading().toUpperCase(Locale.ROOT);
                    if (!rest.startsWith("TRANSACTION") && !rest.startsWith("WORK")) {
                        blockStack.add("BEGIN");
                    }
                } else if ("CASE".equals(word)) {
                    blockStack.add("CASE");
                } else if ("END".equals(word) && !blockStack.isEmpty()) {
                    String after = sql.substring(end).stripLeading().toUpperCase(Locale.ROOT);
                    if (!startsWithKeyword(after, "IF") && !startsWithKeyword(after, "WHILE") && !startsWithKeyword(after, "LOOP")) {
                        if (startsWithKeyword(after, "CASE")) {
                            if ("CASE".equals(blockStack.get(blockStack.size() - 1))) {
                                blockStack.remove(blockStack.size() - 1);
                            }
                        } else {
                            blockStack.remove(blockStack.size() - 1);
                        }
                    }
                }
                i = end - 1;
            }
        }
        addBatch(result, sql.substring(start));
        return result;
    }

    private static boolean startsWithKeyword(String after, String keyword) {
        if (!after.startsWith(keyword)) {
            return false;
        }
        if (after.length() == keyword.length()) {
            return true;
        }
        char next = after.charAt(keyword.length());
        return !Character.isLetterOrDigit(next) && next != '_';
    }

    private static void addBatch(List<String> result, String raw) {
        String s = stripLeadingSqlComments(raw).trim();
        while (s.endsWith(";")) {
            s = s.substring(0, s.length() - 1).trim();
        }
        if (!s.isEmpty() && !"GO".equalsIgnoreCase(s)) {
            result.add(s);
        }
    }

    public static IrisRecordPrimaryKey initPrimaryKey(DBColumns<IrisColumn> columns, IrisRecord record) {
        if (columns == null || record == null) {
            return null;
        }
        List<IrisColumn> pks = columns.primaryKeys();
        IrisColumn pkCol = CollectionUtil.isNotEmpty(pks) ? pks.get(0) : null;
        if (pkCol == null) {
            for (IrisColumn c : columns) {
                if (c.isPrimaryKey()) {
                    pkCol = c;
                    break;
                }
            }
        }
        if (pkCol == null) {
            return null;
        }
        Object original = record.getOriginal(pkCol.getName());
        Object current = record.getValue(pkCol.getName());
        Object data = original != null ? original : current;
        if (data == null) {
            return null;
        }
        IrisRecordPrimaryKey pk = new IrisRecordPrimaryKey();
        pk.setColumn(pkCol);
        pk.setColumnName(pkCol.getName());
        pk.setData(data);
        pk.setOriginalData(data);
        pk.setAutoIncrement(pkCol.isAutoIncrement());
        return pk;
    }

    public static void sortTablesByCallback(ShellIrisClient dbClient, List<IrisTable> tables, ExceptionConsumer<IrisTable> callback) throws Exception {
        List<IrisTable> sorted = topologicalSort(dbClient, tables, null);
        for (IrisTable table : sorted) {
            callback.accept(table);
        }
    }

    public static void sortTablesInHandler(List<IrisTable> tables, ShellIrisClient dbClient, DataHandler handler) throws InterruptedException {
        sortTablesInHandler(tables, null, dbClient, handler);
    }

    public static void sortTablesInHandler(List<IrisTable> tables, String dbName, ShellIrisClient dbClient, DataHandler handler) throws InterruptedException {
        if (CollectionUtil.isEmpty(tables)) {
            return;
        }
        List<IrisTable> sorted = topologicalSort(dbClient, tables, dbName);
        try {
            tables.clear();
            tables.addAll(sorted);
        } catch (UnsupportedOperationException ex) {
            throw new IllegalStateException("Table list must be mutable for FK topological sorting", ex);
        }
    }

    public interface ShellIrisSortCallback {
        void onTable(IrisTable table) throws Exception;
    }

    private static List<IrisTable> topologicalSort(ShellIrisClient dbClient, List<IrisTable> tables, String dbName) {
        Map<String, IrisTable> map = new LinkedHashMap<>();
        for (IrisTable t : tables) {
            if (t != null) {
                map.put(t.getName(), t);
            }
        }
        Map<String, Set<String>> parents = new HashMap<>();
        for (String name : map.keySet()) {
            parents.put(name, new HashSet<>());
        }
        try {
            for (IrisTable t : map.values()) {
                List<IrisForeignKey> fks = dbClient.selectForeignKeys(new DBForeignKeySelectParam(dbName, t.getSchema(), t.getName()));
                if (CollectionUtil.isNotEmpty(fks)) {
                    for (IrisForeignKey fk : fks) {
                        String refTable = fk.getReferencedTable();
                        if (StringUtil.isNotBlank(refTable) && map.containsKey(refTable) && !StringUtil.equalsIgnoreCase(refTable, t.getName())) {
                            parents.get(t.getName()).add(refTable);
                        }
                    }
                }
            }
        } catch (Exception ex) {
            return new ArrayList<>(map.values());
        }
        List<IrisTable> out = new ArrayList<>();
        Set<String> done = new HashSet<>();
        while (out.size() < map.size()) {
            boolean progressed = false;
            for (Map.Entry<String, IrisTable> e : map.entrySet()) {
                if (done.contains(e.getKey())) {
                    continue;
                }
                if (done.containsAll(parents.get(e.getKey()))) {
                    done.add(e.getKey());
                    out.add(e.getValue());
                    progressed = true;
                }
            }
            if (!progressed) {
                for (Map.Entry<String, IrisTable> e : map.entrySet()) {
                    if (!done.contains(e.getKey())) {
                        done.add(e.getKey());
                        out.add(e.getValue());
                    }
                }
            }
        }
        return out;
    }
}
