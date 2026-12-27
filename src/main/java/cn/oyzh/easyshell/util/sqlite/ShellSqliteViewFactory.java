package cn.oyzh.easyshell.util.sqlite;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.data.db.dto.ShellDBDataExportTable;
import cn.oyzh.easyshell.db.data.ShellDataViewFactory;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.sqlite.ShellSqliteClient;

/**
 * SQLite 页面工厂。
 *
 * @since 2026-11-03
 *
 * @author oyzh
 */
public final class ShellSqliteViewFactory {

    /**
     * 构造ShellSqliteViewFactory实例
     */
    private ShellSqliteViewFactory() {
    }

    /**
     * 执行export数据处理
     *
     * @param client 客户端
     * @param tableName 表名称
     */
    public static void exportData(ShellSqliteClient client, String tableName) {
        exportData(client, tableName, 0, null);
    }

    /**
     * 执行export数据处理
     *
     * @param client 客户端
     * @param tableName 表名称
     * @param exportMode export模式
     * @param exportTable export表
     */
    public static void exportData(ShellSqliteClient client, String tableName, int exportMode,
                                  ShellDBDataExportTable exportTable) {
        ShellDataViewFactory.exportData(client, null, tableName, exportMode, exportTable);
    }

    /**
     * 执行import数据处理
     *
     * @param client 客户端
     */
    public static void importData(ShellSqliteClient client) {
        ShellDataViewFactory.importData(client, null);
    }

    /**
     * 输出数据
     *
     * @param client 客户端
     * @param tableName 表名称
     */
    public static void dumpData(ShellSqliteClient client, String tableName) {
        dumpData(client, tableName, StringUtil.isBlank(tableName) ? 0 : 2, 0);
    }

    /**
     * 输出数据
     *
     * @param client 客户端
     * @param tableName 表名称
     * @param dumpType dump类型
     * @param dataType 数据类型
     */
    public static void dumpData(ShellSqliteClient client, String tableName, int dumpType, int dataType) {
        // SQLite 树无库节点，需显式给出默认库名（main），否则转储页默认文件名会变成 null_full.sql
        ShellDataViewFactory.dumpData(client, client.defaultDatabaseName(), tableName, dumpType, dataType);
    }

    /**
     * 运行SQL文件
     *
     * @param client 客户端
     */
    public static void runSqlFile(ShellSqliteClient client) {
        ShellDataViewFactory.runFile(client, null);
    }

    /**
     * 执行transport数据处理
     *
     * @param connect 参数
     */
    public static void transportData(ShellConnect connect) {
        ShellDataViewFactory.transportData(connect, null);
    }

}
