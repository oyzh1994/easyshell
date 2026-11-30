package cn.oyzh.easyshell.util.db2;

// import cn.oyzh.easyshell.controller.db2.data.ShellDb2DataDumpController;
// import cn.oyzh.easyshell.controller.db2.data.ShellDb2DataExportController;
// import cn.oyzh.easyshell.controller.db2.data.ShellDb2DataImportController;
// import cn.oyzh.easyshell.controller.db2.data.ShellDb2DataRunSqlFileController;
// import cn.oyzh.easyshell.controller.db2.data.ShellDb2DataTransportController;
import cn.oyzh.easyshell.controller.db2.function.ShellDb2FunctionInfoController;
import cn.oyzh.easyshell.controller.db2.procedure.ShellDb2ProcedureInfoController;
import cn.oyzh.easyshell.controller.db2.schema.ShellDb2SchemaAddController;
import cn.oyzh.easyshell.controller.db2.schema.ShellDb2SchemaUpdateController;
import cn.oyzh.easyshell.controller.db2.sequence.ShellDb2SequenceInfoController;
import cn.oyzh.easyshell.controller.db2.table.ShellDb2TableInfoController;
import cn.oyzh.easyshell.controller.db2.view.ShellDb2ViewInfoController;
import cn.oyzh.easyshell.db2.ShellDb2Client;
import cn.oyzh.easyshell.data.db2.dto.ShellDb2DataExportTable;
import cn.oyzh.easyshell.db2.schema.Db2Schema;
import cn.oyzh.easyshell.db.data.ShellDBDataViewFactory;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.trees.db2.function.ShellDb2FunctionTreeItem;
import cn.oyzh.easyshell.trees.db2.procedure.ShellDb2ProcedureTreeItem;
import cn.oyzh.easyshell.trees.db2.root.ShellDb2RootTreeItem;
import cn.oyzh.easyshell.trees.db2.sequence.ShellDb2SequenceTreeItem;
import cn.oyzh.easyshell.trees.db2.table.ShellDb2TableTreeItem;
import cn.oyzh.easyshell.trees.db2.view.ShellDb2ViewTreeItem;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.window.StageAdapter;
import cn.oyzh.fx.plus.window.StageManager;

/**
 * msyql页面工厂
 *
 * @author oyzh
 * @since 2026-09-02
 */
public class ShellDb2ViewFactory {

