package cn.oyzh.easyshell.db.data;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.easyshell.controller.db.data.ShellDBDataDumpController;
import cn.oyzh.easyshell.controller.db.data.ShellDBDataExportController;
import cn.oyzh.easyshell.controller.db.data.ShellDBDataImportController;
import cn.oyzh.easyshell.controller.db.data.ShellDBDataRunFileController;
import cn.oyzh.easyshell.controller.db.data.ShellDBDataTransportController;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.window.StageAdapter;
import cn.oyzh.fx.plus.window.StageManager;

/**
 * 数据库数据工作流页面工厂
 * <p>
 * 导入、导出、传输、转储、运行文件统一入口。关系型数据库与MongoDB共用同一套页面与流程，
 * 各数据库的差异由 {@link cn.oyzh.easyshell.db.data.adapter.ShellDataAdapter} 承载。
 * <p>
 * 原各数据库提供的同名入口已停用，仅保留方法签名并委托到本类。
 *
 * @author oyzh
 * @since 2026-12-01
 */
public class ShellDataViewFactory {

    /**
     * 转储数据
     *
     * @param client    客户端
     * @param dbName    数据库名称
     * @param tableName 表名称
     * @param dumpType  转储类型 1.库 2.表
     */
    public static void dumpData(Object client, String dbName, String tableName, int dumpType) {
        dumpData(client, dbName, tableName, dumpType, -1);
    }

    /**
     * 转储数据
     *
     * @param client    客户端
     * @param dbName    数据库名称
     * @param tableName 表名称
     * @param dumpType  转储类型 1.库 2.表
     * @param dataType  转储数据类型，小于0表示由页面默认选择
     */
    public static void dumpData(Object client, String dbName, String tableName, int dumpType, int dataType) {
        try {
            Class<?> clazz = ShellDBDataDumpController.class;
            if (StageManager.frontStage(clazz, "dbClient", client)) {
                return;
            }
            StageAdapter adapter = StageManager.parseStage(clazz);
            adapter.setProp("dumpType", dumpType);
            adapter.setProp("dbName", dbName);
            adapter.setProp("dbClient", client);
            adapter.setProp("tableName", tableName);
            if (dataType >= 0) {
                adapter.setProp("dataType", dataType);
            }
            adapter.display();
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 导出数据
     *
     * @param client    客户端
     * @param dbName    数据库名称
     * @param tableName 表名称
     */
    public static void exportData(Object client, String dbName, String tableName) {
        exportData(client, dbName, tableName, 0, null);
    }

    /**
     * 导出数据
     *
     * @param client      客户端
     * @param dbName      数据库名称
     * @param tableName   表名称
     * @param exportMode  导出模式
     * @param exportTable 导出表，各数据库自有类型，由适配器转换
     */
    public static void exportData(Object client, String dbName, String tableName, int exportMode, Object exportTable) {
        // 旧重载固定按表对象导出；视图入口改走下方带 viewObjects 的重载，原文保留不删
        exportData(client, dbName, tableName, exportMode, exportTable, false);
    }

    /**
     * 导出数据（可指定对象类别）
     *
     * @param client      客户端
     * @param dbName      数据库名称
     * @param tableName   表/视图名称
     * @param exportMode  导出模式
     * @param exportTable 导出表，各数据库自有类型，由适配器转换
     * @param viewObjects 是否按视图对象导出；为 true 时导出页只列视图并预选当前视图
     */
    public static void exportData(Object client, String dbName, String tableName, int exportMode, Object exportTable, boolean viewObjects) {
        try {
            Class<?> clazz = ShellDBDataExportController.class;
            if (StageManager.frontStage(clazz, "dbClient", client)) {
                return;
            }
            StageAdapter adapter = StageManager.parseStage(clazz);
            adapter.setProp("dbName", dbName);
            adapter.setProp("dbClient", client);
            adapter.setProp("tableName", tableName);
            adapter.setProp("exportMode", exportMode);
            adapter.setProp("exportTable", exportTable);
            adapter.setProp("viewObjects", viewObjects);
            adapter.display();
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 导入数据
     *
     * @param client 客户端
     * @param dbName 数据库名称
     */
    public static void importData(Object client, String dbName) {
        try {
            Class<?> clazz = ShellDBDataImportController.class;
            if (StageManager.frontStage(clazz, "dbClient", client)) {
                return;
            }
            StageAdapter adapter = StageManager.parseStage(clazz);
            adapter.setProp("dbName", dbName);
            adapter.setProp("dbClient", client);
            adapter.display();
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 运行文件
     * <p>
     * 关系型数据库运行SQL文件，MongoDB运行JavaScript文件。
     *
     * @param client 客户端
     * @param dbName 数据库名称
     */
    public static void runFile(Object client, String dbName) {
        try {
            Class<?> clazz = ShellDBDataRunFileController.class;
            if (StageManager.frontStage(clazz, "dbClient", client)) {
                return;
            }
            StageAdapter adapter = StageManager.parseStage(clazz);
            adapter.setProp("dbName", dbName);
            adapter.setProp("dbClient", client);
            adapter.display();
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 传输数据
     * <p>
     * 仅支持同种数据库之间传输。
     *
     * @param connect 连接
     * @param dbName  数据库
     */
    public static void transportData(ShellConnect connect, String dbName) {
        try {
            Class<?> clazz = ShellDBDataTransportController.class;
            if (StageManager.frontStage(clazz, "connect", connect)) {
                return;
            }
            StageAdapter adapter = StageManager.parseStage(clazz);
            adapter.setProp("connect", connect);
            adapter.setProp("dbName", dbName);
            adapter.display();
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }
}
