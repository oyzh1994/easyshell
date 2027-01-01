package cn.oyzh.easyshell.terminal.memcached;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.domain.ShellSetting;
import cn.oyzh.easyshell.memcached.ShellMemcachedClient;
import cn.oyzh.easyshell.internal.ShellConnState;
import cn.oyzh.easyshell.store.ShellSettingStore;
import cn.oyzh.easyshell.terminal.ShellTerminalHistoryHandler;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.plus.font.FontManager;
import cn.oyzh.fx.plus.util.FXUtil;
import cn.oyzh.fx.terminal.TerminalPane;
import cn.oyzh.fx.terminal.command.TerminalCommand;
import cn.oyzh.fx.terminal.command.TerminalCommandHandler;
import cn.oyzh.fx.terminal.execute.TerminalExecuteResult;
import cn.oyzh.fx.terminal.key.BaseTerminalKeyHandler;
import cn.oyzh.fx.terminal.mouse.BaseTerminalMouseHandler;
import cn.oyzh.fx.terminal.util.TerminalManager;
import javafx.beans.value.ChangeListener;
import javafx.scene.text.Font;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * memcached 终端面板
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class MemcachedTerminalPane extends TerminalPane {

    /**
     * memcached 终端名称
     */
    public static final String TERMINAL_NAME = "memcached";

    static {
        TerminalManager.setLoadHandler(TERMINAL_NAME, MemcachedTerminalManager::registerHandlers);
    }

    /**
     * memcached 命令执行器
     */
    private final MemcachedCommandExecutor commandExecutor = new MemcachedCommandExecutor();

    /**
     * memcached 客户端
     */
    private ShellMemcachedClient client;

    /**
     * 客户端连接状态监听器
     */
    private ChangeListener<ShellConnState> stateChangeListener;

    @Override
    public Font getEditorFont() {
        ShellSetting setting = ShellSettingStore.SETTING;
        return FontManager.toFont(setting.terminalFontConfig());
    }

    /**
     * 获取 memcached 客户端
     *
     * @return memcached 客户端
     */
    public ShellMemcachedClient getClient() {
        return client;
    }

    @Override
    public void flushPrompt() {
        String prompt;
        ShellConnect connect = this.shellConnect();
        prompt = connect == null || connect.getName() == null ? "" : connect.getName();
        if (connect != null && connect.getHost() != null) {
            prompt += "@" + connect.getHost();
        }
        if (this.isConnected()) {
            if (connect != null && connect.isReadonly()) {
                prompt += ShellI18nHelper.terminalConnectedReadonlyPrompt();
            } else {
                prompt += ShellI18nHelper.terminalConnectedPrompt();
            }
        } else {
            prompt += "> ";
        }
        this.prompt(prompt);
    }

    @Override
    public String terminalName() {
        return TERMINAL_NAME;
    }

    /**
     * 初始化 memcached 终端
     *
     * @param client memcached 客户端
     */
    public void init(ShellMemcachedClient client) {
        this.client = client;
        FXUtil.runPulse(() -> {
            this.disableInput();
            this.outputLine(ShellI18nHelper.welcome());
            this.outputLine("Powered By oyzh(2022-2026).");
            this.initStateListener();
            this.flushPrompt();
            this.appendByPrompt("");
            this.enableInput();
            this.flushAndMoveCaretEnd();
        });
    }

    @Override
    public void outputPrompt() {
        super.outputPrompt();
    }

    /**
     * 判断 memcached 是否已连接
     *
     * @return 是否已连接
     */
    public boolean isConnected() {
        return this.client != null && this.client.isConnected();
    }

    @Override
    public void enableInput() {
        if (this.isConnected()) {
            super.enableInput();
        }
    }

    /**
     * 注册 memcached 连接状态监听器
     */
    private void initStateListener() {
        if (this.stateChangeListener != null || this.client == null) {
            return;
        }
        this.stateChangeListener = (observableValue, state, newState) -> {
            this.flushPrompt();
            ShellConnect connect = this.shellConnect();
            String host = connect == null ? "" : connect.getHost();
            if (newState == ShellConnState.CLOSED) {
                this.outputLine(ShellI18nHelper.terminalClosed(host));
                this.flushPrompt();
            } else if (newState == ShellConnState.CONNECTED) {
                this.flushPrompt();
                this.flushCaret();
            }
            JulLog.info("memcached connState={}", newState);
        };
        this.client.stateProperty().addListener(this.stateChangeListener);
    }

    /**
     * 获取 ShellConnect
     *
     * @return shell连接信息
     */
    public ShellConnect shellConnect() {
        return this.client == null ? null : this.client.getShellConnect();
    }

    @Override
    protected TerminalCommandHandler findHandler(String input) {
        TerminalCommandHandler<?, ?> handler = TerminalManager.findHandler(TERMINAL_NAME, input);
        if (handler != null) {
            return handler;
        }
        List<String> words = MemcachedCommandTokenizer.tokenize(input);
        String commandName = words.isEmpty() ? input : words.getFirst();
        return new MemcachedDynamicCommandHandler(commandName);
    }

    /**
     * 解析并执行一行终端命令
     *
     * @param input 命令行内容
     * @return 执行结果
     */
    public TerminalExecuteResult eval(String input) {
        TerminalExecuteResult result = TerminalExecuteResult.ok();
        try {
            TerminalCommandHandler handler = this.findHandler(input);
            TerminalCommand command = handler.parseCommand(input);
            return handler.execute(command, this);
        } catch (Exception ex) {
            result.setException(ex);
            return result;
        }
    }

    /**
     * 执行完整 memcached 命令参数
     *
     * @param args 完整命令参数
     * @return 执行结果
     */
    public TerminalExecuteResult executeCommand(List<String> args) {
        TerminalExecuteResult terminalResult = TerminalExecuteResult.ok();
        if (CollectionUtil.isEmpty(args)) {
            terminalResult.setErrMsg("No command entered");
            return terminalResult;
        }
        try {
            this.disable();
            terminalResult.setResult(this.commandExecutor.execute(this.client, args));
        } catch (Exception ex) {
            terminalResult.setException(ex);
        } finally {
            this.enable();
        }
        return terminalResult;
    }

    @Override
    public void fontSizeIncr() {
        super.fontSizeIncr();
        this.saveFontSize();
    }

    @Override
    public void fontSizeDecr() {
        super.fontSizeDecr();
        this.saveFontSize();
    }

    /**
     * 保存当前终端字号设置
     */
    private void saveFontSize() {
        ShellSetting setting = ShellSettingStore.SETTING;
        setting.setTerminalFontSize((byte) this.getFontSize());
        ShellSettingStore.INSTANCE.replace(setting);
    }

    private boolean initPrompts;

    @Override
    public Set<String> getPrompts() {
        if (!this.initPrompts) {
            this.initPrompts = true;
            Set<String> prompts = super.getPrompts();
            if (prompts == null) {
                prompts = new HashSet<>();
            } else {
                prompts = new HashSet<>(prompts);
            }
            prompts.addAll(MemcachedCommandRegistry.commandNames());
            this.setPrompts(prompts);
        }
        return super.getPrompts();
    }

    @Override
    public void initNode() {
        this.keyHandler(BaseTerminalKeyHandler.of());
        this.helpHandler(MemcachedTerminalHelpHandler.INSTANCE);
        this.mouseHandler(BaseTerminalMouseHandler.of());
        this.historyHandler(ShellTerminalHistoryHandler.INSTANCE);
        this.completeHandler(MemcachedTerminalCompleteHandler.INSTANCE);
        super.initNode();
    }

    @Override
    public void destroy() {
        if (this.client != null && this.stateChangeListener != null) {
            this.client.stateProperty().removeListener(this.stateChangeListener);
        }
        this.stateChangeListener = null;
        super.destroy();
    }
}