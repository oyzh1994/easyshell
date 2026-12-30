package cn.oyzh.easyshell.terminal.hsqldb;

import cn.oyzh.easyshell.hsqldb.object.HsqldbColumn;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.domain.ShellSetting;
import cn.oyzh.easyshell.query.hsqldb.ShellHsqldbExecuteResult;
import cn.oyzh.easyshell.hsqldb.ShellHsqldbClient;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.easyshell.hsqldb.object.HsqldbRecord;
import cn.oyzh.easyshell.db.terminal.ShellDBTerminalCompleteHandler;
import cn.oyzh.easyshell.store.ShellSettingStore;
import cn.oyzh.easyshell.terminal.ShellTerminalHistoryHandler;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.db.query.DBQueryResults;
import cn.oyzh.fx.plus.font.FontManager;
import cn.oyzh.fx.plus.util.FXUtil;
import cn.oyzh.fx.db.terminal.DBTerminalPane;
import cn.oyzh.fx.terminal.command.TerminalCommand;
import cn.oyzh.fx.terminal.command.TerminalCommandHandler;
import cn.oyzh.fx.terminal.complete.BaseTerminalCompleteHandler;
import cn.oyzh.fx.terminal.execute.TerminalExecuteResult;
import cn.oyzh.fx.terminal.help.BaseTerminalHelpHandler;
import cn.oyzh.fx.terminal.key.BaseTerminalKeyHandler;
import cn.oyzh.fx.terminal.mouse.BaseTerminalMouseHandler;
import cn.oyzh.fx.terminal.util.TerminalManager;
import javafx.scene.text.Font;

import java.util.List;

