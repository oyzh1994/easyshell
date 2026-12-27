package cn.oyzh.easyshell.util.opengauss;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.easyshell.controller.db.database.ShellDBDatabaseAddController;
import cn.oyzh.easyshell.controller.db.database.ShellDBDatabaseUpdateController;
import cn.oyzh.easyshell.controller.db.schema.ShellDBSchemaAddController;
import cn.oyzh.easyshell.controller.db.schema.ShellDBSchemaUpdateController;
import cn.oyzh.easyshell.opengauss.ShellOpenGaussClient;
import cn.oyzh.easyshell.data.db.dto.ShellDBDataExportTable;
import cn.oyzh.easyshell.opengauss.object.OpenGaussDatabase;
import cn.oyzh.easyshell.opengauss.object.OpenGaussSchema;
import cn.oyzh.easyshell.db.data.ShellDataViewFactory;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.trees.opengauss.database.ShellOpenGaussDatabaseTreeItem;
import cn.oyzh.easyshell.trees.opengauss.root.ShellOpenGaussRootTreeItem;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.window.StageAdapter;
import cn.oyzh.fx.plus.window.StageManager;

/**
 * OpenGauss页面工厂
 *
 * @author oyzh
 * @since 2026-12-24
 */
public class ShellOpenGaussViewFactory {

    /**
     * 导出数据
     *
     * @param client    客户端
     * @param schema    作用域名称，格式为「库.模式」；只有模式时使用连接默认库
     * @param tableName 表名称
     */
    public static void exportData(ShellOpenGaussClient client, String schema, String tableName) {
        ShellDataViewFactory.exportData(client, schema, tableName);
    }

    /**
     * 导出数据
     *
     * @param client      客户端
     * @param schema      作用域名称，格式为「库.模式」；只有模式时使用连接默认库
     * @param tableName   表名称
     * @param exportMode  导出模式
     * @param exportTable 导出表
     */
    public static void exportData(ShellOpenGaussClient client, String schema, String tableName, int exportMode, ShellDBDataExportTable exportTable) {
        ShellDataViewFactory.exportData(client, schema, tableName, exportMode, exportTable);
    }

    /**
     * 导入数据
     *
     * @param client 客户端
     * @param schema 作用域名称，格式为「库.模式」；只有模式时使用连接默认库
     */
    public static void importData(ShellOpenGaussClient client, String schema) {
        ShellDataViewFactory.importData(client, schema);
    }

    /**
     * 转储数据
     *
     * @param client    客户端
     * @param schema    作用域名称，格式为「库.模式」；只有模式时使用连接默认库
     * @param tableName 表名称
     * @param dumpType  导出类型 1.库 2.表
     */
    public static void dumpData(ShellOpenGaussClient client, String schema, String tableName, int dumpType) {
        ShellDataViewFactory.dumpData(client, schema, tableName, dumpType);
    }

    /**
     * 运行sql文件
     *
     * @param client 客户端
     * @param schema 作用域名称，格式为「库.模式」；只有模式时使用连接默认库
     */
    public static void runSqlFile(ShellOpenGaussClient client, String schema) {
        ShellDataViewFactory.runFile(client, schema);
    }

    /**
     * 传输数据
     *
     * @param connect 连接
     * @param schema  作用域名称，格式为「库.模式」；只有模式时使用连接默认库
     */
    public static void transportData(ShellConnect connect, String schema) {
        ShellDataViewFactory.transportData(connect, schema);
    }

    /**
     * 添加数据库
     *
     * @param connectItem 根节点
     * @return 窗口适配器
     */
    public static StageAdapter addDatabase(ShellOpenGaussRootTreeItem connectItem) {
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

    /**
     * 修改数据库
     *
     * @param database 数据库
     * @param dbItem   数据库节点
     */
    public static void updateDatabase(OpenGaussDatabase database, ShellOpenGaussDatabaseTreeItem dbItem) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellDBDatabaseUpdateController.class, StageManager.getPrimaryStage());
            adapter.setProp("database", database);
            adapter.setProp("dbItem", dbItem);
            adapter.display();
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 添加模式
     *
     * @param dbItem 数据库节点
     * @return 模式名称
     */
    public static String addSchema(ShellOpenGaussDatabaseTreeItem dbItem) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellDBSchemaAddController.class, StageManager.getPrimaryStage());
            adapter.setProp("dbItem", dbItem);
            adapter.showAndWait();
            return adapter.getProp("schemaName");
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
        return null;
    }

    /**
     * 修改模式
     *
     * @param schema 模式
     * @param dbItem 数据库节点
     */
    public static void updateSchema(OpenGaussSchema schema, ShellOpenGaussDatabaseTreeItem dbItem) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellDBSchemaUpdateController.class, StageManager.getPrimaryStage());
            adapter.setProp("database", schema);
            adapter.setProp("dbItem", dbItem);
            adapter.display();
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }
}
