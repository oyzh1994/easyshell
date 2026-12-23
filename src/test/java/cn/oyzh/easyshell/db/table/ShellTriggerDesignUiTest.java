package cn.oyzh.easyshell.db.table;

import cn.oyzh.easyshell.db.trigger.ShellDBTrigger;
import cn.oyzh.easyshell.fx.db.ShellDBEditor;
import cn.oyzh.easyshell.oracle.object.OracleTrigger;
import cn.oyzh.easyshell.tabs.db.table.ShellDBTableDesignTabController;
import cn.oyzh.fx.db.object.DBObject;
import cn.oyzh.fx.db.ui.DBStatusTableView;
import cn.oyzh.fx.db.ui.DBTriggerPolicyComboBox;
import cn.oyzh.fx.editor.incubator.control.EditorEnlargeTextFiled;
import cn.oyzh.fx.plus.gui.text.field.ClearableTextField;
import cn.oyzh.fx.plus.controls.button.FXCheckBox;
import cn.oyzh.fx.plus.ext.FXMLResult;
import cn.oyzh.fx.plus.ext.FXMLLoaderExt;
import javafx.application.Platform;
import org.junit.BeforeClass;
import org.junit.Test;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * 表设计页触发器页签 UI 结构及编辑联动测试。
 *
 * <p>验证触发语句保留在行内可编辑列、启用状态列置于最后，
 * 下方只读展示完整定义且随选中行与行内编辑同步刷新。</p>
 *
 * @author oyzh
 * @since 2026-12-16
 */
public class ShellTriggerDesignUiTest {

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
     * 触发器页签：行内保留触发语句编辑列，启用列位于定义列之前，下方只读展示完整定义
     */
    @Test
    public void triggerTabLayoutKeepsInlineDefinitionAndReadOnlyFullDefinition() throws Exception {
        String source = Files.readString(Path.of(
                "src/main/resources/tabs/db/table/shellDBTableDesignTab.fxml"));
        int start = source.indexOf("<FixedTab text=\"%base.triggers\"");
        int end = source.indexOf("</FixedTab>", start);
        assertTrue("未找到触发器页签定义", start >= 0 && end > start);
        String triggerTab = source.substring(start, end);
        assertTrue("行内应保留触发语句列: " + triggerTab,
                triggerTab.contains("valueName=\"definitionControl\""));
        assertTrue(triggerTab, triggerTab.contains("valueName=\"enabledControl\""));
        assertTrue(triggerTab, triggerTab.contains("valueName=\"nameControl\""));
        assertTrue(triggerTab, triggerTab.contains("valueName=\"policyControl\""));
        assertTrue("下方应有完整定义展示编辑器: " + triggerTab,
                triggerTab.contains("<ShellDBEditor fx:id=\"triggerDefinition\""));
        assertTrue("完整定义编辑器应只读: " + triggerTab, triggerTab.contains("editable=\"false\""));
        assertTrue("完整定义展示应位于触发器表格之后: " + triggerTab,
                triggerTab.indexOf("fx:id=\"triggerDefinition\"") > triggerTab.indexOf("fx:id=\"triggerTable\""));
        assertTrue("完整定义高度应适当降低: " + triggerTab, triggerTab.contains("realHeight=\"150\""));
        assertTrue("启用状态列应位于策略之后、定义之前: " + triggerTab,
                triggerTab.indexOf("valueName=\"enabledControl\"") > triggerTab.indexOf("valueName=\"policyControl\"")
                        && triggerTab.indexOf("valueName=\"enabledControl\"") > triggerTab.indexOf("valueName=\"nameControl\"")
                        && triggerTab.indexOf("valueName=\"enabledControl\"") < triggerTab.indexOf("valueName=\"definitionControl\""));
        assertTrue("zh_CN 启用列文案应为“启用”",
                Files.readString(Path.of("src/main/resources/i18n_zh_CN.properties"))
                        .contains("shell.db.trigger.enabled=\\u542F\\u7528"));
    }

