package cn.oyzh.easyshell.data.hsqldb.handler;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db.data.ShellDataFileUtil;
import cn.oyzh.easyshell.data.hsqldb.util.HsqldbSqlSchemaRewriter;
import cn.oyzh.easyshell.hsqldb.generator.HsqldbGeneratorUtil;
import cn.oyzh.easyshell.hsqldb.ShellHsqldbClient;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.data.handler.DBDataRunFileHandler;
import cn.oyzh.fx.db.sql.DBSqlParser;

import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Hsqldb SQL 文件执行处理器。
 *
 * @since 2026-12-31
 *
 * @author oyzh
 */
public class ShellHsqldbDataRunSqlFileHandler extends DBDataRunFileHandler<String> {

    private static final Pattern CREATE_TRIGGER = Pattern.compile(
            "(?is)^\\s*CREATE\\s+(?:FORCE\\s+)?TRIGGER\\s+"
                    + "(?:(?:\"((?:[^\"]|\"\")*+)\"|([A-Za-z_][\\w$]*))\\s*\\.\\s*)?"
                    + "(?:\"((?:[^\"]|\"\")*+)\"|([A-Za-z_][\\w$]*))");

    private static final Pattern UUID_LITERAL = Pattern.compile(
            "(?i)[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}");

    private final ShellHsqldbClient client;

    /**
     * 构造HsqldbDataRunSqlFileHandler实例
     *
     * @param client 客户端
     * @param dbName 数据库名称
     */
    public ShellHsqldbDataRunSqlFileHandler(ShellHsqldbClient client, String dbName) {
        super(DBDialect.HSQLDB);
        this.dbName = dbName;
        this.client = client;
        this.schema = client.schemaName(dbName);
    }

    @Override
    protected void doActionInternal() throws Exception {
        this.message("Run SQL File Starting");
        try {
            String content = ShellDataFileUtil.readUtf8String(this.file);
            String sourceSchema = HsqldbSqlSchemaRewriter.sourceSchema(content);
            List<String> sqlList = DBSqlParser.parseSql(content, DBDialect.HSQLDB);
            for (String sql : sqlList) {
                this.checkInterrupt();
                if (StringUtil.isBlank(sql)) {
                    continue;
                }
                try {
                    sql = HsqldbSqlSchemaRewriter.rewriteStatement(
                            sql, sourceSchema, this.schema);
                    sql = this.quoteUuidLiterals(sql);
                    // 新增记录用批量处理，避免逐条事务提交
                    if (StringUtil.startWithIgnoreCase(sql.stripLeading(), "INSERT INTO ")) {
                        this.addInsert(sql);
                    } else {
                        // 先执行已缓存的插入，保证 SQL 文件的执行顺序；
                        // 批量插入失败不能阻断当前 DDL，否则后面的依赖对象会级联报错
                        try {
                            this.doBatchInsert();
                        } catch (Exception ex) {
                            this.exception(ex);
                            if (!this.isContinueWithErrors()) {
                                break;
                            }
                        }
                        if (this.isSchemaStatement(sql)) {
                            // 目标 schema 尚不存在时不能先切换到该 schema，这里固定用客户端默认模式执行
                            this.client.executeSqlSimple(null, this.client.schema(), sql);
                        } else {
                            String dropTrigger = this.dropTriggerSql(sql);
                            if (dropTrigger != null) {
                                this.client.executeSqlSimple(null, this.schema, dropTrigger);
                            }
                            this.client.executeSqlSimple(null, this.schema, sql);
                        }
                        this.processedIncr();
                    }
                } catch (Exception ex) {
                    this.processedDecr();
                    this.exception(ex);
                    if (!this.isContinueWithErrors()) {
                        break;
                    }
                    this.getInsertList().clear();
                }
            }
            // 收尾批量插入
            this.doBatchInsert();
        } catch (Exception ex) {
            this.handleFailure(ex, false);
        } finally {
            this.message("Run SQL File Finished");
        }
    }

    @Override
    public void doBatchInsert(List<String> list, boolean parallel) throws Exception {
        try {
            int result = this.client.insertBatch(null, this.schema, list, parallel);
            this.processedIncr(result);
        } catch (Exception ex) {
            this.processedDecr(list.size());
            throw ex;
        }
    }

