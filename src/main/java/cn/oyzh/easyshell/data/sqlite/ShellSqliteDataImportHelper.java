package cn.oyzh.easyshell.data.sqlite;

import cn.oyzh.easyshell.sqlite.object.SQLiteColumn;
import cn.oyzh.easyshell.util.sqlite.ShellSqliteDataUtil;

import java.util.List;
import java.util.Map;

/**
 * SQLite 数据导入转换工具。
 *
 * @since 2026-11-03
 *
 * @author oyzh
 */
public final class ShellSqliteDataImportHelper {

    /**
     * 构造SQLiteDataImportHelper实例
     */
    private ShellSqliteDataImportHelper() {
    }

    /**
     * 转换为插入SQL
     *
     * @param tableName 表名称
     * @param columns 参数
     * @param records 参数
     * @return 结果字符串
     */
    public static List<String> toInsertSql(String tableName, List<SQLiteColumn> columns,
                                           List<Map<String, Object>> records) {
        return ShellSqliteDataUtil.toInsertSql(tableName, columns, records);
    }
}
