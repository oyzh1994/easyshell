package cn.oyzh.easyshell.util.duckdb;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.duckdb.ShellDuckdbClient;
import cn.oyzh.easyshell.data.db.dto.ShellDBDataExportTable;
import cn.oyzh.easyshell.db.data.ShellDataViewFactory;
import cn.oyzh.easyshell.domain.ShellConnect;

/**
 * Duckdb 数据视图工厂。
 * <p>
 * DuckDB 为单 catalog 多 schema 结构，数据页入口统一传入 schema 作用域。
 *
 * @author oyzh
 * @since 2026-12-19
 */
public final class ShellDuckdbViewFactory {

    /**
     * 构造ShellDuckdbViewFactory实例
     */
    private ShellDuckdbViewFactory() {
    }

    /**
     * 导出数据。
     *
     * @param client    客户端
     * @param tableName 表名
     */
    public static void exportData(ShellDuckdbClient client, String schema, String tableName) {
        exportData(client, schema, tableName, 0, null);
    }

    public static void exportData(ShellDuckdbClient client, String tableName) {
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
    public static void exportData(ShellDuckdbClient client, String schema, String tableName, int exportMode, ShellDBDataExportTable exportTable) {
        ShellDataViewFactory.exportData(client, schema, tableName, exportMode, exportTable);
    }

    public static void exportData(ShellDuckdbClient client, String tableName, int exportMode, ShellDBDataExportTable exportTable) {
        ShellDataViewFactory.exportData(client, null, tableName, exportMode, exportTable);
    }

    /**
     * 导入数据。
     *
     * @param client 客户端
     */
    public static void importData(ShellDuckdbClient client) {
        ShellDataViewFactory.importData(client, null);
    }

    /**
     * 转储数据。
     *
     * @param client    客户端
     * @param tableName 表名
     */
    public static void dumpData(ShellDuckdbClient client, String schema, String tableName) {
        dumpData(client, schema, tableName, StringUtil.isBlank(tableName) ? 0 : 2, 0);
    }

    public static void dumpData(ShellDuckdbClient client, String tableName) {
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
    public static void dumpData(ShellDuckdbClient client, String schema, String tableName, int dumpType, int dataType) {
        ShellDataViewFactory.dumpData(client, schema, tableName, dumpType, dataType);
    }

    public static void dumpData(ShellDuckdbClient client, String tableName, int dumpType, int dataType) {
        ShellDataViewFactory.dumpData(client, null, tableName, dumpType, dataType);
    }

    /**
     * 运行 SQL 文件。
     *
     * @param client 客户端
     */
    public static void runSqlFile(ShellDuckdbClient client) {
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
