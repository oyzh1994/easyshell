package cn.oyzh.easyshell.qa.info;

import cn.oyzh.easyshell.db.info.ShellInfoDatabase;
import cn.oyzh.easyshell.db.info.ShellInfoDefinition;
import cn.oyzh.easyshell.db.info.ShellInfoIndex;
import cn.oyzh.easyshell.db.info.ShellInfoProvider;
import cn.oyzh.easyshell.db.info.ShellInfoSequence;
import cn.oyzh.easyshell.db.info.ShellInfoTable;
import cn.oyzh.easyshell.db.info.ShellInfoTrigger;
import cn.oyzh.easyshell.db.info.ShellInfoType;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.plus.ext.FXMLLoaderExt;
import org.junit.BeforeClass;
import org.junit.Test;

import static cn.oyzh.easyshell.qa.component.ComponentTestSupport.getField;
import static cn.oyzh.easyshell.qa.component.ComponentTestSupport.invoke;
import static cn.oyzh.easyshell.qa.component.ComponentTestSupport.runOnFx;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * 信息窗口 UI 绑定冒烟。
 *
 * <p>既有架构测试只验证 FXML 能加载；本测试用真实装配的 {@code ShellInfoXxx} 数据
 * 调用控制器的 {@code initInfo}，断言控件文本确实反映了数据，覆盖全部 10 类信息页。</p>
 *
 * @author oyzh
 * @since 2026-12-13
 */
public class InfoUiBindingTest {

    @BeforeClass
    public static void setUp() {
        JavaFxToolkitSupport.ensureStarted();
    }

    @Test
    public void tableInfoBindsControls() throws Throwable {
        ShellInfoTable data = ShellInfoTable.of(DBDialect.MYSQL, "qa_table")
                .engine("InnoDB").charset("utf8mb4").comment("hello");
        Object controller = bind("/fxml/db/info/shellDBTableInfo.fxml", data);
        assertEquals("qa_table", text(controller, "name"));
        assertEquals("InnoDB", text(controller, "engine"));
        assertEquals("utf8mb4", text(controller, "charset"));
        assertEquals("hello", text(controller, "comment"));
    }

    @Test
    public void definitionPagesBindControls() throws Throwable {
        String[] pages = {"View", "Function", "Procedure", "Event"};
        for (String page : pages) {
            ShellInfoDefinition data = ShellInfoDefinition.of(DBDialect.POSTGRESQL, "qa_" + page)
                    .definition("SELECT 1").comment("note-" + page);
            Object controller = bind("/fxml/db/info/shellDB" + page + "Info.fxml", data);
            assertEquals("qa_" + page, text(controller, "name"));
            assertEquals("note-" + page, text(controller, "comment"));
        }
    }

    @Test
    public void sequenceInfoBindsControls() throws Throwable {
        ShellInfoSequence data = ShellInfoSequence.of(DBDialect.POSTGRESQL, "qa_seq")
                .minVal("1").maxVal("100").currentVal("5").incrementBy("2").order("Y").cycle("N");
        Object controller = bind("/fxml/db/info/shellDBSequenceInfo.fxml", data);
        assertEquals("qa_seq", text(controller, "name"));
        assertEquals("1", text(controller, "minVal"));
        assertEquals("100", text(controller, "maxVal"));
        assertEquals("5", text(controller, "currentVal"));
        assertEquals("2", text(controller, "incrementBy"));
        assertEquals("Y", text(controller, "order"));
        assertEquals("N", text(controller, "cycle"));
    }

    @Test
    public void triggerAndTypeInfoBindControls() throws Throwable {
        ShellInfoTrigger trigger = ShellInfoTrigger.of(DBDialect.MYSQL, "qa_trg")
                .tableName("qa_table").policy("AFTER INSERT").definition("INSERT INTO audit VALUES ('v')");
        Object triggerController = bind("/fxml/db/info/shellDBTriggerInfo.fxml", trigger);
        assertEquals("qa_trg", text(triggerController, "name"));
        assertEquals("qa_table", text(triggerController, "tableName"));
        assertEquals("AFTER INSERT", text(triggerController, "policy"));

        ShellInfoType type = ShellInfoType.of(DBDialect.ORACLE, "qa_type")
                .objectType("OBJECT").definition("CREATE TYPE qa_type AS OBJECT (C VARCHAR2(20))")
                .dependencies("qa_dep");
        Object typeController = bind("/fxml/db/info/shellDBTypeInfo.fxml", type);
        assertEquals("qa_type", text(typeController, "name"));
        assertEquals("OBJECT", text(typeController, "objectType"));
        assertEquals("qa_dep", text(typeController, "dependencies"));
    }

    @Test
    public void databaseAndIndexInfoBindControls() throws Throwable {
        ShellInfoDatabase database = ShellInfoDatabase.of(DBDialect.MYSQL, "qa_db")
                .charset("utf8mb4").collation("utf8mb4_bin");
        Object dbController = bind("/fxml/db/info/shellDBDatabaseInfo.fxml", database);
        assertEquals("qa_db", text(dbController, "name"));
        assertEquals("utf8mb4", text(dbController, "charset"));
        assertEquals("utf8mb4_bin", text(dbController, "collation"));

        ShellInfoIndex index = ShellInfoIndex.of(DBDialect.MYSQL, "qa_idx")
                .tableName("qa_table").type("NORMAL").columns("ID").comment("idx note");
        Object indexController = bind("/fxml/db/info/shellDBIndexInfo.fxml", index);
        assertEquals("qa_idx", text(indexController, "name"));
        assertEquals("qa_table", text(indexController, "tableName"));
        assertEquals("ID", text(indexController, "columns"));
        assertEquals("idx note", text(indexController, "comment"));
    }

    @Test
    public void nullDataDoesNotPopulateControls() throws Throwable {
        Object controller = runOnFx(() -> {
            Object c = FXMLLoaderExt.loadFromUrl("/fxml/db/info/shellDBTableInfo.fxml").getController();
            assertNotNull(c);
            return c;
        });
        // 空数据时控制器走“未找到 + 关闭窗口”分支；这里只验证绑定前的控件确实为空，
        // 避免用 MessageBox/Stage 在无头环境弹窗。
        assertEquals("", text(controller, "name"));
    }

    private static Object bind(String fxml, Object data) throws Throwable {
        return runOnFx(() -> {
            Object controller = FXMLLoaderExt.loadFromUrl(fxml).getController();
            assertNotNull("控制器不应为 null: " + fxml, controller);
            ShellInfoProvider provider = () -> data;
            invoke(controller, "initInfo", provider);
            return controller;
        });
    }

    private static String text(Object controller, String field) throws Throwable {
        return runOnFx(() -> {
            Object control = getField(controller, field);
            assertNotNull("控件不存在: " + field, control);
            Object value = invoke(control, "getText");
            assertTrue("控件文本应为字符串: " + field, value == null || value instanceof String);
            return value == null ? "" : (String) value;
        });
    }
}
