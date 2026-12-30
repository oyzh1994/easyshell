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

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;

/**
 * 数据导入 / 导出极端矩阵（本地文件库 H2 / SQLite）。
 *
 * <p>从 UI 使用的 {@link ShellDataAdapter} 入口执行导出和导入，断言全部落在真实库回读值上。
 * 每个支持格式都参与导出；每个可导入格式都执行真实往返。</p>
 *
 * @author oyzh
 * @since 2026-12-12
 */
public class DataImportExportLocalMatrixTest {

    @Test
    public void h2ImportExport() throws Throwable {
        runLane("h2", "PUBLIC", "PUBLIC", new H2Driver(), false, 1000);
    }

    @Test
    public void hsqldbImportExport() throws Throwable {
        runLane("hsqldb", "PUBLIC", "PUBLIC", new HsqldbDriver(), false, 1000);
    }

    @Test
    public void sqliteImportExport() throws Throwable {
        try (AutoCloseable provider = SqliteDriver.useTestProvider()) {
            runLane("sqlite", "main", null, new SqliteDriver(), false, 1000);
        }
    }

    private static void runLane(String id, String scope, String schema, DbDriver driver,
                                boolean escapeBackslash, int stressCount) throws Throwable {
        CoverageMatrix matrix = new CoverageMatrix();
        Path work = Files.createTempDirectory("easyshell-data-ie-" + id + "-");
        try {
            driver.open();
            ShellDataAdapter adapter = ShellDataAdapters.of(driver.client());
            assertNotNull("data adapter is required", adapter);
            String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 6).toUpperCase();
            DataImportExportSupport.runMatrix(driver, adapter, matrix, work, id, scope, schema,
                    suffix, escapeBackslash, stressCount);
        } finally {
            System.out.println(matrix.render());
            assertFalse(matrix.failureSummary(), matrix.hasFailure());
            driver.close();
            deleteQuietly(work);
        }
    }

    private static void deleteQuietly(Path root) {
        if (root == null || !Files.exists(root)) {
            return;
        }
        try (java.util.stream.Stream<Path> paths = Files.walk(root)) {
            paths.sorted(java.util.Comparator.reverseOrder()).forEach(path -> path.toFile().delete());
        } catch (Exception ignored) {
        }
    }
}
