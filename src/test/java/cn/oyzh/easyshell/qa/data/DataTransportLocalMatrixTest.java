package cn.oyzh.easyshell.qa.data;

import cn.oyzh.easyshell.db.data.adapter.ShellDataAdapter;
import cn.oyzh.easyshell.db.data.adapter.ShellDataAdapters;
import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.easyshell.qa.driver.DbDriver;
import cn.oyzh.easyshell.qa.driver.H2Driver;
import cn.oyzh.easyshell.qa.driver.HsqldbDriver;
import cn.oyzh.easyshell.qa.driver.HsqldbDriver;
import cn.oyzh.easyshell.qa.driver.SqliteDriver;
import org.junit.Test;

import java.util.UUID;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;

/**
 * 数据传输极端矩阵（本地 H2 / SQLite）。
 *
 * <p>H2 在真实文件库的两个 schema 之间传输；SQLite 在两个真实文件库之间传输。
 * 全部经 UI 使用的适配器入口，目标值逐列回读。</p>
 *
 * @author oyzh
 * @since 2026-12-13
 */
public class DataTransportLocalMatrixTest {

    @Test
    public void h2Transport() throws Throwable {
        CoverageMatrix matrix = new CoverageMatrix();
        H2Driver driver = new H2Driver();
        try {
            driver.open();
            String suffix = suffix();
            String targetSchema = "QA_TR_" + suffix;
            driver.client().executeSqlSimple(null, null, "CREATE SCHEMA " + targetSchema);
            ShellDataAdapter adapter = ShellDataAdapters.of(driver.client());
            assertNotNull("data adapter is required", adapter);
            DataTransportSupport.Lane lane = new DataTransportSupport.Lane("h2", driver,
                    driver.client(), driver.client(), null, null,
                    "PUBLIC", targetSchema, "PUBLIC", targetSchema, false);
            DataTransportSupport.runMatrix(lane, adapter, matrix, suffix, 240);
        } finally {
            System.out.println(matrix.render());
            assertFalse(matrix.failureSummary(), matrix.hasFailure());
            driver.close();
        }
    }

    @Test
    public void hsqldbTransport() throws Throwable {
        CoverageMatrix matrix = new CoverageMatrix();
        HsqldbDriver driver = new HsqldbDriver();
        try {
            driver.open();
            String suffix = suffix();
            String targetSchema = "QA_TR_" + suffix;
            driver.client().executeSqlSimple(null, null, "CREATE SCHEMA " + targetSchema);
            ShellDataAdapter adapter = ShellDataAdapters.of(driver.client());
            assertNotNull("data adapter is required", adapter);
            DataTransportSupport.Lane lane = new DataTransportSupport.Lane("hsqldb", driver,
                    driver.client(), driver.client(), null, null,
                    "PUBLIC", targetSchema, "PUBLIC", targetSchema, false);
            DataTransportSupport.runMatrix(lane, adapter, matrix, suffix, 240);
        } finally {
            System.out.println(matrix.render());
            assertFalse(matrix.failureSummary(), matrix.hasFailure());
            driver.close();
        }
    }

    @Test
    public void sqliteTransport() throws Throwable {
        CoverageMatrix matrix = new CoverageMatrix();
        SqliteDriver driver = new SqliteDriver();
        SqliteDriver target = new SqliteDriver();
        try (AutoCloseable provider = SqliteDriver.useTestProvider()) {
            driver.open();
            // 目标库同样经 SqliteDriver 打开，确保连接钉住隔离 registry 的 provider id
            target.open();
            String suffix = suffix();
            ShellDataAdapter adapter = ShellDataAdapters.of(driver.client());
            assertNotNull("data adapter is required", adapter);
            DataTransportSupport.Lane lane = new DataTransportSupport.Lane("sqlite", driver,
                    driver.client(), target.client(), "main", "main", null, null,
                    "main", "main", false);
            DataTransportSupport.runMatrix(lane, adapter, matrix, suffix, 240);
        } finally {
            System.out.println(matrix.render());
            assertFalse(matrix.failureSummary(), matrix.hasFailure());
            target.close();
            driver.close();
        }
    }

    private static String suffix() {
        return UUID.randomUUID().toString().replace("-", "").substring(0, 6).toUpperCase();
    }
}
