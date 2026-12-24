// 已停用：数据工作流页面统一后，本组件不再被任何页面引用，
// 原实现整体保留为注释，仅作历史参考，不再参与编译。
//package cn.oyzh.easyshell.data.greatsql.ui;
//
//import cn.oyzh.easyshell.data.greatsql.dto.ShellGreatsqlDataImportFile;
//import cn.oyzh.fx.plus.controls.table.FXTableView;
//
///**
// * Greatsql数据导入文件表格视图
// *
// * @author oyzh
// * @since 2025-11-06
// */
//public class ShellGreatsqlDataImportFileTableView extends FXTableView<ShellGreatsqlDataImportFile> {
//
//    ///**
//    // * 数据库名称
//    // */
//    //private String dbName;
//    //
//    ///**
//    // * 数据库客户端
//    // */
//    //private ShellGreatsqlClient dbClient;
//    //
//    //public void setDbName(String dbName) {
//    //    this.dbName = dbName;
//    //    this.initItems();
//    //}
//    //
//    //public void setDbClient(ShellGreatsqlClient dbClient) {
//    //    this.dbClient = dbClient;
//    //    this.initItems();
//    //}
//    //
//    //private void initItems() {
//    //    for (ShellGreatsqlDataImportFile file : this.getItems()) {
//    //        file.setDbName(this.dbName);
//    //        file.setDbClient(this.dbClient);
//    //    }
//    //}
//    //
//    //@Override
//    //public void initNode() {
//    //    super.initNode();
//    //    this.itemList().addListener((ListChangeListener<ShellGreatsqlDataImportFile>) c -> {
//    //        while (c.next()) {
//    //            if (c.wasAdded() || c.wasReplaced()) {
//    //                this.initItems();
//    //            }
//    //        }
//    //    });
//    //}
//}
//