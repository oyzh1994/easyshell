package cn.oyzh.easyshell.h2;

import cn.oyzh.fx.db.generator.DBSequenceCreateSqlGenerator;
import cn.oyzh.fx.db.generator.DBSequenceAlertSqlGenerator;
import cn.oyzh.easyshell.db.info.ShellInfoSequence;
import cn.oyzh.easyshell.db.sequence.ShellSequenceTarget;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.h2.generator.sequence.H2SequenceAlertSqlGenerator;
import cn.oyzh.easyshell.h2.generator.sequence.H2SequenceCreateSqlGenerator;
import cn.oyzh.easyshell.h2.object.H2Schema;
import cn.oyzh.easyshell.h2.object.H2Sequence;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.easyshell.tabs.h2.ShellH2TabPane;
import cn.oyzh.easyshell.trees.db.object.ShellDBSequenceTreeItem;
import cn.oyzh.easyshell.trees.h2.schema.ShellH2SchemaTreeItem;
import cn.oyzh.fx.db.param.DBSequenceAlertParam;
import cn.oyzh.fx.db.param.DBSequenceCreateParam;
import cn.oyzh.fx.db.sequence.DBSequence;
import cn.oyzh.fx.plus.gui.tree.view.RichTreeView;
import cn.oyzh.i18n.I18nHelper;
import javafx.application.Platform;
import javafx.scene.control.MenuItem;
import org.junit.BeforeClass;
import org.junit.Test;

import java.lang.reflect.Method;
import java.math.BigInteger;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Supplier;
import cn.oyzh.easyshell.trees.db.group.ShellDBSequencesTreeItem;
import cn.oyzh.easyshell.trees.db.scope.ShellDBScopeTarget;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.param.DBSequenceSelectParam;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

/**
 * H2 序列设计页统一到公共设计页后的回归测试。
 *
 * @author oyzh
 * @since 2026-12-14
 */
public class H2SequenceDesignUnificationTest {

    @BeforeClass
    public static void initFx() {
        JavaFxToolkitSupport.ensureStarted();
    }

    /** 模式节点承接公共设计页的 SQL 预览与方言能力。 */
    @Test
    public void schemaTargetProvidesSequencePreviewSql() throws Throwable {
        onFx(() -> {
            ShellH2SchemaTreeItem item = schemaItem("DEMO");

            H2Sequence created = new H2Sequence();
            created.setName("S1");
            created.setSchema("DEMO");
            created.setCurrentVal(BigInteger.ONE);
            created.setIncrementBy(BigInteger.ONE);
            DBSequenceCreateParam<H2Sequence> createParam = new DBSequenceCreateParam<>("db", "DEMO");
            createParam.setSequence(created);
            String createSql = item.createSequenceSql(createParam);
            assertTrue("创建预览应限定模式与名称：" + createSql,
                    createSql.contains("CREATE SEQUENCE \"DEMO\".\"S1\""));
            assertTrue("创建预览应含 START WITH：" + createSql, createSql.contains("START WITH 1"));
            assertTrue("创建预览应含 INCREMENT BY：" + createSql, createSql.contains("INCREMENT BY 1"));

            H2Sequence target = new H2Sequence();
            target.setName("S1");
            target.setSchema("DEMO");
            target.setCurrentVal(BigInteger.TEN);
            DBSequenceAlertParam<H2Sequence> alertParam = new DBSequenceAlertParam<>("db", "DEMO");
            alertParam.setSequence(target);
            String alertSql = item.alertSequenceSql(alertParam);
            assertTrue("修改预览应限定模式与名称：" + alertSql,
                    alertSql.contains("ALTER SEQUENCE \"DEMO\".\"S1\""));
            assertTrue("公共模板方法不带原对象时仍须生成 RESTART：" + alertSql,
                    alertSql.contains("RESTART WITH 10"));
            return null;
        });
    }

    /** 新建预览时序列尚无名/无模式，须从公共参数补齐，避免落到默认模式。 */
    @Test
    public void createPreviewFallsBackToParamSchemaAndName() throws Throwable {
        onFx(() -> {
            ShellH2SchemaTreeItem item = schemaItem("DEMO");
            H2Sequence created = new H2Sequence();
            created.setCurrentVal(BigInteger.ONE);
            DBSequenceCreateParam<H2Sequence> param = new DBSequenceCreateParam<>("db", "DEMO");
            param.setSequence(created);
            param.setSequenceName("UNNAMED_SEQUENCE");
            String sql = item.createSequenceSql(param);
            assertTrue("应使用参数模式与占位名：" + sql,
                    sql.contains("CREATE SEQUENCE \"DEMO\".\"UNNAMED_SEQUENCE\""));
            return null;
        });
    }

