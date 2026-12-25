//package cn.oyzh.easyshell.terminal.zk;

// import cn.oyzh.common.log.JulLog;
// import cn.oyzh.common.thread.TaskManager;
// import cn.oyzh.easyshell.domain.ShellConnect;
// import cn.oyzh.easyshell.domain.ShellSetting;
// import cn.oyzh.easyshell.dto.zk.ShellZKConnectInfo;
// import cn.oyzh.easyshell.exception.ShellExceptionParser;
// import cn.oyzh.easyshell.internal.ShellConnState;
// import cn.oyzh.easyshell.store.ShellSettingStore;
// import cn.oyzh.easyshell.terminal.ShellTerminalHistoryHandler;
// import cn.oyzh.easyshell.util.ShellI18nHelper;
// import cn.oyzh.easyshell.util.zk.ShellZKConnectUtil;
// import cn.oyzh.easyshell.zk.ShellZKClient;
// import cn.oyzh.fx.plus.font.FontManager;
// import cn.oyzh.i18n.I18nResourceBundle;
// import cn.oyzh.fx.plus.util.FXUtil;
// import cn.oyzh.fx.terminal.TerminalPane;
// import cn.oyzh.i18n.I18nHelper;
// import javafx.beans.value.ChangeListener;
// import javafx.scene.text.Font;
// import org.apache.zookeeper.ZooKeeper;

// /**
//  * zk终端文本域
//  *
//  * @author oyzh
//  * @since 2025-09-01
//  */
// public class ZKTerminalPane extends TerminalPane {

//     @Override
//     public Font getEditorFont() {
//         ShellSetting setting = ShellSettingStore.SETTING;
//         return FontManager.toFont(setting.terminalFontConfig());
//     }

//     /**
//      * zk客户端
//      */
//     private ShellZKClient client;

//     /**
//      * 获取zk客户端
//      *
//      * @return zk客户端
//      */
//     public ShellZKClient getClient() {
//         return client;
//     }

//     /**
//      * zk连接
//      */
//     private ShellZKConnectInfo connectInfo;

//     /**
//      * 客户端连接状态监听器
//      */
//     private ChangeListener<ShellConnState> stateChangeListener;

//     /**
//      * 获取zookeeper对象
//      *
//      * @return ZooKeeper
//      * @throws Exception 异常
//      */
//     public ZooKeeper zooKeeper() throws Exception {
//         return this.client.getZooKeeper();
//     }

//     @Override
//     public void flushPrompt() {
//         String str;
//         if (this.isTemporary()) {
//             str = "zk" + I18nHelper.connect();
//         } else {
//             str = this.client.connectName();
//         }
//         if (this.shellConnect() != null && this.shellConnect().getHost() != null) {
//             str += "@" + this.shellConnect().getHost();
//         }
//         if (this.isConnecting()) {
//             str += "(" + I18nHelper.connectIng() + ")> ";
//         } else if (this.isConnected()) {
//             if (this.client.isReadonly()) {
//                 str += "(" + I18nHelper.connected() + "/" + I18nHelper.readonlyMode() + ")> ";
//             } else {
//                 str += "(" + I18nHelper.connected() + ")> ";
//             }
//         } else {
//             str += "> ";
//         }
//         this.prompt(str);
//     }

//     /**
//      * 终端名称
//      */
//     public static final String TERMINAL_NAME = "zookeeper";

//     @Override
//     public String terminalName() {
//         return TERMINAL_NAME;
//     }

//     /**
//      * 初始化
//      *
//      * @param client 客户端
//      */
//     public void init(ShellZKClient client) {
//         this.client = client;
//         FXUtil.runPulse(() -> {
//             this.disableInput();
//             this.outputLine(ShellI18nHelper.welcome());
//             this.outputLine("Powered By oyzh(2022-2026).");
//             this.flushPrompt();
//             if (this.isTemporary()) {
//                 this.initByTemporary();
//             } else {
//                 this.initByPermanent();
//             }
//         });

//     }

//     /**
//      * 是否临时连接
//      *
//      * @return 结果
//      */
//     public boolean isTemporary() {
//         return this.client == null || this.client.iid() == null;
//     }

//     @Override
//     public void outputPrompt() {
//         if (!this.isConnecting()) {
//             super.outputPrompt();
//         }
//     }

//     /**
//      * 是否已连接
//      *
//      * @return 结果
//      */
//     public boolean isConnected() {
//         return this.client != null && this.client.isConnected();
//     }

//     /**
//      * 是否连接中
//      *
//      * @return 结果
//      */
//     public boolean isConnecting() {
//         return this.client != null && this.client.isConnecting();
//     }

//     /**
//      * 是否已关闭
//      *
//      * @return 结果
//      */
//     public boolean isClosed() {
//         return this.client != null && this.client.isClosed();
//     }

//     /**
//      * 执行连接
//      *
//      * @param input 输入内容
//      */
//     public void connect(String input) {
//         this.connectInfo = ShellZKConnectUtil.parse(input);
//         if (this.connectInfo != null) {
//             this.disable();
//             ShellZKConnectUtil.copyConnect(this.connectInfo, this.shellConnect());
//             this.start();
//         }
//     }

