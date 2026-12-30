package cn.oyzh.easyshell.terminal.iris;

import cn.oyzh.i18n.I18nHelper;
import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.domain.ShellSetting;
import cn.oyzh.easyshell.query.iris.ShellIrisExecuteResult;
import cn.oyzh.easyshell.util.iris.ShellIrisSqlScopeUtil;
import cn.oyzh.easyshell.iris.ShellIrisClient;
import cn.oyzh.easyshell.iris.object.IrisColumn;
import cn.oyzh.easyshell.iris.object.IrisRecord;
import cn.oyzh.easyshell.db.terminal.ShellDBTerminalCompleteHandler;
import cn.oyzh.easyshell.store.ShellSettingStore;
import cn.oyzh.easyshell.terminal.ShellTerminalHistoryHandler;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.db.query.DBQueryResult;
import cn.oyzh.fx.db.query.DBQueryResults;
import cn.oyzh.fx.db.terminal.DBTerminalPane;
import cn.oyzh.fx.plus.font.FontManager;
import cn.oyzh.fx.plus.util.FXUtil;
import cn.oyzh.fx.terminal.command.TerminalCommand;
import cn.oyzh.fx.terminal.command.TerminalCommandHandler;
import cn.oyzh.fx.terminal.execute.TerminalExecuteResult;
import cn.oyzh.fx.terminal.util.TerminalManager;
import cn.oyzh.fx.terminal.util.TerminalUtil;
import javafx.scene.text.Font;

import java.util.List;
import java.util.Locale;

/**
 * Iris终端文本域
 *
 * @author oyzh
 * @since 2026-12-30
 */
public class IrisTerminalPane extends DBTerminalPane {

    @Override
    public Font getEditorFont() {
        ShellSetting setting = ShellSettingStore.SETTING;
        return FontManager.toFont(setting.terminalFontConfig());
    }

    /**
     * Iris客户端
     */
    private ShellIrisClient client;

    /**
     * 获取Iris客户端
     *
     * @return Iris客户端
     */
    public ShellIrisClient getClient() {
        return client;
    }

    /**
     * 获取关联的连接信息
     *
     * @return 连接信息，客户端为空时返回 null
     */
    public ShellConnect shellConnect() {
        return this.client == null ? null : this.client.getShellConnect();
    }

    @Override
    public void flushPrompt() {
        String str = this.getSchema() == null ? "" : this.getSchema();
        String database = this.getDbName();
        if (database != null) {
            str = str.isEmpty() ? database : database + "." + str;
        }
        str += "@" + this.shellConnect().getName();
        if (this.isConnecting()) {
            str += ShellI18nHelper.terminalConnectingPrompt();
        } else if (this.isConnected()) {
            str += ShellI18nHelper.terminalConnectedPrompt();
        } else {
            str += "> ";
        }
        this.prompt(str);
    }

    /**
     * 终端名称
     */
    public static final String TERMINAL_NAME = "iris";

    static {
        TerminalManager.setLoadHandler(TERMINAL_NAME, IrisTerminalManager::registerHandlers);
    }

    @Override
    public String terminalName() {
        return TERMINAL_NAME;
    }

    /**
     * 初始化
     *
     * @param client 客户端
     * @param schema 模式名称
     */
    public void init(ShellIrisClient client, String schema) {
        this.init(client, client == null ? null : client.defaultDatabase(), schema);
    }

    /**
     * 初始化
     * <p>
     * SQL Server 一个连接只对应一个库，会话模式由登录主体决定、连接上切不了，
     * 因此库与模式必须分开记录：库决定取哪条连接，模式决定语句里的对象限定。
     *
     * @param client   客户端
     * @param database 数据库名称
     * @param schema   模式名称
     */
    public void init(ShellIrisClient client, String database, String schema) {
        this.client = client;
        this.setDbName(database);
        this.setSchema(schema);
        ShellDBTerminalCompleteHandler.activate(this);
        FXUtil.runPulse(() -> {
            this.disableInput();
            this.outputLine(ShellI18nHelper.welcome());
            this.outputLine("Powered By oyzh(2026-2026).");
            this.flushPrompt();
            if (this.isTemporary()) {
                this.initByTemporary();
            } else {
                this.initByPermanent();
            }
        });
    }

    /**
     * 是否临时连接
     *
     * @return 结果
     */
    public boolean isTemporary() {
        return this.client == null || this.client.iid() == null;
    }

    @Override
    public void outputPrompt() {
        if (!this.isConnecting()) {
            super.outputPrompt();
        }
    }

    /**
     * 是否已连接
     *
     * @return 结果
     */
    public boolean isConnected() {
        return this.client != null && this.client.isConnected();
    }

    /**
     * 是否连接中
     *
     * @return 结果
     */
    public boolean isConnecting() {
        return this.client != null && this.client.isConnecting();
    }

