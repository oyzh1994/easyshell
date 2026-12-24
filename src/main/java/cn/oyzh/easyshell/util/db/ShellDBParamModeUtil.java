package cn.oyzh.easyshell.util.db;

import cn.oyzh.fx.db.DBDialect;

import java.util.ArrayList;
import java.util.List;

/**
 * 数据库存储例程参数模式工具。
 *
 * @author oyzh
 * @since 2026-12-09
 */
public class ShellDBParamModeUtil {

    private ShellDBParamModeUtil() {
    }

    /**
     * 按方言构造参数模式选项。
     *
     * @param dialect   数据库方言
     * @param inputOnly 是否仅支持输入参数（函数）
     * @return 模式选项
     */
    public static List<String> items(DBDialect dialect, boolean inputOnly) {
        List<String> items = new ArrayList<>();
        items.add("IN");
        if (inputOnly) {
            return items;
        }
        if (dialect == null) {
            items.add("OUT");
            items.add("IN/OUT");
            return items;
        }
        switch (dialect) {
            // MySQL/GreatSQL/OceanBase 函数仅 IN（由 inputOnly 控制），存储过程可使用 OUT/INOUT；
            // MariaDB 10.8+ 函数也支持 IN/OUT/INOUT。
            case MYSQL, MARIADB, GREATSQL, OCEANBASE -> {
                items.add("OUT");
                items.add("INOUT");
            }
            // PostgreSQL 函数与过程均支持 IN/OUT/INOUT
            case POSTGRESQL -> {
                items.add("OUT");
                items.add("INOUT");
            }
            case OPENGAUSS -> {
                items.add("OUT");
                items.add("INOUT");
            }
            // SQL Server 过程支持 IN/OUT，函数只支持 IN（由 inputOnly 控制）
            case SQLSERVER -> items.add("OUT");
            // 达梦/DB2/Oracle：IN/OUT/IN OUT（函数与过程均支持）
            default -> {
                items.add("OUT");
                items.add("IN/OUT");
            }
        }
        return items;
    }
}
