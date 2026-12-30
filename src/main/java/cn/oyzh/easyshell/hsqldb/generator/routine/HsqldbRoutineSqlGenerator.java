package cn.oyzh.easyshell.hsqldb.generator.routine;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.hsqldb.generator.HsqldbGeneratorUtil;
import cn.oyzh.easyshell.hsqldb.object.HsqldbRoutine;
import cn.oyzh.easyshell.hsqldb.object.HsqldbRoutineParam;
import cn.oyzh.fx.db.routine.DBRoutineParam;
import cn.oyzh.fx.db.util.DBUtil;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Hsqldb 例程 SQL 支撑工具。
 * <p>
 * HSQLDB 2.x 使用 SQL/PSM 例程（CREATE FUNCTION / CREATE PROCEDURE + BEGIN ATOMIC ... END），
 * 不支持 H2 的 Java ALIAS 源码/外部方法语义。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public final class HsqldbRoutineSqlGenerator {

    /**
     * 构造HsqldbRoutineSqlGenerator实例
     */
    private HsqldbRoutineSqlGenerator() {
    }

    /**
     * 生成 CREATE FUNCTION / CREATE PROCEDURE 语句（不含结束分号）。
     *
     * @param routine 例程
     * @return SQL
     */
    public static String create(HsqldbRoutine routine) {
        HsqldbGeneratorUtil.requireName(routine == null ? null : routine.getName());
        boolean function = !routine.isProcedure();
        StringBuilder sql = new StringBuilder("CREATE ")
                .append(function ? "FUNCTION " : "PROCEDURE ")
                .append(HsqldbGeneratorUtil.qualified(routine.getSchema(), routine.getName()))
                .append('(')
                .append(paramsSql(routine, function))
                .append(')');
        if (function) {
            DBRoutineParam returnParam = routine.getReturnParam();
            String returnType = returnParam instanceof HsqldbRoutineParam param
                    ? param.typeDefinition()
                    : (returnParam == null ? null : returnParam.getDefinition(false));
            if (StringUtil.isBlank(returnType)) {
                throw new IllegalArgumentException("Hsqldb function return type is required");
            }
            sql.append(" RETURNS ").append(returnType);
        }
        sql.append(" LANGUAGE SQL ")
                .append(routine.isDeterministic() ? "DETERMINISTIC " : "NOT DETERMINISTIC ")
                .append(dataAccess(routine))
                .append(' ')
                .append(bodySql(routine));
        return sql.toString();
    }

    /**
     * 生成创建预览语句（以分号结尾）。
     *
     * @param routine 例程
     * @return SQL
     */
    public static String createStatement(HsqldbRoutine routine) {
        return create(routine) + ";";
    }

    /**
     * 生成 DROP FUNCTION/PROCEDURE IF EXISTS 语句（不含结束分号）。
     *
     * @param schema 模式
     * @param name   名称
     * @param type   FUNCTION/PROCEDURE
     * @return SQL
     */
    public static String drop(String schema, String name, String type) {
        HsqldbGeneratorUtil.requireName(name);
        String kind = "PROCEDURE".equalsIgnoreCase(type) ? "PROCEDURE" : "FUNCTION";
        return "DROP " + kind + " IF EXISTS " + HsqldbGeneratorUtil.qualified(schema, name);
    }

    /**
     * 生成 DROP FUNCTION IF EXISTS 语句（不含结束分号）。
     *
     * @param schema 模式
     * @param name   名称
     * @return SQL
     */
    public static String drop(String schema, String name) {
        return drop(schema, name, "FUNCTION");
    }

    /**
     * 生成修改预览语句（DROP + CREATE）。
     *
     * @param routine 例程
     * @return SQL列表
     */
    public static List<String> alert(HsqldbRoutine routine) {
        if (routine == null) {
            throw new IllegalArgumentException("Hsqldb routine is required");
        }
        String name = routine.getName();
        HsqldbGeneratorUtil.requireName(name);
        String type = routine.isProcedure() ? "PROCEDURE" : "FUNCTION";
        return List.of(drop(routine.getSchema(), name, type) + ";",
                create(routine) + ";");
    }

    /**
     * 生成参数列表定义。
     *
     * @param routine  例程
     * @param function 是否函数
     * @return 参数定义片段
     */
    private static String paramsSql(HsqldbRoutine routine, boolean function) {
        List<DBRoutineParam> params = routine.getParams();
        if (CollectionUtil.isEmpty(params)) {
            return "";
        }
        List<String> definitions = new ArrayList<>();
        for (DBRoutineParam param : params) {
            if (param == null || param.isDeleted() || param.isReturnParam()) {
                continue;
            }
            if (function) {
                // HSQLDB 函数只支持 IN 参数
                if (param instanceof HsqldbRoutineParam hsqldbParam) {
                    definitions.add(hsqldbParam.getDefinition(false));
                } else {
                    definitions.add(DBUtil.wrap(param.getName(), routine.getDialect())
                            + " " + param.getType());
                }
            } else if (param instanceof HsqldbRoutineParam hsqldbParam) {
                definitions.add(hsqldbParam.getDefinition(true));
            } else {
                String mode = StringUtil.blankToDefault(param.getMode(), "IN").trim().toUpperCase(Locale.ROOT);
                if (mode.contains("IN") && mode.contains("OUT")) {
                    mode = "INOUT";
                }
                definitions.add(mode + " " + DBUtil.wrap(param.getName(), routine.getDialect())
                        + " " + param.getType());
            }
        }
        return String.join(", ", definitions);
    }

    /**
     * 生成 SQL 数据访问特征。
     *
     * @param routine 例程
     * @return 数据访问特征
     */
    public static String dataAccess(HsqldbRoutine routine) {
        String access = routine.getDataAccess();
        if (StringUtil.isNotBlank(access)) {
            return access.trim().replaceAll("\\s+", " ").toUpperCase(Locale.ROOT);
        }
        if (routine.isProcedure()) {
            return "MODIFIES SQL DATA";
        }
        String body = StringUtil.blankToDefault(routine.getDefinition(), "").toUpperCase(Locale.ROOT);
        if (body.matches("(?s).*\\b(INSERT|UPDATE|DELETE|MERGE|CALL)\\b.*")) {
            return "MODIFIES SQL DATA";
        }
        if (body.matches("(?s).*\\b(SELECT|FROM)\\b.*")) {
            return "READS SQL DATA";
        }
        return "CONTAINS SQL";
    }

    /**
     * 生成例程主体定义。
     *
     * @param routine 例程
     * @return 主体定义
     */
    public static String bodySql(HsqldbRoutine routine) {
        String body = StringUtil.blankToDefault(routine.getDefinition(), "").trim();
        if (StringUtil.isBlank(body)) {
            throw new IllegalArgumentException("Hsqldb routine body is required");
        }
        if (startsWithKeyword(body, "BEGIN")) {
            return stripTrailingSemicolon(body);
        }
        String trimmed = stripTrailingSemicolon(body);
        // HSQLDB 函数返回子查询等表达式时直接 RETURN 会报 unexpected token: SELECT，统一包入 BEGIN ATOMIC 块
        return "BEGIN ATOMIC " + trimmed + "; END";
    }

    /**
     * 从 ROUTINES.ROUTINE_DEFINITION 提取可编辑主体。
     *
     * @param definition 完整例程定义
     * @return 主体 SQL
     */
    public static String extractBody(String definition) {
        String sql = StringUtil.blankToDefault(definition, "").trim();
        if (StringUtil.isBlank(sql)) {
            return sql;
        }
        if (!startsWithKeyword(sql, "CREATE")) {
            return sql;
        }
        int begin = HsqldbGeneratorUtil.keywordIndex(sql, "BEGIN", 0);
        if (begin >= 0) {
            return sql.substring(begin).trim();
        }
        int returnIndex = HsqldbGeneratorUtil.keywordIndex(sql, "RETURN", 0);
        if (returnIndex >= 0) {
            return sql.substring(returnIndex).trim();
        }
        return sql;
    }

    private static boolean startsWithKeyword(String sql, String keyword) {
        if (sql == null || sql.length() < keyword.length()) {
            return false;
        }
        return sql.regionMatches(true, 0, keyword, 0, keyword.length())
                && (sql.length() == keyword.length()
                || !Character.isLetterOrDigit(sql.charAt(keyword.length())));
    }

    private static String stripTrailingSemicolon(String sql) {
        String value = sql.trim();
        while (value.endsWith(";")) {
            value = value.substring(0, value.length() - 1).trim();
        }
        return value;
    }
}
