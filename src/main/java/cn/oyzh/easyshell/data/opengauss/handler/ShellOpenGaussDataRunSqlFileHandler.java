package cn.oyzh.easyshell.data.opengauss.handler;

import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db.data.ShellDataFileUtil;
import cn.oyzh.easyshell.opengauss.ShellOpenGaussClient;
import cn.oyzh.easyshell.util.opengauss.ShellOpenGaussUtil;
import cn.oyzh.fx.db.data.handler.DBDataRunFileHandler;

import java.io.BufferedReader;
import java.util.List;
import java.util.regex.Pattern;

/**
 * OpenGauss执行SQL文件处理器
 *
 * @author oyzh
 * @since 2026-11-06
 */
public class ShellOpenGaussDataRunSqlFileHandler extends DBDataRunFileHandler<String> {

    /**
     * 数据库客户端
     */
    private final ShellOpenGaussClient dbClient;

    /**
     * 旧版本转储文件中的 DROP DOMAIN（openGauss内核未支持），兼容转换为 DROP TYPE
     */
    private static final Pattern DROP_DOMAIN_PATTERN = Pattern.compile(
            "(?is)^((?:\\s|--[^\\r\\n]*(?:\\r?\\n|$)|/\\*.*?\\*/)*)DROP(\\s+)DOMAIN\\b");

    /**
     * 转储文件头中标识的源模式
     */
    private String sourceSchema;

    /**
     * 构造 OpenGauss执行SQL文件处理器
     *
     * @param dbClient 数据库客户端
     * @param schema   模式名称
     */
    public ShellOpenGaussDataRunSqlFileHandler(ShellOpenGaussClient dbClient, String schema) {
        this(dbClient, null, schema);
    }

    /**
     * 构造 OpenGauss执行SQL文件处理器
     *
     * @param dbClient 数据库客户端
     * @param database 库名称
     * @param schema   模式名称
     */
    public ShellOpenGaussDataRunSqlFileHandler(ShellOpenGaussClient dbClient, String database, String schema) {
        super(DBDialect.OPENGAUSS);
        this.schema = schema;
        this.dbName = database;
        this.dbClient = dbClient;
    }

    @Override
    protected void doActionInternal() throws Exception {
        this.message("Run Sql File Starting");
        // 文件读取
        try (BufferedReader reader = ShellDataFileUtil.getUtf8Reader(this.file)) {
            // 未处理完的sql
            StringBuilder builder = new StringBuilder();
            // 执行
            while (reader.ready()) {
                try {
                    // 检查中断
                    this.checkInterrupt();
                    String line = reader.readLine();
                    if (line == null) {
                        break;
                    }
                    String stripped = line.strip();
                    // 识别 EasyShell 转储文件头中的源模式，执行时自动转换为当前模式
                    if (this.sourceSchema == null && stripped.startsWith("Source Schema")) {
                        int index = stripped.indexOf(':');
                        if (index >= 0) {
                            String value = stripped.substring(index + 1).trim();
                            if (value.length() >= 2 && value.startsWith("\"") && value.endsWith("\"")) {
                                value = value.substring(1, value.length() - 1);
                            }
                            this.sourceSchema = value;
                        }
                    }
                    // 语句之间的注释和空行直接忽略
                    if (builder.toString().isBlank()) {
                        if (stripped.isEmpty() || stripped.startsWith("--")) {
                            continue;
                        }
                    }
                    if (!builder.isEmpty()) {
                        builder.append("\n");
                    }
                    builder.append(line);
                    // 按OpenGauss语句结束符拆分，支持$$引用函数体、字符串、注释等
                    int end;
                    while ((end = this.indexOfStatementEnd(builder)) >= 0) {
                        String sql = builder.substring(0, end).strip();
                        builder.delete(0, end + 1);
                        if (sql.isEmpty()) {
                            continue;
                        }
                        if (!this.executeStatement(sql)) {
                            // 不继续执行后续语句
                            this.message("Run Sql File Finished");
                            return;
                        }
                    }
                } catch (InterruptedException ex) {
                    throw ex;
                } catch (Exception ex) {
                    this.exception(ex);
                    this.processedDecr();
                    if (!this.continueWithErrors) {
                        break;
                    }
                    StringUtil.clear(builder);
                    this.getInsertList().clear();
                }
            }
            // 执行剩余的sql
            String rest = builder.toString().strip();
            if (!rest.isEmpty() && this.hasExecutableSql(rest)) {
                this.executeStatement(rest);
            }
            // 收尾批量插入
            this.doBatchInsert();
        } finally {
            this.message("Run Sql File Finished");
        }
    }

    /**
     * 执行一条sql
     *
     * @param sql sql语句
     * @return 是否继续执行
     * @throws Exception 异常
     */
    private boolean executeStatement(String sql) throws Exception {
        try {
            // 转储文件的源模式与当前模式不一致时，自动重写模式限定
            if (StringUtil.isNotBlank(this.sourceSchema)
                    && !StringUtil.equalsIgnoreCase(this.sourceSchema, this.schema)) {
                sql = ShellOpenGaussUtil.replaceSchema(sql, this.sourceSchema, this.schema);
                // pg_get_serial_sequence 的表名是字符串字面量，需单独替换其中的模式限定
                if (sql.contains("pg_get_serial_sequence(")) {
                    sql = sql.replace("\"" + this.sourceSchema + "\".", "\"" + this.schema + "\".");
                }
            }
            // 新增记录用批量处理
            if (StringUtil.startWithIgnoreCase(sql, "INSERT INTO ")) {
                this.addInsert(sql);
                return true;
            }
            // 执行其他语句前先落盘批量插入，保证语句顺序
            this.doBatchInsert();
            // openGauss内核不支持 DROP DOMAIN（报 DOMAIN is not yet supported），兼容旧转储文件改为 DROP TYPE
            sql = DROP_DOMAIN_PATTERN.matcher(sql).replaceFirst("$1DROP$2TYPE");
            this.dbClient.executeSqlSimple(this.dbName, this.schema, sql);
            this.processedIncr();
            return true;
        } catch (InterruptedException ex) {
            throw ex;
        } catch (Exception ex) {
            this.exception(ex);
            this.processedDecr();
            this.getInsertList().clear();
            return this.continueWithErrors;
        }
    }

    /**
     * 是否包含可执行sql（排除纯注释内容）
     *
     * @param sql sql内容
     * @return 结果
     */
    private boolean hasExecutableSql(String sql) {
        for (String line : sql.lines().toList()) {
            String stripped = line.strip();
            if (!stripped.isEmpty() && !stripped.startsWith("--")) {
                return true;
            }
        }
        return false;
    }

    /**
     * 查找语句结束符位置
     *
     * <p>扫描时忽略字符串、双引号标识符、行注释、块注释以及OpenGauss的$$（或$tag$）引用内容；
     * 存储过程定义以单独一行的 / 结束。</p>
     *
     * @param sql sql内容
     * @return 结束符位置，未结束返回-1
     */
    private int indexOfStatementEnd(CharSequence sql) {
        return ShellOpenGaussUtil.indexOfStatementEnd(sql);
    }

    @Override
    public void doBatchInsert(List<String> list, boolean parallel) throws Exception {
        try {
            int result = this.dbClient.insertBatch(this.dbName, this.schema, list, parallel);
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
}
