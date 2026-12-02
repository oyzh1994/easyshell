package cn.oyzh.easyshell.util.sqlite;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.data.sqlite.dto.SQLiteDataExportTable;
import cn.oyzh.easyshell.db.data.ShellDBDataViewFactory;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.sqlite.function.SQLiteFunction;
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
        ShellDBDataViewFactory.exportData(client, null, tableName, exportMode, exportTable);
    }

    public static void importData(ShellSqliteClient client) {
        ShellDBDataViewFactory.importData(client, null);
    }

    public static void dumpData(ShellSqliteClient client, String tableName) {
        dumpData(client, tableName, StringUtil.isBlank(tableName) ? 0 : 2, 0);
    }

    public static void dumpData(ShellSqliteClient client, String tableName, int dumpType, int dataType) {
        ShellDBDataViewFactory.dumpData(client, null, tableName, dumpType, dataType);
    }

    public static void runSqlFile(ShellSqliteClient client) {
        ShellDBDataViewFactory.runFile(client, null);
    }

    public static void transportData(ShellConnect connect) {
        ShellDBDataViewFactory.transportData(connect, null);
    }

}
