package cn.oyzh.easyshell.data.h2;

import cn.oyzh.easyshell.h2.object.H2Column;
import cn.oyzh.easyshell.util.h2.ShellH2DataUtil;

import java.util.List;
import java.util.Map;

/**
 * H2 数据导入转换工具。
 *
 * @since 2026-11-29
 *
 * @author oyzh
 */
public final class H2DataImportHelper {

    /**
     * 构造H2DataImportHelper实例
     */
    private H2DataImportHelper() {
    }

    /**
     * 转换为插入SQL
     *
     * @param tableName 表名称
     * @param columns 参数
     * @param records 参数
     * @return 结果字符串
     */
    public static List<String> toInsertSql(String tableName, List<H2Column> columns,
                                           List<Map<String, Object>> records) {
        return ShellH2DataUtil.toInsertSql(tableName, columns, records);
    }
}
