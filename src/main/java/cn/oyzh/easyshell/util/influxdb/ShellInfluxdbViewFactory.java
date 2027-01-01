package cn.oyzh.easyshell.util.influxdb;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.controller.db.database.ShellDBDatabaseAddController;
import cn.oyzh.easyshell.data.db.dto.ShellDBDataExportTable;
import cn.oyzh.easyshell.db.data.ShellDataViewFactory;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.influxdb.ShellInfluxdbClient;
import cn.oyzh.easyshell.trees.influxdb.root.ShellInfluxdbRootTreeItem;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.window.StageAdapter;
import cn.oyzh.fx.plus.window.StageManager;

/**
 * InfluxDB 数据视图工厂。
 * <p>
 * 数据库下展开 measurement，数据导出、导入、转储与 SQL 文件执行均可指定数据库作用域；
 * 未指定时沿用客户端当前数据库。
 *
 * @author oyzh
 * @since 2027-01-02
 */
public final class ShellInfluxdbViewFactory {

    /**
     * 构造ShellInfluxdbViewFactory实例
     */
    private ShellInfluxdbViewFactory() {
    }

    /**
     * 导出数据。
     *
     * @param client    客户端
     * @param tableName 表名
     */
    public static void exportData(ShellInfluxdbClient client, String tableName) {
        exportData(client, null, tableName, 0, null);
    }

    /**
     * 导出数据。
     *
     * @param client      客户端
     * @param dbName      数据库名称
     * @param tableName   表名
     * @param exportMode  导出模式
     * @param exportTable 导出表配置
     */
    public static void exportData(ShellInfluxdbClient client, String dbName, String tableName,
                                  int exportMode, ShellDBDataExportTable exportTable) {
        ShellDataViewFactory.exportData(client, dbName, tableName, exportMode, exportTable);
    }

    /**
     * 导入数据。
     *
     * @param client 客户端
     */
    public static void importData(ShellInfluxdbClient client) {
        importData(client, null);
    }

    /**
     * 导入数据。
     *
     * @param client 客户端
     * @param dbName 数据库名称
     */
    public static void importData(ShellInfluxdbClient client, String dbName) {
        ShellDataViewFactory.importData(client, dbName);
    }

    /**
     * 转储数据。
     *
     * @param client    客户端
     * @param tableName 表名
     */
    public static void dumpData(ShellInfluxdbClient client, String tableName) {
        dumpData(client, null, tableName, StringUtil.isBlank(tableName) ? 0 : 2, 0);
    }

    /**
     * 转储数据。
     *
     * @param client    客户端
     * @param dbName    数据库名称
     * @param tableName 表名
     * @param dumpType  转储类型
     * @param dataType  数据类型
     */
    public static void dumpData(ShellInfluxdbClient client, String dbName, String tableName,
                                int dumpType, int dataType) {
        ShellDataViewFactory.dumpData(client, dbName, tableName, dumpType, dataType);
    }

    /**
     * 运行 SQL 文件。
     *
     * @param client 客户端
     */
    public static void runSqlFile(ShellInfluxdbClient client) {
        runSqlFile(client, null);
    }

    /**
     * 运行 SQL 文件。
     *
     * @param client 客户端
     * @param dbName 数据库名称
     */
    public static void runSqlFile(ShellInfluxdbClient client, String dbName) {
        ShellDataViewFactory.runFile(client, dbName);
    }

    /**
     * 数据传输。
     *
     * @param connect 连接
     */
    public static void transportData(ShellConnect connect) {
        transportData(connect, null);
    }

    /**
     * 数据传输。
     *
     * @param connect 连接
     * @param dbName  数据库名称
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
    public static StageAdapter addDatabase(ShellInfluxdbRootTreeItem connectItem) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellDBDatabaseAddController.class, StageManager.getPrimaryStage());
            adapter.setProp("connectItem", connectItem);
            adapter.showAndWait();
            return adapter;
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
        return null;
    }
}