    /** H2 无 ORDER 选项，新建默认值与旧独立设计页一致。 */
    @Test
    public void sequenceCapabilitiesMatchH2Dialect() throws Throwable {
        onFx(() -> {
            ShellH2SchemaTreeItem item = schemaItem("DEMO");
            assertFalse("H2 序列不支持 ORDER", item.supportsSequenceOrder());
            DBSequence defaults = item.newSequence();
            item.applySequenceDefaults(defaults);
            assertEquals(BigInteger.ONE, defaults.getCurrentVal());
            assertEquals(BigInteger.ONE, defaults.getIncrementBy());
            return null;
        });
    }

    /** H2 序列生成器必须复用 fx-db 基类，公共保存路径必须支持携带原序列。 */
    @Test
    public void sequenceGeneratorReusesDBSqlGeneratorAndClientParam() throws Exception {
        assertTrue("H2 创建序列生成器应继承 DBSequenceCreateSqlGenerator",
                DBSequenceCreateSqlGenerator.class.isAssignableFrom(H2SequenceCreateSqlGenerator.class));
        assertTrue("H2 修改序列生成器应继承 DBSequenceAlertSqlGenerator",
                DBSequenceAlertSqlGenerator.class.isAssignableFrom(H2SequenceAlertSqlGenerator.class));
        assertEquals(DBDialect.H2, new H2SequenceCreateSqlGenerator().getDialect());
        assertEquals(DBDialect.H2, new H2SequenceAlertSqlGenerator().getDialect());
        assertNotNull("公共模板方法应允许把原序列交给 DBClient",
                ShellDBScopeTarget.class.getMethod(
                        "alertSequence", DBSequence.class, DBSequence.class));
    }

    /** 公共设计页保存修改由 DBClient 参数携带 originalSequence，H2 生成器据此生成 ALTER。 */
    @Test
    public void alertSequenceUsesOriginalSequenceFromDBClientParam() throws Throwable {
        Path tempDir = Files.createTempDirectory("easyshell-h2-seq-unify-");
        ShellH2Client client = null;
        try {
            try {
                Class.forName("cn.oyzh.easyshell.driver.ShellJdbcDriverContext");
            } catch (ClassNotFoundException ignored) {
            }
            client = new ShellH2Client(connect(tempDir.resolve("db")));
            client.start(5);
            String schema = client.schema();
            client.executeSqlSimple(null, schema,
                    "CREATE SEQUENCE \"SEQ_UNIFY\" START WITH 1 INCREMENT BY 1 MINVALUE 1 MAXVALUE 100");

            H2Sequence original = new H2Sequence();
            original.setName("SEQ_UNIFY");
            original.setSchema(schema);
            original.setCurrentVal(BigInteger.ONE);
            original.setMinVal(BigInteger.ONE);
            original.setMaxVal(BigInteger.valueOf(100));
            original.setIncrementBy(BigInteger.ONE);

            H2Sequence target = new H2Sequence();
            target.setName("SEQ_UNIFY");
            target.setSchema(schema);
            target.setCurrentVal(BigInteger.TEN);
            target.setMinVal(BigInteger.ONE);
            target.setMaxVal(BigInteger.valueOf(100));
            target.setIncrementBy(BigInteger.ONE);

            DBSequenceAlertParam<H2Sequence> param = new DBSequenceAlertParam<>(null, schema);
            param.setSequence(target);
            param.setOriginalSequence(original);
            assertNotNull("DBClient 参数应携带原序列", param.getOriginalSequence());
            assertTrue("生成器应基于原值产生 RESTART",
                    DBSequenceAlertSqlGenerator.generateSql(param, H2SequenceAlertSqlGenerator.class).stream()
                            .anyMatch(sql -> sql.contains("RESTART WITH 10")));
            client.alertSequence(param);

            H2Sequence saved = client.selectSequence(
                    new DBSequenceSelectParam(null, schema, "SEQ_UNIFY"));
            assertNotNull("修改后应能回读序列", saved);
            assertEquals("公共路径应能写入当前值", BigInteger.TEN, saved.getCurrentVal());
        } finally {
            if (client != null) {
                client.close();
            }
            Files.walk(tempDir).sorted(Comparator.reverseOrder()).forEach(path -> path.toFile().delete());
        }
    }

