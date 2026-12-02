package cn.oyzh.easyshell.util.postgresql;

import cn.oyzh.easyshell.controller.postgresql.schema.ShellPostgresqlSchemaAddController;
import cn.oyzh.easyshell.controller.postgresql.schema.ShellPostgresqlSchemaUpdateController;
import cn.oyzh.easyshell.postgresql.ShellPostgresqlClient;
import cn.oyzh.easyshell.data.postgresql.dto.ShellPostgresqlDataExportTable;
import cn.oyzh.easyshell.postgresql.schema.PostgresqlSchema;
import cn.oyzh.easyshell.db.data.ShellDBDataViewFactory;
import cn.oyzh.easyshell.domain.ShellConnect;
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
     * @param schema    模式
     * @param tableName 表名称
     */
    public static void exportData(ShellPostgresqlClient client, String schema, String tableName) {
        ShellDBDataViewFactory.exportData(client, schema, tableName);
    }

    /**
     * 导出数据
     *
     * @param client      客户端
     * @param schema      模式
     * @param tableName   表名称
     * @param exportMode  导出模式
     * @param exportTable 导出表
     */
    public static void exportData(ShellPostgresqlClient client, String schema, String tableName, int exportMode, ShellPostgresqlDataExportTable exportTable) {
        ShellDBDataViewFactory.exportData(client, schema, tableName, exportMode, exportTable);
    }

    /**
     * 导入数据
     *
     * @param client 客户端
     * @param schema 模式
     */
    public static void importData(ShellPostgresqlClient client, String schema) {
        ShellDBDataViewFactory.importData(client, schema);
    }

    /**
     * 转储数据
     *
     * @param client    客户端
     * @param schema    模式
     * @param tableName 表名称
     * @param dumpType  导出类型 1.库 2.表
     */
    public static void dumpData(ShellPostgresqlClient client, String schema, String tableName, int dumpType) {
        ShellDBDataViewFactory.dumpData(client, schema, tableName, dumpType);
    }

    /**
     * 运行sql文件
     *
     * @param client 客户端
     * @param schema 模式
     */
    public static void runSqlFile(ShellPostgresqlClient client, String schema) {
        ShellDBDataViewFactory.runFile(client, schema);
    }

    /**
     * 传输数据
     *
     * @param connect 连接
     * @param schema  模式
     */
    public static void transportData(ShellConnect connect, String schema) {
        ShellDBDataViewFactory.transportData(connect, schema);
    }

    /**
     * 添加数据库
     *
     * @param connectItem 根节点
     * @return 窗口适配器
     */
    public static StageAdapter addSchema(ShellPostgresqlRootTreeItem connectItem) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellPostgresqlSchemaAddController.class, StageManager.getPrimaryStage());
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
     * 修改模式
     *
     * @param connectItem 根节点
     */
    public static void updateSchema(PostgresqlSchema schema, ShellPostgresqlRootTreeItem connectItem) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellPostgresqlSchemaUpdateController.class, StageManager.getPrimaryStage());
            adapter.setProp("database", schema);
            adapter.setProp("connectItem", connectItem);
            adapter.display();
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }
}
