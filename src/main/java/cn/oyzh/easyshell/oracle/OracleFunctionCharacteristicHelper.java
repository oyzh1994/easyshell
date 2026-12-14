package cn.oyzh.easyshell.oracle;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.oracle.object.OracleFunction;
import cn.oyzh.easyshell.oracle.object.OracleRoutineParam;
import cn.oyzh.fx.db.routine.DBRoutineParam;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Oracle 函数高级特征兼容性归一化。
 * <p>
 * Oracle 11g/23c 真库验证结论：
 * <ul>
 *     <li>{@code PIPELINED} 要求集合返回类型，标量返回会报 PLS-00630；</li>
 *     <li>{@code RESULT_CACHE} 不允许用于管道表函数，会报 PLS-00999；</li>
 *     <li>{@code RESULT_CACHE} 不允许用于含 {@code OUT}/{@code IN OUT} 参数的子程序，会报 PLS-00999；</li>
 *     <li>{@code AGGREGATE} 不是普通函数的可选特征，生成器本就不输出，统一从特征串剔除避免回读误判。</li>
 * </ul>
 * 保存时按数据库元数据归一化；生成器只做离线兜底，保证预览也不会输出必然失败的组合。
 *
 * @author oyzh
 * @since 2026-12-14
 */
public final class OracleFunctionCharacteristicHelper {

    private static final String PIPELINED = "PIPELINED";

    private static final String RESULT_CACHE = "RESULT_CACHE";

    private static final String AGGREGATE = "AGGREGATE";

    /**
     * 已知标量返回类型。仅用于无连接的 SQL 预览兜底；未知类型按可能是集合类型保留，
     * 真库保存时由 {@code ALL_COLL_TYPES} 精确判定。
     */
    private static final List<String> SCALAR_TYPES = List.of(
            "NUMBER", "NUMERIC", "DECIMAL", "INTEGER", "INT", "SMALLINT", "FLOAT",
            "DOUBLE PRECISION", "REAL", "BINARY_FLOAT", "BINARY_DOUBLE",
            "VARCHAR2", "VARCHAR", "NVARCHAR2", "CHAR", "NCHAR", "CLOB", "NCLOB",
            "BLOB", "BFILE", "RAW", "LONG RAW", "DATE", "BOOLEAN", "XMLTYPE",
            "TIMESTAMP", "TIMESTAMP WITH TIME ZONE", "TIMESTAMP WITH LOCAL TIME ZONE",
            "INTERVAL YEAR TO MONTH", "INTERVAL DAY TO SECOND");

    private OracleFunctionCharacteristicHelper() {
    }

    /**
     * 保存前按真库元数据归一化函数特征（直接修改函数对象）。
     *
     * @param function 函数对象
     * @param connection 数据库连接
     * @param schema     模式
     */
    public static void normalizeForSave(OracleFunction function, Connection connection, String schema) {
        if (function == null) {
            return;
        }
        List<String> tokens = tokens(function.getCharacteristic());
        boolean pipelined = tokens.contains(PIPELINED);
        boolean resultCache = keepResultCache(function, tokens.contains(RESULT_CACHE));
        if (pipelined && !isCollectionReturnType(connection, schema, function.getReturnType())) {
            pipelined = false;
        }
        apply(function, tokens, pipelined, resultCache);
    }

    /**
     * SQL 生成器离线兜底：只对确定非法的组合做裁剪，未知返回类型保留 PIPELINED 交给真库校验。
     *
     * @param function 函数对象
     * @return 归一化后的特征串，可能为 null
     */
    public static String normalizeForGenerator(OracleFunction function) {
        if (function == null) {
            return null;
        }
        List<String> tokens = tokens(function.getCharacteristic());
        boolean pipelined = tokens.contains(PIPELINED) && !isDefinitelyScalarReturnType(function.getReturnType());
        boolean resultCache = keepResultCache(function, tokens.contains(RESULT_CACHE));
        return normalized(tokens, pipelined, resultCache);
    }

