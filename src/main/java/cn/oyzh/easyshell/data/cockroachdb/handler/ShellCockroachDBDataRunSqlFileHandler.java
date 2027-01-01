package cn.oyzh.easyshell.data.cockroachdb.handler;

import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db.data.ShellDataFileUtil;
import cn.oyzh.easyshell.cockroachdb.ShellCockroachDBClient;
import cn.oyzh.easyshell.cockroachdb.object.CockroachDBSchema;
import cn.oyzh.easyshell.util.cockroachdb.ShellCockroachDBUtil;
import cn.oyzh.fx.db.data.handler.DBDataRunFileHandler;

import java.io.BufferedReader;
import java.util.List;

/**
 * CockroachDB执行SQL文件处理器
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellCockroachDBDataRunSqlFileHandler extends DBDataRunFileHandler<String> {

    /**
     * 数据库客户端
     */
    private final ShellCockroachDBClient dbClient;

    /**
     * 转储文件头中标识的源库
     */
    private String sourceDatabase;

    /**
     * 转储文件头中标识的源模式
     */
    private String sourceSchema;

    /**
     * 目标模式是否已检查
     */
    private boolean targetSchemaChecked;

    /**
     * 构造 CockroachDB执行SQL文件处理器
     *
     * @param dbClient 数据库客户端
     * @param schema   模式名称
     */
    public ShellCockroachDBDataRunSqlFileHandler(ShellCockroachDBClient dbClient, String schema) {
        this(dbClient, null, schema);
    }

    /**
     * 构造 CockroachDB执行SQL文件处理器
     *
     * @param dbClient 数据库客户端
     * @param database 库名称
     * @param schema   模式名称
     */
    public ShellCockroachDBDataRunSqlFileHandler(ShellCockroachDBClient dbClient, String database, String schema) {
        super(DBDialect.COCKROACHDB);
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
                    // 识别 EasyShell 转储文件头中的源库与源模式，执行时自动转换为当前库与当前模式
                    if (this.sourceDatabase == null && stripped.startsWith("Source Database")) {
                        this.sourceDatabase = this.parseHeaderValue(stripped);
                    }
                    if (this.sourceSchema == null && stripped.startsWith("Source Schema")) {
                        this.sourceSchema = this.parseHeaderValue(stripped);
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
                    // 按CockroachDB语句结束符拆分，支持$$引用函数体、字符串、注释等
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
     * 解析转储文件头中的键值。
     *
     * @param line 头部行
     * @return 值
     */
    private String parseHeaderValue(String line) {
        int index = line.indexOf(':');
        if (index < 0) {
            return null;
        }
        String value = line.substring(index + 1).trim();
        if (value.length() >= 2 && value.startsWith("\"") && value.endsWith("\"")) {
            value = value.substring(1, value.length() - 1);
        }
        return value;
    }

    /**
     * 转储文件执行到新模式时，若目标模式不存在则自动创建。
     */
    private void ensureTargetSchema() {
        if (this.targetSchemaChecked) {
            return;
        }
        this.targetSchemaChecked = true;
        if (StringUtil.isBlank(this.sourceSchema) || StringUtil.isBlank(this.schema)
                || this.dbClient.existSchema(this.dbName, this.schema)) {
            return;
        }
        CockroachDBSchema schema = new CockroachDBSchema();
        schema.setDbName(this.dbName);
        schema.setName(this.schema);
        this.dbClient.createSchema(schema);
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
            // 旧版转储文件可能带有 CockroachDB 不支持的 DROP TYPE ... CASCADE
            sql = ShellCockroachDBUtil.removeTypeDropCascade(sql);
            // 转储文件头存在源模式时，确保目标模式存在（运行到新模式下）
            this.ensureTargetSchema();
            // 转储文件的源库/源模式与当前目标不一致时，自动重写限定名（含视图、例程体与 REGCLASS 字面量）
            if (StringUtil.isNotBlank(this.sourceDatabase)
                    && StringUtil.isNotBlank(this.dbName)
                    && !StringUtil.equalsIgnoreCase(this.sourceDatabase, this.dbName)) {
                sql = ShellCockroachDBUtil.replaceDatabase(sql, this.sourceDatabase, this.dbName);
            }
            if (StringUtil.isNotBlank(this.sourceSchema)
                    && !StringUtil.equalsIgnoreCase(this.sourceSchema, this.schema)) {
                sql = ShellCockroachDBUtil.replaceSchema(sql, this.sourceSchema, this.schema);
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
     * <p>扫描时忽略字符串、双引号标识符、行注释、块注释以及CockroachDB的$$（或$tag$）引用内容。</p>
     *
     * @param sql sql内容
     * @return 结束符位置，未结束返回-1
     */
    private int indexOfStatementEnd(CharSequence sql) {
        int len = sql.length();
        State state = State.NORMAL;
        String dollarTag = null;
        for (int i = 0; i < len; ) {
            char c = sql.charAt(i);
            switch (state) {
                case NORMAL -> {
                    if (c == '-' && i + 1 < len && sql.charAt(i + 1) == '-') {
                        state = State.LINE_COMMENT;
                        i += 2;
                    } else if (c == '/' && i + 1 < len && sql.charAt(i + 1) == '*') {
                        state = State.BLOCK_COMMENT;
                        i += 2;
                    } else if (c == '\'') {
                        state = State.SINGLE_QUOTE;
                        i++;
                    } else if (c == '"') {
                        state = State.DOUBLE_QUOTE;
                        i++;
                    } else if (c == '$') {
                        dollarTag = this.readDollarTag(sql, i);
                        if (dollarTag == null) {
                            i++;
                        } else {
                            state = State.DOLLAR_QUOTE;
                            i += dollarTag.length();
                        }
                    } else if (c == ';') {
                        return i;
                    } else {
                        i++;
                    }
                }
                case SINGLE_QUOTE -> {
                    if (c == '\'') {
                        if (i + 1 < len && sql.charAt(i + 1) == '\'') {
                            i += 2;
                        } else {
                            state = State.NORMAL;
                            i++;
                        }
                    } else {
                        i++;
                    }
                }
                case DOUBLE_QUOTE -> {
                    if (c == '"') {
                        if (i + 1 < len && sql.charAt(i + 1) == '"') {
                            i += 2;
                        } else {
                            state = State.NORMAL;
                            i++;
                        }
                    } else {
                        i++;
                    }
                }
                case DOLLAR_QUOTE -> {
                    if (this.startsWith(sql, dollarTag, i)) {
                        i += dollarTag.length();
                        dollarTag = null;
                        state = State.NORMAL;
                    } else {
                        i++;
                    }
                }
                case LINE_COMMENT -> {
                    if (c == '\n') {
                        state = State.NORMAL;
                    }
                    i++;
                }
                case BLOCK_COMMENT -> {
                    if (c == '*' && i + 1 < len && sql.charAt(i + 1) == '/') {
                        state = State.NORMAL;
                        i += 2;
                    } else {
                        i++;
                    }
                }
            }
        }
        return -1;
    }

    /**
     * 读取$$引用标签
     *
     * @param sql   sql内容
     * @param index 起始位置
     * @return 标签，非$$引用返回null
     */
    private String readDollarTag(CharSequence sql, int index) {
        int next = -1;
        for (int i = index + 1; i < sql.length(); i++) {
            if (sql.charAt(i) == '$') {
                next = i;
                break;
            }
        }
        if (next < 0) {
            return null;
        }
        String tag = sql.subSequence(index, next + 1).toString();
        if (tag.length() == 2) {
            return tag;
        }
        String name = tag.substring(1, tag.length() - 1);
        return name.matches("[A-Za-z_][A-Za-z0-9_]*") ? tag : null;
    }

    /**
     * 判断字符串指定位置是否以目标内容开头
     *
     * @param sql    sql内容
     * @param target 目标内容
     * @param index  起始位置
     * @return 结果
     */
    private boolean startsWith(CharSequence sql, String target, int index) {
        if (target == null || index + target.length() > sql.length()) {
            return false;
        }
        for (int i = 0; i < target.length(); i++) {
            if (sql.charAt(index + i) != target.charAt(i)) {
                return false;
            }
        }
        return true;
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

    /**
     * 扫描状态
     */
    private enum State {
        NORMAL,
        SINGLE_QUOTE,
        DOUBLE_QUOTE,
        DOLLAR_QUOTE,
        LINE_COMMENT,
        BLOCK_COMMENT
    }
}
