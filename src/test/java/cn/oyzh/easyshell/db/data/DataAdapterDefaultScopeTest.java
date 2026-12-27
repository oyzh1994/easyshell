package cn.oyzh.easyshell.db.data;

import cn.oyzh.easyshell.dameng.ShellDamengClient;
import cn.oyzh.easyshell.db.data.adapter.AccessDataAdapter;
import cn.oyzh.easyshell.db.data.adapter.DamengDataAdapter;
import cn.oyzh.easyshell.db.data.adapter.Db2DataAdapter;
import cn.oyzh.easyshell.db.data.adapter.MariadbDataAdapter;
import cn.oyzh.easyshell.db.data.adapter.MysqlDataAdapter;
import cn.oyzh.easyshell.db.data.adapter.OracleDataAdapter;
import cn.oyzh.easyshell.db.data.adapter.SqliteDataAdapter;
import cn.oyzh.easyshell.db.data.ui.ShellDataDBComboBox;
import cn.oyzh.easyshell.db2.ShellDb2Client;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.mariadb.ShellMariadbClient;
import cn.oyzh.easyshell.mysql.ShellMysqlClient;
import cn.oyzh.easyshell.oracle.ShellOracleClient;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import javafx.application.Platform;
import org.junit.BeforeClass;
import org.junit.Test;

import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * 数据工作流默认作用域回归测试。
 * <p>
 * 此前 Oracle/达梦/DB2/Mongo 适配器 defaultScope 返回 null，导出页在未指定作用域（连接标签页工具栏入口）
 * 时回退选中首个系统用户/系统库，导致第 2 步表列表为空。这里守住：
 * 模式型方言默认取登录用户同名模式，库型方言默认取连接配置的库，且下拉框按候选项忽略大小写选中。
 *
 * @author oyzh
 * @since 2026-12-16
 */
public class DataAdapterDefaultScopeTest {

    @BeforeClass
    public static void startFx() {
        JavaFxToolkitSupport.ensureStarted();
    }

    @Test
    public void schemaDialectsDefaultToLoginUser() {
        ShellConnect oracleConnect = new ShellConnect();
        oracleConnect.setUser("demo");
        // Oracle 未加引号的登录名会折叠为大写，默认作用域应返回实际模式名而不是原样小写
        // assertEquals("demo", new OracleDataAdapter().defaultScope(new ShellOracleClient(oracleConnect)));
        assertEquals("DEMO", new OracleDataAdapter().defaultScope(new ShellOracleClient(oracleConnect)));

        // 大小写敏感引号用户名应还原为实际模式名（去引号/反转义），与 ALL_USERS.USERNAME 一致
        ShellConnect quotedOracleConnect = new ShellConnect();
        quotedOracleConnect.setUser("\"demo2\"");
        assertEquals("demo2", new OracleDataAdapter().defaultScope(new ShellOracleClient(quotedOracleConnect)));

        ShellConnect quotedSpaceConnect = new ShellConnect();
        quotedSpaceConnect.setUser(" \"qa \"\"user\"\"\" ");
        assertEquals("qa \"user\"", new OracleDataAdapter().defaultScope(new ShellOracleClient(quotedSpaceConnect)));

        ShellConnect damengConnect = new ShellConnect();
        damengConnect.setUser("SYSDBA");
        assertEquals("SYSDBA", new DamengDataAdapter().defaultScope(new ShellDamengClient(damengConnect)));

        ShellConnect db2Connect = new ShellConnect();
        db2Connect.setUser("db2inst1");
        assertEquals("db2inst1", new Db2DataAdapter().defaultScope(new ShellDb2Client(db2Connect)));
    }

    @Test
    public void mysqlAndMariadbDefaultToConfiguredDatabase() {
        ShellConnect mysqlConnect = new ShellConnect();
        mysqlConnect.setDatabase("app_db");
        assertEquals("app_db", new MysqlDataAdapter().defaultScope(new ShellMysqlClient(mysqlConnect)));

        ShellConnect mariadbConnect = new ShellConnect();
        mariadbConnect.setDatabase("app_mdb");
        assertEquals("app_mdb", new MariadbDataAdapter().defaultScope(new ShellMariadbClient(mariadbConnect)));
    }

