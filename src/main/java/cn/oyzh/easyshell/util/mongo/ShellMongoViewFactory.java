package cn.oyzh.easyshell.util.mongo;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.easyshell.mongo.column.MongoColumn;
import cn.oyzh.fx.db.column.DBColumns;

// import cn.oyzh.easyshell.controller.mongo.data.ShellMongoDataDumpController;
// import cn.oyzh.easyshell.controller.mongo.data.ShellMongoDataExportController;
// import cn.oyzh.easyshell.controller.mongo.data.ShellMongoDataImportController;
// import cn.oyzh.easyshell.controller.mongo.data.ShellMongoDataTransportController;
// import cn.oyzh.easyshell.controller.mongo.data.ShellMongoRunScriptFileController;
import cn.oyzh.easyshell.controller.mongo.collection.ShellMongoCollectionInfoController;
import cn.oyzh.easyshell.controller.mongo.document.ShellMongoBucketDocumentUpdateController;
import cn.oyzh.easyshell.controller.mongo.document.ShellMongoCollectionDocumentAddController;
import cn.oyzh.easyshell.controller.mongo.document.ShellMongoCollectionDocumentUpdateController;
import cn.oyzh.easyshell.controller.mongo.function.ShellMongoFunctionInfoController;
import cn.oyzh.easyshell.controller.mongo.user.ShellMongoUserCreateController;
import cn.oyzh.easyshell.controller.mongo.view.ShellMongoViewInfoController;
import cn.oyzh.easyshell.data.mongo.dto.ShellMongoDataExportCollection;
import cn.oyzh.easyshell.db.data.ShellDataViewFactory;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.mongo.ShellMongoClient;
import cn.oyzh.easyshell.mongo.bucket.MongoBucketFile;
import cn.oyzh.easyshell.mongo.record.MongoRecord;
import cn.oyzh.easyshell.trees.mongo.database.ShellMongoDatabaseTreeItem;
import cn.oyzh.easyshell.trees.mongo.collection.ShellMongoCollectionTreeItem;
import cn.oyzh.easyshell.trees.mongo.function.ShellMongoFunctionTreeItem;
import cn.oyzh.easyshell.trees.mongo.view.ShellMongoViewTreeItem;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.window.StageAdapter;
import cn.oyzh.fx.plus.window.StageManager;

/**
 * mongo页面工厂
 *
 * @author oyzh
 * @since 2026-06-29
 */
public class ShellMongoViewFactory {

