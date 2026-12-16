package cn.oyzh.easyshell.trees;

import cn.oyzh.easyshell.event.db.table.ShellDBTableDesignEvent;
import cn.oyzh.easyshell.h2.ShellH2Client;
import cn.oyzh.easyshell.h2.object.H2Table;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.easyshell.qa.component.ComponentTestSupport;
import cn.oyzh.easyshell.qa.driver.H2Driver;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItemFilter;
import cn.oyzh.easyshell.trees.db.object.ShellDBTableSubGroupTreeItem;
import cn.oyzh.easyshell.trees.db.object.ShellDBTableSubKind;
import cn.oyzh.easyshell.trees.db.object.ShellDBTableSubObjectTreeItem;
import cn.oyzh.easyshell.trees.h2.table.ShellH2TableTreeItem;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.event.EventListener;
import cn.oyzh.event.EventSubscribe;
import cn.oyzh.event.EventUtil;
import cn.oyzh.fx.gui.svg.glyph.database.ColumnSVGGlyph;
import cn.oyzh.fx.gui.svg.glyph.database.KeySVGGlyph;
import javafx.scene.control.MenuItem;
import org.junit.BeforeClass;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import static cn.oyzh.easyshell.qa.component.ComponentTestSupport.runOnFx;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * 表节点子对象分组（字段/索引/外键/触发器/检查）与双击跳转设计页事件测试。
 *
 * @author oyzh
 * @since 2026-12-16
 */
public class ShellDBTableSubGroupsTest {

    private static final List<ShellDBTableDesignEvent> EVENTS = new CopyOnWriteArrayList<>();

    private static EventListener LISTENER;

    @BeforeClass
    public static void setUp() {
        JavaFxToolkitSupport.ensureStarted();
        LISTENER = new EventListener() {
            @EventSubscribe
            private void onDesign(ShellDBTableDesignEvent event) {
                EVENTS.add(event);
            }
        };
        EventUtil.register(LISTENER);
    }

