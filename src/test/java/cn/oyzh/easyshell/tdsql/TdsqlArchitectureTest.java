package cn.oyzh.easyshell.tdsql;

import cn.oyzh.easyshell.db.data.ShellDataCapabilitiesRegistry;
import cn.oyzh.easyshell.db.data.ShellDataObjectType;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.fx.ShellOsTypeComboBox;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.plus.ext.FXMLResult;
import cn.oyzh.fx.plus.ext.FXMLLoaderExt;
import cn.oyzh.fx.plus.gui.svg.glyph.database.TdsqlSVGGlyph;
import javafx.application.Platform;
import org.junit.BeforeClass;
import org.junit.Test;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * TDSQL 专用协议注册、图标与 FXML 装载冒烟。
 *
 * @author oyzh
 * @since 2026-12-24
 */
public class TdsqlArchitectureTest {

    private static final List<String> FXML_RESOURCES = List.of(
            "/fxml/connect/tdsql/shellAddTdsqlConnect.fxml",
            "/fxml/connect/tdsql/shellUpdateTdsqlConnect.fxml",
            "/fxml/tdsql/database/shellTdsqlDatabaseAdd.fxml",
            "/fxml/tdsql/database/shellTdsqlDatabaseUpdate.fxml");

    @BeforeClass
    public static void setUp() {
        JavaFxToolkitSupport.ensureStarted();
        ShellJdbcDriverContext.initialize();
    }

    @Test
    public void registrationAndTdsqlGlyph() throws Exception {
        assertTrue("TDSQL 方言应为库级作用域",
                DBDialect.TDSQL.supportDatabase() && !DBDialect.TDSQL.supportSchema());
        assertTrue("TDSQL 应注册到驱动支持类型", ShellJdbcDriverContext.SUPPORTED_TYPES.contains("TDSQL"));
        assertTrue("TDSQL 应注册数据工作流能力",
                ShellDataCapabilitiesRegistry.of(DBDialect.TDSQL) != null);
        assertTrue("TDSQL 传输应包含事件对象",
                ShellDataCapabilitiesRegistry.of(DBDialect.TDSQL).supportTransportObject(ShellDataObjectType.EVENT));
        assertTrue("TDSQL 图标应从类型映射到 TdsqlSVGGlyph",
                ShellOsTypeComboBox.getGlyph(ShellPrototype.TDSQL) instanceof TdsqlSVGGlyph);
        try (InputStream stream = this.getClass().getResourceAsStream("/driver/drivers.json")) {
            assertNotNull("驱动清单不存在", stream);
            String manifest = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
            assertTrue("驱动清单缺少 tdsql-mysql", manifest.contains("\"id\": \"tdsql-mysql\""));
            assertTrue("驱动清单缺少 TDSQL 类型", manifest.contains("\"type\": \"TDSQL\""));
        }
    }

    @Test
    public void fxmlResourcesLoad() throws Exception {
        AtomicReference<Throwable> error = new AtomicReference<>();
        CountDownLatch done = new CountDownLatch(1);
        Platform.runLater(() -> {
            try {
                for (String resource : FXML_RESOURCES) {
                    FXMLResult result = FXMLLoaderExt.loadFromUrl(resource);
                    assertNotNull("FXML 未返回节点: " + resource, result.getNode());
                    assertNotNull("FXML 缺少控制器: " + resource, result.getController());
                }
            } catch (Throwable ex) {
                error.set(ex);
            } finally {
                done.countDown();
            }
        });
        assertTrue("TDSQL FXML 装载超时", done.await(30, TimeUnit.SECONDS));
        if (error.get() != null) {
            throw new AssertionError("TDSQL FXML 装载失败", error.get());
        }
    }
}