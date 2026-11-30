package cn.oyzh.easyshell.util.mysql;

// import cn.oyzh.easyshell.controller.mysql.data.ShellMysqlDataDumpController;
// import cn.oyzh.easyshell.controller.mysql.data.ShellMysqlDataExportController;
// import cn.oyzh.easyshell.controller.mysql.data.ShellMysqlDataImportController;
// import cn.oyzh.easyshell.controller.mysql.data.ShellMysqlDataRunSqlFileController;
// import cn.oyzh.easyshell.controller.mysql.data.ShellMysqlDataTransportController;
import cn.oyzh.easyshell.controller.mysql.database.ShellMysqlDatabaseAddController;
import cn.oyzh.easyshell.controller.mysql.database.ShellMysqlDatabaseUpdateController;
import cn.oyzh.easyshell.controller.mysql.event.ShellMysqlEventInfoController;
import cn.oyzh.easyshell.controller.mysql.function.ShellMysqlFunctionInfoController;
import cn.oyzh.easyshell.controller.mysql.procedure.ShellMysqlProcedureInfoController;
import cn.oyzh.easyshell.controller.mysql.table.ShellMysqlTableInfoController;
import cn.oyzh.easyshell.controller.mysql.view.ShellMysqlViewInfoController;
import cn.oyzh.easyshell.data.mysql.dto.ShellMysqlDataExportTable;
import cn.oyzh.easyshell.db.data.ShellDBDataViewFactory;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.mysql.ShellMysqlClient;
import cn.oyzh.easyshell.mysql.database.MysqlDatabase;
import cn.oyzh.easyshell.trees.mysql.event.ShellMysqlEventTreeItem;
import cn.oyzh.easyshell.trees.mysql.function.ShellMysqlFunctionTreeItem;
import cn.oyzh.easyshell.trees.mysql.procedure.ShellMysqlProcedureTreeItem;
import cn.oyzh.easyshell.trees.mysql.root.ShellMysqlRootTreeItem;
import cn.oyzh.easyshell.trees.mysql.table.ShellMysqlTableTreeItem;
import cn.oyzh.easyshell.trees.mysql.view.ShellMysqlViewTreeItem;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.window.StageAdapter;
import cn.oyzh.fx.plus.window.StageManager;

/**
 * msyql页面工厂
 *
 * @author oyzh
 * @since 2025-11-07
 */
public class ShellMysqlViewFactory {

    /**
     * 导出数据
     *
     * @param client    客户端
     * @param dbName    数据库名称
     * @param tableName 表名称
     */
    public static void exportData(ShellMysqlClient client, String dbName, String tableName) {
        // exportData(client, dbName, tableName, 0, null);
        // 已停用原实现，统一委托到通用页面
        ShellDBDataViewFactory.exportData(client, dbName, tableName);
    }

    /**
     * 导出数据
     *
     * @param client      客户端
     * @param dbName      数据库名称
     * @param tableName   表名称
     * @param exportMode  导出模式
     * @param exportTable 导出表
     */
    public static void exportData(ShellMysqlClient client, String dbName, String tableName, int exportMode, ShellMysqlDataExportTable exportTable) {
        // try {
        //     Class<?> clazz = ShellMysqlDataExportController.class;
        //     if (StageManager.frontStage(clazz, "dbClient", client)) {
        //         return;
        //     }
        //     StageAdapter adapter = StageManager.parseStage(clazz);
        //     adapter.setProp("dbName", dbName);
        //     adapter.setProp("dbClient", client);
        //     adapter.setProp("tableName", tableName);
        //     adapter.setProp("exportMode", exportMode);
        //     adapter.setProp("exportTable", exportTable);
        //     adapter.display();
        // } catch (Exception ex) {
        //     ex.printStackTrace();
        //     MessageBox.exception(ex, StageManager.getFrontWindow());
        // }
        // 已停用原实现，统一委托到通用页面
        ShellDBDataViewFactory.exportData(client, dbName, tableName, exportMode, exportTable);
    }

    /**
     * 导入数据
     *
     * @param client 客户端
     * @param dbName 数据库名称
     */
    public static void importData(ShellMysqlClient client, String dbName) {
        // try {
        //     Class<?> clazz = ShellMysqlDataImportController.class;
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
        ShellDBDataViewFactory.importData(client, dbName);
    }

    /**
     * 转储数据
     *
     * @param client    客户端
     * @param dbName    数据库名称
     * @param tableName 表名称
     * @param dumpType 导出类型 1.库 2.表
     */
    public static void dumpData(ShellMysqlClient client, String dbName, String tableName, int dumpType) {
        // try {
        //     Class<?> clazz = ShellMysqlDataDumpController.class;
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
        ShellDBDataViewFactory.dumpData(client, dbName, tableName, dumpType);
    }

    /**
     * 运行sql文件
     *
     * @param client 客户端
     * @param dbName 数据库名称
     */
    public static void runSqlFile(ShellMysqlClient client, String dbName) {
        // try {
        //     Class<?> clazz = ShellMysqlDataRunSqlFileController.class;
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
        ShellDBDataViewFactory.runFile(client, dbName);
    }

    /**
     * 编辑数据库
     *
     * @param database 数据库
     * @param treeItem 树节点
     */
    public static void databaseUpdate(MysqlDatabase database, ShellMysqlRootTreeItem treeItem) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellMysqlDatabaseUpdateController.class, StageManager.getPrimaryStage());
            adapter.setProp("database", database);
            adapter.setProp("connectItem", treeItem);
            adapter.display();
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 传输数据
     *
     * @param connect 连接
     * @param dbName  数据库
     */
    public static void transportData(ShellConnect connect, String dbName) {
        // try {
        //     Class<?> clazz = ShellMysqlDataTransportController.class;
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
        ShellDBDataViewFactory.transportData(connect, dbName);
    }

    /**
     * 添加数据库
     *
     * @param connectItem 根节点
     * @return 窗口适配器
     */
    public static StageAdapter addDatabase(ShellMysqlRootTreeItem connectItem) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellMysqlDatabaseAddController.class, StageManager.getPrimaryStage());
            adapter.setProp("connectItem", connectItem);
            adapter.showAndWait();
            return adapter;
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
        return null;
    }

    /**
     * 表信息
     *
     * @param treeItem 表节点
     */
    public static void tableInfo(ShellMysqlTableTreeItem treeItem) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellMysqlTableInfoController.class, StageManager.getPrimaryStage());
            adapter.setProp("item", treeItem);
            adapter.display();
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 视图信息
     *
     * @param treeItem 视图节点
     */
    public static void viewInfo(ShellMysqlViewTreeItem treeItem) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellMysqlViewInfoController.class, StageManager.getPrimaryStage());
            adapter.setProp("item", treeItem);
            adapter.display();
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 函数信息
     *
     * @param treeItem 函数节点
     */
    public static void functionInfo(ShellMysqlFunctionTreeItem treeItem) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellMysqlFunctionInfoController.class, StageManager.getPrimaryStage());
            adapter.setProp("item", treeItem);
            adapter.display();
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 过程信息
     *
     * @param treeItem 过程节点
     */
    public static void procedureInfo(ShellMysqlProcedureTreeItem treeItem) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellMysqlProcedureInfoController.class, StageManager.getPrimaryStage());
            adapter.setProp("item", treeItem);
            adapter.display();
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 事件信息
     *
     * @param treeItem 事件节点
     */
    public static void eventInfo(ShellMysqlEventTreeItem treeItem) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellMysqlEventInfoController.class, StageManager.getPrimaryStage());
            adapter.setProp("item", treeItem);
            adapter.display();
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

}
