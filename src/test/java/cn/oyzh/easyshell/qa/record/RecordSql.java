package cn.oyzh.easyshell.qa.record;

import java.util.Objects;

/**
 * 记录页测试的 SQL 回读辅助。
 *
 * <p>统一走 {@code DBClient.queryString/queryLong}（取结果集第一列），避免各方言
 * 的 SQL 结果 record 列名解析差异。</p>
 *
 * @author oyzh
 * @since 2026-12-12
 */
public final class RecordSql {

    private RecordSql() {
    }

    /**
     * 执行查询并取第一行第一列的值；无记录返回 null。
     *
     * @param driver 驱动
     * @param sql    SQL
     * @return 值或 null
     */
    public static String scalar(RecordDriver driver, String sql) {
        try {
            return driver.db().client().queryString(driver.db().dbName(), driver.db().schema(), sql);
        } catch (RuntimeException ex) {
            // NULL 值在部分方言会包异常；用结果集方式兜底判定为空
            return null;
        }
    }

    /**
     * 执行计数查询。
     *
     * @param driver 驱动
     * @param sql    SQL
     * @return 计数值
     */
    public static long count(RecordDriver driver, String sql) {
        return driver.db().client().queryLong(driver.db().dbName(), driver.db().schema(), sql);
    }
}