    /**
     * 添加集合文档
     *
     * @param columns 字段列表
     * @return 页面
     */
    public static StageAdapter collectionDocumentAdd(DBColumns<MongoColumn> columns) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellMongoCollectionDocumentAddController.class, StageManager.getPrimaryStage());
            adapter.setProp("columns", columns);
            adapter.showAndWait();
            return adapter;
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
        return null;
    }

    /**
     * 编辑集合文档
     *
     * @param record 记录
     * @return 页面
     */
    public static StageAdapter collectionDocumentUpdate(MongoRecord record) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellMongoCollectionDocumentUpdateController.class, StageManager.getPrimaryStage());
            adapter.setProp("document", record);
            adapter.showAndWait();
            return adapter;
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
        return null;
    }

    /**
     * 编辑存储桶文档
     *
     * @param record 记录
     * @return 页面
     */
    public static StageAdapter bucketDocumentUpdate(MongoBucketFile record) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellMongoBucketDocumentUpdateController.class, StageManager.getPrimaryStage());
            adapter.setProp("document", record);
            adapter.showAndWait();
            return adapter;
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
        return null;
    }

    /**
     * 导出数据
     *
     * @param client     客户端
     * @param dbName     数据库名称
     * @param collectionName 集合名称
     */
    public static void exportData(ShellMongoClient client, String dbName, String collectionName) {
        // exportData(client, dbName, collectionName, 0, null);
        // 已停用原实现，统一委托到通用页面
        ShellDataViewFactory.exportData(client, dbName, collectionName);
    }

    /**
     * 导出视图数据
     * <p>
     * 视图与集合共用导出页，但视图入口要按视图类别列出对象并预选当前视图，
     * 不能复用集合的导出入口，否则导出页列的是集合而不是视图。
     *
     * @param client   客户端
     * @param dbName   数据库名称
     * @param viewName 视图名称
     */
    public static void exportViewData(ShellMongoClient client, String dbName, String viewName) {
        ShellDataViewFactory.exportData(client, dbName, viewName, 0, null, true);
    }

    /**
     * 导出数据
     *
     * @param client           客户端
     * @param dbName           数据库名称
     * @param collectionName   集合名称
     * @param exportMode       导出模式
     * @param exportCollection 导出集合
     */
    public static void exportData(ShellMongoClient client, String dbName, String collectionName, int exportMode, ShellMongoDataExportCollection exportCollection) {
        // try {
        //     Class<?> clazz = ShellMongoDataExportController.class;
        //     if (StageManager.frontStage(clazz, "dbClient", client)) {
        //         return;
        //     }
        //     StageAdapter adapter = StageManager.parseStage(clazz);
        //     adapter.setProp("dbName", dbName);
        //     adapter.setProp("dbClient", client);
        //     adapter.setProp("collectionName", collectionName);
        //     adapter.setProp("exportMode", exportMode);
        //     adapter.setProp("exportTable", exportCollection);
        //     adapter.display();
        // } catch (Exception ex) {
        //     ex.printStackTrace();
        //     MessageBox.exception(ex, StageManager.getFrontWindow());
        // }
        // 已停用原实现，统一委托到通用页面
        ShellDataViewFactory.exportData(client, dbName, collectionName, exportMode, exportCollection);
    }

    /**
     * 导入数据
     *
     * @param client 客户端
     * @param dbName 数据库名称
     */
    public static void importData(ShellMongoClient client, String dbName) {
        // try {
        //     Class<?> clazz = ShellMongoDataImportController.class;
        //     if (StageManager.frontStage(clazz, "dbClient", client)) {
        //         return;
        //     }
        //     StageAdapter adapter = StageManager.parseStage(clazz);
        //     adapter.setProp("dbName", dbName);
        //     adapter.setProp("dbClient", client);
        //     adapter.display();
        // } catch (Exception ex) {
        //     ex.printStackTrace();
        //     MessageBox.exception(ex, StageManager.getFrontWindow());
        // }
        // 已停用原实现，统一委托到通用页面
        ShellDataViewFactory.importData(client, dbName);
    }

    /**
     * 转储数据
     *
     * @param client    客户端
     * @param dbName    数据库名称
     * @param tableName 表名称
     * @param dumpType  导出类型 1.库 2.表
     */
    public static void dumpData(ShellMongoClient client, String dbName, String tableName, int dumpType) {
        // try {
        //     Class<?> clazz = ShellMongoDataDumpController.class;
        //     if (StageManager.frontStage(clazz, "dbClient", client)) {
        //         return;
        //     }
        //     StageAdapter adapter = StageManager.parseStage(clazz);
        //     adapter.setProp("dumpType", dumpType);
        //     adapter.setProp("dbName", dbName);
        //     adapter.setProp("dbClient", client);
        //     adapter.setProp("tableName", tableName);
        //     adapter.display();
        // } catch (Exception ex) {
        //     ex.printStackTrace();
        //     MessageBox.exception(ex, StageManager.getFrontWindow());
        // }
        // 已停用原实现，统一委托到通用页面
        ShellDataViewFactory.dumpData(client, dbName, tableName, dumpType);
    }

    /**
     * 运行脚本文件
     *
     * @param client 客户端
     * @param dbName 数据库名称
     */
    public static void runScriptFile(ShellMongoClient client, String dbName) {
        // try {
        //     Class<?> clazz = ShellMongoRunScriptFileController.class;
        //     if (StageManager.frontStage(clazz, "dbClient", client)) {
        //         return;
        //     }
        //     StageAdapter adapter = StageManager.parseStage(clazz);
        //     adapter.setProp("dbName", dbName);
        //     adapter.setProp("dbClient", client);
        //     adapter.display();
        // } catch (Exception ex) {
        //     ex.printStackTrace();
        //     MessageBox.exception(ex, StageManager.getFrontWindow());
        // }
        // 已停用原实现，统一委托到通用页面
        ShellDataViewFactory.runFile(client, dbName);
    }