    /**
     * 是否已关闭
     *
     * @return 结果
     */
    public boolean isClosed() {
        return this.client != null && this.client.isClosed();
    }

    @Override
    public void enableInput() {
        if (this.isConnecting()) {
            return;
        }
        if (this.isConnected() || (!this.isConnected() && this.isTemporary())) {
            super.enableInput();
        }
    }

    @Override
    protected void saveFontSize() {
        ShellSetting setting = ShellSettingStore.SETTING;
        setting.setTerminalFontSize((byte) this.getFontSize());
        ShellSettingStore.INSTANCE.replace(setting);
    }

    /**
     * 是否展开显示（psql的\x命令）
     */
    private boolean expanded;

    /**
     * 是否输出耗时（psql的\timing命令）
     */
    private boolean timing = true;

    @Override
    protected DBQueryResults<? extends DBQueryResult> executeSql(String database, String schema, String sql) {
        String effectiveSchema = StringUtil.isBlank(schema) ? this.getSchema() : schema;
        return super.executeSql(database, schema, this.qualifyTableRefs(sql, effectiveSchema));
    }

    /**
     * IRIS的Connection.setSchema为no-op且SET OPTION DEFAULT_SCHEMA存在命名空间级计划缓存串库，
     * 终端切模式后非限定表名需显式补当前schema限定，避免误查SQLUser或命中旧schema执行计划
     *
     * @param sql    原始SQL
     * @param schema 当前模式名
     * @return 补全schema限定后的SQL
     */
    private String qualifyTableRefs(String sql, String schema) {
        return ShellIrisSqlScopeUtil.qualifyUnqualifiedTables(sql, schema);
    }

    @Override
    public TerminalExecuteResult eval(String input) {
        if (input != null && input.stripLeading().startsWith("\\")) {
            return this.evalMetaCommand(input.trim());
        }
        return super.eval(input);
    }

    /**
     * 构造消息结果
     *
     * @param message 消息内容
     * @return 执行结果
     */
    private TerminalExecuteResult message(String message) {
        TerminalExecuteResult result = TerminalExecuteResult.ok();
        result.setResult(message);
        return result;
    }

    /**
     * 执行psql风格元命令
     *
     * @param input 输入内容
     * @return 执行结果
     */
    private TerminalExecuteResult evalMetaCommand(String input) {
        if (input.endsWith(";")) {
            input = input.substring(0, input.length() - 1).trim();
        }
        String[] args = TerminalUtil.split(input);
        String command = args[0];
        String arg = args.length > 1 ? input.substring(command.length()).trim() : null;
        String sch = StringUtil.isBlank(this.getSchema()) ? "SQLUser" : this.getSchema();
        switch (command) {
            case "\\l":
            case "\\list":
                return this.evalMetaQuery("SELECT SCHEMA_NAME AS \"Schema\" FROM INFORMATION_SCHEMA.SCHEMATA ORDER BY SCHEMA_NAME");
            case "\\dn":
                return this.evalMetaQuery("SELECT SCHEMA_NAME AS \"Schema\" FROM INFORMATION_SCHEMA.SCHEMATA ORDER BY SCHEMA_NAME");
            case "\\dt":
                return this.evalMetaQuery("SELECT TABLE_SCHEMA AS \"Schema\", TABLE_NAME AS \"Name\" FROM INFORMATION_SCHEMA.TABLES"
                        + " WHERE TABLE_SCHEMA = " + this.sqlLiteral(sch)
                        + (arg == null ? "" : " AND TABLE_NAME LIKE " + this.likeLiteral(arg))
                        + " ORDER BY TABLE_NAME");
            case "\\d":
                if (arg == null) {
                    return this.evalMetaQuery("SELECT TABLE_SCHEMA AS \"Schema\", TABLE_NAME AS \"Name\", TABLE_TYPE AS \"Type\" FROM INFORMATION_SCHEMA.TABLES"
                            + " WHERE TABLE_SCHEMA = " + this.sqlLiteral(sch)
                            + " ORDER BY TABLE_NAME");
                }
                return this.evalDescribe(arg);
            case "\\df":
                return this.evalMetaQuery("SELECT ROUTINE_SCHEMA AS \"Schema\", ROUTINE_NAME AS \"Name\", ROUTINE_TYPE AS \"Type\" FROM INFORMATION_SCHEMA.ROUTINES"
                        + " WHERE ROUTINE_SCHEMA = " + this.sqlLiteral(sch)
                        + " AND ROUTINE_TYPE IN ('FUNCTION', 'PROCEDURE') AND (METHOD_OR_QUERY_NAME IS NULL OR METHOD_OR_QUERY_NAME <> 'Extent')"
                        + (arg == null ? "" : " AND ROUTINE_NAME LIKE " + this.likeLiteral(arg))
                        + " ORDER BY ROUTINE_NAME");
            case "\\dv":
                return this.evalMetaQuery("SELECT TABLE_SCHEMA AS \"Schema\", TABLE_NAME AS \"Name\" FROM INFORMATION_SCHEMA.VIEWS"
                        + " WHERE TABLE_SCHEMA = " + this.sqlLiteral(sch)
                        + (arg == null ? "" : " AND TABLE_NAME LIKE " + this.likeLiteral(arg))
                        + " ORDER BY TABLE_NAME");
            case "\\c":
            case "\\connect":
                if (arg == null) {
                    return this.message("You are connected to schema \"" + sch + "\".");
                }
                String target = this.unquote(arg);
                if (target.contains(".")) {
                    int idx = target.indexOf('.');
                    this.setDbName(this.unquote(target.substring(0, idx)));
                    this.setSchema(this.unquote(target.substring(idx + 1)));
                } else {
                    this.setSchema(target);
                }
                this.flushPrompt();
                return this.message("Current schema changed to \"" + this.getSchema() + "\".");
            case "\\x":
                this.expanded = !this.expanded;
                return this.message("Expanded display is " + (this.expanded ? "on." : "off."));
            case "\\timing":
                this.timing = !this.timing;
                return this.message("Timing is " + (this.timing ? "on." : "off."));
            case "\\?":
            case "\\h":
                return this.message(this.metaHelp());
            default:
                return this.message("Invalid command " + command + ". Try \\? for help.");
        }
    }

