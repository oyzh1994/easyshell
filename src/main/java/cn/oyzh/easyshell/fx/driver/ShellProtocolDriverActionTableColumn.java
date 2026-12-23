// 已由统一的驱动列表取代（ShellDriverItem / ShellDriverUnifiedTableView /
// ShellDriverActionTableColumn / ShellDriverTagTableColumn），驱动页不再区分
// JDBC 与协议两张表。整段注释保留，待功能稳定后统一清理。
// package cn.oyzh.easyshell.fx.driver;
//
// import cn.oyzh.easyshell.driver.ShellProtocolDriverItem;
// import cn.oyzh.fx.plus.glyph.svg.gui.DownloadSVGGlyph;
// import cn.oyzh.fx.plus.controls.box.FXHBox;
// import cn.oyzh.fx.plus.controls.button.FXButton;
// import cn.oyzh.fx.plus.controls.table.FXTableCell;
// import cn.oyzh.fx.plus.controls.table.FXTableColumn;
// import javafx.beans.property.ReadOnlyObjectWrapper;
//
// import java.util.function.Consumer;
//
// /**
//  * 协议驱动列表操作列：从仓库安装或更新驱动包。
//  *
//  * <p>协议驱动包只能使用应用绑定的版本，因此这里没有版本选择，动作按当前
//  * 状态在「安装 / 更新 / 重新安装」之间切换。</p>
//  *
//  * @author oyzh
//  * @since 2026-12-07
//  */
// public class ShellProtocolDriverActionTableColumn
//         extends FXTableColumn<ShellProtocolDriverItem, ShellProtocolDriverItem> {
//
//     /**
//      * 安装动作。
//      */
//     private static Consumer<ShellProtocolDriverItem> installAction;
//
//     /**
//      * 设置安装Action
//      *
//      * @param action 参数
//      */
//     public static void setInstallAction(Consumer<ShellProtocolDriverItem> action) {
//         ShellProtocolDriverActionTableColumn.installAction = action;
//     }
//
//     /**
//      * 构造ShellProtocolDriverActionTableColumn实例
//      */
//     public ShellProtocolDriverActionTableColumn() {
//         this.setCellValueFactory(data -> new ReadOnlyObjectWrapper<>(data.getValue()));
//         this.setCellFactory(column -> new ActionCell());
//     }
//
//     private static final class ActionCell
//             extends FXTableCell<ShellProtocolDriverItem, ShellProtocolDriverItem> {
//
//         private final FXHBox content = new FXHBox();
//
//         private final FXButton installButton = new FXButton();
//
//         /**
//          * 构造ActionCell实例
//          */
//         private ActionCell() {
//             this.content.setSpacing(6);
//             this.content.addClass("driver-installed-actions");
//             this.installButton.setGraphic(new DownloadSVGGlyph());
//             this.installButton.addClass(
//                     "driver-button", "driver-button-compact");
//             this.installButton.setOnAction(event -> {
//                 ShellProtocolDriverItem item = this.getTableItem();
//                 if (installAction != null && item != null) {
//                     installAction.accept(item);
//                 }
//             });
//             this.content.addChild(this.installButton);
//             this.setLineHeight(48);
//         }
//
//         @Override
//         protected void updateItem(ShellProtocolDriverItem item, boolean empty) {
//             super.updateItem(item, empty);
//             super.setText(null);
//             if (empty || item == null) {
//                 super.setGraphic(null);
//             } else {
//                 super.setGraphic(this.content);
//                 this.installButton.setText(item.getInstallText());
//                 // 清单里没有 Maven 坐标的包只能校验版本，不能下载
//                 this.installButton.setDisable(!item.isInstallable());
//                 this.initLineHeight();
//             }
//         }
//     }
// }
//