    /**
     * 选中触发器时只读展示完整定义；行内修改触发语句回写模型并刷新完整定义，下方编辑器不写回模型
     */
    @Test
    public void selectionShowsReadOnlyFullDefinitionAndInlineEditRefreshesIt() throws Throwable {
        runOnFx(() -> {
            FXMLResult result = FXMLLoaderExt.loadFromUrl("/tabs/db/table/shellDBTableDesignTab.fxml");
            ShellDBTableDesignTabController controller =
                    (ShellDBTableDesignTabController) result.getController();
            invokePrivate(controller, "initTables");

            DBStatusTableView<DBObject> triggerTable = getField(controller, "triggerTable");
            ShellDBEditor editor = getField(controller, "triggerDefinition");
            assertNotNull(triggerTable);
            assertNotNull(editor);
            assertFalse("完整定义编辑器应只读", editor.isEditable());

            OracleTrigger first = new OracleTrigger("trg_first");
            first.setSchema("DEMO");
            first.setTableName("t1");
            first.setDefinition("DEF_ONE");
            OracleTrigger second = new OracleTrigger("trg_second");
            second.setSchema("DEMO");
            second.setTableName("t1");
            second.setDefinition("DEF_TWO");
            triggerTable.getItems().setAll(first, second);

            triggerTable.selectFirst();
            String firstFull = editor.textProperty().get();
            assertTrue("应展示完整 CREATE TRIGGER 定义: " + firstFull,
                    firstFull.contains("CREATE OR REPLACE TRIGGER") && firstFull.contains("FOR EACH ROW")
                            && firstFull.contains("DEF_ONE"));
            assertFalse(editor.isEditable());

            // 完整定义只读展示，直接改编辑器内容不会回写触发器模型
            editor.text("DEF_ONE_EDITED");
            assertEquals("DEF_ONE", first.getDefinition());

            // 行内触发语句编辑回写模型，并同步刷新下方完整定义
            EditorEnlargeTextFiled definitionControl = first.getDefinitionControl();
            definitionControl.setText("DEF_INLINE_NEW");
            assertEquals("DEF_INLINE_NEW", first.getDefinition());
            String refreshed = editor.textProperty().get();
            assertTrue("行内修改触发语句后应刷新完整定义: " + refreshed,
                    refreshed.contains("DEF_INLINE_NEW") && !refreshed.contains("DEF_ONE_EDITED"));
            assertEquals("DEF_TWO", second.getDefinition());

            triggerTable.getSelectionModel().select(1);
            String secondFull = editor.textProperty().get();
            assertTrue("切换选中行应同步展示对应完整定义: " + secondFull,
                    secondFull.contains("CREATE OR REPLACE TRIGGER") && secondFull.contains("DEF_TWO"));
            assertTrue(first.getDefinition().contains("DEF_INLINE_NEW"));

            triggerTable.getSelectionModel().clearSelection();
            assertEquals("", editor.textProperty().get());
            assertFalse(editor.isEditable());
            return null;
        });
    }

    /**
     * 切换选中行或取消选中后，旧行的定义变化不得覆盖当前完整定义展示
     */
    @Test
    public void staleTriggerEditDoesNotOverwriteCurrentFullDefinition() throws Throwable {
        runOnFx(() -> {
            FXMLResult result = FXMLLoaderExt.loadFromUrl("/tabs/db/table/shellDBTableDesignTab.fxml");
            ShellDBTableDesignTabController controller =
                    (ShellDBTableDesignTabController) result.getController();
            invokePrivate(controller, "initTables");

            DBStatusTableView<DBObject> triggerTable = getField(controller, "triggerTable");
            ShellDBEditor editor = getField(controller, "triggerDefinition");
            OracleTrigger first = new OracleTrigger("trg_first");
            first.setSchema("DEMO");
            first.setTableName("t1");
            first.setDefinition("DEF_ONE");
            OracleTrigger second = new OracleTrigger("trg_second");
            second.setSchema("DEMO");
            second.setTableName("t1");
            second.setDefinition("DEF_TWO");
            triggerTable.getItems().setAll(first, second);

            triggerTable.selectFirst();
            triggerTable.getSelectionModel().select(1);
            assertTrue(editor.textProperty().get().contains("DEF_TWO"));

            // 旧行在非选中状态下被程序修改，不应把下方完整定义刷回旧行
            first.setDefinition("STALE_ONE");
            String current = editor.textProperty().get();
            assertTrue("当前应仍展示选中行的完整定义: " + current,
                    current.contains("DEF_TWO") && !current.contains("STALE_ONE"));

            // 取消选中后旧行修改同样不应写入只读完整定义
            triggerTable.getSelectionModel().clearSelection();
            assertEquals("", editor.textProperty().get());
            second.setDefinition("STALE_TWO");
            assertEquals("", editor.textProperty().get());
            return null;
        });
    }