    /**
     * 执行已注册的终端命令
     *
     * @param line 命令行
     * @return 执行结果
     */
    @SuppressWarnings({"rawtypes", "unchecked"})
    private TerminalExecuteResult execCommand(String line) {
        TerminalCommandHandler handler = TerminalManager.findHandler(IrisTerminalPane.TERMINAL_NAME, line);
        if (handler == null) {
            return this.message("Command not found: " + line);
        }
        try {
            TerminalCommand command = handler.parseCommand(line);
            return handler.execute(command, this);
        } catch (Exception ex) {
            return TerminalExecuteResult.fail(ex);
        }
    }

    /**
     * 执行元命令查询
     *
     * @param sql sql语句
     * @return 执行结果
     */
    private TerminalExecuteResult evalMetaQuery(String sql) {
        TerminalExecuteResult result = TerminalExecuteResult.ok();
        try {
            DBQueryResults<ShellIrisExecuteResult> results = this.client.executeSql(this.getDbName(), this.getSchema(), sql);
            if (!results.isSuccess()) {
                result.setException(new RuntimeException(results.getErrMsg()));
                return result;
            }
            StringBuilder builder = new StringBuilder();
            for (ShellIrisExecuteResult executeResult : results.getResults()) {
                if (executeResult.isSuccess()) {
                    if (CollectionUtil.isNotEmpty(executeResult.getRecords())) {
                        if (!builder.isEmpty()) {
                            builder.append(this.lineEndingText());
                        }
                        builder.append(this.formatResultSet(executeResult));
                    }
                } else {
                    builder.append("ERROR: ").append(executeResult.getMsg()).append(this.lineEndingText());
                }
            }
            result.setResult(builder.toString().trim());
        } catch (Exception ex) {
            result.setException(ex);
        }
        return result;
    }

    /**
     * 描述表字段，等价于psql的\d <table>
     *
     * @param arg 表名称，支持schema.table形式
     * @return 执行结果
     */
    private TerminalExecuteResult evalDescribe(String arg) {
        String schema = this.getSchema() == null ? "SQLUser" : this.getSchema();
        String table = arg;
        int index = arg.indexOf('.');
        if (index > 0) {
            schema = this.unquote(arg.substring(0, index));
            table = arg.substring(index + 1);
        }
        table = this.unquote(table);
        String sql = "SELECT COLUMN_NAME AS \"Column\", DATA_TYPE AS \"Type\", IS_NULLABLE AS \"Nullable\", COLUMN_DEFAULT AS \"Default\""
                + " FROM INFORMATION_SCHEMA.COLUMNS WHERE TABLE_SCHEMA = " + this.sqlLiteral(schema)
                + " AND TABLE_NAME = " + this.sqlLiteral(table)
                + " ORDER BY ORDINAL_POSITION";
        return this.evalMetaQuery(sql);
    }

    /**
     * psql元命令帮助
     *
     * @return 帮助内容
     */
    private String metaHelp() {
        String nl = this.lineEndingText();
        return "IRIS terminal commands:" + nl
                + "  \\l, \\dn        list schemas" + nl
                + "  \\dt [pattern]   list tables" + nl
                + "  \\d [table]      describe table columns" + nl
                + "  \\df [pattern]   list functions and procedures" + nl
                + "  \\dv [pattern]   list views" + nl
                + "  \\c [schema]     change current schema" + nl
                + "  \\x              toggle expanded output" + nl
                + "  \\timing         toggle timing" + nl
                + "  \\?              show this help" + nl
                + "  help            show command help" + nl
                + "  clear [-his]    clear terminal" + nl
                + "Patterns support SQL LIKE wildcards; SQL statements end with ';'.";
    }

