package cn.oyzh.easyshell.ui.driver;

import cn.oyzh.easyshell.controller.HeaderController;
import cn.oyzh.easyshell.controller.driver.ShellDriverController;
import cn.oyzh.easyshell.controller.driver.ShellDriverImportController;
import cn.oyzh.easyshell.controller.driver.ShellDriverInstallController;
import cn.oyzh.easyshell.fx.driver.ShellDriverSVGLabel;
import cn.oyzh.easyshell.fx.driver.ShellDriverStatusTableColumn;
import cn.oyzh.easyshell.fx.driver.ShellDriverActionTableColumn;
import cn.oyzh.easyshell.fx.driver.ShellDriverUnifiedTableView;
import cn.oyzh.easyshell.fx.driver.ShellDriverTagTableColumn;
import cn.oyzh.easyshell.fx.driver.ShellDriverTypeComboBox;
import cn.oyzh.fx.plus.ext.FXMLResult;
import cn.oyzh.fx.plus.ext.FXMLLoaderExt;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.layout.Region;
import org.junit.BeforeClass;
import org.junit.Test;

import java.lang.reflect.Field;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Stream;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * 驱动管理页 FXML 装载测试。
 */
public class ShellDriverFxmlTest {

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
     * 执行driverPageLoads处理
     *
     * @throws Throwable 异常
     */
    @Test
    public void driverPageLoads() throws Throwable {
        AtomicReference<Throwable> error = new AtomicReference<>();
        CountDownLatch done = new CountDownLatch(1);
        Platform.runLater(() -> {
            try {
                FXMLResult result = FXMLLoaderExt.loadFromUrl("/fxml/driver/shellDriver.fxml");
                assertTrue(result.getController() instanceof ShellDriverController);
                Field tableField = ShellDriverController.class.getDeclaredField("driverTable");
                tableField.setAccessible(true);
                Object tableViewValue = tableField.get(result.getController());
                assertTrue(tableViewValue instanceof ShellDriverUnifiedTableView);
                // JDBC 与协议驱动共用一张表，不再拆成两张
                javafx.scene.control.TableView<?> tableView = (javafx.scene.control.TableView<?>) tableViewValue;
                // 8 列：名称、协议、已装版本、要求版本、默认版本、来源、状态、操作。
                // 没有「驱动类」列（只参与搜索），也没有「支持服务端」列——服务端范围由版本列表页逐版本给出
                assertEquals(8, tableView.getColumns().size());
                // 第 1 列是驱动名称，认名字最快；驱动类不占列，但仍参与搜索
                assertEquals("name", ((cn.oyzh.fx.plus.controls.table.FXTableColumn<?, ?>)
                        tableView.getColumns().get(0)).getValueName());
                // 协议列只显示协议标签，厂商只是后端、不再单独占标签
                assertTrue(tableView.getColumns().get(1) instanceof ShellDriverTagTableColumn);
                // 第 3、4、5 列是已安装版本、要求版本、默认版本，都是普通文本列
                assertEquals("installedText", ((cn.oyzh.fx.plus.controls.table.FXTableColumn<?, ?>)
                        tableView.getColumns().get(2)).getValueName());
                // 已装版本列要放得下逗号拼接的多个版本，比只会放单个驱动名称的名称列更宽
                double nameWidth = tableView.getColumns().get(0).getPrefWidth();
                double installedWidth = tableView.getColumns().get(2).getPrefWidth();
                assertTrue("已安装版本列 " + installedWidth + " 应宽于名称列 " + nameWidth,
                        installedWidth > nameWidth);
                assertEquals("requiredText", ((cn.oyzh.fx.plus.controls.table.FXTableColumn<?, ?>)
                        tableView.getColumns().get(3)).getValueName());
                assertEquals("defaultVersionText", ((cn.oyzh.fx.plus.controls.table.FXTableColumn<?, ?>)
                        tableView.getColumns().get(4)).getValueName());
                // 状态列按已安装 / 未安装 / 需升级上色
                assertTrue(tableView.getColumns().get(6)
                        instanceof cn.oyzh.easyshell.fx.driver.ShellDriverUnifiedStatusTableColumn);
                // 操作列两个动作：安装或升级、已安装版本列表
                assertTrue(tableView.getColumns().get(7) instanceof ShellDriverActionTableColumn);
                // 列宽合计要装得进内容区，否则表格底部出现横向滚动条：
                // 内容区 = 预设宽 - 左右内边距（22*2）- 表格边框与竖向滚动条（约 18）
                Region page = (Region) result.getNode();
                double pageWidth = page.getPrefWidth();
                assertTrue("页面预设宽没有生效：" + pageWidth, pageWidth > 0);
                double totalWidth = 0;
                for (javafx.scene.control.TableColumn<?, ?> column : tableView.getColumns()) {
                    totalWidth += column.getPrefWidth();
                }
                assertTrue("列宽合计 " + totalWidth + " 超出内容区 " + (pageWidth - 44)
                        + "，会出现横向滚动条", totalWidth <= pageWidth - 44 - 18);
                // 反过来也不能太窄：剩余空白太大看着就是「操作列很宽」，右侧空一大片
                assertTrue("列宽合计 " + totalWidth + " 距内容区 " + (pageWidth - 44)
                        + " 太远，右侧会留大片空白", totalWidth >= pageWidth - 44 - 18 - 80);
                Field searchField = ShellDriverController.class.getDeclaredField("searchField");
                searchField.setAccessible(true);
                cn.oyzh.fx.gui.text.field.ClearableTextField field =
                        (cn.oyzh.fx.gui.text.field.ClearableTextField) searchField.get(result.getController());
                assertNotNull(field);
                // 连接表单「管理」按钮带过来的关键字直接落在搜索框里
                ((ShellDriverController) result.getController()).applyKeyword("zookeeper");
                assertEquals("zookeeper", field.getText());
                ((ShellDriverController) result.getController()).applyKeyword(null);
                assertEquals("", field.getText());
                Field installButton = ShellDriverController.class.getDeclaredField("installButton");
                installButton.setAccessible(true);
                assertNotNull(installButton.get(result.getController()));
                Field installedCountLabel = ShellDriverController.class.getDeclaredField("installedCountLabel");
                installedCountLabel.setAccessible(true);
                assertNotNull(installedCountLabel.get(result.getController()));
                assertNotNull(ShellDriverFxmlTest.class.getResource("/css/driver/driver.css"));

                FXMLResult importPage = FXMLLoaderExt.loadFromUrl("/fxml/driver/shellDriverImport.fxml");
                assertTrue(importPage.getController() instanceof ShellDriverImportController);
                Field pathField = ShellDriverImportController.class.getDeclaredField("pathField");
                pathField.setAccessible(true);
                assertNotNull(pathField.get(importPage.getController()));
                Field typeCombo = ShellDriverImportController.class.getDeclaredField("typeCombo");
                typeCombo.setAccessible(true);
                ShellDriverTypeComboBox inferredType = (ShellDriverTypeComboBox) typeCombo.get(importPage.getController());
                ((cn.oyzh.easyshell.fx.driver.ShellDriverPathField) pathField.get(importPage.getController()))
                        .setText("/tmp/h2-1.4.200.jar");
                assertEquals("H2", inferredType.value().value());
                ((cn.oyzh.easyshell.fx.driver.ShellDriverPathField) pathField.get(importPage.getController()))
                        .setText("/tmp/ojdbc11-23.26.4.0.0.jar");
                assertEquals("ORACLE", inferredType.value().value());

                FXMLResult installPage = FXMLLoaderExt.loadFromUrl("/fxml/driver/shellDriverInstall.fxml");
                assertTrue(installPage.getController() instanceof ShellDriverInstallController);
                Field driverCombo = ShellDriverInstallController.class.getDeclaredField("driverCombo");
                driverCombo.setAccessible(true);
                assertNotNull(driverCombo.get(installPage.getController()));
                // 服务端版本下拉独立成项：同类型驱动合并后由它决定用哪条版本线
                Field serverCombo = ShellDriverInstallController.class.getDeclaredField("serverCombo");
                serverCombo.setAccessible(true);
                assertNotNull(serverCombo.get(installPage.getController()));
                Field progressLabel = ShellDriverInstallController.class.getDeclaredField("progressLabel");
                progressLabel.setAccessible(true);
                cn.oyzh.fx.plus.controls.label.FXLabel progress =
                        (cn.oyzh.fx.plus.controls.label.FXLabel) progressLabel.get(installPage.getController());
                // 进度文案要能压缩，避免长文本把安装页撑宽
                assertEquals(0, progress.getMinWidth(), 0);
                assertFalse(progress.isWrapText());
                // 选择版本阶段不显示占位提示，进度区留到真正下载时再用
                assertEquals("", progress.getText());

                FXMLResult versionPage = FXMLLoaderExt.loadFromUrl("/fxml/driver/shellDriverVersion.fxml");
                assertTrue(versionPage.getController()
                        instanceof cn.oyzh.easyshell.controller.driver.ShellDriverVersionController);
                Field versionTableField = cn.oyzh.easyshell.controller.driver.ShellDriverVersionController.class
                        .getDeclaredField("versionTable");
                versionTableField.setAccessible(true);
                javafx.scene.control.TableView<?> versionTable =
                        (javafx.scene.control.TableView<?>) versionTableField.get(versionPage.getController());
                // 版本行要显示「这一版支持哪个范围的服务端」，否则多版本并存时看不出该用哪个
                assertEquals(6, versionTable.getColumns().size());
                assertTrue(versionTable.getColumns().get(1) instanceof javafx.scene.control.TableColumn);

                FXMLResult header = FXMLLoaderExt.loadFromUrl("/fxml/header.fxml");
                assertTrue(header.getController() instanceof HeaderController);
                assertNotNull(new ShellDriverSVGLabel());
                assertNotNull(new ShellDriverStatusTableColumn());
            } catch (Throwable ex) {
                error.set(ex);
            } finally {
                done.countDown();
            }
        });
        assertTrue("driver FXML load timed out", done.await(20, TimeUnit.SECONDS));
        if (error.get() != null) {
            throw new AssertionError("driver FXML load failed", error.get());
        }
    }

