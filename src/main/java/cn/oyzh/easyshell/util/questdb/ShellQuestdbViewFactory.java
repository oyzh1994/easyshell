package cn.oyzh.easyshell.util.questdb;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.questdb.ShellQuestdbClient;
import cn.oyzh.easyshell.data.db.dto.ShellDBDataExportTable;
import cn.oyzh.easyshell.db.data.ShellDataViewFactory;
import cn.oyzh.easyshell.domain.ShellConnect;

/**
 * QuestDB 数据视图工厂。
 * <p>
 * QuestDB 为单库时序数据库，没有库/模式作用域，所有数据页入口的 dbName 均传 null。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public final class ShellQuestdbViewFactory {

    /**
     * 构造ShellQuestdbViewFactory实例
     */
    private ShellQuestdbViewFactory() {
    }

    /**
     * 导出数据。
     *
     * @param client    客户端
     * @param tableName 表名
     */
    public static void exportData(ShellQuestdbClient client, String tableName) {
        exportData(client, tableName, 0, null);
    }

    /**
     * 导出数据。
     *
     * @param client      客户端
     * @param tableName   表名
     * @param exportMode  导出模式
     * @param exportTable 导出表配置
     */
    public static void exportData(ShellQuestdbClient client, String tableName, int exportMode, ShellDBDataExportTable exportTable) {
        ShellDataViewFactory.exportData(client, null, tableName, exportMode, exportTable);
    }

    /**
     * 导入数据。
     *
     * @param client 客户端
     */
    public static void importData(ShellQuestdbClient client) {
        ShellDataViewFactory.importData(client, null);
    }

    /**
     * 转储数据。
     *
     * @param client    客户端
     * @param tableName 表名
     */
    public static void dumpData(ShellQuestdbClient client, String tableName) {
        dumpData(client, tableName, StringUtil.isBlank(tableName) ? 0 : 2, 0);
    }

    /**
     * 转储数据。
     *
     * @param client    客户端
     * @param tableName 表名
     * @param dumpType  转储类型
     * @param dataType  数据类型
     */
    public static void dumpData(ShellQuestdbClient client, String tableName, int dumpType, int dataType) {
        ShellDataViewFactory.dumpData(client, null, tableName, dumpType, dataType);
    }

    /**
     * 运行 SQL 文件。
     *
     * @param client 客户端
     */
    public static void runSqlFile(ShellQuestdbClient client) {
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
