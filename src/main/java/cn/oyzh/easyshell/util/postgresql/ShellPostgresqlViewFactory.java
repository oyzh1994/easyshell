package cn.oyzh.easyshell.util.postgresql;

import cn.oyzh.easyshell.controller.postgresql.database.ShellPostgresqlDatabaseAddController;
import cn.oyzh.easyshell.controller.postgresql.database.ShellPostgresqlDatabaseUpdateController;
import cn.oyzh.easyshell.controller.postgresql.schema.ShellPostgresqlSchemaAddController;
import cn.oyzh.easyshell.controller.postgresql.schema.ShellPostgresqlSchemaUpdateController;
import cn.oyzh.easyshell.postgresql.ShellPostgresqlClient;
import cn.oyzh.easyshell.data.db.dto.ShellDBDataExportTable;
import cn.oyzh.easyshell.postgresql.database.PostgresqlDatabase;
import cn.oyzh.easyshell.postgresql.schema.PostgresqlSchema;
import cn.oyzh.easyshell.db.data.ShellDataViewFactory;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.trees.postgresql.database.ShellPostgresqlDatabaseTreeItem;
import cn.oyzh.easyshell.trees.postgresql.root.ShellPostgresqlRootTreeItem;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.window.StageAdapter;
import cn.oyzh.fx.plus.window.StageManager;

/**
 * PostgreSQL页面工厂
 *
 * @author oyzh
 * @since 2026-09-02
 */
public class ShellPostgresqlViewFactory {

    /**
     * 导出数据
     *
     * @param client    客户端
     * @param schema    作用域名称，格式为「库.模式」；只有模式时使用连接默认库
     * @param tableName 表名称
     */
    public static void exportData(ShellPostgresqlClient client, String schema, String tableName) {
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
    public static void exportData(ShellPostgresqlClient client, String schema, String tableName, int exportMode, ShellDBDataExportTable exportTable) {
        ShellDataViewFactory.exportData(client, schema, tableName, exportMode, exportTable);
    }

    /**
     * 导入数据
     *
     * @param client 客户端
     * @param schema 作用域名称，格式为「库.模式」；只有模式时使用连接默认库
     */
    public static void importData(ShellPostgresqlClient client, String schema) {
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
    public static void dumpData(ShellPostgresqlClient client, String schema, String tableName, int dumpType) {
        ShellDataViewFactory.dumpData(client, schema, tableName, dumpType);
    }

    /**
     * 运行sql文件
     *
     * @param client 客户端
     * @param schema 作用域名称，格式为「库.模式」；只有模式时使用连接默认库
     */
    public static void runSqlFile(ShellPostgresqlClient client, String schema) {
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
    public static StageAdapter addDatabase(ShellPostgresqlRootTreeItem connectItem) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellPostgresqlDatabaseAddController.class, StageManager.getPrimaryStage());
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
     * 修改数据库
     *
     * @param database 数据库
     * @param dbItem   数据库节点
     */
    public static void updateDatabase(PostgresqlDatabase database, ShellPostgresqlDatabaseTreeItem dbItem) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellPostgresqlDatabaseUpdateController.class, StageManager.getPrimaryStage());
            adapter.setProp("database", database);
            adapter.setProp("dbItem", dbItem);
            adapter.display();
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 添加模式
     *
     * @param dbItem 数据库节点
     * @return 模式名称
     */
    public static String addSchema(ShellPostgresqlDatabaseTreeItem dbItem) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellPostgresqlSchemaAddController.class, StageManager.getPrimaryStage());
            adapter.setProp("dbItem", dbItem);
            adapter.showAndWait();
            return adapter.getProp("schemaName");
        } catch (Exception ex) {
            ex.printStackTrace();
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
    public static void updateSchema(PostgresqlSchema schema, ShellPostgresqlDatabaseTreeItem dbItem) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellPostgresqlSchemaUpdateController.class, StageManager.getPrimaryStage());
            adapter.setProp("database", schema);
            adapter.setProp("dbItem", dbItem);
            adapter.display();
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }
}
