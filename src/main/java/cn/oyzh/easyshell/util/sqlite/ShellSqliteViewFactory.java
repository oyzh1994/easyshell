package cn.oyzh.easyshell.util.sqlite;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.data.sqlite.dto.SQLiteDataExportTable;
import cn.oyzh.easyshell.db.data.ShellDataViewFactory;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.sqlite.ShellSqliteClient;

/**
 * SQLite 页面工厂。
 *
 * @since 2026-11-02
 */
public final class ShellSqliteViewFactory {

    private ShellSqliteViewFactory() {
    }

    public static void exportData(ShellSqliteClient client, String tableName) {
        exportData(client, tableName, 0, null);
    }

    public static void exportData(ShellSqliteClient client, String tableName, int exportMode,
                                  SQLiteDataExportTable exportTable) {
        ShellDataViewFactory.exportData(client, null, tableName, exportMode, exportTable);
    }

    public static void importData(ShellSqliteClient client) {
        ShellDataViewFactory.importData(client, null);
    }

    public static void dumpData(ShellSqliteClient client, String tableName) {
        dumpData(client, tableName, StringUtil.isBlank(tableName) ? 0 : 2, 0);
    }

    public static void dumpData(ShellSqliteClient client, String tableName, int dumpType, int dataType) {
        ShellDataViewFactory.dumpData(client, null, tableName, dumpType, dataType);
    }

    public static void runSqlFile(ShellSqliteClient client) {
        ShellDataViewFactory.runFile(client, null);
    }

    public static void transportData(ShellConnect connect) {
        ShellDataViewFactory.transportData(connect, null);
    }

}