//     /**
//      * 临时连接处理
//      */
//     private void initByTemporary() {
//         this.outputLine("connect [-timeout timeout] [-server server] [-r]");
//         this.outputLine("-timeout " + I18nResourceBundle.i18nString("base.unit", "base.ms"));
//         this.outputLine("-server ip:" + I18nHelper.port());
//         this.outputLine("-r " + I18nHelper.readonlyMode());
//         this.appendByPrompt("connect -timeout 3000 -server localhost:2181");
//         this.enableInput();
//         this.flushAndMoveCaretEnd();
//     }

//     /**
//      * 常驻连接处理
//      */
//     private void initByPermanent() {
//         this.flushPrompt();
//         this.appendByPrompt("");
//         this.enableInput();
//         this.flushAndMoveCaretEnd();
//     }

//     /**
//      * 开始连接
//      */
//     private void start() {
//         TaskManager.startSync(() -> {
//             try {
//                 this.initStatListener();
//                 this.client.start();
//             } catch (Throwable ex) {
//                 this.onError(ShellExceptionParser.INSTANCE.apply(ex));
//             } finally {
//                 this.enable();
//             }
//         });
//     }

//     // /**
//     //  * 刷新光标并移动到尾部
//     //  */
//     // private void flushAndMoveCaretEnd() {
//     //     ExecutorUtil.start(() -> {
//     //         this.flushCaret();
//     //         this.moveCaretEnd();
//     //     }, 50);
//     // }

//     /**
//      * 初始化连接状态监听器
//      */
//     private void initStatListener() {
//         if (this.stateChangeListener == null) {
//             this.stateChangeListener = (observableValue, state, t1) -> {
//                 this.flushPrompt();
//                 // 获取连接
//                 String host = this.shellConnect() != null ? this.shellConnect().getHost() : "";
//                 if (t1 == ShellConnState.CONNECTED) {
//                     this.outputLine(host + I18nHelper.connectSuccess() + " .");
//                     this.outputLine(I18nHelper.terminalTip2());
//                     this.outputLine(I18nHelper.terminalTip1());
//                     this.outputPrompt();
//                     this.flushCaret();
//                     super.enableInput();
//                 } else if (t1 == ShellConnState.CLOSED) {
//                     this.outputLine(host + " " + I18nHelper.connectionClosed() + " .");
//                     this.enableInput();
//                 } else if (t1 == ShellConnState.CONNECTING) {
//                     this.outputLine(host + " " + I18nHelper.connectionConnecting() + " .", false);
//                 } else if (t1 == ShellConnState.INTERRUPTED) {
//                     this.outputLine(host + " " + I18nHelper.connectSuspended() + " .");
//                     this.enableInput();
//                 } else if (t1 == ShellConnState.RECONNECTED) {
//                     this.outputLine(host + " " + I18nHelper.connectReconnected() + " .");
//                     this.outputPrompt();
//                     this.flushCaret();
//                     super.enableInput();
//                 } else if (t1 == ShellConnState.FAILED) {
//                     this.outputLine(host + I18nHelper.connectFail() + " .");
//                     if (this.connectInfo != null) {
//                         this.appendByPrompt(this.connectInfo.getInput());
//                     }
//                     this.flushAndMoveCaretEnd();
//                     this.enableInput();
//                 }
//                 JulLog.info("connState={}", t1);
//             };
//             this.getClient().addStateListener(this.stateChangeListener);
//         }
//     }

//     @Override
//     public void enableInput() {
//         if (this.isConnecting()) {
//             return;
//         }
//         if (this.isConnected() || (!this.isConnected() && this.isTemporary())) {
//             super.enableInput();
//         }
//     }

//     /**
//      * 获取连接信息
//      *
//      * @return 连接信息
//      */
//     public ShellConnect shellConnect() {
//         return this.getClient().getShellConnect();
//     }

//     @Override
//     public void fontSizeIncr() {
//         super.fontSizeIncr();
//         this.saveFontSize();
//     }

//     @Override
//     public void fontSizeDecr() {
//         super.fontSizeDecr();
//         this.saveFontSize();
//     }

//     /**
//      * 保存字体大小
//      */
//     private void saveFontSize() {
//         ShellSetting setting = ShellSettingStore.SETTING;
//         setting.setTerminalFontSize((byte) this.getFontSize());
//         ShellSettingStore.INSTANCE.replace(setting);
//     }

//     @Override
//     public void initNode() {
//         this.keyHandler(ZKTerminalKeyHandler.INSTANCE);
//         this.helpHandler(ZKTerminalHelpHandler.INSTANCE);
//         this.mouseHandler(ZKTerminalMouseHandler.INSTANCE);
//         this.historyHandler(ShellTerminalHistoryHandler.INSTANCE);
//         this.completeHandler(ZKTerminalCompleteHandler.INSTANCE);
//         super.initNode();
//     }

//     @Override
//     public void destroy() {
//         if (this.client != null && this.stateChangeListener != null) {
//             this.client.stateProperty().removeListener(this.stateChangeListener);
//         }
//         this.stateChangeListener = null;
//         super.destroy();
//     }
// }