    /**
     * 导出数据
     *
     * @param client    客户端
     * @param schema    模式
     * @param tableName 表名称
     */
    public static void exportData(ShellDb2Client client, String schema, String tableName) {
        // exportData(client, schema, tableName, 0, null);
        // 已停用原实现，统一委托到通用页面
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
    public static void exportData(ShellDb2Client client, String schema, String tableName, int exportMode, ShellDb2DataExportTable exportTable) {
        // try {
        //     Class<?> clazz = ShellDb2DataExportController.class;
        //     if (StageManager.frontStage(clazz, "dbClient", client)) {
        //         return;
        //     }
        //     StageAdapter adapter = StageManager.parseStage(clazz);
        //     adapter.setProp("dbName", schema);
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
        ShellDBDataViewFactory.exportData(client, schema, tableName, exportMode, exportTable);
    }

    /**
     * 导入数据
     *
     * @param client 客户端
     * @param schema 模式
     */
    public static void importData(ShellDb2Client client, String schema) {
        // try {
        //     Class<?> clazz = ShellDb2DataImportController.class;
        //     if (StageManager.frontStage(clazz, "dbClient", client)) {
        //         return;
        //     }
        //     StageAdapter adapter = StageManager.parseStage(clazz);
        //     adapter.setProp("dbName", schema);
        //     adapter.setProp("dbClient", client);
        //     adapter.display();
        // } catch (Exception ex) {
        //     ex.printStackTrace();
        //     MessageBox.exception(ex, StageManager.getFrontWindow());
        // }
        // 已停用原实现，统一委托到通用页面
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
    public static void dumpData(ShellDb2Client client, String schema, String tableName, int dumpType) {
        // try {
        //     Class<?> clazz = ShellDb2DataDumpController.class;
        //     if (StageManager.frontStage(clazz, "dbClient", client)) {
        //         return;
        //     }
        //     StageAdapter adapter = StageManager.parseStage(clazz);
        //     adapter.setProp("dumpType", dumpType);
        //     adapter.setProp("dbName", schema);
        //     adapter.setProp("dbClient", client);
        //     adapter.setProp("tableName", tableName);
        //     adapter.display();
        // } catch (Exception ex) {
        //     ex.printStackTrace();
        //     MessageBox.exception(ex, StageManager.getFrontWindow());
        // }
        // 已停用原实现，统一委托到通用页面
        ShellDBDataViewFactory.dumpData(client, schema, tableName, dumpType);
    }

    /**
     * 运行sql文件
     *
     * @param client 客户端
     * @param schema 模式
     */
    public static void runSqlFile(ShellDb2Client client, String schema) {
        // try {
        //     Class<?> clazz = ShellDb2DataRunSqlFileController.class;
        //     if (StageManager.frontStage(clazz, "dbClient", client)) {
        //         return;
        //     }
        //     StageAdapter adapter = StageManager.parseStage(clazz);
        //     adapter.setProp("dbName", schema);
        //     adapter.setProp("dbClient", client);
        //     adapter.display();
        // } catch (Exception ex) {
        //     ex.printStackTrace();
        //     MessageBox.exception(ex, StageManager.getFrontWindow());
        // }
        // 已停用原实现，统一委托到通用页面
        ShellDBDataViewFactory.runFile(client, schema);
    }

    /**
     * 传输数据
     *
     * @param connect 连接
     * @param schema  模式
     */
    public static void transportData(ShellConnect connect, String schema) {
        // try {
        //     Class<?> clazz = ShellDb2DataTransportController.class;
        //     if (StageManager.frontStage(clazz, "connect", connect)) {
        //         return;
        //     }
        //     StageAdapter adapter = StageManager.parseStage(clazz);
        //     adapter.setProp("connect", connect);
        //     adapter.setProp("dbName", schema);
        //     adapter.display();
        // } catch (Exception ex) {
        //     ex.printStackTrace();
        //     MessageBox.exception(ex, StageManager.getFrontWindow());
        // }
        // 已停用原实现，统一委托到通用页面
        ShellDBDataViewFactory.transportData(connect, schema);
    }

    /**
     * 添加数据库
     *
     * @param connectItem 根节点
     * @return 窗口适配器
     */
    public static StageAdapter addSchema(ShellDb2RootTreeItem connectItem) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellDb2SchemaAddController.class, StageManager.getPrimaryStage());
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
    public static void updateSchema(Db2Schema schema, ShellDb2RootTreeItem connectItem) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellDb2SchemaUpdateController.class, StageManager.getPrimaryStage());
            adapter.setProp("database", schema);
            adapter.setProp("connectItem", connectItem);
            adapter.display();
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 表信息
     *
     * @param treeItem 表节点
     */
    public static void tableInfo(ShellDb2TableTreeItem treeItem) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellDb2TableInfoController.class, StageManager.getPrimaryStage());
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
    public static void viewInfo(ShellDb2ViewTreeItem treeItem) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellDb2ViewInfoController.class, StageManager.getPrimaryStage());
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
    public static void functionInfo(ShellDb2FunctionTreeItem treeItem) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellDb2FunctionInfoController.class, StageManager.getPrimaryStage());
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
    public static void procedureInfo(ShellDb2ProcedureTreeItem treeItem) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellDb2ProcedureInfoController.class, StageManager.getPrimaryStage());
            adapter.setProp("item", treeItem);
            adapter.display();
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    public static void sequenceInfo(ShellDb2SequenceTreeItem treeItem) {
        try {
            StageAdapter adapter = StageManager.parseStage(ShellDb2SequenceInfoController.class, StageManager.getPrimaryStage());
            adapter.setProp("item", treeItem);
            adapter.display();
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }
}
