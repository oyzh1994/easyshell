// [DISABLED] 旧 VNC 实现（vnc1 / TightVNC）已停用，整段注释保留供后续观察与回退。
// 取代说明：改用 cn.oyzh.easyshell.vnc 包（基于 org.jfxvnc:jfxvnc 2.x）。
// package cn.oyzh.easyshell.tabs.vnc1;
//
// import cn.oyzh.common.thread.ThreadUtil;
// import cn.oyzh.common.util.IOUtil;
// import cn.oyzh.easyshell.domain.ShellConnect;
// import cn.oyzh.easyshell.internal.ShellConnState;
// import cn.oyzh.easyshell.tabs.ShellBaseTabController;
// import cn.oyzh.easyshell.util.ShellClientUtil;
// import cn.oyzh.easyshell.util.ShellI18nHelper;
// import cn.oyzh.easyshell.vnc1.ShellVNCClient;
// import cn.oyzh.fx.plus.information.MessageBox;
// import cn.oyzh.fx.plus.window.StageManager;
// import cn.oyzh.fx.vnc.VncFramebufferView;
// import cn.oyzh.i18n.I18nHelper;
// import javafx.event.Event;
// import javafx.fxml.FXML;
// import javafx.scene.control.ScrollPane;
//
// /**
//  * vnc组件
//  *
//  * @author oyzh
//  * @since 2025-03-05
//  */
// public class ShellVNCTabController extends ShellBaseTabController {
//
//     /**
//      * 根节点
//      */
//     @FXML
//     private ScrollPane root;
//
//     /**
//      * vnc视图
//      */
//     @FXML
//     private VncFramebufferView vncView;
//
//     /**
//      * vnc客户端
//      */
//     private ShellVNCClient client;
//
//     /**
//      * 获取客户端
//      *
//      * @return 客户端
//      */
//     public ShellVNCClient client() {
//         return this.client;
//     }
//
//     /**
//      * 获取连接
//      *
//      * @return 连接
//      */
//     public ShellConnect shellConnect() {
//         return this.client.getShellConnect();
//     }
//
//     /**
//      * 初始化
//      *
//      * @param shellConnect 连接
//      */
//     public void init(ShellConnect shellConnect) {
//         this.client = ShellClientUtil.newClient(shellConnect);
//         // 监听连接状态
//         this.client.addStateListener((observableValue, shellConnState, t1) -> {
//             if (t1 == ShellConnState.INTERRUPTED) {
//                 MessageBox.warn(ShellI18nHelper.connectSuspended(this.client.connectName()), this.getWindow());
//             }
//         });
//         // 执行连接
//         StageManager.showMask(this.getWindow(), () -> {
//             try {
//                 if (!this.client.isConnected()) {
//                     this.client.start();
//                 }
//                 if (ThreadUtil.isInterrupted()) {
//                     return;
//                 }
//                 if (!this.client.isConnected()) {
//                     this.client.close();
//                     MessageBox.warn(I18nHelper.connectFail(), this.getWindow());
//                     this.closeTab();
//                     return;
//                 }
//                 // 初始化组件
//                 this.initVncView();
//                 this.hideLeft();
//             } catch (Throwable ex) {
//                 if (!ThreadUtil.isInterrupted()) {
//                     ex.printStackTrace();
//                     MessageBox.exception(ex, this.getWindow());
//                 }
//                 this.closeTab();
//             }
//         }, this::closeTab);
//     }
//
//     /**
//      * 初始化渲染组件
//      */
//     private void initVncView() {
//         // 创建帧缓冲视图（必须在开始常规处理之前执行）
//         this.client.initVncView(this.vncView);
//         ThreadUtil.sleep(20);
//         this.initScale();
//     }
//
//     /**
//      * 初始化缩放
//      */
//     private void initScale() {
//         double width = this.root.getWidth() - 4;
//         double height = this.root.getHeight() - 4;
//         this.client.zoomToFit((int) width, (int) height, this.vncView.getFbWidth(), this.vncView.getFbHeight());
//     }
//
//     @Override
//     public void onTabClosed(Event event) {
//         super.onTabClosed(event);
//         IOUtil.closeAsync(this.client);
//     }
//
//     @Override
//     protected void bindListeners() {
//         super.bindListeners();
//         this.root.widthProperty().addListener((observable, oldValue, newValue) -> this.initScale());
//         this.root.heightProperty().addListener((observable, oldValue, newValue) -> this.initScale());
//     }
// }
//