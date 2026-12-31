package cn.oyzh.easyshell.derby.generator.routine;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.derby.generator.DerbyGeneratorUtil;
import cn.oyzh.easyshell.derby.object.DerbyRoutine;
import cn.oyzh.easyshell.derby.object.DerbyRoutineParam;
import cn.oyzh.fx.db.routine.DBRoutineParam;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Derby 例程 SQL 支撑工具。
 *
 * <p>Derby 的函数/过程必须绑定到服务端 classpath 上的 Java 方法，语法为：
 * {@code CREATE FUNCTION/PROCEDURE schema.name(...) [RETURNS type] LANGUAGE JAVA PARAMETER STYLE JAVA
 * [DETERMINISTIC] EXTERNAL NAME 'pkg.Class.method'}。Derby 不支持 ALTER，修改等价于先删后建。</p>
 *
 * @author oyzh
 * @since 2026-12-14
 */
public final class DerbyRoutineSqlGenerator {

    /**
     * 构造DerbyRoutineSqlGenerator实例
     */
    private DerbyRoutineSqlGenerator() {
    }

    /**
     * 生成 CREATE FUNCTION/PROCEDURE 语句（不含结束分号）。
     *
     * @param routine 例程
     * @return SQL
     */
    public static String create(DerbyRoutine routine) {
        DerbyGeneratorUtil.requireName(routine == null ? null : routine.getName());
        boolean function = routine.isFunction();
        String externalName = externalName(routine);
        if (StringUtil.isBlank(externalName)) {
            throw new IllegalArgumentException("Derby routine external Java method is required");
        }
        StringBuilder sql = new StringBuilder(function ? "CREATE FUNCTION " : "CREATE PROCEDURE ")
                .append(DerbyGeneratorUtil.qualified(routine.getSchema(), routine.getName()))
                .append(" (");
        List<DBRoutineParam> params = routine.getParams();
        List<String> definitions = new ArrayList<>();
        if (params != null) {
            List<DBRoutineParam> sorted = new ArrayList<>(params);
            sorted.sort(Comparator.comparingInt(param -> param.getPosition() == null ? 0 : param.getPosition()));
            for (DBRoutineParam param : sorted) {
                if (param == null || param.isDeleted() || StringUtil.isBlank(param.getName())) {
                    continue;
                }
                definitions.add(paramDefinition(param, function));
            }
        }
        sql.append(String.join(", ", definitions)).append(')');
        if (function) {
            String returnType = returnType(routine);
            if (StringUtil.isBlank(returnType)) {
                throw new IllegalArgumentException("Derby function return type is required");
            }
            sql.append(" RETURNS ").append(returnType);
        }
        sql.append(" LANGUAGE JAVA PARAMETER STYLE JAVA");
        String sqlDataAccess = normalizeSqlDataAccess(routine.getSqlDataAccess());
        if (StringUtil.isNotBlank(sqlDataAccess)) {
            sql.append(" ").append(sqlDataAccess);
        }
        if (routine.isDeterministic()) {
            sql.append(" DETERMINISTIC");
        }
        sql.append(" EXTERNAL NAME ").append(DerbyGeneratorUtil.literal(externalName));
        return sql.toString();
    }

    /**
     * 参数定义。
     *
     * @param param    参数
     * @param function 是否函数
     * @return 定义
     */
    private static String paramDefinition(DBRoutineParam param, boolean function) {
        StringBuilder sql = new StringBuilder();
        String mode = StringUtil.blankToDefault(param.getMode(), "IN").trim().toUpperCase(Locale.ROOT);
        if (function) {
            if (!"IN".equals(mode)) {
                throw new IllegalArgumentException("Derby function parameters support IN mode only");
            }
            // Derby 函数参数不接受显式 IN 关键字，只有过程参数支持 IN/OUT/INOUT
        } else {
            if (!"IN".equals(mode) && !"OUT".equals(mode) && !"INOUT".equals(mode) && !"IN OUT".equals(mode)) {
                mode = "IN";
            }
            sql.append(mode.replace("IN OUT", "INOUT")).append(' ');
        }
        sql.append(DerbyGeneratorUtil.quote(param.getName())).append(' ');
        String type = param.getTypeDefinition();
        if (StringUtil.isBlank(type)) {
            type = param.getType();
        }
        if (StringUtil.isBlank(type)) {
            throw new IllegalArgumentException("Derby routine parameter type is required: " + param.getName());
        }
        return sql.append(type.trim()).toString();
    }

