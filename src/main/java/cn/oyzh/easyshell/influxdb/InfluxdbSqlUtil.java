package cn.oyzh.easyshell.influxdb;

import cn.oyzh.common.util.StringUtil;

/**
 * InfluxDB SQL 文本规整工具。
 *
 * @author oyzh
 * @since 2027-01-02
 */
public final class InfluxdbSqlUtil {

    private InfluxdbSqlUtil() {
    }

    /**
     * 规整待执行的 InfluxDB SQL 语句（去除首尾空白并补齐语句分隔）。
     *
     * @param sql SQL 语句
     * @return 规整后的 SQL
     */
    public static String normalizeStatement(String sql) {
        if (StringUtil.isBlank(sql)) {
            return sql;
        }
        String value = sql.trim();
        if (!value.endsWith(";")) {
            value += ";";
        }
        return value;
    }
}
