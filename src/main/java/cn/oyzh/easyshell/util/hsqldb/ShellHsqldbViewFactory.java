package cn.oyzh.easyshell.util.hsqldb;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.controller.db.schema.ShellDBSchemaAddController;
import cn.oyzh.easyshell.controller.db.schema.ShellDBSchemaUpdateController;
import cn.oyzh.easyshell.data.db.dto.ShellDBDataExportTable;
import cn.oyzh.easyshell.db.data.ShellDataViewFactory;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.hsqldb.ShellHsqldbClient;
import cn.oyzh.easyshell.hsqldb.object.HsqldbSchema;
import cn.oyzh.easyshell.trees.hsqldb.root.ShellHsqldbRootTreeItem;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.window.StageAdapter;
import cn.oyzh.fx.plus.window.StageManager;

/**
 * Hsqldb 页面工厂。
 *
 * @since 2026-12-31
 *
 * @author oyzh
 */
public final class ShellHsqldbViewFactory {

    /**
     * 构造ShellHsqldbViewFactory实例
     */
    private ShellHsqldbViewFactory() {
    }

    /**
     * 执行export数据处理
     *
     * @param client 客户端
     * @param tableName 表名称
     */
    public static void exportData(ShellHsqldbClient client, String tableName) {
        exportData(client, client.schema(), tableName, 0, null);
    }

    /**
     * 执行export数据处理
     *
     * @param client 客户端
     * @param dbName 数据库名称
     * @param tableName 表名称
     */
    public static void exportData(ShellHsqldbClient client, String dbName, String tableName) {
        exportData(client, dbName, tableName, 0, null);
    }

    /**
     * 执行export数据处理
     *
     * @param client 客户端
     * @param tableName 表名称
     * @param exportMode export模式
     * @param exportTable export表
     */
    public static void exportData(ShellHsqldbClient client, String tableName, int exportMode,
                                  ShellDBDataExportTable exportTable) {
        exportData(client, client.schema(), tableName, exportMode, exportTable);
    }

    /**
     * 执行export数据处理
     *
     * @param client 客户端
     * @param dbName 数据库名称
     * @param tableName 表名称
     * @param exportMode export模式
     * @param exportTable export表
     */
    public static void exportData(ShellHsqldbClient client, String dbName, String tableName,
                                  int exportMode, ShellDBDataExportTable exportTable) {
        ShellDataViewFactory.exportData(client, client.schemaName(dbName), tableName, exportMode, exportTable);
    }

    /**
     * 执行import数据处理
     *
     * @param client 客户端
     */
    public static void importData(ShellHsqldbClient client) {
        ShellDataViewFactory.importData(client, null);
    }

    /**
     * 输出数据
     *
     * @param client 客户端
     * @param tableName 表名称
     */
    public static void dumpData(ShellHsqldbClient client, String tableName) {
        dumpData(client, client.schema(), tableName,
                StringUtil.isBlank(tableName) ? 0 : 2, 0);
    }

    /**
     * 输出数据
     *
     * @param client 客户端
     * @param schema 参数
     * @param tableName 表名称
     * @param dumpType dump类型
     */
    public static void dumpData(ShellHsqldbClient client, String schema, String tableName, int dumpType) {
        dumpData(client, schema, tableName, dumpType, 0);
    }

    /**
     * 输出数据
     *
     * @param client 客户端
     * @param tableName 表名称
     * @param dumpType dump类型
     * @param dataType 数据类型
     */
    public static void dumpData(ShellHsqldbClient client, String tableName, int dumpType, int dataType) {
        dumpData(client, client.schema(), tableName, dumpType, dataType);
    }

    /**
     * 输出数据
     *
     * @param client 客户端
     * @param schema 参数
     * @param tableName 表名称
     * @param dumpType dump类型
     * @param dataType 数据类型
     */
    public static void dumpData(ShellHsqldbClient client, String schema, String tableName,
                                int dumpType, int dataType) {
        ShellDataViewFactory.dumpData(client, schema, tableName, dumpType, dataType);
    }

    /**
     * 运行SQL文件
     *
     * @param client 客户端
     */
    public static void runSqlFile(ShellHsqldbClient client) {
        runSqlFile(client, client.schema());
    }

    /**
     * 运行SQL文件
     *
     * @param client 客户端
     * @param schema 参数
     */
    public static void runSqlFile(ShellHsqldbClient client, String schema) {
        ShellDataViewFactory.runFile(client, schema);
    }

    /**
     * 执行transport数据处理
     *
     * @param connect 参数
     */
    public static void transportData(ShellConnect connect) {
        transportData(connect, null);
    }

    /**
     * 执行transport数据处理
     *
     * @param connect 参数
     * @param schema 参数
     */
    public static void transportData(ShellConnect connect, String schema) {
        ShellDataViewFactory.transportData(connect, schema);
    }

    /**
     * 打开 Hsqldb 新增模式页面。
     *
     * @param connectItem 根节点
     * @return 页面适配器
     */
    public static StageAdapter addSchema(ShellHsqldbRootTreeItem connectItem) {
        try {
            StageAdapter adapter = StageManager.parseStage(
                    ShellDBSchemaAddController.class, StageManager.getPrimaryStage());
            adapter.setProp("connectItem", connectItem);
            adapter.showAndWait();
            return adapter;
        } catch (Exception ex) {
            JulLog.warn("Hsqldb view factory error", ex);
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
        return null;
    }

    /**
     * 打开 Hsqldb 编辑模式页面。
     *
     * @param schema      模式
     * @param connectItem 根节点
     */
    public static void updateSchema(HsqldbSchema schema, ShellHsqldbRootTreeItem connectItem) {
        try {
            StageAdapter adapter = StageManager.parseStage(
                    ShellDBSchemaUpdateController.class, StageManager.getPrimaryStage());
            adapter.setProp("database", schema);
            adapter.setProp("connectItem", connectItem);
            adapter.display();
        } catch (Exception ex) {
            JulLog.warn("Hsqldb view factory error", ex);
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

}