    /**
     * 行内修改触发器名称与策略时，下方完整定义也应同步刷新
     */
    @Test
    public void nameAndPolicyInlineEditRefreshesFullDefinition() throws Throwable {
        runOnFx(() -> {
            FXMLResult result = FXMLLoaderExt.loadFromUrl("/tabs/db/table/shellDBTableDesignTab.fxml");
            ShellDBTableDesignTabController controller =
                    (ShellDBTableDesignTabController) result.getController();
            invokePrivate(controller, "initTables");

            DBStatusTableView<DBObject> triggerTable = getField(controller, "triggerTable");
            ShellDBEditor editor = getField(controller, "triggerDefinition");
            OracleTrigger trigger = new OracleTrigger("trg_first");
            trigger.setSchema("DEMO");
            trigger.setTableName("t1");
            trigger.setPolicy("AFTER INSERT");
            trigger.setDefinition("DEF_ONE");
            triggerTable.getItems().setAll(trigger);
            triggerTable.selectFirst();
            assertTrue(editor.textProperty().get().contains("trg_first"));

            ClearableTextField nameControl = trigger.getNameControl();
            nameControl.setText("trg_renamed");
            String afterRename = editor.textProperty().get();
            assertTrue("修改名称后完整定义应刷新: " + afterRename,
                    afterRename.contains("trg_renamed") && !afterRename.contains("trg_first"));

            DBTriggerPolicyComboBox policyControl = trigger.getPolicyControl();
            String newPolicy = policyControl.getItems().stream()
                    .filter(item -> !"AFTER INSERT".equals(item))
                    .findFirst()
                    .orElse("BEFORE UPDATE");
            policyControl.setValue(newPolicy);
            String afterPolicy = editor.textProperty().get();
            assertTrue("修改策略后完整定义应刷新: " + afterPolicy, afterPolicy.contains(newPolicy));
            return null;
        });
    }

    /**
     * 启用状态复选框联动触发器模型与变更标记
     */
    @Test
    public void enabledCheckBoxUpdatesModelAndChangedFlag() throws Throwable {
        runOnFx(() -> {
            OracleTrigger trigger = new OracleTrigger("trg");
            trigger.initEnabled(true);
            FXCheckBox checkBox = trigger.getEnabledControl();
            assertTrue(checkBox.isSelected());

            checkBox.setSelected(false);
            assertFalse(trigger.isEnabled());
            assertEquals(false, ((ShellDBTrigger) trigger).isEnabled());
            assertTrue(((ShellDBTrigger) trigger).isEnabledChanged());
            assertTrue("取消启用应标记触发器已变更", trigger.isChanged());

            checkBox.setSelected(true);
            assertTrue(trigger.isEnabled());
            assertFalse(((ShellDBTrigger) trigger).isEnabledChanged());
            assertFalse("恢复原始状态后不应仍标记已变更", trigger.isChanged());
            return null;
        });
    }

    private static void invokePrivate(Object target, String name) throws Exception {
        for (Class<?> current = target.getClass(); current != null && current != Object.class; current = current.getSuperclass()) {
            for (Method method : current.getDeclaredMethods()) {
                if (method.getName().equals(name) && method.getParameterCount() == 0) {
                    method.setAccessible(true);
                    method.invoke(target);
                    return;
                }
            }
        }
        throw new NoSuchMethodException(name);
    }

    @SuppressWarnings("unchecked")
    private static <T> T getField(Object target, String name) throws Exception {
        for (Class<?> current = target.getClass(); current != null && current != Object.class; current = current.getSuperclass()) {
            try {
                Field field = current.getDeclaredField(name);
                field.setAccessible(true);
                return (T) field.get(target);
            } catch (NoSuchFieldException ignored) {
                // 继续向父类查找
            }
        }
        throw new NoSuchFieldException(name);
    }

    private static <T> T runOnFx(Callable<T> task) throws Throwable {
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