    /**
     * JDBC 与所有扩展协议的连接表单都要暴露驱动 tab。
     *
     * <p>JDBC 的驱动面板列出「自动 + 已安装版本」，扩展协议的面板只列「自动」——
     * 协议 jar 接在应用类路径上，一个进程只接得下一套，连接侧选版本没有意义。</p>
     *
     * @throws Exception 异常
     */
    @Test
    public void allConnectionFormsExposeDriverProviderTab() throws Exception {
        List<String> jdbc = List.of(
                "/fxml/connect/mysql/shellAddMysqlConnect.fxml",
                "/fxml/connect/mysql/shellUpdateMysqlConnect.fxml",
                "/fxml/connect/mariadb/shellAddMariadbConnect.fxml",
                "/fxml/connect/mariadb/shellUpdateMariadbConnect.fxml",
                "/fxml/connect/oracle/shellAddOracleConnect.fxml",
                "/fxml/connect/oracle/shellUpdateOracleConnect.fxml",
                "/fxml/connect/dameng/shellAddDamengConnect.fxml",
                "/fxml/connect/dameng/shellUpdateDamengConnect.fxml",
                "/fxml/connect/postgresql/shellAddPostgresqlConnect.fxml",
                "/fxml/connect/postgresql/shellUpdatePostgresqlConnect.fxml",
                "/fxml/connect/sqlserver/shellAddSqlServerConnect.fxml",
                "/fxml/connect/sqlserver/shellUpdateSqlServerConnect.fxml",
                "/fxml/connect/sqlite/shellAddSqliteConnect.fxml",
                "/fxml/connect/sqlite/shellUpdateSqliteConnect.fxml",
                "/fxml/connect/h2/shellAddH2Connect.fxml",
                "/fxml/connect/h2/shellUpdateH2Connect.fxml"
        );
        for (String resource : jdbc) {
            String content = this.read(resource);
            assertTrue(resource + " should expose the driver tab",
                    content.contains("<FixedTab text=\"%shell.driver\">"));
            assertTrue(resource + " should host the JDBC provider selector",
                    content.contains("<ShellDriverProviderPane fx:id=\"driverPane\"/>"));
        }
        List<String> protocols = List.of(
                "/fxml/connect/mongo/shellAddMongoConnect.fxml:mongodb",
                "/fxml/connect/mongo/shellUpdateMongoConnect.fxml:mongodb",
                "/fxml/connect/redis/shellAddRedisConnect.fxml:redis",
                "/fxml/connect/redis/shellUpdateRedisConnect.fxml:redis",
                "/fxml/connect/valkey/shellAddValkeyConnect.fxml:valkey",
                "/fxml/connect/valkey/shellUpdateValkeyConnect.fxml:valkey",
                "/fxml/connect/serial/shellAddSerialConnect.fxml:serial",
                "/fxml/connect/serial/shellUpdateSerialConnect.fxml:serial",
                "/fxml/connect/smb/shellAddSMBConnect.fxml:smb",
                "/fxml/connect/smb/shellUpdateSMBConnect.fxml:smb",
                "/fxml/connect/s3/shellAddS3Connect.fxml:s3",
                "/fxml/connect/s3/shellUpdateS3Connect.fxml:s3",
                "/fxml/connect/http/shellAddHttpConnect.fxml:http",
                "/fxml/connect/http/shellUpdateHttpConnect.fxml:http",
                "/fxml/connect/webdav/shellAddWebdavConnect.fxml:webdav",
                "/fxml/connect/webdav/shellUpdateWebdavConnect.fxml:webdav",
                "/fxml/connect/telnet/shellAddTelnetConnect.fxml:telnet",
                "/fxml/connect/telnet/shellUpdateTelnetConnect.fxml:telnet",
                "/fxml/connect/rsh/shellAddRshConnect.fxml:rsh",
                "/fxml/connect/rsh/shellUpdateRshConnect.fxml:rsh",
                "/fxml/connect/rlogin/shellAddRLoginConnect.fxml:rlogin",
                "/fxml/connect/rlogin/shellUpdateRLoginConnect.fxml:rlogin",
                "/fxml/connect/ftp/shellAddFTPConnect.fxml:ftp",
                "/fxml/connect/ftp/shellUpdateFTPConnect.fxml:ftp",
                "/fxml/connect/zk/shellAddZKConnect.fxml:zookeeper",
                "/fxml/connect/zk/shellUpdateZKConnect.fxml:zookeeper"
        );
        for (String entry : protocols) {
            String resource = entry.substring(0, entry.lastIndexOf(':'));
            String protocol = entry.substring(entry.lastIndexOf(':') + 1);
            String content = this.read(resource);
            assertTrue(resource + " should expose the driver tab",
                    content.contains("<FixedTab text=\"%shell.driver\">"));
            assertTrue(resource + " should bind the protocol driver pane",
                    content.contains("<ShellDriverProviderPane protocol=\"" + protocol + "\"/>"));
        }
    }

