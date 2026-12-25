// 已由统一的驱动列表取代（ShellDriverItem / ShellDriverUnifiedTableView /
// ShellDriverActionTableColumn / ShellDriverTagTableColumn），驱动页不再区分
// JDBC 与协议两张表。整段注释保留，待功能稳定后统一清理。
// package cn.oyzh.easyshell.fx.driver;
//
// import cn.oyzh.easyshell.driver.ShellProtocolDriverItem;
// import cn.oyzh.fx.plus.controls.box.FXHBox;
// import cn.oyzh.fx.plus.controls.label.FXLabel;
// import cn.oyzh.fx.plus.controls.table.FXTableCell;
// import cn.oyzh.fx.plus.controls.table.FXTableColumn;
// import javafx.beans.property.ReadOnlyObjectWrapper;
//
// /**
//  * 协议驱动列表的协议标签列。
//  *
//  * <p>一个驱动包可以服务多个协议（对象存储族的 S3、MinIO、COS、OSS、OBS，
//  * 以及共用 commons-net 的 Telnet、RSH、RLogin、FTP），这里按标签逐个展示，
//  * 避免只用一段逗号分隔文本把多个协议糊在一起。</p>
//  *
//  * @author oyzh
//  * @since 2026-12-07
//  */
// public class ShellProtocolTagTableColumn
//         extends FXTableColumn<ShellProtocolDriverItem, ShellProtocolDriverItem> {
//
//     /**
//      * 构造ShellProtocolTagTableColumn实例
//      */
//     public ShellProtocolTagTableColumn() {
//         this.setCellValueFactory(data -> new ReadOnlyObjectWrapper<>(data.getValue()));
//         this.setCellFactory(column -> new TagCell());
//     }
//
//     private static final class TagCell
//             extends FXTableCell<ShellProtocolDriverItem, ShellProtocolDriverItem> {
//
//         private final FXHBox content = new FXHBox();
//
//         /**
//          * 构造TagCell实例
//          */
//         private TagCell() {
//             this.content.setSpacing(4);
//             this.content.getStyleClass().add("driver-protocol-tags");
//         }
//
//         @Override
//         protected void updateItem(ShellProtocolDriverItem item, boolean empty) {
//             super.updateItem(item, empty);
//             super.setText(null);
//             this.content.getChildren().clear();
//             if (empty || item == null) {
//                 super.setGraphic(null);
//                 return;
//             }
//             for (String protocol : item.getProtocols()) {
//                 FXLabel tag = new FXLabel(protocol);
//                 tag.getStyleClass().add("driver-protocol-tag");
//                 this.content.getChildren().add(tag);
//             }
//             super.setGraphic(this.content);
//             this.initLineHeight();
//         }
//     }
// }
//
