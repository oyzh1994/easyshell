package cn.oyzh.easyshell.data.derby;

import cn.oyzh.easyshell.derby.object.DerbyColumn;
import cn.oyzh.easyshell.util.derby.ShellDerbyDataUtil;

import java.util.List;
import java.util.Map;

/**
 * Derby 数据导入转换工具。
 *
 * @since 2026-11-29
 *
 * @author oyzh
 */
public final class DerbyDataImportHelper {

    /**
     * 构造DerbyDataImportHelper实例
     */
    private DerbyDataImportHelper() {
    }

    /**
     * 转换为插入SQL
     *
     * @param tableName 表名称
     * @param columns 参数
     * @param records 参数
     * @return 结果字符串
     */
    public static List<String> toInsertSql(String tableName, List<DerbyColumn> columns,
                                           List<Map<String, Object>> records) {
        return ShellDerbyDataUtil.toInsertSql(tableName, columns, records);
    }
}
