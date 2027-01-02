package cn.oyzh.easyshell.ui.driver;

import cn.oyzh.easyshell.controller.HeaderController;
import cn.oyzh.easyshell.controller.driver.ShellDriverController;
import cn.oyzh.easyshell.controller.driver.ShellDriverImportController;
import cn.oyzh.easyshell.controller.driver.ShellDriverInstallController;
import cn.oyzh.easyshell.driver.ShellProtocolDriverRegistry;
import cn.oyzh.easyshell.fx.driver.ShellDriverInstallGroup;
import cn.oyzh.easyshell.fx.driver.ShellDriverSVGLabel;
import cn.oyzh.easyshell.fx.driver.ShellDriverStatusFilter;
import cn.oyzh.easyshell.fx.driver.ShellDriverStatusFilterComboBox;
import cn.oyzh.easyshell.fx.driver.ShellDriverStatusTableColumn;
import cn.oyzh.easyshell.fx.driver.ShellDriverTagFilter;
import cn.oyzh.easyshell.fx.driver.ShellDriverTagFilterComboBox;
import cn.oyzh.easyshell.fx.driver.ShellDriverTypeFilter;
import cn.oyzh.easyshell.fx.driver.ShellDriverTypeFilterComboBox;
import cn.oyzh.easyshell.fx.driver.ShellDriverActionTableColumn;
import cn.oyzh.easyshell.fx.driver.ShellDriverUnifiedTableView;
import cn.oyzh.easyshell.fx.driver.ShellDriverTagTableColumn;
import cn.oyzh.easyshell.fx.driver.ShellDriverTypeComboBox;
import cn.oyzh.fx.plus.ext.FXMLResult;
import cn.oyzh.fx.plus.ext.FXMLLoaderExt;
import javafx.application.Platform;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.control.ComboBox;
import javafx.scene.layout.Region;
import org.junit.BeforeClass;
import org.junit.Test;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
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
import cn.oyzh.easyshell.controller.driver.ShellDriverVersionController;
import cn.oyzh.easyshell.driver.ShellDriverItem;
import cn.oyzh.easyshell.driver.ShellProtocolDriverRegistry;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.domain.ShellJumpConfig;
import cn.oyzh.easyshell.domain.ShellProxyConfig;
import cn.oyzh.easyshell.fx.driver.ShellDriverPathField;
import cn.oyzh.easyshell.fx.driver.ShellDriverUnifiedStatusTableColumn;
import cn.oyzh.easyshell.fx.jump.ShellJumpProviderPane;
import cn.oyzh.easyshell.fx.proxy.ShellProxyProviderPane;
import cn.oyzh.common.driver.DriverPackage;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.fx.db.driver.JdbcDriver;
import cn.oyzh.fx.db.driver.JdbcDriverVersion;
import cn.oyzh.fx.plus.gui.text.field.ClearableTextField;
import cn.oyzh.fx.plus.controls.label.FXLabel;
import cn.oyzh.fx.plus.controls.table.FXTableColumn;
import cn.oyzh.fx.plus.flex.FlexAdapter;
import cn.oyzh.fx.plus.flex.FlexUtil;
import cn.oyzh.i18n.I18nResourceBundle;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * 驱动管理页 FXML 装载测试。
 *
 * @author oyzh
 * @since 2026-11-29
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
                assertEquals("name", ((FXTableColumn<?, ?>)
                        tableView.getColumns().get(0)).getValueName());
                // 协议列只显示协议标签，厂商只是后端、不再单独占标签
                assertTrue(tableView.getColumns().get(1) instanceof ShellDriverTagTableColumn);
                // 第 3、4、5 列是已安装版本、要求版本、默认版本，都是普通文本列
                assertEquals("installedText", ((FXTableColumn<?, ?>)
                        tableView.getColumns().get(2)).getValueName());
                // 已装版本列要放得下逗号拼接的多个版本，比只会放单个驱动名称的名称列更宽
                double nameWidth = tableView.getColumns().get(0).getPrefWidth();
                double installedWidth = tableView.getColumns().get(2).getPrefWidth();
                assertTrue("已安装版本列 " + installedWidth + " 应宽于名称列 " + nameWidth,
                        installedWidth > nameWidth);
                assertEquals("requiredText", ((FXTableColumn<?, ?>)
                        tableView.getColumns().get(3)).getValueName());
                assertEquals("defaultVersionText", ((FXTableColumn<?, ?>)
                        tableView.getColumns().get(4)).getValueName());
                // 状态列按已安装 / 未安装 / 需升级上色
                assertTrue(tableView.getColumns().get(6)
                        instanceof ShellDriverUnifiedStatusTableColumn);
                // 操作列两个动作：安装或升级、已安装版本列表
                assertTrue(tableView.getColumns().get(7) instanceof ShellDriverActionTableColumn);
                // 列宽合计要装得进内容区，否则表格底部出现横向滚动条：
                // 内容区 = 预设宽 - 左右内边距（22*2）- 表格边框与竖向滚动条（约 18）
                Region page = (Region) result.getNode();
                double pageWidth = page.getPrefWidth();
                assertTrue("页面预设宽没有生效：" + pageWidth, pageWidth > 0);
                // 表格宽由 flexWidth 去掉左右内边距得到；列里用 flexWidth 的列按表格宽折算，
                // 其余列取 prefWidth，两者相加才是真正渲染出来的列宽合计
                double tableWidth = pageWidth - 44;
                double totalWidth = 0;
                for (javafx.scene.control.TableColumn<?, ?> column : tableView.getColumns()) {
                    double width = column.getPrefWidth();
                    if (column instanceof FlexAdapter flex
                            && StringUtil.isNotBlank(flex.getFlexWidth())) {
                        width = FlexUtil.compute(flex.getFlexWidth(), tableWidth);
                    }
                    totalWidth += width;
                }
                assertTrue("列宽合计 " + totalWidth + " 超出内容区 " + (pageWidth - 44)
                        + "，会出现横向滚动条", totalWidth <= pageWidth - 44 - 18);
                // 反过来也不能太窄：剩余空白太大看着就是「操作列很宽」，右侧空一大片
                assertTrue("列宽合计 " + totalWidth + " 距内容区 " + (pageWidth - 44)
                        + " 太远，右侧会留大片空白", totalWidth >= pageWidth - 44 - 18 - 80);
                Field searchField = ShellDriverController.class.getDeclaredField("searchField");
                searchField.setAccessible(true);
                ClearableTextField field =
                        (ClearableTextField) searchField.get(result.getController());
                assertNotNull(field);
                // 连接表单「管理」按钮带过来的关键字直接落在搜索框里
                ((ShellDriverController) result.getController()).applyKeyword("zookeeper");
                assertEquals("zookeeper", field.getText());
                ((ShellDriverController) result.getController()).applyKeyword(null);
                assertEquals("", field.getText());
                // 类型、状态过滤下拉默认选中「全部」
                Field typeFilterField = ShellDriverController.class.getDeclaredField("typeFilter");
                typeFilterField.setAccessible(true);
                ShellDriverTypeFilterComboBox typeFilter =
                        (ShellDriverTypeFilterComboBox) typeFilterField.get(result.getController());
                assertNotNull(typeFilter);
                assertEquals(3, typeFilter.getItems().size());
                assertEquals(ShellDriverTypeFilter.ALL, typeFilter.value());
                Field statusFilterField = ShellDriverController.class.getDeclaredField("statusFilter");
                statusFilterField.setAccessible(true);
                ShellDriverStatusFilterComboBox statusFilter =
                        (ShellDriverStatusFilterComboBox) statusFilterField.get(result.getController());
                assertNotNull(statusFilter);
                assertEquals(5, statusFilter.getItems().size());
                assertEquals(ShellDriverStatusFilter.ALL, statusFilter.value());
                // 标签过滤下拉：全部标签 / 标准标签 / 兼容标签
                Field tagFilterField = ShellDriverController.class.getDeclaredField("tagFilter");
                tagFilterField.setAccessible(true);
                ShellDriverTagFilterComboBox tagFilter =
                        (ShellDriverTagFilterComboBox) tagFilterField.get(result.getController());
                assertNotNull(tagFilter);
                assertEquals(3, tagFilter.getItems().size());
                assertEquals(ShellDriverTagFilter.ALL, tagFilter.value());
                Field installButton = ShellDriverController.class.getDeclaredField("installButton");
                installButton.setAccessible(true);
                assertNotNull(installButton.get(result.getController()));
                // 一键安装与一键升级都在顶部工具栏，不放在单个驱动行的操作列里
                Field quickInstallButton = ShellDriverController.class.getDeclaredField("quickInstallButton");
                quickInstallButton.setAccessible(true);
                assertNotNull(quickInstallButton.get(result.getController()));
                Field quickUpgradeButton = ShellDriverController.class.getDeclaredField("quickUpgradeButton");
                quickUpgradeButton.setAccessible(true);
                assertNotNull(quickUpgradeButton.get(result.getController()));
                Field importButtonField = ShellDriverController.class.getDeclaredField("importButton");
                importButtonField.setAccessible(true);
                assertNotNull(importButtonField.get(result.getController()));
                Field refreshButtonField = ShellDriverController.class.getDeclaredField("refreshButton");
                refreshButtonField.setAccessible(true);
                assertNotNull(refreshButtonField.get(result.getController()));
                Field progressCardField = ShellDriverController.class.getDeclaredField("upgradeProgressCard");
                progressCardField.setAccessible(true);
                Region progressCard = (Region) progressCardField.get(result.getController());
                assertNotNull(progressCard);
                assertFalse(progressCard.isVisible());
                assertFalse(progressCard.isManaged());
                Field progressLabelField = ShellDriverController.class.getDeclaredField("upgradeProgressLabel");
                progressLabelField.setAccessible(true);
                assertNotNull(progressLabelField.get(result.getController()));
                Field progressBarField = ShellDriverController.class.getDeclaredField("upgradeProgressBar");
                progressBarField.setAccessible(true);
                assertNotNull(progressBarField.get(result.getController()));
                // 批量升级期间禁用过滤、导入、刷新、表格，并显示进度卡片
                Method setBatchUpgrading = ShellDriverController.class
                        .getDeclaredMethod("setBatchUpgrading", boolean.class);
                setBatchUpgrading.setAccessible(true);
                setBatchUpgrading.invoke(result.getController(), true);
                assertTrue(field.isDisabled());
                assertTrue(typeFilter.isDisabled());
                assertTrue(statusFilter.isDisabled());
                assertTrue(tagFilter.isDisabled());
                assertTrue(((javafx.scene.Node) importButtonField.get(result.getController())).isDisabled());
                assertTrue(((javafx.scene.Node) refreshButtonField.get(result.getController())).isDisabled());
                assertTrue(((javafx.scene.Node) quickInstallButton.get(result.getController())).isDisabled());
                assertTrue(tableView.isDisabled());
                assertTrue(progressCard.isVisible());
                assertTrue(progressCard.isManaged());
                setBatchUpgrading.invoke(result.getController(), false);
                assertFalse(field.isDisabled());
                assertFalse(typeFilter.isDisabled());
                assertFalse(statusFilter.isDisabled());
                assertFalse(tagFilter.isDisabled());
                assertFalse(((javafx.scene.Node) importButtonField.get(result.getController())).isDisabled());
                assertFalse(((javafx.scene.Node) refreshButtonField.get(result.getController())).isDisabled());
                assertFalse(tableView.isDisabled());
                assertFalse(progressCard.isVisible());
                assertFalse(progressCard.isManaged());
                Field totalCountLabel = ShellDriverController.class.getDeclaredField("totalCountLabel");
                totalCountLabel.setAccessible(true);
                assertNotNull(totalCountLabel.get(result.getController()));
                Field installedCountLabel = ShellDriverController.class.getDeclaredField("installedCountLabel");
                installedCountLabel.setAccessible(true);
                assertNotNull(installedCountLabel.get(result.getController()));
                Field occupiedSizeLabel = ShellDriverController.class.getDeclaredField("occupiedSizeLabel");
                occupiedSizeLabel.setAccessible(true);
                assertNotNull(occupiedSizeLabel.get(result.getController()));
                assertNotNull(ShellDriverFxmlTest.class.getResource("/css/driver/driver.css"));

                FXMLResult importPage = FXMLLoaderExt.loadFromUrl("/fxml/driver/shellDriverImport.fxml");
                assertTrue(importPage.getController() instanceof ShellDriverImportController);
                Field pathField = ShellDriverImportController.class.getDeclaredField("pathField");
                pathField.setAccessible(true);
                assertNotNull(pathField.get(importPage.getController()));
                Field typeCombo = ShellDriverImportController.class.getDeclaredField("typeCombo");
                typeCombo.setAccessible(true);
                ShellDriverTypeComboBox inferredType = (ShellDriverTypeComboBox) typeCombo.get(importPage.getController());
                ((ShellDriverPathField) pathField.get(importPage.getController()))
                        .setText("/tmp/h2-1.4.200.jar");
                assertEquals("H2", inferredType.value().value());
                ((ShellDriverPathField) pathField.get(importPage.getController()))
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
                FXLabel progress =
                        (FXLabel) progressLabel.get(installPage.getController());
                // 进度文案要能压缩，避免长文本把安装页撑宽
                assertEquals(0, progress.getMinWidth(), 0);
                assertFalse(progress.isWrapText());
                // 选择版本阶段不显示占位提示，进度区留到真正下载时再用
                assertEquals("", progress.getText());
                // 安装期间驱动、服务端版本、可选版本三个下拉与主按钮都要禁用
                ShellDriverInstallGroup installGroup = ShellDriverInstallGroup.ofProtocol(
                        ShellProtocolDriverRegistry.INSTANCE.findByProtocol("poi"));
                Field groupField = ShellDriverInstallController.class.getDeclaredField("group");
                groupField.setAccessible(true);
                groupField.set(installPage.getController(), installGroup);
                Field driverComboField = ShellDriverInstallController.class.getDeclaredField("driverCombo");
                driverComboField.setAccessible(true);
                Field versionComboField = ShellDriverInstallController.class.getDeclaredField("versionCombo");
                versionComboField.setAccessible(true);
                Field installButtonField = ShellDriverInstallController.class.getDeclaredField("installButton");
                installButtonField.setAccessible(true);
                @SuppressWarnings("unchecked")
                ComboBox<ShellDriverInstallGroup.Variant> installServerCombo =
                        (ComboBox<ShellDriverInstallGroup.Variant>) serverCombo.get(installPage.getController());
                installServerCombo.getItems().setAll(installGroup.variants());
                Method setInstalling = ShellDriverInstallController.class
                        .getDeclaredMethod("setInstalling", boolean.class);
                setInstalling.setAccessible(true);
                setInstalling.invoke(installPage.getController(), true);
                assertTrue(((Node) driverComboField.get(installPage.getController())).isDisabled());
                assertTrue(installServerCombo.isDisabled());
                assertTrue(((Node) versionComboField.get(installPage.getController())).isDisabled());
                assertTrue(((Node) installButtonField.get(installPage.getController())).isDisabled());
                setInstalling.invoke(installPage.getController(), false);
                assertFalse(((Node) driverComboField.get(installPage.getController())).isDisabled());
                assertFalse(installServerCombo.isDisabled());

                FXMLResult versionPage = FXMLLoaderExt.loadFromUrl("/fxml/driver/shellDriverVersion.fxml");
                assertTrue(versionPage.getController()
                        instanceof ShellDriverVersionController);
                Field versionTableField = ShellDriverVersionController.class
                        .getDeclaredField("versionTable");
                versionTableField.setAccessible(true);
                javafx.scene.control.TableView<?> versionTable =
                        (javafx.scene.control.TableView<?>) versionTableField.get(versionPage.getController());
                // 版本行要显示「这一版支持哪个范围的服务端」与「文件大小」，否则多版本并存时看不出该用哪个、占多大
                assertEquals(7, versionTable.getColumns().size());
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
                "/fxml/connect/h2/shellUpdateH2Connect.fxml",
                "/fxml/connect/clickhouse/shellAddClickhouseConnect.fxml",
                "/fxml/connect/clickhouse/shellUpdateClickhouseConnect.fxml",
                "/fxml/connect/questdb/shellAddQuestdbConnect.fxml",
                "/fxml/connect/questdb/shellUpdateQuestdbConnect.fxml"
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
                "/fxml/connect/tendis/shellAddTendisConnect.fxml:tendis",
                "/fxml/connect/tendis/shellUpdateTendisConnect.fxml:tendis",
                "/fxml/connect/garnet/shellAddGarnetConnect.fxml:garnet",
                "/fxml/connect/garnet/shellUpdateGarnetConnect.fxml:garnet",
                "/fxml/connect/kvrocks/shellAddKVRocksConnect.fxml:kvrocks",
                "/fxml/connect/kvrocks/shellUpdateKVRocksConnect.fxml:kvrocks",
                "/fxml/connect/dragonfly/shellAddDragonflyConnect.fxml:dragonfly",
                "/fxml/connect/dragonfly/shellUpdateDragonflyConnect.fxml:dragonfly",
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
                "/fxml/connect/zk/shellUpdateZKConnect.fxml:zookeeper",
                "/fxml/connect/ipmi/shellAddIpmiConnect.fxml:ipmi",
                "/fxml/connect/ipmi/shellUpdateIpmiConnect.fxml:ipmi"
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
        assertEquals(98, proxyForms);
        assertEquals(76, jumpForms);

        // 所有“修改连接”入口必须传递到控制器读取的 shellConnect 属性，避免窗口只显示默认值
        String factory = Files.readString(Paths.get("src/main/java/cn/oyzh/easyshell/util/ShellViewFactory.java"), StandardCharsets.UTF_8);
        java.util.regex.Matcher matcher = java.util.regex.Pattern
                .compile("public static void update\\w*Connect\\s*\\([^)]*\\)\\s*\\{([\\s\\S]*?)\\n    \\}")
                .matcher(factory);
        int updateMethods = 0;
        while (matcher.find()) {
            updateMethods++;
            String body = matcher.group(1);
            assertTrue("修改连接入口未传递 shellConnect 属性: " + body,
                    body.contains("\"shellConnect\""));
            assertFalse("修改连接入口不应继续传递旧的 connect 属性: " + body,
                    body.contains("setProp(\"connect\""));
        }
        assertTrue("未扫描到修改连接入口", updateMethods > 50);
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
                    loader.setResources(I18nResourceBundle.INSTANCE);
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
                ShellProxyProviderPane proxy =
                        new ShellProxyProviderPane();
                ShellConnect connect = new ShellConnect();
                ShellProxyConfig config = new ShellProxyConfig();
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
                ShellProxyConfig applied = proxy.getConfig(connect);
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

                ShellJumpProviderPane jump =
                        new ShellJumpProviderPane();
                ShellJumpConfig jumpConfig = new ShellJumpConfig();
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
     * 类型与状态过滤可以单独或组合生效，并与搜索关键字叠加。
     *
     * @throws Exception 异常
     */
    @Test
    public void typeAndStatusFiltersNarrowDriverList() throws Exception {
        AtomicReference<Throwable> error = new AtomicReference<>();
        CountDownLatch done = new CountDownLatch(1);
        Platform.runLater(() -> {
            try {
                FXMLResult result = FXMLLoaderExt.loadFromUrl("/fxml/driver/shellDriver.fxml");
                ShellDriverController controller = (ShellDriverController) result.getController();
                // 构造五种组合：JDBC/协议 × 已安装/未安装/需升级
                ShellDriverItem jdbcInstalled = ShellDriverItem.of(
                        jdbcLine("h2-installed", "H2", "H2", "2.4.240", "2.4.240"));
                ShellDriverItem jdbcUpgrade = ShellDriverItem.of(
                        jdbcLine("mysql-upgrade", "MySQL", "MYSQL", "8.4.0", "8.0.33"));
                ShellDriverItem jdbcMissing = ShellDriverItem.of(
                        jdbcLine("sqlite-missing", "SQLite", "SQLITE", "3.49.1", null));
                DriverPackage ftp = ShellProtocolDriverRegistry.INSTANCE.findByProtocol("ftp");
                assertNotNull(ftp);
                ShellDriverItem protocolInstalled = ShellDriverItem.of(ftp, null,
                        List.of(ftp.getVersion()), "remote");
                ShellDriverItem protocolMissing = ShellDriverItem.of(ftp, null,
                        List.of(), "remote");
                ShellDriverItem protocolInvalid = ShellDriverItem.of(ftp, null,
                        List.of(ftp.getVersion()), "remote", null, null, true);
                assertEquals(ShellDriverItem.Status.INSTALLED, jdbcInstalled.getStatus());
                assertEquals(ShellDriverItem.Status.UPGRADE, jdbcUpgrade.getStatus());
                assertEquals(ShellDriverItem.Status.MISSING, jdbcMissing.getStatus());
                assertEquals(ShellDriverItem.Status.INSTALLED, protocolInstalled.getStatus());
                assertEquals(ShellDriverItem.Status.MISSING, protocolMissing.getStatus());
                assertEquals(ShellDriverItem.Status.INVALID, protocolInvalid.getStatus());

                Field allItemsField = ShellDriverController.class.getDeclaredField("allItems");
                allItemsField.setAccessible(true);
                allItemsField.set(controller, new java.util.ArrayList<>(List.of(
                        jdbcInstalled, jdbcUpgrade, jdbcMissing,
                        protocolInstalled, protocolMissing, protocolInvalid)));
                Method bindListeners = ShellDriverController.class.getDeclaredMethod("bindListeners");
                bindListeners.setAccessible(true);
                bindListeners.invoke(controller);
                Method applyFilter = ShellDriverController.class.getDeclaredMethod("applyFilter");
                applyFilter.setAccessible(true);
                applyFilter.invoke(controller);

                Field tableField = ShellDriverController.class.getDeclaredField("driverTable");
                tableField.setAccessible(true);
                ShellDriverUnifiedTableView table = (ShellDriverUnifiedTableView) tableField.get(controller);
                assertEquals(6, table.getItems().size());

                Field typeField = ShellDriverController.class.getDeclaredField("typeFilter");
                typeField.setAccessible(true);
                ShellDriverTypeFilterComboBox typeFilter =
                        (ShellDriverTypeFilterComboBox) typeField.get(controller);
                Field statusField = ShellDriverController.class.getDeclaredField("statusFilter");
                statusField.setAccessible(true);
                ShellDriverStatusFilterComboBox statusFilter =
                        (ShellDriverStatusFilterComboBox) statusField.get(controller);
                Field searchField = ShellDriverController.class.getDeclaredField("searchField");
                searchField.setAccessible(true);
                ClearableTextField search = (ClearableTextField) searchField.get(controller);

                // 仅类型：JDBC 3 条，协议 3 条
                typeFilter.getSelectionModel().select(ShellDriverTypeFilter.JDBC);
                assertEquals(3, table.getItems().size());
                assertTrue(table.getItems().stream().noneMatch(ShellDriverItem::isProtocol));
                typeFilter.getSelectionModel().select(ShellDriverTypeFilter.PROTOCOL);
                assertEquals(3, table.getItems().size());
                assertTrue(table.getItems().stream().allMatch(ShellDriverItem::isProtocol));

                // 类型 + 状态组合
                statusFilter.getSelectionModel().select(ShellDriverStatusFilter.INSTALLED);
                assertEquals(1, table.getItems().size());
                assertEquals(protocolInstalled, table.getItems().getFirst());
                typeFilter.getSelectionModel().select(ShellDriverTypeFilter.JDBC);
                assertEquals(1, table.getItems().size());
                assertEquals(jdbcInstalled, table.getItems().getFirst());
                statusFilter.getSelectionModel().select(ShellDriverStatusFilter.UPGRADE);
                assertEquals(1, table.getItems().size());
                assertEquals(jdbcUpgrade, table.getItems().getFirst());
                statusFilter.getSelectionModel().select(ShellDriverStatusFilter.MISSING);
                assertEquals(1, table.getItems().size());
                assertEquals(jdbcMissing, table.getItems().getFirst());
                // 失效状态单独可筛：外置协议驱动文件缺失/损坏时归到这里
                typeFilter.getSelectionModel().select(ShellDriverTypeFilter.ALL);
                statusFilter.getSelectionModel().select(ShellDriverStatusFilter.INVALID);
                assertEquals(1, table.getItems().size());
                assertEquals(protocolInvalid, table.getItems().getFirst());

                // 叠加搜索关键字：类型+状态命中后再按名称/类型收窄
                statusFilter.getSelectionModel().select(ShellDriverStatusFilter.ALL);
                typeFilter.getSelectionModel().select(ShellDriverTypeFilter.ALL);
                assertEquals(6, table.getItems().size());
                search.setText("mysql");
                assertEquals(1, table.getItems().size());
                assertEquals(jdbcUpgrade, table.getItems().getFirst());
                search.setText("");
                assertEquals(6, table.getItems().size());
                // 顶部统计：全部驱动数量不受筛选影响，已安装按安装状态统计
                Field totalCountField = ShellDriverController.class.getDeclaredField("totalCountLabel");
                totalCountField.setAccessible(true);
                FXLabel totalCount = (FXLabel) totalCountField.get(controller);
                Field installedCountField = ShellDriverController.class.getDeclaredField("installedCountLabel");
                installedCountField.setAccessible(true);
                FXLabel installedCount = (FXLabel) installedCountField.get(controller);
                Field quickInstallField = ShellDriverController.class.getDeclaredField("quickInstallButton");
                quickInstallField.setAccessible(true);
                javafx.scene.Node quickInstall = (javafx.scene.Node) quickInstallField.get(controller);
                assertEquals("6", totalCount.getText());
                assertEquals("2", installedCount.getText());
                assertFalse(quickInstall.isDisabled());
                // 只保留已安装驱动时一键安装没有可处理目标
                allItemsField.set(controller, new java.util.ArrayList<>(
                        List.of(jdbcInstalled, protocolInstalled)));
                applyFilter.invoke(controller);
                assertEquals("2", totalCount.getText());
                assertEquals("2", installedCount.getText());
                assertTrue(quickInstall.isDisabled());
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
     * 标签过滤：默认全部；选中「标准」只保留带 standard 标签的驱动，选中「兼容」只保留带
     * compat 标签的驱动；每个驱动只有其中一个标签。
     *
     * @throws Exception 异常
     */
    @Test
    public void tagFilterNarrowsDriverListToStandardOrCompat() throws Exception {
        AtomicReference<Throwable> error = new AtomicReference<>();
        CountDownLatch done = new CountDownLatch(1);
        Platform.runLater(() -> {
            try {
                FXMLResult result = FXMLLoaderExt.loadFromUrl("/fxml/driver/shellDriver.fxml");
                ShellDriverController controller = (ShellDriverController) result.getController();
                JdbcDriver compatDriver = jdbcLine("h2-compat", "H2 Compat", "H2", "2.4.240", "2.4.240");
                compatDriver.setTags(java.util.List.of("compat"));
                JdbcDriver standardDriver = jdbcLine("mysql-standard", "MySQL", "MYSQL", "8.4.0", "8.4.0");
                standardDriver.setTags(java.util.List.of("standard"));
                JdbcDriver plainDriver = jdbcLine("sqlite-plain", "SQLite", "SQLITE", "3.45.0", null);
                ShellDriverItem compatItem = ShellDriverItem.of(compatDriver);
                ShellDriverItem standardItem = ShellDriverItem.of(standardDriver);
                ShellDriverItem plainItem = ShellDriverItem.of(plainDriver);

                Field allItemsField = ShellDriverController.class.getDeclaredField("allItems");
                allItemsField.setAccessible(true);
                allItemsField.set(controller, new java.util.ArrayList<>(
                        List.of(compatItem, standardItem, plainItem)));
                Method bindListeners = ShellDriverController.class.getDeclaredMethod("bindListeners");
                bindListeners.setAccessible(true);
                bindListeners.invoke(controller);
                Method applyFilter = ShellDriverController.class.getDeclaredMethod("applyFilter");
                applyFilter.setAccessible(true);
                applyFilter.invoke(controller);

                Field tableField = ShellDriverController.class.getDeclaredField("driverTable");
                tableField.setAccessible(true);
                ShellDriverUnifiedTableView table =
                        (ShellDriverUnifiedTableView) tableField.get(controller);
                Field tagField = ShellDriverController.class.getDeclaredField("tagFilter");
                tagField.setAccessible(true);
                ShellDriverTagFilterComboBox tagFilter =
                        (ShellDriverTagFilterComboBox) tagField.get(controller);

                assertEquals(3, table.getItems().size());
                tagFilter.getSelectionModel().select(ShellDriverTagFilter.COMPAT);
                assertEquals(1, table.getItems().size());
                assertEquals(compatItem, table.getItems().getFirst());
                tagFilter.getSelectionModel().select(ShellDriverTagFilter.STANDARD);
                // 未声明标签的旧数据按标准处理，因此标准过滤同时命中显式标准与未声明驱动
                assertEquals(2, table.getItems().size());
                assertTrue(table.getItems().contains(standardItem));
                assertTrue(table.getItems().contains(plainItem));
                tagFilter.getSelectionModel().select(ShellDriverTagFilter.ALL);
                assertEquals(3, table.getItems().size());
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
     * 构造一条 JDBC 驱动，带可选的已安装版本。
     */
    private static JdbcDriver jdbcLine(String id, String name, String type,
                                       String required, String installedVersion) {
        JdbcDriver driver = new JdbcDriver();
        driver.setId(id);
        driver.setName(name);
        driver.setType(type);
        driver.setLatestVersion(required);
        List<JdbcDriverVersion> versions = new java.util.ArrayList<>();
        if (installedVersion != null) {
            JdbcDriverVersion version = new JdbcDriverVersion();
            version.setVersion(installedVersion);
            version.setInstalled(true);
            versions.add(version);
        }
        driver.setVersions(versions);
        return driver;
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