    @Test
    public void tableNodeExposesSubGroupsAndLoadsLazily() throws Throwable {
        H2Driver d = new H2Driver();
        d.open();
        try {
            d.execute("CREATE TABLE QA_SUB_PARENT (ID INT PRIMARY KEY, NAME VARCHAR(50))");
            d.execute("CREATE TABLE QA_SUB_T (ID INT NOT NULL, AMOUNT DECIMAL(10,2), PARENT_ID INT, NOTE VARCHAR(20),"
                    + " CONSTRAINT PK_QA_SUB_T PRIMARY KEY (ID),"
                    + " CONSTRAINT CK_QA_SUB_T CHECK (AMOUNT >= 0),"
                    + " CONSTRAINT FK_QA_SUB_T FOREIGN KEY (PARENT_ID) REFERENCES QA_SUB_PARENT(ID))");
            d.execute("CREATE INDEX IDX_QA_SUB_T_NOTE ON QA_SUB_T(NOTE)");
            ComponentTestSupport.UiContext ui = new ComponentTestSupport.UiContext(d);
            ShellH2Client client = (ShellH2Client) d.client();
            H2Table table = client.selectTable(client.tableParam(null, "PUBLIC", "QA_SUB_T"));
            ShellH2TableTreeItem item = runOnFx(() -> {
                ShellH2TableTreeItem node = new ShellH2TableTreeItem(table, ui.treeView);
                ui.scopeItem.addChild(node);
                return node;
            });

            List<ShellDBTableSubGroupTreeItem> groups = runOnFx(() -> {
                assertFalse("表节点应可展开", item.isLeaf());
                List<ShellDBTableSubGroupTreeItem> result = new ArrayList<>();
                for (var child : item.unfilteredChildren()) {
                    if (child instanceof ShellDBTableSubGroupTreeItem group) {
                        result.add(group);
                    }
                }
                return result;
            });
            assertEquals("应创建字段/索引/外键/触发器/检查五个分组", 5, groups.size());
            assertEquals(ShellDBTableSubKind.FIELD, groups.get(0).kind());
            assertEquals(ShellDBTableSubKind.INDEX, groups.get(1).kind());
            assertEquals(ShellDBTableSubKind.FOREIGN_KEY, groups.get(2).kind());
            assertEquals(ShellDBTableSubKind.TRIGGER, groups.get(3).kind());
            assertEquals(ShellDBTableSubKind.CHECK, groups.get(4).kind());
            assertTrue("创建表节点时不应查询子对象", runOnFx(() -> groups.get(0).isChildEmpty()));

            // 字段分组：展开节点时按需加载
            ShellDBTableSubGroupTreeItem fieldGroup = groups.get(0);
            runOnFx(() -> {
                assertTrue("未加载时数量为空", fieldGroup.getValue().extra() == null);
                fieldGroup.setExpanded(true);
                return null;
            });
            awaitLoaded(fieldGroup);
            List<ShellDBTableSubObjectTreeItem> fields = runOnFx(() -> {
                assertEquals(4, (int) fieldGroup.getObjectSize());
                assertEquals("(4)", fieldGroup.getValue().extra());
                List<ShellDBTableSubObjectTreeItem> result = new ArrayList<>();
                for (var child : fieldGroup.unfilteredChildren()) {
                    if (child instanceof ShellDBTableSubObjectTreeItem leaf) {
                        result.add(leaf);
                    }
                }
                return result;
            });
            assertEquals(4, fields.size());
            ShellDBTableSubObjectTreeItem idField = fields.get(0);
            assertEquals("ID", idField.itemName());
            assertTrue("字段分组应使用列图标", runOnFx(() -> fieldGroup.getValue().graphic() instanceof ColumnSVGGlyph));
            assertTrue("字段展示应带类型", runOnFx(() -> idField.getValue().name().startsWith("ID (")));
            assertTrue("主键字段应使用 KeySVGGlyph", runOnFx(() -> idField.getValue().graphic() instanceof KeySVGGlyph));
            assertTrue("非空标记应存在", runOnFx(() -> idField.getValue().extra() != null));
            ShellDBTableSubObjectTreeItem amountField = fields.get(1);
            assertEquals("主键图标不应额外着色",
                    runOnFx(() -> amountField.getValue().graphicColor()),
                    runOnFx(() -> idField.getValue().graphicColor()));
            List<MenuItem> fieldMenu = runOnFx(idField::getMenuItems);
            assertEquals("字段右键菜单应为编辑字段", 1, fieldMenu.size());
            assertFalse("编辑字段文案缺失", ShellI18nHelper.editField().isBlank());
            assertEquals(ShellI18nHelper.editField(), fieldMenu.get(0).getText());
            EVENTS.clear();
            runOnFx(() -> {
                fieldMenu.get(0).fire();
                return null;
            });
            awaitEvents(1);
            assertEquals("columnTab", EVENTS.get(0).getSubTabId());
            assertEquals("ID", EVENTS.get(0).getItemName());

            // 索引分组
            ShellDBTableSubGroupTreeItem indexGroup = groups.get(1);
            runOnFx(() -> {
                indexGroup.loadChild();
                return null;
            });
            awaitLoaded(indexGroup);
            assertEquals("应加载到普通索引", 1, (int) indexGroup.getObjectSize());
            ShellDBTableSubObjectTreeItem indexLeaf = runOnFx(() ->
                    (ShellDBTableSubObjectTreeItem) indexGroup.unfilteredChildren().get(0));
            assertEquals("IDX_QA_SUB_T_NOTE", indexLeaf.itemName());
            List<MenuItem> indexMenu = runOnFx(indexLeaf::getMenuItems);
            assertEquals("索引右键菜单应为编辑索引", 1, indexMenu.size());
            assertFalse("编辑索引文案缺失", ShellI18nHelper.editIndex().isBlank());
            assertEquals(ShellI18nHelper.editIndex(), indexMenu.get(0).getText());

            // 外键分组
            ShellDBTableSubGroupTreeItem fkGroup = groups.get(2);
            runOnFx(() -> {
                fkGroup.loadChild();
                return null;
            });
            awaitLoaded(fkGroup);
            ShellDBTableSubObjectTreeItem fkLeaf = runOnFx(() -> {
                assertEquals(1, (int) fkGroup.getObjectSize());
                return (ShellDBTableSubObjectTreeItem) fkGroup.unfilteredChildren().get(0);
            });
            assertTrue("外键展示应包含引用目标",
                    runOnFx(() -> fkLeaf.getValue().name().contains("QA_SUB_PARENT")
                            && fkLeaf.getValue().name().contains("→")));
            List<MenuItem> fkMenu = runOnFx(fkLeaf::getMenuItems);
            assertEquals("外键右键菜单应为编辑外键", 1, fkMenu.size());
            assertFalse("编辑外键文案缺失", ShellI18nHelper.editForeignKey().isBlank());
            assertEquals(ShellI18nHelper.editForeignKey(), fkMenu.get(0).getText());

            // 检查分组
            ShellDBTableSubGroupTreeItem checkGroup = groups.get(4);
            runOnFx(() -> {
                checkGroup.loadChild();
                return null;
            });
            awaitLoaded(checkGroup);
            assertEquals(1, (int) checkGroup.getObjectSize());
            ShellDBTableSubObjectTreeItem checkLeaf = runOnFx(() ->
                    (ShellDBTableSubObjectTreeItem) checkGroup.unfilteredChildren().get(0));
            List<MenuItem> checkMenu = runOnFx(checkLeaf::getMenuItems);
            assertEquals("检查右键菜单应为编辑检查", 1, checkMenu.size());
            assertFalse("编辑检查文案缺失", ShellI18nHelper.editCheck().isBlank());
            assertEquals(ShellI18nHelper.editCheck(), checkMenu.get(0).getText());

            // 双击叶子节点应发布带页签与对象名的设计事件
            EVENTS.clear();
            runOnFx(() -> {
                fkLeaf.onPrimaryDoubleClick();
                return null;
            });
            awaitEvents(1);
            ShellDBTableDesignEvent event = EVENTS.get(0);
            assertEquals("foreignKeyTab", event.getSubTabId());
            assertEquals(fkLeaf.itemName(), event.getItemName());
            assertEquals("QA_SUB_T", event.tableName());

            // 过滤器不应隐藏表节点下的分组与子对象
            ShellDBTreeItemFilter<?> filter = new ShellDBTreeItemFilter<>();
            assertTrue("分组不单独参与过滤", runOnFx(() -> filter.test(fieldGroup)));
            assertTrue("子对象不单独参与过滤", runOnFx(() -> filter.test(idField)));
        } finally {
            d.close();
        }
    }

    private static void awaitLoaded(ShellDBTableSubGroupTreeItem group) throws InterruptedException {
        long deadline = System.currentTimeMillis() + 5000;
        while (System.currentTimeMillis() < deadline) {
            if (group.getObjectSize() != null) {
                return;
            }
            Thread.sleep(20);
        }
        throw new AssertionError("分组加载超时: " + group.kind());
    }

    private static void awaitEvents(int size) throws InterruptedException {
        long deadline = System.currentTimeMillis() + 5000;
        while (System.currentTimeMillis() < deadline) {
            if (EVENTS.size() >= size) {
                return;
            }
            Thread.sleep(20);
        }
        throw new AssertionError("表设计事件未到达");
    }
}
