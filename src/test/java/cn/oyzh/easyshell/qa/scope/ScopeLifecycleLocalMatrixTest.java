package cn.oyzh.easyshell.qa.scope;

import cn.oyzh.easyshell.h2.ShellH2Client;
import cn.oyzh.easyshell.h2.object.H2Schema;
import cn.oyzh.easyshell.qa.CoverageMatrix;
import cn.oyzh.easyshell.qa.driver.DbDriver;
import cn.oyzh.easyshell.qa.driver.H2Driver;
import cn.oyzh.easyshell.qa.driver.SqliteDriver;
import cn.oyzh.easyshell.sqlite.ShellSqliteClient;
import cn.oyzh.fx.db.DBClient;
import cn.oyzh.fx.db.DBDatabase;
import cn.oyzh.fx.db.DBSchema;
import cn.oyzh.fx.db.DBDialect;
import org.junit.BeforeClass;
import org.junit.Test;

import java.util.List;
import java.util.stream.Collectors;

import static org.junit.Assert.assertFalse;

/**
 * 数据库/模式生命周期矩阵 · 本地文件库 lane（H2 / SQLite）。
 *
 * <p>H2 是模式级方言且支持 CREATE/ALTER RENAME/DROP CASCADE SCHEMA，狠测模式 CRUD 全流程；
 * SQLite 只有固定单库且无任何库/模式 CRUD，验证只读能力边界并显式 SKIP。</p>
 *
 * @author oyzh
 * @since 2026-12-13
 */
@SuppressWarnings({"rawtypes", "unchecked"})
public class ScopeLifecycleLocalMatrixTest {

    @BeforeClass
    public static void setUp() {
        // 本地驱动上下文单独运行时需显式初始化
        try {
            Class.forName("cn.oyzh.easyshell.driver.ShellJdbcDriverContext");
        } catch (ClassNotFoundException ignored) {
        }
    }

    @Test
    public void h2SchemaLifecycle() throws Throwable {
        H2Driver h2 = new H2Driver();
        h2.open();
        CoverageMatrix matrix = new CoverageMatrix();
        DbDriver driver = h2;
        ShellH2Client client = (ShellH2Client) h2.client();
        try {
            ScopeAdapter adapter = new ScopeAdapter() {
                @Override
                public ScopeCapability capability() {
                    return ScopeCapability.h2();
                }

                @Override
                public DBClient client() {
                    return client;
                }

                @Override
                public String dbName() {
                    return null;
                }

                @Override
                public DBDatabase newDatabase(String name) {
                    return client.database(name);
                }

                @Override
                public DBDatabase renameDatabase(String originalName, String newName) {
                    return null; // H2 不支持库改名
                }

                @Override
                public DBSchema newSchema(String name) {
                    return new H2Schema(name);
                }

                @Override
                public DBSchema renameSchema(String originalName, String newName) {
                    H2Schema s = new H2Schema(newName);
                    s.setOriginalName(originalName);
                    return s;
                }

                @Override
                public List<String> databaseNames() {
                    return client.databaseNames();
                }

                @Override
                public List<String> schemaNames() {
                    return client.selectSchemas(null).stream()
                            .map(s -> s.getName()).collect(Collectors.toList());
                }

                @Override
                public boolean supportsSchemaObjects() {
                    return true;
                }

                @Override
                public boolean createTableInSchema(String schema) {
                    try {
                        client.executeSqlSimple(null, schema,
                                "CREATE TABLE IF NOT EXISTS \"" + schema + "\".\"QA_SCOPE_T\" (ID INTEGER)");
                        return true;
                    } catch (Exception ex) {
                        return false;
                    }
                }

                @Override
                public void dropTableInSchema(String schema) {
                    try {
                        client.executeSqlSimple(null, schema,
                                "DROP TABLE IF EXISTS \"" + schema + "\".\"QA_SCOPE_T\"");
                    } catch (Exception ignored) {
                    }
                }

                @Override
                public boolean tableExistsInSchema(String schema) {
                    try {
                        return client.count(null, schema,
                                "SELECT COUNT(*) FROM INFORMATION_SCHEMA.TABLES WHERE TABLE_SCHEMA=? AND TABLE_NAME='QA_SCOPE_T'",
                                schema) > 0;
                    } catch (Exception ex) {
                        return false;
                    }
                }
            };
            ScopeLifecycleRunner runner = new ScopeLifecycleRunner(driver, matrix, adapter, "h2");
            runner.runDatabaseLifecycle();
            runner.runSchemaLifecycle();
            System.out.println(matrix.render());
            assertFalse("H2 库/模式生命周期存在失败:\n" + matrix.failureSummary(), matrix.hasFailure());
        } finally {
            h2.close();
        }
    }

    @Test
    public void sqliteScopeReadOnly() throws Throwable {
        SqliteDriver sqlite = new SqliteDriver();
        sqlite.open();
        CoverageMatrix matrix = new CoverageMatrix();
        DbDriver driver = sqlite;
        ShellSqliteClient client = (ShellSqliteClient) sqlite.client();
        try {
            ScopeAdapter adapter = new ScopeAdapter() {
                @Override
                public ScopeCapability capability() {
                    return ScopeCapability.sqlite();
                }

                @Override
                public DBClient client() {
                    return client;
                }

                @Override
                public String dbName() {
                    return "main";
                }

                @Override
                public DBDatabase newDatabase(String name) {
                    return client.database(name);
                }

                @Override
                public DBDatabase renameDatabase(String originalName, String newName) {
                    return null;
                }

                @Override
                public DBSchema newSchema(String name) {
                    return null;
                }

                @Override
                public DBSchema renameSchema(String originalName, String newName) {
                    return null;
                }

                @Override
                public List<String> databaseNames() {
                    return client.databaseNames();
                }

                @Override
                public List<String> schemaNames() {
                    return List.of();
                }
            };
            ScopeLifecycleRunner runner = new ScopeLifecycleRunner(driver, matrix, adapter, "sqlite");
            runner.runDatabaseLifecycle();
            runner.runSchemaLifecycle();
            System.out.println(matrix.render());
            assertFalse("SQLite 作用域只读能力存在失败:\n" + matrix.failureSummary(), matrix.hasFailure());
        } finally {
            sqlite.close();
        }
    }
}
