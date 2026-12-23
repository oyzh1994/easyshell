package cn.oyzh.easyshell.db.data.ui;

import cn.oyzh.easyshell.controller.db.data.ShellDBDataTransportController;
import cn.oyzh.easyshell.db.data.adapter.ShellDataAdapter;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.fx.plus.gui.text.field.SelectTextFiled;
import cn.oyzh.fx.plus.ext.FXMLResult;
import cn.oyzh.fx.plus.ext.FXMLLoaderExt;
import cn.oyzh.i18n.I18nHelper;
import javafx.application.Platform;
import org.junit.BeforeClass;
import org.junit.Test;

import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * 数据传输库选择组件：纯过滤逻辑 + FXML 接入守卫测试。
 *
 * @author oyzh
 * @since 2026-12-14
 */
@SuppressWarnings("unchecked")
public class ShellDataDBTextFieldTest {

    private static final List<String> SCOPES = Arrays.asList(
            "EASYSHELL_SRC", "EASYSHELL_TARGET", "master", "Test_DB", "information_schema", null);

    @BeforeClass
    public static void startJavaFx() {
        JavaFxToolkitSupport.ensureStarted();
    }

    // ===== 纯过滤逻辑（无 JavaFX 依赖）=====

    @Test
    public void blankKeywordReturnsAllScopes() {
        assertEquals(SCOPES, ShellDataDBTextField.filterScopes(SCOPES, ""));
        assertEquals(SCOPES, ShellDataDBTextField.filterScopes(SCOPES, "   "));
        assertEquals(SCOPES, ShellDataDBTextField.filterScopes(SCOPES, null));
    }

    @Test
    public void filtersByKeywordCaseInsensitive() {
        assertEquals(List.of("EASYSHELL_SRC", "EASYSHELL_TARGET"),
                ShellDataDBTextField.filterScopes(SCOPES, "easyshell"));
        assertEquals(List.of("Test_DB"), ShellDataDBTextField.filterScopes(SCOPES, "test"));
        assertEquals(List.of("master"), ShellDataDBTextField.filterScopes(SCOPES, "ASTER"));
    }

    @Test
    public void noMatchReturnsEmpty() {
        assertTrue(ShellDataDBTextField.filterScopes(SCOPES, "not-exists").isEmpty());
    }

    @Test
    public void blankOrNullScopesReturnsEmpty() {
        assertTrue(ShellDataDBTextField.filterScopes(null, "x").isEmpty());
        assertTrue(ShellDataDBTextField.filterScopes(Collections.emptyList(), "x").isEmpty());
    }

    @Test
    public void filterResultIsIndependentCopy() {
        List<String> result = ShellDataDBTextField.filterScopes(SCOPES, null);
        assertEquals(SCOPES, result);
        assertFalse("空关键字应返回副本，不得复用原列表", result == SCOPES);
        result.clear();
        assertFalse("原列表不应被过滤结果清空", SCOPES.isEmpty());
    }

    // ===== FXML 接入守卫 =====

    @Test
    public void transportFxmlUsesSearchableDatabaseField() throws Throwable {
        FXMLResult result = runOnFx(() -> FXMLLoaderExt.loadFromUrl("/fxml/db/data/shellDBDataTransport.fxml"));
        assertNotNull(result.getNode());
        assertTrue(result.getController() instanceof ShellDBDataTransportController);

        for (String fieldName : new String[]{"sourceDatabase", "targetDatabase"}) {
            Object field = readField(result.getController(), fieldName);
            assertNotNull(fieldName + " 未注入", field);
            assertTrue(fieldName + " 应为可搜索输入框", field instanceof ShellDataDBTextField);
            assertTrue(fieldName + " 应继承 SelectTextFiled", field instanceof SelectTextFiled);
            assertEquals(fieldName + " 提示文本缺失", I18nHelper.pleaseSelectDatabase(), promptOf(field));
        }
    }

    // ===== init 行为（真实控件 + 桩适配器）=====

    @Test
    public void initLoadsScopesAndSelectsDefault() throws Throwable {
        runOnFx(() -> {
            ShellDataDBTextField field = new ShellDataDBTextField();
            ShellDataAdapter adapter = stubAdapter(SCOPES);
            field.init(adapter, new Object(), "EASYSHELL_TARGET");

            org.junit.Assert.assertSame("适配器未保存", adapter, field.getAdapter());
            assertEquals("默认库未选中", "EASYSHELL_TARGET", field.getSelectedItem());
            assertEquals("候选数错误", SCOPES.size(), field.getItemSize());
            return null;
        });
    }

    @Test
    public void clearItemsClearsTextAndCandidates() throws Throwable {
        runOnFx(() -> {
            ShellDataDBTextField field = new ShellDataDBTextField();
            field.init(stubAdapter(SCOPES), new Object(), "master");
            assertEquals("master", field.getSelectedItem());

            field.clearItems();
            assertEquals("文本未清空", "", field.getText());
            assertEquals("候选未清空", 0, field.getItemSize());
            return null;
        });
    }

    // ===== helpers =====

    private static ShellDataAdapter stubAdapter(List<String> scopes) {
        return (ShellDataAdapter) Proxy.newProxyInstance(
                ShellDataAdapter.class.getClassLoader(),
                new Class<?>[]{ShellDataAdapter.class},
                (proxy, method, args) -> {
                    if ("scopes".equals(method.getName())) {
                        return scopes;
                    }
                    if ("defaultScope".equals(method.getName())) {
                        return "master";
                    }
                    throw new UnsupportedOperationException(method.getName());
                });
    }

    private static Object readField(Object target, String name) throws Exception {
        Field field = target.getClass().getDeclaredField(name);
        field.setAccessible(true);
        return field.get(target);
    }

    private static String promptOf(Object field) throws Exception {
        return (String) field.getClass().getMethod("getPromptText").invoke(field);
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
        assertTrue("JavaFX task timed out", done.await(20, TimeUnit.SECONDS));
        if (error.get() != null) {
            throw error.get();
        }
        return result.get();
    }
}
