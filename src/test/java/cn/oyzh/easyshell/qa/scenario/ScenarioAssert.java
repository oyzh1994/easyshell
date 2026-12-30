package cn.oyzh.easyshell.qa.scenario;

import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.easyshell.qa.driver.DbDriver;
import cn.oyzh.fx.db.check.DBCheck;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.foreignKey.DBForeignKey;
import cn.oyzh.fx.db.index.DBIndex;
import cn.oyzh.fx.db.query.DBQueryResult;
import cn.oyzh.fx.db.query.DBQueryResults;
import cn.oyzh.fx.db.record.DBRecord;
import cn.oyzh.fx.db.trigger.DBTrigger;

import java.util.List;
import java.util.Objects;

/**
 * 场景断言辅助：统一「断言 → 矩阵单元格」的记录方式。
 *
 * <p>每个断言点都通过 {@link #check} 包裹：成功记 PASS，失败记 FAIL 并抛出
 * {@link AssertionError}，能力不支持记 SKIP。这样矩阵始终反映真实执行情况，
 * 不会出现静默跳过。</p>
 *
 * @author oyzh
 * @since 2026-12-11
 */
public final class ScenarioAssert {

    private ScenarioAssert() {
    }

    /**
     * 允许场景步骤抛出受检异常（JDBC 协议层需要）。
     */
    @FunctionalInterface
    public interface ThrowingRunnable {
        void run() throws Throwable;
    }

    /**
     * 断言并记录到矩阵。
     */
    public static void check(DbDriver driver, CoverageMatrix matrix,
                             String scenario, String step, Runnable check) {
        check(driver.id(), matrix, scenario, step, check);
    }

    /**
     * 断言并记录到矩阵（无需 DbDriver 实例的协议层场景使用方言标识）。
     */
    public static void check(String driverId, CoverageMatrix matrix,
                             String scenario, String step, Runnable check) {
        runChecked(driverId, matrix, scenario, step, check::run);
    }

    /**
     * 断言并记录到矩阵，步骤允许抛出受检异常（JDBC 协议层）。
     */
    public static void checkThrows(String driverId, CoverageMatrix matrix,
                                   String scenario, String step, ThrowingRunnable check) {
        runChecked(driverId, matrix, scenario, step, check);
    }

    private static void runChecked(String driverId, CoverageMatrix matrix,
                                   String scenario, String step, ThrowingRunnable check) {
        int beforeIndex = matrix.cellCount();
        try {
            check.run();
            boolean skippedInRun = false;
            for (int i = beforeIndex; i < matrix.cellCount(); i++) {
                if (matrix.statusAt(i) == CoverageMatrix.Status.SKIP) {
                    skippedInRun = true;
                    break;
                }
            }
            if (!skippedInRun) {
                matrix.record(scenario, driverId, CoverageMatrix.Status.PASS, step);
            }
        } catch (AssertionError ex) {
            matrix.record(scenario, driverId, CoverageMatrix.Status.FAIL,
                    step + " -> " + ex.getMessage());
            throw ex;
        } catch (Exception ex) {
            matrix.record(scenario, driverId, CoverageMatrix.Status.FAIL,
                    step + " -> " + ex);
            throw new AssertionError(step + " 执行异常: " + ex, ex);
        } catch (Throwable ex) {
            matrix.record(scenario, driverId, CoverageMatrix.Status.FAIL,
                    step + " -> " + ex);
            throw new AssertionError(step + " 执行异常: " + ex, ex);
        }
    }

    /**
     * 记录一个跳过单元格。
     */
    public static void skip(DbDriver driver, CoverageMatrix matrix,
                            String scenario, String step, String reason) {
        skip(driver.id(), matrix, scenario, step, reason);
    }

    /**
     * 记录一个跳过单元格（无需 DbDriver 实例的协议层场景使用方言标识）。
     */
    public static void skip(String driverId, CoverageMatrix matrix,
                            String scenario, String step, String reason) {
        matrix.record(scenario, driverId, CoverageMatrix.Status.SKIP, step + " -> " + reason);
    }