    /** 序列节点右键菜单与其它方言一致提供信息入口，信息数据含 H2 重建的 DDL。 */
    @Test
    public void sequenceNodeExposesInfoMenuAndLoadsH2Ddl() throws Throwable {
        Path tempDir = Files.createTempDirectory("easyshell-h2-seq-info-");
        ShellH2Client client = null;
        try {
            try {
                Class.forName("cn.oyzh.easyshell.driver.ShellJdbcDriverContext");
            } catch (ClassNotFoundException ignored) {
            }
            client = new ShellH2Client(connect(tempDir.resolve("db")));
            client.start(5);
            String schema = client.schema();
            client.executeSqlSimple(null, schema,
                    "CREATE SEQUENCE \"SEQ_INFO\" START WITH 5 INCREMENT BY 2 MINVALUE 1 MAXVALUE 100");

            final ShellH2Client h2Client = client;
            onFx(() -> {
                H2Sequence value = new H2Sequence();
                value.setName("SEQ_INFO");
                value.setSchema(schema);
                ShellDBSequenceTreeItem<ShellH2Client> item = new ShellDBSequenceTreeItem<>(value, new RichTreeView()) {
                    @Override
                    public ShellH2Client client() {
                        return h2Client;
                    }

                    @Override
                    public String dbName() {
                        return null;
                    }

                    @Override
                    public String schema() {
                        return schema;
                    }
                };
                List<String> texts = item.getMenuItems().stream().map(MenuItem::getText).toList();
                assertTrue("序列右键菜单应含信息入口", texts.contains(I18nHelper.sequenceInfo()));

                try {
                    Method method = ShellDBSequenceTreeItem.class.getDeclaredMethod("loadSequenceInfo");
                    method.setAccessible(true);
                    ShellInfoSequence info = (ShellInfoSequence) method.invoke(item);
                    assertNotNull("序列信息不应为空", info);
                    assertTrue("序列信息应含 DDL", info.hasCreateDefinition());
                    assertTrue(info.getCreateDefinition().contains("CREATE SEQUENCE"));
                    assertEquals("5", info.getCurrentVal());
                } catch (ReflectiveOperationException ex) {
                    throw new RuntimeException(ex);
                }
                return null;
            });
        } finally {
            if (client != null) {
                client.close();
            }
            Files.walk(tempDir).sorted(Comparator.reverseOrder()).forEach(path -> path.toFile().delete());
        }
    }

    /** 旧独立设计页必须全文注释，TabPane 不得再引用。 */
    @Test
    public void legacyH2SequenceDesignSourcesStayFullyCommented() throws Exception {
        String[] oldSources = {
                "legacy/src/main/java/cn/oyzh/easyshell/tabs/h2/sequence/ShellH2SequenceDesignTab.java",
                "legacy/src/main/java/cn/oyzh/easyshell/tabs/h2/sequence/ShellH2SequenceDesignTabController.java",
                "legacy/src/main/resources/tabs/h2/sequence/shellH2SequenceDesignTab.fxml"
        };
        for (String source : oldSources) {
            List<String> lines = Files.readAllLines(Path.of(source));
            boolean inXmlComment = false;
            for (String line : lines) {
                String stripped = line.stripLeading();
                if (inXmlComment) {
                    if (stripped.contains("-->")) {
                        inXmlComment = false;
                    }
                    continue;
                }
                if (stripped.isBlank() || stripped.startsWith("//")) {
                    continue;
                }
                if (stripped.startsWith("<!--")) {
                    inXmlComment = !stripped.contains("-->");
                    continue;
                }
                fail(source + " 存在未注释代码，统一改造后旧页必须全文保留注释：" + line);
            }
            assertFalse(source + " 的 XML 块注释未闭合", inXmlComment);
        }
        String tabPane = Files.readString(Path.of(
                "src/main/java/cn/oyzh/easyshell/tabs/h2/ShellH2TabPane.java"));
        assertFalse("TabPane 不得再引用旧 H2 序列设计页", tabPane.contains("ShellH2SequenceDesignTab"));
    }

    /** H2 TabPane 的序列入口已切换到公共设计页签名。 */
    @Test
    public void tabPaneUsesCommonSequenceDesignTab() throws Exception {
        assertNotNull(ShellH2TabPane.class.getMethod(
                "openSequenceDesign", DBSequence.class, ShellSequenceTarget.class));
        try {
            ShellH2TabPane.class.getMethod("openSequenceDesign",
                    H2Sequence.class, ShellDBSequencesTreeItem.class);
            fail("旧独立设计页的 openSequenceDesign 签名不应保留");
        } catch (NoSuchMethodException expected) {
            // 预期：旧签名已移除
        }
    }

    private static ShellH2SchemaTreeItem schemaItem(String schema) {
        return new ShellH2SchemaTreeItem(new H2Schema(schema), new RichTreeView());
    }

    private static ShellConnect connect(Path file) {
        ShellConnect connect = new ShellConnect();
        connect.setName(file.getFileName().toString());
        connect.setType(ShellPrototype.H2);
        connect.setOsType(ShellPrototype.H2);
        connect.setHost(file.toString());
        connect.setConnectTimeOut(5);
        connect.setReadonly(false);
        connect.setEnvironment("urlMode=file\nschema=PUBLIC\ncreateIfMissing=true\n");
        return connect;
    }

    private static <T> T onFx(Supplier<T> supplier) throws Throwable {
        AtomicReference<T> result = new AtomicReference<>();
        AtomicReference<Throwable> error = new AtomicReference<>();
        CountDownLatch latch = new CountDownLatch(1);
        Platform.runLater(() -> {
            try {
                result.set(supplier.get());
            } catch (Throwable ex) {
                error.set(ex);
            } finally {
                latch.countDown();
            }
        });
        assertTrue("FX 线程执行超时", latch.await(20, TimeUnit.SECONDS));
        if (error.get() != null) {
            throw error.get();
        }
        return result.get();
    }
}