    /**
     * 把归一化结果写回函数对象。
     */
    private static void apply(OracleFunction function, List<String> tokens, boolean pipelined, boolean resultCache) {
        String characteristic = normalized(tokens, pipelined, resultCache);
        function.setCharacteristic(StringUtil.isBlank(characteristic) ? null : characteristic);
    }

    /**
     * 计算归一化特征串，保留原有合法特征顺序，PIPELINED/RESULT_CACHE 追加在末尾（生成器有自己的固定顺序）。
     */
    private static String normalized(List<String> tokens, boolean pipelined, boolean resultCache) {
        List<String> result = new ArrayList<>();
        for (String token : tokens) {
            if (AGGREGATE.equals(token) || PIPELINED.equals(token) || RESULT_CACHE.equals(token)) {
                continue;
            }
            result.add(token);
        }
        if (pipelined) {
            result.add(PIPELINED);
        } else if (resultCache) {
            result.add(RESULT_CACHE);
        }
        return result.isEmpty() ? null : String.join(",", result);
    }

    /**
     * RESULT_CACHE 与 OUT/IN OUT 参数不兼容；归一化时在两者都请求的情况下剔除 RESULT_CACHE。
     */
    private static boolean keepResultCache(OracleFunction function, boolean resultCache) {
        if (!resultCache || function.getParams() == null) {
            return resultCache;
        }
        for (DBRoutineParam param : function.getParams()) {
            if (param == null || param.isDeleted()) {
                continue;
            }
            String mode = param.getMode();
            if (mode != null && mode.toUpperCase(Locale.ROOT).contains("OUT")) {
                return false;
            }
        }
        return true;
    }

    /**
     * 真库判定返回类型是否为 Oracle 集合类型（TABLE OF / VARRAY）。
     */
    private static boolean isCollectionReturnType(Connection connection, String schema, String returnType) {
        if (StringUtil.isBlank(returnType) || connection == null) {
            return false;
        }
        String[] ownerAndName = parseTypeName(returnType, schema);
        String sql = """
                SELECT 1
                FROM ALL_COLL_TYPES
                WHERE OWNER = ?
                AND TYPE_NAME = ?
                AND ROWNUM = 1
                """;
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, ownerAndName[0]);
            statement.setString(2, ownerAndName[1]);
            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next();
            }
        } catch (Exception ignored) {
            // 元数据不可用时保持保守：不把未知类型当集合类型，避免保存必然失败的 DDL
            return false;
        }
    }

    /**
     * 解析可能带模式前缀、引号和精度定义的返回类型。
     */
    private static String[] parseTypeName(String returnType, String schema) {
        String type = returnType.trim().replace("\"", "").toUpperCase(Locale.ROOT);
        int bracket = type.indexOf('(');
        if (bracket > 0) {
            type = type.substring(0, bracket).trim();
        }
        int dot = type.lastIndexOf('.');
        if (dot > 0) {
            return new String[]{type.substring(0, dot).trim(), type.substring(dot + 1).trim()};
        }
        return new String[]{schema == null ? null : schema.toUpperCase(Locale.ROOT), type};
    }

    /**
     * 离线兜底：仅对确定的标量类型剔除 PIPELINED。
     */
    private static boolean isDefinitelyScalarReturnType(String returnType) {
        if (StringUtil.isBlank(returnType)) {
            return false;
        }
        String type = returnType.trim().replace("\"", "").toUpperCase(Locale.ROOT);
        int bracket = type.indexOf('(');
        if (bracket > 0) {
            type = type.substring(0, bracket).trim();
        }
        type = type.replaceAll("\\s+", " ");
        return SCALAR_TYPES.contains(type);
    }

    /**
     * 逗号/空白分隔并大写，过滤空串。
     */
    private static List<String> tokens(String characteristic) {
        List<String> result = new ArrayList<>();
        if (StringUtil.isBlank(characteristic)) {
            return result;
        }
        for (String token : characteristic.split("[,\\s]+")) {
            if (!token.isEmpty()) {
                result.add(token.toUpperCase(Locale.ROOT));
            }
        }
        return result;
    }
}
