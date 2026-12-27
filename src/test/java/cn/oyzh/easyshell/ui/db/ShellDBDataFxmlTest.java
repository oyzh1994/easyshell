package cn.oyzh.easyshell.ui.db;

import cn.oyzh.easyshell.controller.db.data.ShellDBDataDumpController;
import cn.oyzh.easyshell.controller.db.data.ShellDBDataExportController;
import cn.oyzh.easyshell.controller.db.data.ShellDBDataImportController;
import cn.oyzh.easyshell.controller.db.data.ShellDBDataRunFileController;
import cn.oyzh.easyshell.controller.db.data.ShellDBDataTransportController;
import cn.oyzh.easyshell.db.data.ShellDataCapabilities;
import cn.oyzh.easyshell.db.data.ShellDataCapabilitiesRegistry;
import cn.oyzh.easyshell.db.data.ShellDataObjectType;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.plus.ext.FXMLResult;
import cn.oyzh.fx.plus.ext.FXMLLoaderExt;
import javafx.application.Platform;
import org.junit.BeforeClass;
import org.junit.Test;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * 数据工作流统一页面装载测试。
 * <p>
 * 校验公共FXML能否正常装载、控制器是否为统一控制器，以及能力注册表对导入导出格式、
 * 传输对象列表的裁剪结果是否与旧页面一致。
 *
 * @author oyzh
 * @since 2026-12-01
 */
public class ShellDBDataFxmlTest {

    /**
     * 启动JavaFx
     *
     * @throws Exception 异常
     */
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

    /**
     * 执行数据Pages加载处理
     *
     * @throws Throwable 异常
     */
    @Test
    public void dataPagesLoad() throws Throwable {
        AtomicReference<Throwable> error = new AtomicReference<>();
        CountDownLatch done = new CountDownLatch(1);
        Platform.runLater(() -> {
            try {
                FXMLResult dump = FXMLLoaderExt.loadFromUrl("/fxml/db/data/shellDBDataDump.fxml");
                assertTrue(dump.getController() instanceof ShellDBDataDumpController);
                assertNotNull(dump.getNode());

                FXMLResult export = FXMLLoaderExt.loadFromUrl("/fxml/db/data/shellDBDataExport.fxml");
                assertTrue(export.getController() instanceof ShellDBDataExportController);
                assertNotNull(export.getNode());

                FXMLResult import0 = FXMLLoaderExt.loadFromUrl("/fxml/db/data/shellDBDataImport.fxml");
                assertTrue(import0.getController() instanceof ShellDBDataImportController);
                assertNotNull(import0.getNode());

                FXMLResult runFile = FXMLLoaderExt.loadFromUrl("/fxml/db/data/shellDBDataRunFile.fxml");
                assertTrue(runFile.getController() instanceof ShellDBDataRunFileController);
                assertNotNull(runFile.getNode());

                FXMLResult transport = FXMLLoaderExt.loadFromUrl("/fxml/db/data/shellDBDataTransport.fxml");
                assertTrue(transport.getController() instanceof ShellDBDataTransportController);
                assertNotNull(transport.getNode());
            } catch (Throwable ex) {
                error.set(ex);
            } finally {
                done.countDown();
            }
        });
        assertTrue("data page FXML load timed out", done.await(20, TimeUnit.SECONDS));
        if (error.get() != null) {
            throw new AssertionError("data page FXML load failed", error.get());
        }
    }

    /**
     * 执行capabilitiesMatchLegacyPages处理
     */
    @Test
    public void capabilitiesMatchLegacyPages() {
        // 关系型数据库：导出含sql，导入不含sql
        ShellDataCapabilities mysql = ShellDataCapabilitiesRegistry.of(DBDialect.MYSQL);
        assertNotNull(mysql);
        assertTrue(mysql.supportExportFormat("sql"));
        assertFalse(mysql.supportImportFormat("sql"));
        assertTrue(mysql.supportExportFormat("xlsx"));
        assertNull(ShellDataCapabilitiesRegistry.of(null));

        // MongoDB：导出为js，支持txt导入
        ShellDataCapabilities mongo = ShellDataCapabilitiesRegistry.of(DBDialect.MONGODB);
        assertNotNull(mongo);
        assertTrue(mongo.supportExportFormat("js"));
        assertFalse(mongo.supportExportFormat("sql"));
        assertTrue(mongo.supportImportFormat("txt"));
        assertEquals("js", mongo.dumpExtension());

        // 传输对象：MySQL带事件、H2仅表视图、Mongo表与函数
        assertTrue(mysql.supportTransportObject(ShellDataObjectType.EVENT));
        assertFalse(mysql.supportTransportObject(ShellDataObjectType.SEQUENCE));
        assertFalse(mysql.supportTransportObject(ShellDataObjectType.CUSTOM_TYPE));
        ShellDataCapabilities h2 = ShellDataCapabilitiesRegistry.of(DBDialect.H2);
        assertTrue(h2.supportTransportObject(ShellDataObjectType.TABLE));
        assertTrue(h2.supportTransportObject(ShellDataObjectType.FUNCTION));
        assertTrue(mongo.supportTransportObject(ShellDataObjectType.FUNCTION));
        assertFalse(mongo.supportTransportObject(ShellDataObjectType.VIEW));
        assertTrue(ShellDataCapabilitiesRegistry.of(DBDialect.POSTGRESQL)
                .supportTransportObject(ShellDataObjectType.CUSTOM_TYPE));
        assertTrue(ShellDataCapabilitiesRegistry.of(DBDialect.DB2)
                .supportTransportObject(ShellDataObjectType.CUSTOM_TYPE));

        // 全部支持的数据库都有能力定义
        for (DBDialect dialect : DBDialect.values()) {
            assertNotNull(dialect.name(), ShellDataCapabilitiesRegistry.of(dialect));
        }
    }

    /**
     * 断言Equals
     *
     * @param expected 参数
     * @param actual 参数
     */
    private static void assertEquals(Object expected, Object actual) {
        org.junit.Assert.assertEquals(expected, actual);
    }
}
