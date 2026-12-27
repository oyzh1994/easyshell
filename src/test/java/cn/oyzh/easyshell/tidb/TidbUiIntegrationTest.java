package cn.oyzh.easyshell.tidb;

import cn.oyzh.easyshell.fx.ShellOsTypeComboBox;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.fx.plus.ext.FXMLResult;
import cn.oyzh.fx.plus.ext.FXMLLoaderExt;
import cn.oyzh.fx.plus.gui.svg.glyph.database.TidbSVGGlyph;
import javafx.application.Platform;
import org.junit.BeforeClass;
import org.junit.Test;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * TiDB 专用协议 UI 入口冒烟测试。
 *
 * <p>验证连接入口、数据库弹窗、主内容页与公共设计片段都能由 TiDB 专用 FXML 正常加载，
 * 并且连接入口和树节点使用的图标类型是 {@link TidbSVGGlyph}。</p>
 *
 * @author oyzh
 * @since 2026-12-24
 */
public class TidbUiIntegrationTest {

    @BeforeClass
    public static void startJavaFx() throws Exception {
        CountDownLatch startup = new CountDownLatch(1);
        try {
            Platform.startup(startup::countDown);
        } catch (IllegalStateException ex) {
            startup.countDown();
        }
        assertTrue("JavaFX toolkit startup timed out", startup.await(20, TimeUnit.SECONDS));
    }

    @Test
    public void tidbGlyphAndOsTypeMapping() throws Throwable {
        onFx(() -> {
            TidbSVGGlyph glyph = new TidbSVGGlyph();
            assertNotNull("TiDB SVG glyph resource should exist", glyph.getUrl());
            assertTrue("TiDB glyph should load TIDB.svg", glyph.getUrl().endsWith("TIDB.svg"));
            assertTrue("tidb os type must map to TidbSVGGlyph",
                    ShellOsTypeComboBox.getGlyph("tidb") instanceof TidbSVGGlyph);
            assertTrue("TIDB prototype must use tidb os type",
                    ShellPrototype.TIDB.equalsIgnoreCase("tidb"));
        });
    }

    @Test
    public void activeTidbPagesLoad() throws Throwable {
        Map<String, String> pages = new LinkedHashMap<>();
        pages.put("/fxml/connect/tidb/shellAddTidbConnect.fxml",
                "cn.oyzh.easyshell.controller.connect.tidb.ShellAddTidbConnectController");
        pages.put("/fxml/connect/tidb/shellUpdateTidbConnect.fxml",
                "cn.oyzh.easyshell.controller.connect.tidb.ShellUpdateTidbConnectController");
        pages.put("/fxml/db/database/shellDBDatabaseAdd.fxml",
                "cn.oyzh.easyshell.controller.db.database.ShellDBDatabaseAddController");
        pages.put("/fxml/db/database/shellDBDatabaseUpdate.fxml",
                "cn.oyzh.easyshell.controller.db.database.ShellDBDatabaseUpdateController");
        pages.put("/tabs/tidb/shellTidbTab.fxml",
                "cn.oyzh.easyshell.tabs.tidb.ShellTidbTabController");
        pages.put("/tabs/tidb/home/shellTidbHomeTab.fxml",
                "cn.oyzh.easyshell.tabs.tidb.home.ShellTidbHomeTabController");
        pages.put("/tabs/tidb/table/shellTidbTableColumnExtra.fxml",
                "cn.oyzh.easyshell.tabs.tidb.table.ShellTidbTableColumnExtraController");
        pages.put("/tabs/tidb/table/shellTidbTableOptions.fxml",
                "cn.oyzh.easyshell.tabs.tidb.table.ShellTidbTableOptionsController");
        pages.put("/tabs/tidb/view/shellTidbViewAdvanced.fxml",
                "cn.oyzh.easyshell.tabs.tidb.view.ShellTidbViewAdvancedController");
        onFx(() -> {
            for (Map.Entry<String, String> entry : pages.entrySet()) {
                FXMLResult result = FXMLLoaderExt.loadFromUrl(entry.getKey());
                assertNotNull(entry.getKey() + " root node is null", result.getNode());
                assertNotNull(entry.getKey() + " controller is null", result.getController());
                assertTrue(entry.getKey() + " controller mismatch: " + result.getController().getClass().getName(),
                        entry.getValue().equals(result.getController().getClass().getName()));
            }
        });
    }

    private static void onFx(ThrowingRunnable runnable) throws Throwable {
        AtomicReference<Throwable> error = new AtomicReference<>();
        CountDownLatch done = new CountDownLatch(1);
        Platform.runLater(() -> {
            try {
                runnable.run();
            } catch (Throwable ex) {
                error.set(ex);
            } finally {
                done.countDown();
            }
        });
        assertTrue("JavaFX action timed out", done.await(30, TimeUnit.SECONDS));
        if (error.get() != null) {
            throw error.get();
        }
    }

    @FunctionalInterface
    private interface ThrowingRunnable {
        void run() throws Throwable;
    }
}