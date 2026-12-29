package cn.oyzh.easyshell.util.jdbc;

import cn.oyzh.common.util.StringUtil;

import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * 通用 JDBC 例程（函数、过程）DDL 工具。
 * <p>
 * 优先使用数据库原生的例程 DDL 查询（如 MySQL 的 {@code SHOW CREATE}、
 * PostgreSQL 系的 {@code pg_get_functiondef}）；无法取得时，按标准 SQL
 * {@code INFORMATION_SCHEMA.ROUTINES/PARAMETERS} 与标准 JDBC
 * {@code DatabaseMetaData#getFunctionColumns/getProcedureColumns} 收集的信息合成
 * {@code CREATE FUNCTION/PROCEDURE} 语句。
 *
 * @author oyzh
 * @since 2026-12-19
 */
public final class ShellJdbcRoutineDdlUtil {

    /**
     * 完整的例程创建语句（如部分数据库的 ROUTINE_DEFINITION 直接返回 CREATE 全文）
     */
    private static final Pattern CREATE_ROUTINE_PATTERN = Pattern.compile(
            "(?is)^\\s*create\\s+(or\\s+replace\\s+)?(function|procedure|proc)\\b.*");

    /**
     * 例程参数
     *
     * @param mode 参数模式（IN/OUT/INOUT 等，可为空）
     * @param name 参数名称（可为空）
     * @param type 参数类型
     */
    public record RoutineParam(String mode, String name, String type) {
    }

    /**
     * 构造ShellJdbcRoutineDdlUtil实例
     */
    private ShellJdbcRoutineDdlUtil() {
    }

    /**
     * 判断产品是否属于 MySQL 系（支持 SHOW CREATE FUNCTION/PROCEDURE）
     *
     * @param product 产品名称（小写）
     * @return 是否 MySQL 系
     */
    public static boolean isMysqlLikeProduct(String product) {
        if (StringUtil.isBlank(product)) {
            return false;
        }
        return product.contains("mysql") || product.contains("mariadb")
                || product.contains("tidb") || product.contains("dolt") || product.contains("oceanbase")
                || product.contains("starrocks") || product.contains("doris")
                || product.contains("polardb");
    }

    /**
     * 判断产品是否属于 PostgreSQL 系（支持 pg_get_functiondef）
     *
     * @param product 产品名称（小写）
     * @return 是否 PostgreSQL 系
     */
    public static boolean isPostgresLikeProduct(String product) {
        if (StringUtil.isBlank(product)) {
            return false;
        }
        return product.contains("postgres") || product.contains("kingbase")
                || product.contains("opengauss") || product.contains("gauss")
                || product.contains("highgo") || product.contains("vastbase");
    }

    /**
     * 判断文本是否已经是完整的例程创建语句。
     *
     * @param text 文本
     * @return 是创建语句返回 true
     */
    public static boolean isCreateRoutineDdl(String text) {
        return StringUtil.isNotBlank(text) && CREATE_ROUTINE_PATTERN.matcher(text).matches();
    }

    /**
     * 规整完整的例程创建语句（去掉首尾空白）。
     *
     * @param text 文本
     * @return 规整后的创建语句
     */
    public static String normalizeCreateRoutineDdl(String text) {
        return text == null ? null : text.trim();
    }

    /**
     * 合成创建语句。
     *
     * @param product       数据库产品名称（小写，可为空）
     * @param qualifiedName 例程限定名称（已按数据库规则引用）
     * @param routineType   例程类型（FUNCTION/PROCEDURE）
     * @param params        参数列表
     * @param returnType    返回类型（函数使用）
     * @param body          例程体（ROUTINE_DEFINITION）
     * @param language      语言（EXTERNAL_LANGUAGE）
     * @param deterministic 确定性（IS_DETERMINISTIC：YES/NO）
     * @param dataAccess    SQL 数据访问特征（SQL_DATA_ACCESS）
     * @param securityType  安全性（SECURITY_TYPE：DEFINER/INVOKER）
     * @return 创建语句，无法构建时返回 null
     */
    public static String buildDdl(String product, String qualifiedName, String routineType,
                                  List<RoutineParam> params, String returnType, String body,
                                  String language, String deterministic, String dataAccess,
                                  String securityType) {
        if (StringUtil.isBlank(qualifiedName)) {
            return null;
        }
        String type = StringUtil.isBlank(routineType) ? "FUNCTION" : routineType.trim().toUpperCase(Locale.ROOT);
        boolean function = !"PROCEDURE".equals(type);
        String paramText = formatParams(params);
        String bodyText = normalizeBody(body);
        if (isMysqlLikeProduct(product)) {
            return buildMysqlDdl(qualifiedName, function, paramText, returnType, bodyText,
                    deterministic, dataAccess, securityType);
        }
        if (isPostgresLikeProduct(product)) {
            return buildPostgresDdl(qualifiedName, function, paramText, returnType, bodyText, language);
        }
        return buildStandardDdl(qualifiedName, function, paramText, returnType, bodyText, language);
    }

    /**
     * 格式化参数列表
     *
     * @param params 参数列表
     * @return 参数列表文本
     */
    private static String formatParams(List<RoutineParam> params) {
        if (params == null || params.isEmpty()) {
            return "";
        }
        StringBuilder builder = new StringBuilder();
        for (RoutineParam param : params) {
            if (param == null || StringUtil.isBlank(param.type())) {
                continue;
            }
            if (!builder.isEmpty()) {
                builder.append(", ");
            }
            if (StringUtil.isNotBlank(param.mode())) {
                builder.append(param.mode().trim().toUpperCase(Locale.ROOT)).append(' ');
            }
            if (StringUtil.isNotBlank(param.name())) {
                builder.append(param.name().trim()).append(' ');
            }
            builder.append(param.type().trim());
        }
        return builder.toString();
    }

    /**
     * 规整例程体文本
     *
     * @param body 例程体
     * @return 规整后的文本
     */
    private static String normalizeBody(String body) {
        if (StringUtil.isBlank(body)) {
            return "";
        }
        String text = body.trim();
        while (text.endsWith(";")) {
            text = text.substring(0, text.length() - 1).trim();
        }
        return text;
    }

    /**
     * 构建 MySQL 系创建语句（SHOW CREATE 不可用时兜底）
     *
     * @param qualifiedName 限定名称
     * @param function      是否函数
     * @param paramText     参数文本
     * @param returnType    返回类型
     * @param body          例程体
     * @param deterministic 确定性
     * @param dataAccess    数据访问特征
     * @param securityType  安全性
     * @return 创建语句
     */
    private static String buildMysqlDdl(String qualifiedName, boolean function, String paramText,
                                        String returnType, String body, String deterministic,
                                        String dataAccess, String securityType) {
        StringBuilder builder = new StringBuilder("CREATE ")
                .append(function ? "FUNCTION " : "PROCEDURE ")
                .append(qualifiedName).append('(').append(paramText).append(')');
        if (function && StringUtil.isNotBlank(returnType)) {
            builder.append(" RETURNS ").append(returnType.trim());
        }
        if (StringUtil.isNotBlank(deterministic)) {
            builder.append("\n    ").append("YES".equalsIgnoreCase(deterministic.trim())
                    ? "DETERMINISTIC" : "NOT DETERMINISTIC");
        }
        if (StringUtil.isNotBlank(dataAccess)) {
            builder.append("\n    ").append(dataAccess.trim().toUpperCase(Locale.ROOT));
        }
        if (StringUtil.isNotBlank(securityType)) {
            String security = securityType.trim().toUpperCase(Locale.ROOT);
            if ("DEFINER".equals(security) || "INVOKER".equals(security)) {
                builder.append("\n    SQL SECURITY ").append(security);
            }
        }
        if (StringUtil.isNotBlank(body)) {
            builder.append('\n').append(body);
        }
        return builder.toString();
    }

    /**
     * 构建 PostgreSQL 系创建语句（pg_get_functiondef 不可用时兜底）
     *
     * @param qualifiedName 限定名称
     * @param function      是否函数
     * @param paramText     参数文本
     * @param returnType    返回类型
     * @param body          例程体
     * @param language      语言
     * @return 创建语句
     */
    private static String buildPostgresDdl(String qualifiedName, boolean function, String paramText,
                                           String returnType, String body, String language) {
        StringBuilder builder = new StringBuilder("CREATE OR REPLACE ")
                .append(function ? "FUNCTION " : "PROCEDURE ")
                .append(qualifiedName).append('(').append(paramText).append(')');
        if (function && StringUtil.isNotBlank(returnType)) {
            builder.append("\nRETURNS ").append(returnType.trim());
        }
        String lang = StringUtil.isBlank(language) ? "sql" : language.trim();
        builder.append("\nLANGUAGE ").append(lang);
        if (StringUtil.isNotBlank(body)) {
            String tag = "$easyshell$";
            if (body.contains(tag)) {
                tag = "$es_routine$";
            }
            builder.append("\nAS ").append(tag).append('\n').append(body).append('\n').append(tag);
        }
        builder.append(';');
        return builder.toString();
    }

    /**
     * 构建标准/通用创建语句（标准 SQL 与标准 JDBC 元数据合成）
     *
     * @param qualifiedName 限定名称
     * @param function      是否函数
     * @param paramText     参数文本
     * @param returnType    返回类型
     * @param body          例程体
     * @param language      语言
     * @return 创建语句
     */
    private static String buildStandardDdl(String qualifiedName, boolean function, String paramText,
                                           String returnType, String body, String language) {
        StringBuilder builder = new StringBuilder("CREATE ")
                .append(function ? "FUNCTION " : "PROCEDURE ")
                .append(qualifiedName).append('(').append(paramText).append(')');
        if (function && StringUtil.isNotBlank(returnType)) {
            builder.append("\nRETURNS ").append(returnType.trim());
        }
        if (StringUtil.isNotBlank(language)) {
            builder.append("\nLANGUAGE ").append(language.trim());
        }
        if (StringUtil.isNotBlank(body)) {
            builder.append("\nAS\n").append(body);
        }
        builder.append(';');
        return builder.toString();
    }
}