    @Override
    public boolean enableParallel() {
        return false;
    }

    /**
     * 判断是否为SchemaStatement
     *
     * @param sql SQL
     * @return 是否满足条件
     */
    private boolean isSchemaStatement(String sql) {
        String value = sql.stripLeading().toUpperCase(Locale.ROOT);
        return value.startsWith("CREATE SCHEMA ")
                || value.startsWith("ALTER SCHEMA ")
                || value.startsWith("DROP SCHEMA ")
                || value.startsWith("SET SCHEMA ");
    }

    /**
     * 获取dropTriggerSQL
     *
     * @param sql SQL
     * @return 结果字符串
     */
    private String dropTriggerSql(String sql) {
        Matcher matcher = CREATE_TRIGGER.matcher(sql);
        if (!matcher.find()) {
            return null;
        }
        String schema = StringUtil.blankToDefault(
                unquote(matcher.group(1)), unquote(matcher.group(2)));
        String trigger = StringUtil.blankToDefault(
                unquote(matcher.group(3)), unquote(matcher.group(4)));
        if (StringUtil.isBlank(trigger)) {
            return null;
        }
        if (StringUtil.isBlank(schema)) {
            schema = this.schema;
        }
        return "DROP TRIGGER IF EXISTS "
                + HsqldbGeneratorUtil.qualified(schema, trigger);
    }

    /**
     * 兼容旧版转储中未加引号的 UUID 字面量。
     *
     * @param sql SQL
     * @return 处理后的 SQL
     */
    private String quoteUuidLiterals(String sql) {
        if (StringUtil.isBlank(sql) || sql.indexOf('-') < 0) {
            return sql;
        }
        StringBuilder result = new StringBuilder(sql.length() + 8);
        int index = 0;
        while (index < sql.length()) {
            char ch = sql.charAt(index);
            if (ch == '\'' || ch == '"') {
                int end = this.skipQuoted(sql, index, ch);
                result.append(sql, index, end);
                index = end;
            } else if (ch == '-' && index + 1 < sql.length() && sql.charAt(index + 1) == '-') {
                int end = sql.indexOf('\n', index);
                end = end < 0 ? sql.length() : end;
                result.append(sql, index, end);
                index = end;
            } else if (ch == '/' && index + 1 < sql.length() && sql.charAt(index + 1) == '*') {
                int end = sql.indexOf("*/", index + 2);
                end = end < 0 ? sql.length() : end + 2;
                result.append(sql, index, end);
                index = end;
            } else if (isIdentifierPart(ch) && (index == 0 || !isIdentifierPart(sql.charAt(index - 1)))) {
                Matcher matcher = UUID_LITERAL.matcher(sql);
                matcher.region(index, sql.length());
                if (matcher.lookingAt()
                        && (matcher.end() == sql.length() || !isIdentifierPart(sql.charAt(matcher.end())))) {
                    result.append('\'').append(matcher.group()).append('\'');
                    index = matcher.end();
                    continue;
                }
                result.append(ch);
                index++;
            } else {
                result.append(ch);
                index++;
            }
        }
        return result.toString();
    }

    /**
     * 判断是否为标识符字符。
     *
     * @param ch 字符
     * @return 是否满足条件
     */
    private static boolean isIdentifierPart(char ch) {
        return Character.isLetterOrDigit(ch) || ch == '_' || ch == '$';
    }

    /**
     * 获取跳过引号内容后的位置。
     *
     * @param sql   SQL
     * @param start 起始位置
     * @param quote 引号
     * @return 结束位置
     */
    private int skipQuoted(String sql, int start, char quote) {
        int index = start + 1;
        while (index < sql.length()) {
            if (sql.charAt(index) == quote) {
                if (index + 1 < sql.length() && sql.charAt(index + 1) == quote) {
                    index += 2;
                    continue;
                }
                return index + 1;
            }
            index++;
        }
        return sql.length();
    }

    /**
     * 去除引号
     *
     * @param value 值
     * @return 结果字符串
     */
    private static String unquote(String value) {
        if (StringUtil.isBlank(value)) {
            return value;
        }
        return value.trim().replace("\"\"", "\"");
    }
}
