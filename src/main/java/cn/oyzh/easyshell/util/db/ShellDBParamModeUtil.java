package cn.oyzh.easyshell.util.db;

import cn.oyzh.fx.db.DBDialect;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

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
     * 按方言和例程类型构造参数模式选项。
     *
     * @param dialect       数据库方言
     * @param functionParam 是否为函数参数
     * @param inputOnly     是否仅支持输入参数
     * @return 模式选项
     */
    public static List<String> items(DBDialect dialect, boolean functionParam, boolean inputOnly) {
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
            // MySQL/GreatSQL/OceanBase/PolarDB-X 函数仅 IN（由 inputOnly 控制），存储过程可使用 OUT/INOUT；
            // MariaDB 10.8+ 函数也支持 IN/OUT/INOUT。
            case MYSQL, MARIADB, GREATSQL, OCEANBASE, POLARDBX, DOLT -> {
                items.add("OUT");
                items.add("INOUT");
            }
            // PostgreSQL/Kingbase 函数支持 OUT；存储过程只允许 IN/INOUT。
            case POSTGRESQL, KINGBASE -> {
                if (functionParam) {
                    items.add("OUT");
                }
                items.add("INOUT");
            }
            // CockroachDB 函数和存储过程均支持 IN/OUT/INOUT
            case COCKROACHDB -> {
                items.add("OUT");
                items.add("INOUT");
            }
            case OPENGAUSS -> {
                items.add("OUT");
                items.add("INOUT");
            }
            // SQL Server 过程仅暴露 IN/OUT（OUT 对应 OUTPUT 参数），函数只支持 IN（由 inputOnly 控制）
            case SQLSERVER -> items.add("OUT");
            // HSQLDB 过程支持 IN/OUT/INOUT，函数只支持 IN（由 inputOnly 控制）
            case HSQLDB -> {
                items.add("OUT");
                items.add("INOUT");
            }
            // Firebird 过程支持 IN/OUT，函数只支持 IN（由 inputOnly 控制）
            case FIREBIRD -> items.add("OUT");
            case IRIS -> {
                if (!functionParam) {
                    items.add("OUT");
                    items.add("INOUT");
                }
            }
            // 达梦/DB2/Oracle：IN/OUT/IN OUT（函数与过程均支持）
            default -> {
                items.add("OUT");
                items.add("IN/OUT");
            }
        }
        return items;
    }

    /**
     * PostgreSQL/Kingbase 存储过程是否仅允许 INOUT 表达输出参数。
     *
     * @param dialect       数据库方言
     * @param functionParam 是否为函数参数
     * @return true 表示存储过程不支持独立 OUT 参数
     */
    public static boolean inOutOnlyProcedure(DBDialect dialect, boolean functionParam) {
        return !functionParam && (dialect == DBDialect.POSTGRESQL || dialect == DBDialect.KINGBASE);
    }

    /**
     * 规范化存储过程参数模式。
     * <p>
     * PostgreSQL/Kingbase 过程不支持独立 OUT 参数，数据库提示使用 INOUT；
     * 对历史界面状态或直接构造的参数做兼容转换，避免生成必然失败的 DDL。
     *
     * @param dialect 数据库方言
     * @param mode    原始模式
     * @return 可用于过程 DDL 的模式
     */
    public static String normalizeProcedureMode(DBDialect dialect, String mode) {
        if (mode == null || mode.isBlank()) {
            return mode;
        }
        String normalized = mode.trim().toUpperCase(Locale.ROOT).replace("IN OUT", "INOUT");
        if ((dialect == DBDialect.POSTGRESQL || dialect == DBDialect.KINGBASE)
                && "OUT".equals(normalized)) {
            return "INOUT";
        }
        // Firebird 过程仅支持 IN/OUT，不支持同时输入输出的 IN/OUT 复合语义；兼容旧输入归为输出参数
        if (dialect == DBDialect.FIREBIRD && "INOUT".equals(normalized)) {
            return "OUT";
        }
        return normalized;
    }
}
