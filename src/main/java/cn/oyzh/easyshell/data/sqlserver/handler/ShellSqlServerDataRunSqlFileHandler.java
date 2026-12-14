package cn.oyzh.easyshell.data.sqlserver.handler;

import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db.data.ShellDataFileUtil;
import cn.oyzh.easyshell.sqlserver.ShellSqlServerClient;
import cn.oyzh.easyshell.util.sqlserver.ShellSqlServerUtil;
import cn.oyzh.fx.db.data.handler.DBDataRunFileHandler;

import java.io.BufferedReader;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * SqlServer执行SQL文件处理器
 *
 * @author oyzh
 * @since 2026-11-06
 */
public class ShellSqlServerDataRunSqlFileHandler extends DBDataRunFileHandler<String> {

    /**
     * 数据库客户端
     */
    private final ShellSqlServerClient dbClient;

    /**
     * 转储文件头中标识的源模式
     */
    private String sourceSchema;

    /**
     * 【修复】本次运行已检查过自引用外键的表，避免每条 INSERT 重复查 catalog。
     */
    private final Set<String> checkedSelfRefTables = new LinkedHashSet<>();

    /**
     * 【修复】本次运行已禁用的自引用外键约束（表名 → 约束名），文件回放完毕后统一恢复。
     */
    private final Map<String, List<String>> disabledSelfRefConstraints = new LinkedHashMap<>();

    /**
     * 构造 SqlServer执行SQL文件处理器
     *
     * @param dbClient 数据库客户端
     * @param schema   模式名称
     */
    public ShellSqlServerDataRunSqlFileHandler(ShellSqlServerClient dbClient, String schema) {
        this(dbClient, null, schema);
    }

    /**
     * 构造 SqlServer执行SQL文件处理器
     *
     * @param dbClient 数据库客户端
     * @param database 库名称
     * @param schema   模式名称
     */
    public ShellSqlServerDataRunSqlFileHandler(ShellSqlServerClient dbClient, String database, String schema) {
        super(DBDialect.SQLSERVER);
        this.schema = schema;
        this.dbName = database;
        this.dbClient = dbClient;
    }

    @Override
    protected void doActionInternal() throws Exception {
        this.message("Run Sql File Starting");
        try {
            String content = ShellDataFileUtil.readUtf8String(this.file);
            this.sourceSchema = this.parseSourceSchema(content);
            for (String sql : ShellSqlServerUtil.splitSqlServerBatches(content)) {
                this.checkInterrupt();
                if (!this.executeStatement(sql)) {
                    break;
                }
            }
            this.doBatchInsert();
        } finally {
            // 【修复】无论成功失败都恢复本次禁用的自引用外键约束，避免约束停留在 NOCHECK。
            // 恢复失败单独上报，不遮蔽主流程异常。
            try {
                this.restoreSelfRefConstraints();
            } catch (Exception ex) {
                this.exception(ex);
            }
            this.message("Run Sql File Finished");
        }
    }

    /**
     * 解析转储文件头中的源模式。
     *
     * @param content 参数
     */
    private String parseSourceSchema(String content) {
        for (String line : content.lines().toList()) {
            String stripped = line.strip();
            if (stripped.startsWith("Source Schema")) {
                int index = stripped.indexOf(':');
                if (index >= 0) {
                    String value = stripped.substring(index + 1).trim();
                    if (value.length() >= 2 && value.startsWith("\"") && value.endsWith("\"")) {
                        value = value.substring(1, value.length() - 1);
                    }
                    return value;
                }
            }
        }
        return null;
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
            sql = ShellSqlServerUtil.stripLeadingSqlComments(sql);
            if (StringUtil.isBlank(sql)) {
                return true;
            }
            // 转储文件的源模式与当前模式不一致时，自动重写模式限定
            if (StringUtil.isNotBlank(this.sourceSchema)
                    && !StringUtil.equalsIgnoreCase(this.sourceSchema, this.schema)) {
                sql = ShellSqlServerUtil.replaceSchemaForDdl(sql, this.sourceSchema, this.schema);
            }
            // 新增记录用批量处理
            if (StringUtil.startWithIgnoreCase(sql, "INSERT INTO ")) {
                // 【修复】首次 INSERT 某表时禁用其自引用外键约束，避免批量插入子行先于父行
                // 落入触发「FOREIGN KEY SAME TABLE」冲突；整个文件回放完毕后统一恢复。
                this.disableSelfRefForInsert(sql);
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
     * <p>扫描时忽略字符串、双引号标识符、行注释、块注释以及SqlServer的$$（或$tag$）引用内容。</p>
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

    /**
     * 【修复】首次 INSERT 某表时检查并禁用其自引用外键约束。
     *
     * <p>SQL Server 运行转储 SQL 文件时，INSERT 顺序由转储决定、无法保证父行优先。
     * 若子行先于其引用的父行落入，会报「The INSERT statement conflicted with the
     * FOREIGN KEY SAME TABLE constraint」。这里临时禁用这类约束，待全部数据落盘后
     * 在 {@link #restoreSelfRefConstraints()} 统一启用（数据完整时校验通过）。
     * 非自引用外键由转储表级依赖排序保证父表在前，不在此列；与达梦运行文件处理器对称。</p>
     *
     * @param insertSql INSERT 语句
     */
    private void disableSelfRefForInsert(String insertSql) throws Exception {
        String[] target = ShellSqlServerUtil.parseInsertTarget(insertSql);
        String tableName = target == null ? null : target[1];
        if (StringUtil.isEmpty(tableName) || !this.checkedSelfRefTables.add(tableName)) {
            return;
        }
        List<String> names = ShellSqlServerUtil.selectSelfReferenceConstraintNames(
                this.dbClient, this.dbName, this.schema, tableName);
        if (CollectionUtil.isEmpty(names)) {
            return;
        }
        this.dbClient.executeSqlList(this.dbName, this.schema,
                ShellSqlServerUtil.constraintDdl(this.schema, tableName, names, false));
        this.disabledSelfRefConstraints.put(tableName, names);
    }

    /**
     * 【修复】恢复本次运行禁用的所有自引用外键约束。
     */
    private void restoreSelfRefConstraints() throws Exception {
        Exception failure = null;
        for (Map.Entry<String, List<String>> entry : this.disabledSelfRefConstraints.entrySet()) {
            try {
                this.dbClient.executeSqlList(this.dbName, this.schema,
                        ShellSqlServerUtil.constraintDdl(this.schema, entry.getKey(), entry.getValue(), true));
            } catch (Exception ex) {
                // 逐表恢复：某表启用失败（如数据确有孤立引用）不阻断其余约束恢复，最后统一上报
                if (failure == null) {
                    failure = ex;
                } else {
                    failure.addSuppressed(ex);
                }
            }
        }
        this.disabledSelfRefConstraints.clear();
        this.checkedSelfRefTables.clear();
        if (failure != null) {
            throw failure;
        }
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
