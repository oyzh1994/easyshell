package cn.oyzh.easyshell.terminal.jdbc;

import cn.oyzh.easyshell.db.terminal.ShellDBTerminalCompleteHandler;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.domain.ShellSetting;
import cn.oyzh.easyshell.jdbc.ShellJdbcClient;
import cn.oyzh.easyshell.store.ShellSettingStore;
import cn.oyzh.easyshell.terminal.ShellTerminalHistoryHandler;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.db.terminal.DBTerminalPane;
import cn.oyzh.fx.plus.font.FontManager;
import cn.oyzh.fx.plus.util.FXUtil;
import cn.oyzh.fx.terminal.util.TerminalManager;
import javafx.scene.text.Font;

/**
 * 通用 JDBC SQL 终端。
 *
 * @author oyzh
 * @since 2026-12-16
 */
public class ShellJdbcTerminalPane extends DBTerminalPane {

    public static final String TERMINAL_NAME = "jdbc";

    static {
        TerminalManager.setLoadHandler(TERMINAL_NAME, ShellJdbcTerminalManager::registerHandlers);
    }

    private ShellJdbcClient client;

    /**
     * 初始化
     *
     * @param client 客户端
     * @param dbName 数据库名称
     * @param schema 模式名称
     */
    public void init(ShellJdbcClient client, String dbName, String schema) {
        this.client = client;
        this.setDbName(dbName);
        this.setSchema(schema == null && client != null ? client.currentSchema() : schema);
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

    @Override
    public ShellJdbcClient getClient() {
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

    @Override
    public void initNode() {
        this.historyHandler(ShellTerminalHistoryHandler.INSTANCE);
        super.initNode();
        // 基类 initNode 会注册默认补全器，需在它之后覆盖为数据库终端补全
        this.completeHandler(ShellDBTerminalCompleteHandler.INSTANCE);
    }

    @Override
    protected void saveFontSize() {
        ShellSetting setting = ShellSettingStore.SETTING;
        setting.setTerminalFontSize((byte) this.getFontSize());
        ShellSettingStore.INSTANCE.replace(setting);
    }
}
