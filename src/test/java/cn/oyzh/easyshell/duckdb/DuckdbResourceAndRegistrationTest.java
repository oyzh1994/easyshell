package cn.oyzh.easyshell.duckdb;

import cn.oyzh.easyshell.controller.connect.duckdb.ShellAddDuckdbConnectController;
import cn.oyzh.easyshell.controller.connect.duckdb.ShellUpdateDuckdbConnectController;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.easyshell.util.duckdb.ShellDuckdbColumnUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumnFieldManager;
import cn.oyzh.i18n.I18nResourceBundle;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import org.junit.BeforeClass;
import org.junit.Test;

import java.io.InputStream;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Properties;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * DuckDB 国际化资源与启动字段注册回归测试。
 *
 * @author oyzh
 * @since 2026-12-24
 */
public class DuckdbResourceAndRegistrationTest {

    private static final List<String> LOCALES = List.of(
            "zh_CN", "zh_TW", "en", "ja_JP", "de", "ko_KR", "fr_FR", "it_IT"
    );

    private static final List<String> DUCKDB_FXMLS = List.of(
            "/fxml/connect/duckdb/shellAddDuckdbConnect.fxml",
            "/fxml/connect/duckdb/shellUpdateDuckdbConnect.fxml",
            "/tabs/duckdb/shellDuckdbTab.fxml",
            "/tabs/duckdb/home/shellDuckdbHomeTab.fxml",
            "/tabs/duckdb/table/shellDuckdbTableColumnExtra.fxml",
            "/tabs/duckdb/table/shellDuckdbTableOptions.fxml"
    );

    private static final Pattern FXML_RESOURCE_KEY = Pattern.compile("%([^%\\s\"'{}<>]+)");

    @BeforeClass
    public static void setUpClass() {
        JavaFxToolkitSupport.ensureStarted();
    }

    /**
     * 所有 DuckDB FXML 引用的 %key 在八种语言资源中均存在且非空。
     */
    @Test
    public void testDuckdbFxmlKeysExistInEveryLocale() throws Exception {
        Set<String> keys = new TreeSet<>();
        for (String fxml : DUCKDB_FXMLS) {
            Path path = Path.of("src/main/resources" + fxml);
            assertTrue("Missing FXML: " + path, Files.exists(path));
            Matcher matcher = FXML_RESOURCE_KEY.matcher(Files.readString(path));
            while (matcher.find()) {
                keys.add(matcher.group(1));
            }
        }
        assertFalse(keys.isEmpty());
        for (String locale : LOCALES) {
            Properties i18n = this.loadProperties("/i18n_" + locale + ".properties");
            Properties baseI18n = this.loadProperties("/base_i18n_" + locale + ".properties");
            for (String key : keys) {
                Properties source = key.startsWith("base.") ? baseI18n : i18n;
                String value = source.getProperty(key);
                assertNotNull(locale + " missing FXML resource key: " + key, value);
                assertFalse(locale + " blank FXML resource key: " + key, value.isBlank());
            }
        }
    }

    /**
     * 新增/修改连接 FXML 使用运行时资源包严格加载（不回退键名），并匹配控制器注解路径。
     */
    @Test
    public void testDuckdbConnectFxmlLoadsStrictly() throws Exception {
        this.runFx(() -> {
            for (String fxml : List.of(
                    "/fxml/connect/duckdb/shellAddDuckdbConnect.fxml",
                    "/fxml/connect/duckdb/shellUpdateDuckdbConnect.fxml")) {
                URL url = getClass().getResource(fxml);
                assertNotNull("Missing resource: " + fxml, url);
                FXMLLoader loader = new FXMLLoader(url);
                loader.setResources(I18nResourceBundle.INSTANCE);
                Object root = loader.load();
                assertNotNull(root);
                assertNotNull(loader.getController());
            }
        });
        assertTrue(ShellAddDuckdbConnectController.class.getAnnotation(
                cn.oyzh.fx.plus.window.StageAttribute.class).value()
                .endsWith("fxml/connect/duckdb/shellAddDuckdbConnect.fxml"));
        assertTrue(ShellUpdateDuckdbConnectController.class.getAnnotation(
                cn.oyzh.fx.plus.window.StageAttribute.class).value()
                .endsWith("fxml/connect/duckdb/shellUpdateDuckdbConnect.fxml"));
    }

    /**
     * EasyShellApp#afterStarted 已登记 DuckDB 字段类型初始化器，且初始化后字段能力可用。
     */
    @Test
    public void testDuckdbColumnInitializerRegistered() throws Exception {
        String app = Files.readString(Path.of("src/main/java/cn/oyzh/easyshell/EasyShellApp.java"));
        assertTrue(app.contains("DBColumnFieldManager.registerInitializer(DBDialect.DUCKDB, ShellDuckdbColumnUtil::init)"));
        ShellDuckdbColumnUtil.init();
        assertFalse(DBColumnFieldManager.fieldNames(DBDialect.DUCKDB).isEmpty());
        assertTrue(DBColumnFieldManager.supportInteger(DBDialect.DUCKDB, "INTEGER"));
        assertTrue(DBColumnFieldManager.supportString(DBDialect.DUCKDB, "VARCHAR"));
        assertFalse(DBColumnFieldManager.supportString(DBDialect.DUCKDB, "INTEGER"));
    }

    private Properties loadProperties(String resource) throws Exception {
        Properties properties = new Properties();
        try (InputStream stream = getClass().getResourceAsStream(resource)) {
            assertNotNull("Missing resource: " + resource, stream);
            properties.load(stream);
        }
        return properties;
    }

    private void runFx(ThrowingRunnable action) throws Exception {
        AtomicReference<Throwable> error = new AtomicReference<>();
        CountDownLatch latch = new CountDownLatch(1);
        Platform.runLater(() -> {
            try {
                action.run();
            } catch (Throwable ex) {
                error.set(ex);
            } finally {
                latch.countDown();
            }
        });
        assertTrue(latch.await(30, TimeUnit.SECONDS));
        if (error.get() != null) {
            throw new AssertionError("JavaFX action failed", error.get());
        }
    }

    @FunctionalInterface
    private interface ThrowingRunnable {
        void run() throws Exception;
    }
}
