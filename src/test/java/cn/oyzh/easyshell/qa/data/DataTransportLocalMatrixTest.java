package cn.oyzh.easyshell.qa.data;

import cn.oyzh.easyshell.db.data.adapter.ShellDataAdapter;
import cn.oyzh.easyshell.db.data.adapter.ShellDataAdapters;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.easyshell.qa.driver.DbDriver;
import cn.oyzh.easyshell.qa.driver.H2Driver;
import cn.oyzh.easyshell.qa.driver.SqliteDriver;
import cn.oyzh.easyshell.sqlite.ShellSqliteClient;
import org.junit.Test;

import java.nio.file.Files;
import java.nio.file.Path;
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
        ShellSqliteClient unused = null;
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
    public void sqliteTransport() throws Throwable {
        CoverageMatrix matrix = new CoverageMatrix();
        SqliteDriver driver = new SqliteDriver();
        ShellSqliteClient target = null;
        try (AutoCloseable provider = SqliteDriver.useTestProvider()) {
            driver.open();
            String suffix = suffix();
            Path targetFile = Files.createTempFile("easyshell-qa-sqlite-target-", ".db");
            Files.deleteIfExists(targetFile);
            ShellConnect connect = new ShellConnect();
            connect.setName("qa-sqlite-target");
            connect.setType(ShellPrototype.SQLITE);
            connect.setOsType(ShellPrototype.SQLITE);
            connect.setHost(targetFile.toString());
            connect.setConnectTimeOut(5);
            connect.setReadonly(false);
            connect.setEnvironment("journal_mode=DELETE\nforeign_keys=1\nsynchronous=NORMAL\ncreateIfMissing=true\n");
            target = new ShellSqliteClient(connect);
            target.start();
            ShellDataAdapter adapter = ShellDataAdapters.of(driver.client());
            assertNotNull("data adapter is required", adapter);
            DataTransportSupport.Lane lane = new DataTransportSupport.Lane("sqlite", driver,
                    driver.client(), target, "main", "main", null, null,
                    "main", "main", false);
            DataTransportSupport.runMatrix(lane, adapter, matrix, suffix, 240);
        } finally {
            System.out.println(matrix.render());
            assertFalse(matrix.failureSummary(), matrix.hasFailure());
            if (target != null) {
                target.close();
            }
            driver.close();
        }
    }

    private static String suffix() {
        return UUID.randomUUID().toString().replace("-", "").substring(0, 6).toUpperCase();
    }
}
