package cn.oyzh.easyshell.data.derby.handler;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db.data.ShellDataFileUtil;
import cn.oyzh.easyshell.data.derby.util.DerbySqlSchemaRewriter;
import cn.oyzh.easyshell.derby.generator.DerbyGeneratorUtil;
import cn.oyzh.easyshell.derby.ShellDerbyClient;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.data.handler.DBDataRunFileHandler;
import cn.oyzh.fx.db.sql.DBSqlParser;

import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Derby SQL 文件执行处理器。
 *
 * @since 2026-11-29
 *
 * @author oyzh
 */
public class ShellDerbyDataRunSqlFileHandler extends DBDataRunFileHandler<String> {

    private static final Pattern CREATE_SCHEMA = Pattern.compile(
            "(?is)^\\s*CREATE\\s+SCHEMA\\s+(?:IF\\s+NOT\\s+EXISTS\\s+)?"
                    + "(?:\"((?:[^\"]|\"\")*+)\"|([A-Za-z_][\\w$]*))\\s*;?\\s*$");

    private static final Pattern CREATE_TRIGGER = Pattern.compile(
            "(?is)^\\s*CREATE\\s+(?:FORCE\\s+)?TRIGGER\\s+"
                    + "(?:(?:\"((?:[^\"]|\"\")*+)\"|([A-Za-z_][\\w$]*))\\s*\\.\\s*)?"
                    + "(?:\"((?:[^\"]|\"\")*+)\"|([A-Za-z_][\\w$]*))");

    private final ShellDerbyClient client;

    /**
     * 构造DerbyDataRunSqlFileHandler实例
     *
     * @param client 客户端
     * @param dbName 数据库名称
     */
    public ShellDerbyDataRunSqlFileHandler(ShellDerbyClient client, String dbName) {
        super(DBDialect.DERBY);
        this.dbName = dbName;
        this.client = client;
        this.schema = client.schemaName(dbName);
    }

    @Override
    protected void doActionInternal() throws Exception {
        this.message("Run SQL File Starting");
        try {
            String content = ShellDataFileUtil.readUtf8String(this.file);
            String sourceSchema = DerbySqlSchemaRewriter.sourceSchema(content);
            List<String> sqlList = DBSqlParser.parseSql(content, DBDialect.DERBY);
            for (String sql : sqlList) {
                this.checkInterrupt();
                if (StringUtil.isBlank(sql)) {
                    continue;
                }
                try {
                    sql = DerbySqlSchemaRewriter.rewriteStatement(
                            sql, sourceSchema, this.schema);
                    // Derby 不支持 CREATE SCHEMA IF NOT EXISTS，且模式已存在时应跳过创建
                    sql = this.normalizeCreateSchema(sql);
                    if (sql == null) {
                        this.processedIncr();
                        continue;
                    }
                    // 新增记录用批量处理，避免逐条事务提交
                    if (StringUtil.startWithIgnoreCase(sql.stripLeading(), "INSERT INTO ")) {
                        this.addInsert(sql);
                    } else {
                        // 先执行已缓存的插入，保证 SQL 文件的执行顺序
                        this.doBatchInsert();
                        if (this.isSchemaStatement(sql)) {
                            // 目标 schema 尚不存在时不能先切换到该 schema，这里固定用客户端默认模式执行
                            this.client.executeSqlSimple(null, this.client.schema(), sql);
                        } else {
                            String dropTrigger = this.dropTriggerSql(sql);
                            if (dropTrigger != null) {
                                try {
                                    this.client.executeSqlSimple(null, this.schema, dropTrigger);
                                } catch (Exception dropEx) {
                                    // 触发器尚不存在时 Derby 的 DROP TRIGGER 会报错，继续执行 CREATE TRIGGER
                                    JulLog.debug("Drop derby trigger before create skipped: {}", dropEx.getMessage());
                                }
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
     * 规范化 CREATE SCHEMA 语句，兼容 IF NOT EXISTS 并跳过已存在的模式。
     *
     * @param sql SQL
     * @return 规范化后的 SQL，无需执行时返回 null
     */
    private String normalizeCreateSchema(String sql) {
        Matcher matcher = CREATE_SCHEMA.matcher(sql);
        if (!matcher.matches()) {
            return sql;
        }
        String schema = StringUtil.blankToDefault(
                unquote(matcher.group(1)), unquote(matcher.group(2)));
        if (StringUtil.isBlank(schema)) {
            return sql;
        }
        if (this.client.findSchema(schema) != null) {
            return null;
        }
        return "CREATE SCHEMA " + DerbyGeneratorUtil.quote(schema);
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
        return "DROP TRIGGER "
                + DerbyGeneratorUtil.qualified(schema, trigger);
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
