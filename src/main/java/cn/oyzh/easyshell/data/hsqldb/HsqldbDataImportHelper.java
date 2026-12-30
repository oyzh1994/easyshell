package cn.oyzh.easyshell.data.hsqldb;

import cn.oyzh.easyshell.hsqldb.object.HsqldbColumn;
import cn.oyzh.easyshell.util.hsqldb.ShellHsqldbDataUtil;

import java.util.List;
import java.util.Map;

/**
 * Hsqldb 数据导入转换工具。
 *
 * @since 2026-12-31
 *
 * @author oyzh
 */
public final class HsqldbDataImportHelper {

    /**
     * 构造HsqldbDataImportHelper实例
     */
    private HsqldbDataImportHelper() {
    }

    /**
     * 转换为插入SQL
     *
     * @param tableName 表名称
     * @param columns 参数
     * @param records 参数
     * @return 结果字符串
     */
    public static List<String> toInsertSql(String tableName, List<HsqldbColumn> columns,
                                           List<Map<String, Object>> records) {
        return ShellHsqldbDataUtil.toInsertSql(tableName, columns, records);
    }
}