    /**
     * 去掉标识符两端的双引号
     *
     * @param value 值
     * @return 结果
     */
    private String unquote(String value) {
        if (value != null && value.length() > 1 && value.startsWith("\"") && value.endsWith("\"")) {
            return value.substring(1, value.length() - 1);
        }
        return value;
    }

    /**
     * 转换为sql字符串字面量
     *
     * @param value 值
     * @return 结果
     */
    private String sqlLiteral(String value) {
        return "'" + value.replace("'", "''") + "'";
    }

    /**
     * 转换为sql模糊匹配字面量
     *
     * @param value 值
     * @return 结果
     */
    private String likeLiteral(String value) {
        value = this.unquote(value).replace('*', '%').replace('?', '_');
        return this.sqlLiteral(value);
    }

    /**
     * 格式化结果集
     *
     * @param result 结果集
     * @return 结果
     */
    private String formatResultSet(ShellIrisExecuteResult result) {
        if (this.expanded) {
            return this.formatExpandedResultSet(result);
        }
        StringBuilder sb = new StringBuilder();
        List<IrisColumn> columns = result.getColumns();
        List<IrisRecord> records = result.getRecords();
        if (columns == null || records == null) {
            return "";
        }

        int colCount = columns.size();
        int[] colWidths = new int[colCount];
        for (int i = 0; i < colCount; i++) {
            colWidths[i] = Math.max(colWidths[i], columns.get(i).getName().length());
        }
        for (IrisRecord record : records) {
            for (int i = 0; i < colCount; i++) {
                Object val = record.getValue(columns.get(i).getName());
                String str = val == null ? "NULL" : val.toString();
                colWidths[i] = Math.max(colWidths[i], str.length());
            }
        }

        for (int i = 0; i < colCount; i++) {
            sb.append(String.format(Locale.ROOT, "%-" + (colWidths[i] + 2) + "s", columns.get(i).getName()));
        }
        sb.append(this.lineEndingText());

        for (int i = 0; i < colCount; i++) {
            sb.append("-".repeat(colWidths[i]));
            sb.append("  ");
        }
        sb.append(this.lineEndingText());

        for (IrisRecord record : records) {
            for (int i = 0; i < colCount; i++) {
                Object val = record.getValue(columns.get(i).getName());
                String str = val == null ? "NULL" : val.toString();
                sb.append(String.format(Locale.ROOT, "%-" + (colWidths[i] + 2) + "s", str));
            }
            sb.append(this.lineEndingText());
        }

        sb.append("#").append(records.size()).append(" row(s) in set");

        long ms = result.getUsedMs();
        if (this.timing && ms > 0) {
            sb.append(" (").append(ms).append(" ms)");
        }
        return sb.toString();
    }

    @Override
    protected String formatResultSet(DBQueryResult result) {
        return this.formatResultSet((ShellIrisExecuteResult) result);
    }

    @Override
    protected boolean showTiming(long usedMs) {
        return this.timing && super.showTiming(usedMs);
    }

    /**
     * 格式化结果集，展开显示（psql的\x模式）
     *
     * @param result 结果集
     * @return 结果
     */
    private String formatExpandedResultSet(ShellIrisExecuteResult result) {
        List<IrisColumn> columns = result.getColumns();
        List<IrisRecord> records = result.getRecords();
        if (columns == null || records == null) {
            return "";
        }
        int nameWidth = 0;
        for (int i = 0; i < columns.size(); i++) {
            nameWidth = Math.max(nameWidth, columns.get(i).getName().length());
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < records.size(); i++) {
            IrisRecord record = records.get(i);
            sb.append("-[ RECORD ").append(i + 1).append(" ]").append("-".repeat(20));
            sb.append(this.lineEndingText());
            for (int j = 0; j < columns.size(); j++) {
                String name = columns.get(j).getName();
                Object val = record.getValue(name);
                String str = val == null ? "NULL" : val.toString();
                sb.append(String.format(Locale.ROOT, "%-" + nameWidth + "s | %s", name, str));
                sb.append(this.lineEndingText());
            }
        }
        sb.append("(").append(records.size()).append(" row(s))");

        long ms = result.getUsedMs();
        if (this.timing && ms > 0) {
            sb.append(" (").append(ms).append(" ms)");
        }
        return sb.toString();
    }

    @Override
    public void initNode() {
        this.historyHandler(ShellTerminalHistoryHandler.INSTANCE);
        super.initNode();
        this.completeHandler(ShellDBTerminalCompleteHandler.INSTANCE);
    }

}