    /**
     * 函数返回类型。
     *
     * @param routine 例程
     * @return 返回类型
     */
    private static String returnType(DerbyRoutine routine) {
        DBRoutineParam returnParam = routine.getReturnParam();
        if (returnParam != null && StringUtil.isNotBlank(returnParam.getTypeDefinition())) {
            return returnParam.getTypeDefinition();
        }
        return routine.getDataType();
    }

    /**
     * 外部 Java 方法名。
     * <p>Derby 不支持内联源码，必须显式提供 class.method 形式的外部方法，不能回退到定义文本。</p>
     *
     * @param routine 例程
     * @return 方法名
     */
    public static String externalName(DerbyRoutine routine) {
        if (routine == null || StringUtil.isBlank(routine.getExternalName())) {
            return null;
        }
        return routine.getExternalName().trim();
    }

    /**
     * 生成创建预览语句（CREATE ...;）。
     *
     * @param routine 例程
     * @return SQL
     */
    public static String createStatement(DerbyRoutine routine) {
        return create(routine) + ";";
    }

    /**
     * 生成删除语句（不含结束分号）。
     *
     * @param schema   模式
     * @param name     名称
     * @param function 是否函数
     * @return SQL
     */
    public static String drop(String schema, String name, boolean function) {
        DerbyGeneratorUtil.requireName(name);
        return "DROP " + (function ? "FUNCTION " : "PROCEDURE ")
                + DerbyGeneratorUtil.qualified(schema, name);
    }

    /**
     * 生成删除语句（兼容旧调用，默认按函数处理）。
     *
     * @param schema 模式
     * @param name   名称
     * @return SQL
     */
    public static String drop(String schema, String name) {
        return drop(schema, name, true);
    }

    /**
     * 生成修改语句（DROP + CREATE）。
     *
     * @param routine 例程
     * @return SQL列表
     */
    public static List<String> alert(DerbyRoutine routine) {
        if (routine == null) {
            throw new IllegalArgumentException("Derby routine is required");
        }
        DerbyGeneratorUtil.requireName(routine.getName());
        return List.of(drop(routine.getSchema(), routine.getName(), routine.isFunction()) + ";",
                create(routine) + ";");
    }

    /**
     * 解析 SYS.SYSALIASES.ALIASINFO 中的参数列表。
     *
     * @param aliasInfo ALIASINFO 文本
     * @param function  是否函数
     * @return 参数列表
     */
    public static List<DBRoutineParam> parseParams(String aliasInfo, boolean function) {
        List<DBRoutineParam> params = new ArrayList<>();
        if (StringUtil.isBlank(aliasInfo)) {
            return params;
        }
        int left = aliasInfo.indexOf('(');
        if (left < 0) {
            return params;
        }
        int depth = 0;
        int right = -1;
        for (int i = left; i < aliasInfo.length(); i++) {
            char c = aliasInfo.charAt(i);
            if (c == '(') {
                depth++;
            } else if (c == ')') {
                depth--;
                if (depth == 0) {
                    right = i;
                    break;
                }
            }
        }
        if (right < 0) {
            return params;
        }
        String content = aliasInfo.substring(left + 1, right).trim();
        if (content.isEmpty()) {
            return params;
        }
        int position = 1;
        for (String item : splitTopLevel(content)) {
            String definition = item.trim();
            if (definition.isEmpty()) {
                continue;
            }
            String mode = "IN";
            String lower = definition.toUpperCase(Locale.ROOT);
            if (lower.startsWith("INOUT ")) {
                mode = "INOUT";
                definition = definition.substring("INOUT".length()).trim();
            } else if (lower.startsWith("OUT ")) {
                mode = "OUT";
                definition = definition.substring("OUT".length()).trim();
            } else if (lower.startsWith("IN ")) {
                mode = "IN";
                definition = definition.substring("IN".length()).trim();
            }
            String name = definition;
            String type = definition;
            if (definition.startsWith("\"")) {
                int end = definition.indexOf('"', 1);
                while (end >= 0 && end + 1 < definition.length() && definition.charAt(end + 1) == '"') {
                    end = definition.indexOf('"', end + 2);
                }
                if (end > 0) {
                    name = definition.substring(1, end).replace("\"\"", "\"");
                    type = definition.substring(end + 1).trim();
                }
            } else {
                int space = definition.indexOf(' ');
                if (space > 0) {
                    name = definition.substring(0, space).trim();
                    type = definition.substring(space + 1).trim();
                }
            }
            DerbyRoutineParam param = new DerbyRoutineParam();
            param.setName(DerbyGeneratorUtil.unquote(name.trim()));
            param.setMode(function ? "IN" : mode);
            param.setPosition(position++);
            param.setFunctionParam(function);
            applyParamType(param, type.trim());
            params.add(param);
        }
        return params;
    }

