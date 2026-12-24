// 已停用：数据工作流页面统一后，本组件不再被任何页面引用，
// 原实现整体保留为注释，仅作历史参考，不再参与编译。
//package cn.oyzh.easyshell.data.tdsql.ui;
//
//import cn.oyzh.easyshell.data.tdsql.dto.ShellTdsqlDataImportFile;
//import cn.oyzh.fx.plus.controls.table.FXTableView;
//
///**
// * Tdsql数据导入文件表格视图
// *
// * @author oyzh
// * @since 2025-11-06
// */
//public class ShellTdsqlDataImportFileTableView extends FXTableView<ShellTdsqlDataImportFile> {
//
//    ///**
//    // * 数据库名称
//    // */
//    //private String dbName;
//    //
//    ///**
//    // * 数据库客户端
//    // */
//    //private ShellTdsqlClient dbClient;
//    //
//    //public void setDbName(String dbName) {
//    //    this.dbName = dbName;
//    //    this.initItems();
//    //}
//    //
//    //public void setDbClient(ShellTdsqlClient dbClient) {
//    //    this.dbClient = dbClient;
//    //    this.initItems();
//    //}
//    //
//    //private void initItems() {
//    //    for (ShellTdsqlDataImportFile file : this.getItems()) {
//    //        file.setDbName(this.dbName);
//    //        file.setDbClient(this.dbClient);
//    //    }
//    //}
//    //
//    //@Override
//    //public void initNode() {
//    //    super.initNode();
//    //    this.itemList().addListener((ListChangeListener<ShellTdsqlDataImportFile>) c -> {
//    //        while (c.next()) {
//    //            if (c.wasAdded() || c.wasReplaced()) {
//    //                this.initItems();
//    //            }
//    //        }
//    //    });
//    //}
//}
//