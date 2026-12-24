package cn.oyzh.easyshell.util.tdsql;

import cn.oyzh.easyshell.controller.tdsql.database.ShellTdsqlDatabaseAddController;
import cn.oyzh.easyshell.controller.tdsql.database.ShellTdsqlDatabaseUpdateController;
import cn.oyzh.easyshell.data.db.dto.ShellDBDataExportTable;
import cn.oyzh.easyshell.db.data.ShellDataViewFactory;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.tdsql.ShellTdsqlClient;
import cn.oyzh.easyshell.tdsql.object.TdsqlDatabase;
import cn.oyzh.easyshell.trees.tdsql.root.ShellTdsqlRootTreeItem;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.window.StageAdapter;
import cn.oyzh.fx.plus.window.StageManager;

/**
 * msyql页面工厂
 *
 * @author oyzh
 * @since 2025-11-07
 */
public class ShellTdsqlViewFactory {

    /**
     * 导出数据
     *
     * @param client    客户端
     * @param dbName    数据库名称
     * @param tableName 表名称
     */
    public static void exportData(ShellTdsqlClient client, String dbName, String tableName) {
        ShellDataViewFactory.exportData(client, dbName, tableName);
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
    public static void exportData(ShellTdsqlClient client, String dbName, String tableName, int exportMode, ShellDBDataExportTable exportTable) {
        ShellDataViewFactory.exportData(client, dbName, tableName, exportMode, exportTable);
    }

    /**
     * 导入数据
     *
     * @param client 客户端
     * @param dbName 数据库名称
     */
    public static void importData(ShellTdsqlClient client, String dbName) {
        ShellDataViewFactory.importData(client, dbName);
    }

    /**
     * 转储数据
     *
     * @param client    客户端
     * @param dbName    数据库名称
     * @param tableName 表名称
     * @param dumpType 导出类型 1.库 2.表
     */
    public static void dumpData(ShellTdsqlClient client, String dbName, String tableName, int dumpType) {
        ShellDataViewFactory.dumpData(client, dbName, tableName, dumpType);
    }

    /**
     * 运行sql文件
     *
     * @param client 客户端
     * @param dbName 数据库名称
     */
    public static void runSqlFile(ShellTdsqlClient client, String dbName) {
        ShellDataViewFactory.runFile(client, dbName);
    }

    /**
     * 编辑数据库
     *
     * @param database 数据库
     * @param treeItem 树节点
     */
    public static void databaseUpdate(TdsqlDatabase database, ShellTdsqlRootTreeItem treeItem) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellTdsqlDatabaseUpdateController.class, StageManager.getPrimaryStage());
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
        ShellDataViewFactory.transportData(connect, dbName);
    }

    /**
     * 添加数据库
     *
     * @param connectItem 根节点
     * @return 窗口适配器
     */
    public static StageAdapter addDatabase(ShellTdsqlRootTreeItem connectItem) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellTdsqlDatabaseAddController.class, StageManager.getPrimaryStage());
            adapter.setProp("connectItem", connectItem);
            adapter.showAndWait();
            return adapter;
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
        return null;
    }

}
