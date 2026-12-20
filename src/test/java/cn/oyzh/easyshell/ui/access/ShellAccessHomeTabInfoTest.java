package cn.oyzh.easyshell.ui.access;

import cn.oyzh.easyshell.access.ShellAccessClient;
import cn.oyzh.easyshell.db.ShellDBProviderConfig;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.driver.ShellJdbcDriverContext;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.easyshell.tabs.access.ShellAccessTabPane;
import cn.oyzh.easyshell.tabs.access.home.ShellAccessHomeTab;
import cn.oyzh.fx.plus.controls.label.FXLabel;
import javafx.application.Platform;
import org.junit.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * Access 主页信息初始化回归测试。
 * <p>
 * 校验文件格式、文件大小、修改时间等新增主页字段正确填充。
 *
 * @author oyzh
 * @since 2026-12-20
 */
public class ShellAccessHomeTabInfoTest {

    @Test
    public void firstOpenPopulatesHomeInfo() throws Throwable {
        JavaFxToolkitSupport.ensureStarted();
        ShellJdbcDriverContext.initialize();
        Path file = Files.createTempFile("easyshell-access-home-", ".accdb");
        Files.delete(file);
        ShellAccessClient client = this.client(file);
        client.start(15000);
        try {
            AtomicReference<Throwable> error = new AtomicReference<>();
            CountDownLatch done = new CountDownLatch(1);
            Platform.runLater(() -> {
                try {
                    ShellAccessTabPane tabPane = new ShellAccessTabPane();
                    tabPane.initHomeTab();
                    ShellAccessHomeTab homeTab = tabPane.getHomeTab();
                    assertNotNull(homeTab);
                    tabPane.setClient(client);

                    FXLabel type = (FXLabel) homeTab.getContent().lookup("#type");
                    FXLabel version = (FXLabel) homeTab.getContent().lookup("#version");
                    FXLabel filePath = (FXLabel) homeTab.getContent().lookup("#filePath");
                    FXLabel fileFormat = (FXLabel) homeTab.getContent().lookup("#fileFormat");
                    FXLabel fileSize = (FXLabel) homeTab.getContent().lookup("#fileSize");
                    FXLabel modifiedTime = (FXLabel) homeTab.getContent().lookup("#modifiedTime");
                    FXLabel readOnly = (FXLabel) homeTab.getContent().lookup("#readOnly");
                    assertNotNull(type);
                    assertNotNull(version);
                    assertNotNull(filePath);
                    assertNotNull(fileFormat);
                    assertNotNull(fileSize);
                    assertNotNull(modifiedTime);
                    assertNotNull(readOnly);
                    assertFalse(type.getText().isBlank());
                    assertFalse(version.getText().isBlank());
                    assertFalse(filePath.getText().isBlank());
                    assertEquals("ACE (.accdb)", fileFormat.getText());
                    assertFalse("文件大小不应为空", fileSize.getText().isBlank());
                    assertTrue("修改时间格式应为 yyyy-MM-dd HH:mm:ss[.SSS]: " + modifiedTime.getText(),
                            modifiedTime.getText().matches("\\d{4}-\\d{2}-\\d{2} \\d{2}:\\d{2}:\\d{2}(\\.\\d{3})?"));
                    assertEquals("false", readOnly.getText());
                } catch (Throwable ex) {
                    error.set(ex);
                } finally {
                    done.countDown();
                }
            });
            assertTrue("Access home tab initialization timed out", done.await(20, TimeUnit.SECONDS));
            if (error.get() != null) {
                throw new AssertionError("Access home tab initialization failed", error.get());
            }
        } finally {
            client.close();
            Files.deleteIfExists(file);
        }
    }

    private ShellAccessClient client(Path file) {
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.ACCESS);
        connect.setName("access-home-it-" + file.getFileName());
        connect.setHost(file.toAbsolutePath().normalize().toString());
        connect.setOsType(ShellPrototype.ACCESS);
        connect.setConnectTimeOut(15);
        connect.setEnvironment("createIfMissing=true");
        ShellDBProviderConfig.select(connect, "ucanaccess", "5.4.0", "remote");
        return new ShellAccessClient(connect);
    }
}