    /**
     * 所有连接表单共用代理、跳板面板，不再逐协议内联控件。
     *
     * @throws Exception 异常
     */
    @Test
    public void connectFormsShareProxyAndJumpPanes() throws Exception {
        Path root = Paths.get(ShellDriverFxmlTest.class.getResource("/fxml/connect").toURI());
        int proxyForms = 0;
        int jumpForms = 0;
        try (Stream<Path> files = Files.walk(root)) {
            for (Path file : files.filter(path -> path.toString().endsWith(".fxml")).toList()) {
                String resource = "/fxml/connect/" + root.relativize(file).toString();
                String content = this.read(resource);
                if (content.contains("base.proxy")) {
                    proxyForms++;
                    assertTrue(resource + " should host the shared proxy pane",
                            content.contains("<ShellProxyProviderPane fx:id=\"proxyPane\""));
                    assertFalse(resource + " still inlines proxy controls",
                            content.contains("fx:id=\"proxyHost\"") || content.contains("groupId=\"proxy\""));
                }
                if (content.contains("base.jumpHosts")) {
                    jumpForms++;
                    assertTrue(resource + " should host the shared jump pane",
                            content.contains("<ShellJumpProviderPane fx:id=\"jumpPane\"/>"));
                    assertFalse(resource + " still inlines jump controls",
                            content.contains("fx:id=\"jumpTableView\""));
                }
            }
        }
        assertEquals(46, proxyForms);
        assertEquals(26, jumpForms);
    }

