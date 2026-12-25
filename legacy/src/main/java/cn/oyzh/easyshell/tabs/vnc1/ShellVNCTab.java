// [DISABLED] 旧 VNC 实现（vnc1 / TightVNC）已停用，整段注释保留供后续观察与回退。
// 取代说明：改用 cn.oyzh.easyshell.vnc 包（基于 org.jfxvnc:jfxvnc 2.x）。
// package cn.oyzh.easyshell.tabs.vnc1;
// import java.util.Locale;
//
// import cn.oyzh.easyshell.domain.ShellConnect;
// import cn.oyzh.easyshell.fx.ShellOsTypeComboBox;
// import cn.oyzh.easyshell.tabs.ShellConnectTab;
// import cn.oyzh.easyshell.vnc1.ShellVNCClient;
// import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
// import javafx.scene.Cursor;
//
// /**
//  * vnc tab
//  *
//  * @author oyzh
//  * @since 2025-03-04
//  */
// public class ShellVNCTab extends ShellConnectTab {
//
//     //public ShellVNCTab(ShellConnect connect) {
//     //    this.init(connect);
//     //    ObjectWatcherManager.watch(this);
//     //}
//
//     @Override
//     protected String url() {
//         return "/tabs/vnc1/shellVNCTab.fxml";
//     }
//
//     @Override
//     public void flushGraphic() {
//         SVGGlyph graphic = (SVGGlyph) this.getGraphic();
//         if (graphic == null) {
//             graphic = ShellOsTypeComboBox.getGlyph(this.shellConnect().getOsType());
//             graphic.setCursor(Cursor.DEFAULT);
//             this.setGraphic(graphic);
//         }
//     }
//
//     @Override
//     public void init(ShellConnect connect) {
//         try {
//             // 初始化shell连接
//             this.controller().init(connect);
//             // 刷新图标
//             super.init(connect);
//         } catch (Exception ex) {
//             ex.printStackTrace();
//         }
//     }
//
//     @Override
//     protected String getTabTitle() {
//         return this.shellConnect().getName() + "(" + this.shellConnect().getType().toUpperCase(Locale.ROOT) + ")";
//     }
//
//     @Override
//     public ShellVNCTabController controller() {
//         return (ShellVNCTabController) super.controller();
//     }
//
//     @Override
//     public ShellVNCClient client() {
//         return this.controller().client();
//     }
//
//     /**
//      * 创建vnc标签页
//      *
//      * @param connect 连接
//      * @return vnc标签页
//      */
//     public static ShellVNCTab of(ShellConnect connect) {
//         ShellVNCTab tab = new ShellVNCTab();
//         tab.init(connect);
//         return tab;
//     }
// }
//