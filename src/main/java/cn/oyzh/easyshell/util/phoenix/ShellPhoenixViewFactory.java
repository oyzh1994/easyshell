package cn.oyzh.easyshell.util.phoenix;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.controller.db.schema.ShellDBSchemaAddController;
import cn.oyzh.easyshell.controller.db.schema.ShellDBSchemaUpdateController;
import cn.oyzh.easyshell.phoenix.ShellPhoenixClient;
import cn.oyzh.easyshell.phoenix.object.PhoenixSchema;
import cn.oyzh.easyshell.trees.phoenix.root.ShellPhoenixRootTreeItem;
import cn.oyzh.easyshell.data.db.dto.ShellDBDataExportTable;
import cn.oyzh.easyshell.db.data.ShellDataViewFactory;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.window.StageAdapter;
import cn.oyzh.fx.plus.window.StageManager;

/**
 * Phoenix 数据视图工厂。
 * <p>
 * Phoenix 为单 catalog 多 schema 结构，数据页入口统一传入 schema 作用域。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public final class ShellPhoenixViewFactory {

    /**
     * 构造ShellPhoenixViewFactory实例
     */
    private ShellPhoenixViewFactory() {
    }

    /**
     * 导出数据。
     *
     * @param client    客户端
     * @param tableName 表名
     */
    public static void exportData(ShellPhoenixClient client, String schema, String tableName) {
        exportData(client, schema, tableName, 0, null);
    }

    /**
     * 执行 exportData 操作。
     *
     * @param client 客户端。
     * @param tableName 表名称。
     */
    public static void exportData(ShellPhoenixClient client, String tableName) {
        exportData(client, null, tableName, 0, null);
    }

    /**
     * 导出数据。
     *
     * @param client      客户端
     * @param tableName   表名
     * @param exportMode  导出模式
     * @param exportTable 导出表配置
     */
    public static void exportData(ShellPhoenixClient client, String schema, String tableName, int exportMode, ShellDBDataExportTable exportTable) {
        ShellDataViewFactory.exportData(client, schema, tableName, exportMode, exportTable);
    }

    /**
     * 执行 exportData 操作。
     *
     * @param client 客户端。
     * @param tableName 表名称。
     * @param exportMode export模式。
     * @param exportTable export表。
     */
    public static void exportData(ShellPhoenixClient client, String tableName, int exportMode, ShellDBDataExportTable exportTable) {
        ShellDataViewFactory.exportData(client, null, tableName, exportMode, exportTable);
    }

    /**
     * 导入数据。
     *
     * @param client 客户端
     */
    public static void importData(ShellPhoenixClient client) {
        ShellDataViewFactory.importData(client, null);
    }

    /**
     * 转储数据。
     *
     * @param client    客户端
     * @param tableName 表名
     */
    public static void dumpData(ShellPhoenixClient client, String schema, String tableName) {
        dumpData(client, schema, tableName, StringUtil.isBlank(tableName) ? 0 : 2, 0);
    }

    /**
     * 执行 dumpData 操作。
     *
     * @param client 客户端。
     * @param tableName 表名称。
     */
    public static void dumpData(ShellPhoenixClient client, String tableName) {
        dumpData(client, null, tableName, StringUtil.isBlank(tableName) ? 0 : 2, 0);
    }

    /**
     * 转储数据。
     *
     * @param client    客户端
     * @param tableName 表名
     * @param dumpType  转储类型
     * @param dataType  数据类型
     */
    public static void dumpData(ShellPhoenixClient client, String schema, String tableName, int dumpType, int dataType) {
        ShellDataViewFactory.dumpData(client, schema, tableName, dumpType, dataType);
    }

    /**
     * 执行 dumpData 操作。
     *
     * @param client 客户端。
     * @param tableName 表名称。
     * @param dumpType dump类型。
     * @param dataType 数据类型。
     */
    public static void dumpData(ShellPhoenixClient client, String tableName, int dumpType, int dataType) {
        ShellDataViewFactory.dumpData(client, null, tableName, dumpType, dataType);
    }

    /**
     * 新增模式
     *
     * @param connectItem 连接节点
     * @return 模式名称
     */
    public static String addSchema(ShellPhoenixRootTreeItem connectItem) {
        try {
            StageAdapter adapter = StageManager.parseStage(
                    ShellDBSchemaAddController.class, StageManager.getPrimaryStage());
            adapter.setProp("connectItem", connectItem);
            adapter.showAndWait();
            return adapter.getProp("databaseName");
        } catch (Exception ex) {
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
        return null;
    }

    /**
     * 编辑模式
     *
     * @param schema      模式
     * @param connectItem 连接节点
     */
    public static void updateSchema(PhoenixSchema schema, ShellPhoenixRootTreeItem connectItem) {
        try {
            StageAdapter adapter = StageManager.parseStage(
                    ShellDBSchemaUpdateController.class, StageManager.getPrimaryStage());
            adapter.setProp("database", schema);
            adapter.setProp("connectItem", connectItem);
            adapter.display();
        } catch (Exception ex) {
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 运行 SQL 文件。
     *
     * @param client 客户端
     */
    public static void runSqlFile(ShellPhoenixClient client) {
        ShellDataViewFactory.runFile(client, null);
    }

    /**
     * 数据传输。
     *
     * @param connect 连接
     */
    public static void transportData(ShellConnect connect) {
        ShellDataViewFactory.transportData(connect, null);
    }
}