/**
 * Hsqldb SQL 终端。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class ShellHsqldbTerminalPane extends DBTerminalPane {

    public static final String TERMINAL_NAME = "hsqldb";

    static {
        TerminalManager.setLoadHandler(TERMINAL_NAME, ShellHsqldbTerminalManager::registerHandlers);
    }

    private ShellHsqldbClient client;

//    /**
//     * 数据库名称
//     */
//    private String dbName;
//
//    /**
//     * 获取数据库名称
//     *
//     * @return 数据库名称
//     */
//    public String getDbName() {
//        return dbName;
//    }
//
//    /**
//     * 设置数据库名称并刷新提示符
//     *
//     * @param dbName 数据库名称
//     */
//    public void setDbName(String dbName) {
//        this.dbName = dbName;
//        this.flushPrompt();
//    }

    /**
     * 初始化
     *
     * @param client 客户端
     * @param dbName 数据库名称
     */
    public void init(ShellHsqldbClient client, String dbName) {
        this.client = client;
        this.setDbName(dbName);
        ShellDBTerminalCompleteHandler.activate(this);
        FXUtil.runPulse(() -> {
            this.disableInput();
            this.outputLine(ShellI18nHelper.welcome());
            this.outputLine("Powered By oyzh(2024-2026).");
            this.flushPrompt();
            if (this.isTemporary()) {
                this.initByTemporary();
            } else {
                this.initByPermanent();
            }
        });
    }

    /**
     * 获取客户端
     *
     * @return 获取到的客户端
     */
    public ShellHsqldbClient getClient() {
        return this.client;
    }

    /**
     * 是否临时连接
     *
     * @return 结果
     */
    public boolean isTemporary() {
        return this.client == null || this.client.iid() == null;
    }

    /**
     * 获取ShellConnect
     *
     * @return 处理结果
     */
    public ShellConnect shellConnect() {
        return this.client.getShellConnect();
    }

    @Override
    public void flushPrompt() {
        String str = this.getDbName();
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

    @Override
    public void outputPrompt() {
        if (!this.isConnecting()) {
            super.outputPrompt();
        }
    }

    /**
     * 判断是否为Connected
     *
     * @return 是否满足条件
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

//    /**
//     * 临时连接处理
//     */
//    protected void initByTemporary() {
//        this.outputLine("Please enter connection info or SQL.");
//        this.appendByPrompt("");
//        this.enableInput();
//        this.flushAndMoveCaretEnd();
//    }
//
//    /**
//     * 常驻连接处理
//     */
//    protected void initByPermanent() {
//        this.flushPrompt();
//        this.appendByPrompt("");
//        this.enableInput();
//        this.flushAndMoveCaretEnd();
//    }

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
    public String terminalName() {
        return TERMINAL_NAME;
    }

    @Override
    public Font getEditorFont() {
        ShellSetting setting = ShellSettingStore.SETTING;
        return FontManager.toFont(setting.terminalFontConfig());
    }

//    /**
//     * 执行SQL。
//     *
//     * @param input 输入
//     * @return 执行结果
//     */
//    public TerminalExecuteResult eval(String input) {
//        TerminalExecuteResult terminalResult = new TerminalExecuteResult();
//        try {
//            if (this.getDbName() == null) {
//                terminalResult.setResult("No database selected.");
//                return terminalResult;
//            }
//            DBQueryResults<ShellHsqldbExecuteResult> results =
//                    this.client.executeSql(this.getDbName(), input);
//            if (!results.isSuccess()) {
//                terminalResult.setException(new RuntimeException(results.getErrMsg()));
//            } else if (results.isEmpty()) {
//                terminalResult.setResult("OK");
//            } else {
//                StringBuilder sb = new StringBuilder();
//                for (ShellHsqldbExecuteResult result : results.getResults()) {
//                    if (result.isSuccess()) {
//                        if (result.getUpdateCount() > 0) {
//                            sb.append("Query OK, ").append(result.getUpdateCount()).append(" rows affected");
//                            long ms = result.getUsedMs();
//                            if (ms > 0) {
//                                sb.append(" (").append(ms).append(" ms)");
//                            }
//                            sb.append(this.lineEndingText());
//                        } else if (result.getRecords() != null && !result.getRecords().isEmpty()) {
//                            sb.append(this.formatResultSet(result));
//                        } else {
//                            sb.append("OK").append(this.lineEndingText());
//                        }
//                    } else {
//                        sb.append("ERROR: ").append(result.getMsg()).append(this.lineEndingText());
//                    }
//                }
//                terminalResult.setResult(sb.toString().trim());
//            }
//        } catch (Exception ex) {
//            terminalResult.setException(ex);
//        }
//        return terminalResult;
//    }
//
//    /**
//     * 格式化结果集
//     *
//     * @param result 结果集
//     * @return 结果
//     */
//    private String formatResultSet(ShellHsqldbExecuteResult result) {
//        StringBuilder sb = new StringBuilder();
//        DBColumns<HsqldbColumn> columns = result.getColumns();
//        List<HsqldbRecord> records = result.getRecords();
//        if (columns == null || records == null) {
//            return "";
//        }
//
//        int colCount = columns.size();
//        int[] colWidths = new int[colCount];
//        for (int i = 0; i < colCount; i++) {
//            colWidths[i] = Math.max(colWidths[i], columns.get(i).getName().length());
//        }
//        for (HsqldbRecord record : records) {
//            for (int i = 0; i < colCount; i++) {
//                Object val = record.getValue(columns.get(i));
//                String str = val == null ? "NULL" : val.toString();
//                colWidths[i] = Math.max(colWidths[i], str.length());
//            }
//        }
//
//        // header
//        for (int i = 0; i < colCount; i++) {
//            sb.append(String.format("%-" + (colWidths[i] + 2) + "s", columns.get(i).getName()));
//        }
//        sb.append(this.lineEndingText());
//
//        // separator
//        for (int i = 0; i < colCount; i++) {
//            sb.append("-".repeat(colWidths[i]));
//            sb.append("  ");
//        }
//        sb.append(this.lineEndingText());
//
//        // data rows
//        for (HsqldbRecord record : records) {
//            for (int i = 0; i < colCount; i++) {
//                Object val = record.getValue(columns.get(i));
//                String str = val == null ? "NULL" : val.toString();
//                sb.append(String.format("%-" + (colWidths[i] + 2) + "s", str));
//            }
//            sb.append(this.lineEndingText());
//        }
//
//        sb.append("#").append(records.size()).append(" row(s) in set");
//
//        long ms = result.getUsedMs();
//        if (ms > 0) {
//            sb.append(" (").append(ms).append(" ms)");
//        }
//        return sb.toString();
//    }
//<?, ?> findHandler(String input) {
//        TerminalCommandHandler<?, ?> handler = TerminalManager.findHandler(TERMINAL_NAME, input);
//        if (handler != null) {
//            return handler;
//        }
//        return new ShellHsqldbTerminalCommandHandler<TerminalCommand>() {
//            @Override
//            public String commandName() {
//                return "";
//            }
//
//            @Override
//            public TerminalExecuteResult execute(TerminalCommand command, ShellHsqldbTerminalPane terminal) {
//                return terminal.eval(command.getContent());
//            }
//        };
//    }

    @Override
    public void initNode() {
//        this.keyHandler(BaseTerminalKeyHandler.of());
//        this.helpHandler(BaseTerminalHelpHandler.of());
//        this.mouseHandler(BaseTerminalMouseHandler.of());
        this.historyHandler(ShellTerminalHistoryHandler.INSTANCE);
        super.initNode();
        // 基类 initNode 会注册默认补全器，需在它之后覆盖为数据库终端补全
        this.completeHandler(ShellDBTerminalCompleteHandler.INSTANCE);
    }

//    @Override
//    public void fontSizeIncr() {
//        super.fontSizeIncr();
//        this.saveFontSize();
//    }
//
//    @Override
//    public void fontSizeDecr() {
//        super.fontSizeDecr();
//        this.saveFontSize();
//    }

    @Override
    protected void saveFontSize() {
        ShellSetting setting = ShellSettingStore.SETTING;
        setting.setTerminalFontSize((byte) this.getFontSize());
        ShellSettingStore.INSTANCE.replace(setting);
    }
}