    /**
     * 所有连接表单都能加载出共享面板，覆盖协议索引、RDP 特例和无驱动表单。
     *
     * @throws Exception 异常
     */
    @Test
    public void connectFormsLoadSharedPanes() throws Exception {
        Path root = Paths.get(ShellDriverFxmlTest.class.getResource("/fxml/connect").toURI());
        List<String> resources;
        try (Stream<Path> files = Files.walk(root)) {
            resources = files.filter(path -> path.toString().endsWith(".fxml"))
                    .map(path -> "/fxml/connect/" + root.relativize(path).toString())
                    .toList();
        }
        AtomicReference<Throwable> error = new AtomicReference<>();
        CountDownLatch loaded = new CountDownLatch(1);
        Platform.runLater(() -> {
            try {
                for (String resource : resources) {
                    FXMLLoader loader = new FXMLLoader(ShellDriverFxmlTest.class.getResource(resource));
                    loader.setResources(cn.oyzh.i18n.I18nResourceBundle.INSTANCE);
                    Parent view = loader.load();
                    assertNotNull(resource, view);
                    Object controller = loader.getController();
                    assertNotNull(resource, controller);
                    for (String fieldName : List.of("proxyPane", "jumpPane", "proxyTab")) {
                        try {
                            Field field = controller.getClass().getDeclaredField(fieldName);
                            field.setAccessible(true);
                            assertNotNull(resource + " / " + fieldName, field.get(controller));
                        } catch (NoSuchFieldException ignored) {
                            // 该表单不带此控件（如纯数据库、纯代理表单）
                        }
                    }
                }
            } catch (Throwable ex) {
                error.set(ex);
            } finally {
                loaded.countDown();
            }
        });
        assertTrue(loaded.await(30, TimeUnit.SECONDS));
        if (error.get() != null) {
            throw new AssertionError(error.get());
        }
    }