    /**
     * 解析返回类型。
     *
     * @param aliasInfo ALIASINFO 文本
     * @return 返回类型
     */
    public static String parseReturnType(String aliasInfo) {
        if (StringUtil.isBlank(aliasInfo)) {
            return null;
        }
        Matcher matcher = Pattern.compile("(?i)\\bRETURNS\\s+(.+?)\\s+LANGUAGE\\b").matcher(aliasInfo);
        if (matcher.find()) {
            return matcher.group(1).trim();
        }
        return null;
    }

    /**
     * 解析 Java 方法名（ALIASINFO 前缀）。
     *
     * @param aliasInfo ALIASINFO 文本
     * @return 方法名
     */
    public static String parseMethodName(String aliasInfo) {
        if (StringUtil.isBlank(aliasInfo)) {
            return null;
        }
        int left = aliasInfo.indexOf('(');
        if (left <= 0) {
            return null;
        }
        return DerbyGeneratorUtil.unquote(aliasInfo.substring(0, left).trim());
    }

    /**
     * 规范化 SQL 数据访问级别。
     *
     * @param sqlDataAccess 数据访问级别
     * @return 规范化值，未知或为空返回 null
     */
    public static String normalizeSqlDataAccess(String sqlDataAccess) {
        if (StringUtil.isBlank(sqlDataAccess)) {
            return null;
        }
        String value = sqlDataAccess.trim().replaceAll("\\s+", " ").toUpperCase(Locale.ROOT);
        return switch (value) {
            case "NO SQL", "CONTAINS SQL", "READS SQL DATA", "MODIFIES SQL DATA" -> value;
            default -> null;
        };
    }

    /**
     * 解析 SQL 数据访问级别。
     *
     * @param aliasInfo ALIASINFO 文本
     * @return 数据访问级别
     */
    public static String parseSqlDataAccess(String aliasInfo) {
        if (StringUtil.isBlank(aliasInfo)) {
            return null;
        }
        String upper = aliasInfo.toUpperCase(Locale.ROOT);
        if (upper.contains("NO SQL")) {
            return "NO SQL";
        }
        if (upper.contains("READS SQL DATA")) {
            return "READS SQL DATA";
        }
        if (upper.contains("CONTAINS SQL")) {
            return "CONTAINS SQL";
        }
        if (upper.contains("MODIFIES SQL DATA")) {
            return "MODIFIES SQL DATA";
        }
        return null;
    }

    /**
     * 解析是否 DETERMINISTIC。
     *
     * @param aliasInfo ALIASINFO 文本
     * @return 是否确定
     */
    public static boolean parseDeterministic(String aliasInfo) {
        if (StringUtil.isBlank(aliasInfo)) {
            return false;
        }
        String upper = aliasInfo.toUpperCase(Locale.ROOT);
        return upper.contains("DETERMINISTIC") && !upper.contains("NOT DETERMINISTIC");
    }

    /**
     * 填充参数类型、长度、小数位。
     *
     * @param param 参数
     * @param type  类型文本
     */
    private static void applyParamType(DerbyRoutineParam param, String type) {
        if (StringUtil.isBlank(type)) {
            return;
        }
        String base = type.trim();
        int left = base.indexOf('(');
        int right = base.lastIndexOf(')');
        if (left > 0 && right > left) {
            String args = base.substring(left + 1, right).trim();
            base = base.substring(0, left).trim();
            String[] parts = args.split(",");
            try {
                param.setSize(Integer.parseInt(parts[0].trim()));
            } catch (NumberFormatException ignore) {
            }
            if (parts.length > 1) {
                try {
                    param.setDigits(Integer.parseInt(parts[1].trim()));
                } catch (NumberFormatException ignore) {
                }
            }
        }
        param.setType(base.toUpperCase(Locale.ROOT));
    }

    /**
     * 按顶层逗号拆分参数。
     *
     * @param value 文本
     * @return 列表
     */
    private static List<String> splitTopLevel(String value) {
        List<String> result = new ArrayList<>();
        int depth = 0;
        int start = 0;
        boolean quote = false;
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            if (c == '"') {
                quote = !quote;
            } else if (!quote && c == '(') {
                depth++;
            } else if (!quote && c == ')') {
                depth--;
            } else if (!quote && c == ',' && depth == 0) {
                result.add(value.substring(start, i));
                start = i + 1;
            }
        }
        result.add(value.substring(start));
        return result;
    }
}
