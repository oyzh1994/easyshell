package cn.oyzh.easyshell.util.trino;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.easyshell.controller.db.schema.ShellDBSchemaAddController;
import cn.oyzh.easyshell.controller.db.schema.ShellDBSchemaUpdateController;
import cn.oyzh.easyshell.data.db.dto.ShellDBDataExportTable;
import cn.oyzh.easyshell.db.data.ShellDataViewFactory;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.trino.ShellTrinoClient;
import cn.oyzh.easyshell.trino.object.TrinoSchema;
import cn.oyzh.easyshell.trees.trino.database.ShellTrinoDatabaseTreeItem;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.window.StageAdapter;
import cn.oyzh.fx.plus.window.StageManager;

/**
 * Trino 页面工厂。
 *
 * @author oyzh
 * @since 2027-01-02
 */
public class ShellTrinoViewFactory {

    /**
     * 导出数据
     *
     * @param client    客户端
     * @param dataScope 作用域（catalog/schema）
     * @param tableName 表名称
     */
    public static void exportData(ShellTrinoClient client, String dataScope, String tableName) {
        ShellDataViewFactory.exportData(client, dataScope, tableName);
    }

    /**
     * 导出数据
     *
     * @param client      客户端
     * @param dataScope   作用域（catalog/schema）
     * @param tableName   表名称
     * @param exportMode  导出模式
     * @param exportTable 导出表
     */
    public static void exportData(ShellTrinoClient client, String dataScope, String tableName, int exportMode, ShellDBDataExportTable exportTable) {
        ShellDataViewFactory.exportData(client, dataScope, tableName, exportMode, exportTable);
    }

    /**
     * 导入数据
     *
     * @param client    客户端
     * @param dataScope 作用域（catalog/schema）
     */
    public static void importData(ShellTrinoClient client, String dataScope) {
        ShellDataViewFactory.importData(client, dataScope);
    }

    /**
     * 转储数据
     *
     * @param client    客户端
     * @param dataScope 作用域（catalog/schema）
     * @param tableName 表名称
     * @param dumpType  导出类型 1.模式 2.表
     */
    public static void dumpData(ShellTrinoClient client, String dataScope, String tableName, int dumpType) {
        ShellDataViewFactory.dumpData(client, dataScope, tableName, dumpType);
    }

    /**
     * 运行 sql 文件
     *
     * @param client    客户端
     * @param dataScope 作用域（catalog/schema）
     */
    public static void runSqlFile(ShellTrinoClient client, String dataScope) {
        ShellDataViewFactory.runFile(client, dataScope);
    }

    /**
     * 传输数据
     *
     * @param connect   连接
     * @param dataScope 作用域（catalog/schema）
     */
    public static void transportData(ShellConnect connect, String dataScope) {
        ShellDataViewFactory.transportData(connect, dataScope);
    }

    /**
     * 添加模式
     *
     * @param dbItem catalog 节点
     * @return 模式名称
     */
    public static String addSchema(ShellTrinoDatabaseTreeItem dbItem) {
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
     * @param dbItem catalog 节点
     */
    public static void updateSchema(TrinoSchema schema, ShellTrinoDatabaseTreeItem dbItem) {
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