    /**
     * 断言条件为真。
     */
    public static void isTrue(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    /**
     * 断言两值相等（字符串化比较，容忍数值类型差异）。
     */
    public static void equals(Object expected, Object actual, String message) {
        String a = expected == null ? null : Objects.toString(expected, null);
        String b = actual == null ? null : Objects.toString(actual, null);
        if (!Objects.equals(a, b)) {
            throw new AssertionError(message + "，期望=" + a + " 实际=" + b);
        }
    }

    /**
     * 在回读的列集合中按名查找。
     */
    public static DBColumn findColumn(List<? extends DBColumn> columns, String name) {
        for (DBColumn column : columns) {
            if (column.getName() != null && column.getName().equalsIgnoreCase(name)) {
                return column;
            }
        }
        return null;
    }

    /**
     * 在回读的索引集合中按名查找。
     */
    public static DBIndex findIndex(List<? extends DBIndex> items, String name) {
        for (DBIndex item : items) {
            if (item.getName() != null && item.getName().equalsIgnoreCase(name)) {
                return item;
            }
        }
        return null;
    }

    /**
     * 在回读的触发器集合中按名查找。
     */
    public static DBTrigger findTrigger(List<? extends DBTrigger> items, String name) {
        for (DBTrigger item : items) {
            if (item.getName() != null && item.getName().equalsIgnoreCase(name)) {
                return item;
            }
        }
        return null;
    }

    /**
     * 在回读的检查约束集合中按名查找。
     */
    public static DBCheck findCheck(List<? extends DBCheck> items, String name) {
        for (DBCheck item : items) {
            if (item.getName() != null && item.getName().equalsIgnoreCase(name)) {
                return item;
            }
        }
        return null;
    }

    /**
     * 在回读的外键集合中按名查找。
     */
    public static DBForeignKey findForeignKey(List<? extends DBForeignKey> items, String name) {
        for (DBForeignKey item : items) {
            if (item.getName() != null && item.getName().equalsIgnoreCase(name)) {
                return item;
            }
        }
        return null;
    }

    /**
     * 执行查询并取第一行指定列的值（通用 API，方言无关）。
     *
     * @param driver 驱动
     * @param sql    查询 SQL（需含目标列的别名 value）
     * @return 值，无结果返回 null
     */
    public static Object queryScalar(DbDriver driver, String sql) {
        DBQueryResults<? extends DBQueryResult> results =
                driver.client().executeSql(driver.dbName(), driver.schema(), sql);
        isTrue(results != null && results.isSuccess(),
                "查询失败: " + (results == null ? "null results" : results.getErrMsg()));
        List<? extends DBQueryResult> resultList = results.getResults();
        isTrue(resultList != null && !resultList.isEmpty(), "查询无结果: " + sql);
        List<? extends DBRecord> records = resultList.getFirst().getRecords();
        isTrue(records != null && !records.isEmpty(), "查询无记录: " + sql);
        DBRecord record = records.getFirst();
        for (String key : List.of("value", "VALUE", "v", "V")) {
            Object value = record.getValue(key);
            if (value != null) {
                return value;
            }
        }
        return record.getValue("value");
    }

    /**
     * 执行查询并取第一行指定列的字符串值。
     */
    public static String queryString(DbDriver driver, String sql) {
        Object value = queryScalar(driver, sql);
        return value == null ? null : Objects.toString(value, null);
    }

    /**
     * 执行查询并取第一行指定列的整数值。
     */
    public static long queryLong(DbDriver driver, String sql) {
        Object value = queryScalar(driver, sql);
        if (value instanceof Number number) {
            return number.longValue();
        }
        if (value == null) {
            throw new AssertionError("查询返回空值: " + sql);
        }
        return Long.parseLong(Objects.toString(value, "0"));
    }

    /**
     * 断言一条 SQL 执行失败（用于验证唯一索引、检查约束、外键约束生效）。
     *
     * @return 失败信息（用于进一步断言），成功执行则抛 AssertionError
     */
    public static String assertRejected(DbDriver driver, String sql) {
        DBQueryResults<? extends DBQueryResult> results = driver.executeResult(sql);
        boolean failed = results == null || !results.isSuccess();
        isTrue(failed, "期望 SQL 被拒绝但执行成功: " + sql);
        return results == null ? "" : String.valueOf(results.getErrMsg());
    }

    /**
     * 断言一条 SQL 执行成功。
     */
    public static void assertAccepted(DbDriver driver, String sql) {
        DBQueryResults<? extends DBQueryResult> results = driver.executeResult(sql);
        isTrue(results != null && results.isSuccess(),
                "期望 SQL 执行成功但失败: " + sql
                        + (results == null ? "" : " -> " + results.getErrMsg()));
    }
}