    @Test
    public void comboSelectsDefaultScopeCaseInsensitively() throws Throwable {
        OracleDataAdapter adapter = new OracleDataAdapter() {
            @Override
            public List<String> scopes(Object client) {
                return List.of("ANONYMOUS", "APPQOSSYS", "DEMO");
            }

            @Override
            public String defaultScope(Object client) {
                return "demo";
            }
        };
        runOnFx(() -> {
            ShellDataDBComboBox combo = new ShellDataDBComboBox();
            combo.init(adapter, null, adapter.defaultScope(null));
            assertEquals("登录用户与模式名大小写不一致时应按候选项选中模式", "DEMO", combo.getSelectedItem());
            return null;
        });
    }

    @Test
    public void comboAddsDefaultScopeWhenAbsentFromCandidates() throws Throwable {
        OracleDataAdapter adapter = new OracleDataAdapter() {
            @Override
            public List<String> scopes(Object client) {
                return List.of("ANONYMOUS", "APPQOSSYS");
            }

            @Override
            public String defaultScope(Object client) {
                return "PROXY_USER";
            }
        };
        runOnFx(() -> {
            ShellDataDBComboBox combo = new ShellDataDBComboBox();
            combo.init(adapter, null, adapter.defaultScope(null));
            assertEquals("方言默认作用域不在候选中时仍应选中它", "PROXY_USER", combo.getSelectedItem());
            assertTrue(combo.getItems().contains("PROXY_USER"));
            return null;
        });
    }

    @Test
    public void comboSingleCandidateDefaultsToFirstWhenScopeMissing() throws Throwable {
        SqliteDataAdapter sqliteAdapter = new SqliteDataAdapter() {
            @Override
            public List<String> scopes(Object client) {
                return List.of("main");
            }
        };
        AccessDataAdapter accessAdapter = new AccessDataAdapter() {
            @Override
            public List<String> scopes(Object client) {
                return List.of("test.mdb");
            }
        };
        runOnFx(() -> {
            ShellDataDBComboBox sqliteCombo = new ShellDataDBComboBox();
            sqliteCombo.init(sqliteAdapter, null, null);
            assertEquals("SQLite单库运行SQL时未指定作用域应默认选中main", "main", sqliteCombo.getSelectedItem());

            ShellDataDBComboBox accessCombo = new ShellDataDBComboBox();
            accessCombo.init(accessAdapter, null, null);
            assertEquals("Access单库运行SQL时未指定作用域应默认选中唯一库", "test.mdb", accessCombo.getSelectedItem());
            return null;
        });
    }

    @Test
    public void comboKeepsEmptySelectionWhenMultipleCandidatesAndScopeMissing() throws Throwable {
        OracleDataAdapter adapter = new OracleDataAdapter() {
            @Override
            public List<String> scopes(Object client) {
                return List.of("ANONYMOUS", "DEMO");
            }
        };
        runOnFx(() -> {
            ShellDataDBComboBox combo = new ShellDataDBComboBox();
            combo.init(adapter, null, null);
            assertNull("多候选且未指定默认作用域时应保持未选中，由用户显式选择", combo.getSelectedItem());
            return null;
        });
    }

    private static <T> T runOnFx(java.util.concurrent.Callable<T> task) throws Throwable {
        AtomicReference<T> result = new AtomicReference<>();
        AtomicReference<Throwable> error = new AtomicReference<>();
        CountDownLatch done = new CountDownLatch(1);
        Platform.runLater(() -> {
            try {
                result.set(task.call());
            } catch (Throwable ex) {
                error.set(ex);
            } finally {
                done.countDown();
            }
        });
        assertTrue("javafx task timeout", done.await(30, TimeUnit.SECONDS));
        if (error.get() != null) {
            throw error.get();
        }
        return result.get();
    }
}