//    /**
//     * 文件查看
//     *
//     * @param file   文件
//     * @param client 文件客户端
//     * @param type   类型
//     */
//    public static void fileView(MongoBucketFile file, ShellMongoClient client, String type) {
//        try {
//            StageAdapter adapter = StageManager.parseStage(ShellFileViewController.class);
////            StageAdapter adapter = StageManager.parseStage(ShellMongoBucketDocumentViewController.class);
//            adapter.setProp("file", file);
//            adapter.setProp("type", type);
//            adapter.setProp("client", client);
//            adapter.showAndWait();
//        } catch (Exception ex) {
//            ex.printStackTrace();
//            MessageBox.exception(ex, StageManager.getFrontWindow());
//        }
//    }

    /**
     * 传输数据
     *
     * @param connect 连接
     * @param dbName  数据库
     */
    public static void transportData(ShellConnect connect, String dbName) {
        // try {
        //     Class<?> clazz = ShellMongoDataTransportController.class;
        //     if (StageManager.frontStage(clazz, "connect", connect)) {
        //         return;
        //     }
        //     StageAdapter adapter = StageManager.parseStage(clazz);
        //     adapter.setProp("connect", connect);
        //     adapter.setProp("dbName", dbName);
        //     adapter.display();
        // } catch (Exception ex) {
        //     ex.printStackTrace();
        //     MessageBox.exception(ex, StageManager.getFrontWindow());
        // }
        // 已停用原实现，统一委托到通用页面
        ShellDataViewFactory.transportData(connect, dbName);
    }

    /**
     * 创建用户
     *
     * @param dbItem db节点
     * @return 窗口
     */
    public static StageAdapter userCreate(ShellMongoDatabaseTreeItem dbItem) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellMongoUserCreateController.class, StageManager.getPrimaryStage());
            adapter.setProp("dbItem", dbItem);
            adapter.showAndWait();
            return adapter;
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
        return null;
    }

    /**
     * 集合信息
     *
     * @param treeItem 集合节点
     */
    public static void collectionInfo(ShellMongoCollectionTreeItem treeItem) {
        try {
            StageAdapter adapter = StageManager.parseStage(
                    ShellMongoCollectionInfoController.class, StageManager.getPrimaryStage());
            adapter.setProp("item", treeItem);
            adapter.display();
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 函数信息
     *
     * @param treeItem 函数节点
     */
    public static void functionInfo(ShellMongoFunctionTreeItem treeItem) {
        try {
            StageAdapter adapter = StageManager.parseStage(
                    ShellMongoFunctionInfoController.class, StageManager.getPrimaryStage());
            adapter.setProp("item", treeItem);
            adapter.display();
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 视图信息
     *
     * @param treeItem 视图节点
     */
    public static void viewInfo(ShellMongoViewTreeItem treeItem) {
        try {
            StageAdapter adapter = StageManager.parseStage(
                    ShellMongoViewInfoController.class, StageManager.getPrimaryStage());
            adapter.setProp("item", treeItem);
            adapter.display();
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

//    /**
//     * 查看用户
//     *
//     * @param user 用户
//     */
//    public static void viewUser(MongoUser user) {
//        try {
//            StageAdapter adapter = StageManager.parseStage(ShellMongoUserViewController.class, StageManager.getPrimaryStage());
//            adapter.setProp("user", user);
//            adapter.show();
//        } catch (Exception ex) {
//            ex.printStackTrace();
//            MessageBox.exception(ex, StageManager.getFrontWindow());
//        }
//    }

}
