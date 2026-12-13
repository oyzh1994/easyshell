package cn.oyzh.easyshell.mongo.script;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.util.mongo.ShellMongoUtil;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * @author oyzh
 * @since 2026-06-29
 */
public class MongoScriptParser {

    private final String scriptContent;

    /**
     * mongosh 的 db.getSiblingDB 别名声明，例如：const demo = db.getSiblingDB('demo')
     */
    private static final Pattern SIBLING_ALIAS_PATTERN = Pattern.compile(
            "^\\s*(?:const|let|var)\\s+([A-Za-z_$][\\w$]*)\\s*=\\s*db\\.getSiblingDB\\(\\s*['\"]([^'\"]+)['\"]\\s*\\)\\s*;?\\s*$",
            Pattern.MULTILINE);

    /**
     * 行首的库对象成员：db.getSiblingDB('x').member 或 db.member
     */
    private static final Pattern LEADING_DB_MEMBER = Pattern.compile(
            "^(db(?:\\.getSiblingDB\\(['\"][^'\"]+['\"]\\))?)\\.([A-Za-z_$][\\w$]*)(.*)$", Pattern.DOTALL);

    /**
     * MongoScriptDatabase 暴露的方法名，不能当成集合名改写。
     */
    private static final Set<String> DATABASE_METHODS = Set.of(
            "getName", "getCollection", "createCollection", "drop", "dropDatabase",
            "runCommand", "createView", "aggregate", "watch", "listCollectionNames",
            "listCollections", "getUsers", "getUser", "dropUser", "createUser", "getSiblingDB");

    /**
     * 构造MongoScriptParser实例
     *
     * @param scriptContent scriptContent
     */
    public MongoScriptParser(String scriptContent) {
        this.scriptContent = scriptContent;
    }

    /**
     * 删除Comment
     *
     * @return 结果字符串
     */
    public String removeComment() {
        return ShellMongoUtil.removeComment(this.scriptContent);
    }

    /**
     * 解析Script
     *
     * @return 结果字符串
     */
    public List<String> parseScript() {
        String sqlContent = this.removeComment().strip();
        List<String> sqlList = new ArrayList<>();
        // druid无法解析这些语句，直接返回
        if (StringUtil.startWithAnyIgnoreCase(sqlContent,
                "show dbs",
                "show collections"
        )) {
            sqlList.add(sqlContent);
            return sqlList;
        }
        // mongosh 初始化脚本用 const alias = db.getSiblingDB('x') 声明别名并以 alias.xxx 开头。
        // 收集别名后把行首别名改写为 db.getSiblingDB('x')，无需跨 eval 的 JS 变量；
        // 再把行首的 db.<collection> 简写改写为 getCollection('x')。
        Map<String, String> aliases = collectAliases(sqlContent);
        List<String> normalizedLines = new ArrayList<>();
        for (String line : sqlContent.lines().toList()) {
            normalizedLines.add(normalizeLine(line, aliases));
        }
        // 按词法括号深度切分语句，避免 function(){...return a+b;...} 的内层分号提前截断。
        return splitStatements(normalizedLines);
    }

    /**
     * 收集别名到库名的映射。
     */
    private static Map<String, String> collectAliases(String script) {
        Map<String, String> aliases = new LinkedHashMap<>();
        Matcher matcher = SIBLING_ALIAS_PATTERN.matcher(script);
        while (matcher.find()) {
            aliases.put(matcher.group(1), matcher.group(2));
        }
        return aliases;
    }

    /**
     * 规范化单行：把行首别名展开为 db.getSiblingDB('x')，把行首集合简写改为 getCollection。
     * 只处理行首，字符串字面量（如 'complex.event.created'）保持原样。
     */
    private static String normalizeLine(String line, Map<String, String> aliases) {
        String stripped = line.stripLeading();
        int indent = line.length() - stripped.length();
        // 1) 行首别名 alias.<member>
        for (Map.Entry<String, String> entry : aliases.entrySet()) {
            String prefix = entry.getKey() + ".";
            if (stripped.startsWith(prefix)) {
                stripped = "db.getSiblingDB('" + entry.getValue() + "')." + stripped.substring(prefix.length());
                break;
            }
        }
        // 2) 行首 db.getSiblingDB('x').<member> 或 db.<member>，member 非方法时是集合名
        Matcher m = LEADING_DB_MEMBER.matcher(stripped);
        if (m.find()) {
            String prefix = m.group(1);
            String member = m.group(2);
            String rest = m.group(3);
            if (!DATABASE_METHODS.contains(member)) {
                String collection = member;
                if ("system".equals(member) && rest.startsWith(".js")) {
                    collection = "system.js";
                    rest = rest.substring(3);
                }
                stripped = prefix + ".getCollection('" + collection + "')" + rest;
            }
        }
        return " ".repeat(indent) + stripped;
    }

    /**
     * 按词法深度切分语句。分号仅在括号深度为 0、且不在字符串字面量里时才结束一条语句；
     * 只收集以 db. 开头的语句。保留每行原始文本（含缩进）。
     */
    private static List<String> splitStatements(List<String> lines) {
        List<String> statements = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        int depth = 0;
        char quote = 0;
        boolean escape = false;
        for (String line : lines) {
            current.append(line);
            for (int i = 0; i < line.length(); i++) {
                char c = line.charAt(i);
                if (quote != 0) {
                    if (escape) {
                        escape = false;
                    } else if (c == '\\') {
                        escape = true;
                    } else if (c == quote) {
                        quote = 0;
                    }
                    continue;
                }
                if (c == '\'' || c == '"' || c == '`') {
                    quote = c;
                } else if (c == '(' || c == '[' || c == '{') {
                    depth++;
                } else if (c == ')' || c == ']' || c == '}') {
                    depth--;
                } else if (c == ';' && depth == 0) {
                    String stmt = current.toString().strip();
                    if (stmt.startsWith("db.")) {
                        statements.add(current.toString());
                    }
                    current.setLength(0);
                }
            }
        }
        String tail = current.toString().strip();
        if (!tail.isEmpty() && tail.startsWith("db.")) {
            statements.add(current.toString());
        }
        return statements;
    }

    //    @Override
    //    public String parseSingleSql() throws Exception {
    //        String sql = this.removeComment();
    //        sql = sql.replace("\n", " ");
    //        return sql;
    //    }

    //    @Override
    //    public String prettySql() {
    //        return this.sqlContent;
    //    }

    /**
     * 获取Parser
     *
     * @param script 参数
     * @return 获取到的Parser
     */
    public static MongoScriptParser getParser(String script) {
        return new MongoScriptParser(script);
    }
}
