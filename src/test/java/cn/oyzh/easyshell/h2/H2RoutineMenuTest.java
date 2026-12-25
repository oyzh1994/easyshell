package cn.oyzh.easyshell.h2;

import cn.oyzh.easyshell.db.info.ShellInfoDefinition;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.h2.object.H2Routine;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.easyshell.trees.db.object.ShellDBFunctionTreeItem;
import cn.oyzh.easyshell.trees.db.object.ShellDBProcedureTreeItem;
import cn.oyzh.easyshell.trees.h2.ShellH2TreeView;
import cn.oyzh.i18n.I18nHelper;
import javafx.application.Platform;
import javafx.scene.control.MenuItem;
import org.junit.BeforeClass;
import org.junit.Test;

import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Supplier;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * H2 例程节点菜单与信息页测试。
 * <p>
 * H2 与其余关系型数据库一致，函数/过程分组及对象节点直接使用 trees/db 公共实现；
 * 本测试锁定公共节点在 H2 下的菜单文案与 DDL 重建行为。
 *
 * @author oyzh
 * @since 2026-12-14
 */
public class H2RoutineMenuTest {

    @BeforeClass
    public static void startFx() {
        JavaFxToolkitSupport.ensureStarted();
    }

    @Test
    public void procedureNodeUsesProcedureMenu() throws Throwable {
        List<String> texts = procedureMenuTexts();
        assertEquals(8, texts.size());
        assertEquals(I18nHelper.designProcedure(), texts.get(0));
        assertEquals(I18nHelper.renameProcedure(), texts.get(1));
        assertEquals(I18nHelper.deleteProcedure(), texts.get(2));
        assertEquals(I18nHelper.cloneProcedure(), texts.get(4));
        assertEquals(I18nHelper.procedureInfo(), texts.get(5));
        assertEquals(I18nHelper.copy(), texts.get(7));
    }

    @Test
    public void functionNodeUsesFunctionMenu() throws Throwable {
        List<String> texts = functionMenuTexts();
        assertEquals(8, texts.size());
        assertEquals(I18nHelper.designFunction(), texts.get(0));
        assertEquals(I18nHelper.renameFunction(), texts.get(1));
        assertEquals(I18nHelper.deleteFunction(), texts.get(2));
        assertEquals(I18nHelper.cloneFunction(), texts.get(4));
        assertEquals(I18nHelper.functionInfo(), texts.get(5));
        assertEquals(I18nHelper.copy(), texts.get(7));
    }

    @Test
    public void functionAndProcedureMenusAreDistinct() throws Throwable {
        List<String> function = functionMenuTexts();
        List<String> procedure = procedureMenuTexts();
        assertNotEquals("函数与过程的设计菜单文案不得相同", function.get(0), procedure.get(0));
        assertNotEquals("函数与过程的信息菜单文案不得相同", function.get(5), procedure.get(5));
    }

    @Test
    public void infoDataLoadsDefinitionAndDdlForFunctionAndProcedure() throws Throwable {
        Path tempDir = Files.createTempDirectory("easyshell-h2-routine-menu-");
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
                    "CREATE ALIAS MENU_FN AS 'int evaluate(int x) { return x + 1; }'");
            client.executeSqlSimple(null, schema,
                    "CREATE ALIAS MENU_PROC AS 'void run() { }'");

            ShellInfoDefinition functionInfo = loadInfo(client, schema, "MENU_FN", true);
            assertNotNull("函数信息不应为空", functionInfo);
            assertTrue("函数信息应含定义", functionInfo.hasDefinition());
            assertTrue("函数信息应含创建语句", functionInfo.hasCreateDefinition());
            assertTrue(functionInfo.getCreateDefinition().contains("CREATE ALIAS"));

            ShellInfoDefinition procedureInfo = loadInfo(client, schema, "MENU_PROC", false);
            assertNotNull("过程信息不应为空", procedureInfo);
            assertTrue("过程信息应含创建语句", procedureInfo.hasCreateDefinition());
            assertTrue(procedureInfo.getCreateDefinition().contains("CREATE ALIAS"));
        } finally {
            if (client != null) {
                client.close();
            }
            Files.walk(tempDir).sorted(Comparator.reverseOrder()).forEach(path -> path.toFile().delete());
        }
    }

    /**
     * 通过注入 client/schema 的公共节点反射加载例程信息。
     */
    private static ShellInfoDefinition loadInfo(ShellH2Client client, String schema,
                                                String name, boolean function) throws Throwable {
        return onFx(() -> {
            H2Routine routine = new H2Routine();
            routine.setType(function ? "FUNCTION" : "PROCEDURE");
            routine.setName(name);
            Object item = function
                    ? new ShellDBFunctionTreeItem<ShellH2Client>(routine, new ShellH2TreeView()) {
                        @Override
                        public ShellH2Client client() {
                            return client;
                        }

                        @Override
                        public String dbName() {
                            return null;
                        }

                        @Override
                        public String schema() {
                            return schema;
                        }
                    }
                    : new ShellDBProcedureTreeItem<ShellH2Client>(routine, new ShellH2TreeView()) {
                        @Override
                        public ShellH2Client client() {
                            return client;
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
            try {
                String methodName = function ? "loadFunctionInfo" : "loadProcedureInfo";
                Class<?> type = function ? ShellDBFunctionTreeItem.class : ShellDBProcedureTreeItem.class;
                Method method = type.getDeclaredMethod(methodName);
                method.setAccessible(true);
                return (ShellInfoDefinition) method.invoke(item);
            } catch (Exception ex) {
                throw new RuntimeException(ex);
            }
        });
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

    private static List<String> functionMenuTexts() throws Throwable {
        return onFx(() -> {
            H2Routine routine = new H2Routine();
            routine.setType("FUNCTION");
            routine.setName("R1");
            ShellDBFunctionTreeItem<ShellH2Client> item =
                    new ShellDBFunctionTreeItem<>(routine, new ShellH2TreeView());
            return item.getMenuItems().stream().map(MenuItem::getText).toList();
        });
    }

    private static List<String> procedureMenuTexts() throws Throwable {
        return onFx(() -> {
            H2Routine routine = new H2Routine();
            routine.setType("PROCEDURE");
            routine.setName("R1");
            ShellDBProcedureTreeItem<ShellH2Client> item =
                    new ShellDBProcedureTreeItem<>(routine, new ShellH2TreeView());
            return item.getMenuItems().stream().map(MenuItem::getText).toList();
        });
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