    /**
     * 共享面板能够读写连接里的代理与跳板配置。
     *
     * @throws Exception 异常
     */
    @Test
    public void sharedPanesRoundTripConnectConfig() throws Exception {
        AtomicReference<Throwable> error = new AtomicReference<>();
        CountDownLatch done = new CountDownLatch(1);
        Platform.runLater(() -> {
            try {
                cn.oyzh.easyshell.fx.proxy.ShellProxyProviderPane proxy =
                        new cn.oyzh.easyshell.fx.proxy.ShellProxyProviderPane();
                cn.oyzh.easyshell.domain.ShellConnect connect = new cn.oyzh.easyshell.domain.ShellConnect();
                cn.oyzh.easyshell.domain.ShellProxyConfig config = new cn.oyzh.easyshell.domain.ShellProxyConfig();
                config.setIid("conn-1");
                config.setHost("127.0.0.1");
                config.setPort(7890);
                config.setUser("user");
                config.setPassword("pass");
                config.setAuthType("password");
                config.setProtocol("SOCKS");
                connect.setProxyConfig(config);
                connect.setEnableProxy(true);
                proxy.configure(connect);
                assertTrue(proxy.isEnabledProxy());
                assertTrue(proxy.validate());
                cn.oyzh.easyshell.domain.ShellProxyConfig applied = proxy.getConfig(connect);
                assertEquals("conn-1", applied.getIid());
                assertEquals("127.0.0.1", applied.getHost());
                assertEquals("password", applied.getAuthType());
                assertEquals("SOCKS", applied.getProtocol());

                // RDP 特例：非密码认证时不保存认证信息
                proxy.setCredentialsOnlyForPasswordAuth(true);
                config.setAuthType("none");
                proxy.configure(connect);
                assertNull(proxy.getConfig(connect).getUser());
                assertNull(proxy.getConfig(connect).getPassword());

                cn.oyzh.easyshell.fx.jump.ShellJumpProviderPane jump =
                        new cn.oyzh.easyshell.fx.jump.ShellJumpProviderPane();
                cn.oyzh.easyshell.domain.ShellJumpConfig jumpConfig = new cn.oyzh.easyshell.domain.ShellJumpConfig();
                jumpConfig.setName("jump-1");
                jump.setItems(java.util.List.of(jumpConfig));
                assertEquals(1, jump.getItems().size());
                assertEquals("jump-1", jump.getItems().get(0).getName());
            } catch (Throwable ex) {
                error.set(ex);
            } finally {
                done.countDown();
            }
        });
        assertTrue(done.await(30, TimeUnit.SECONDS));
        if (error.get() != null) {
            throw new AssertionError(error.get());
        }
    }

    /**
     * 读取类路径下的 FXML。
     *
     * @param resource 资源路径
     * @return 文件内容
     * @throws Exception 读取失败
     */
    private String read(String resource) throws Exception {
        try (InputStream stream = ShellDriverFxmlTest.class.getResourceAsStream(resource)) {
            assertNotNull("missing FXML: " + resource, stream);
            return new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}
