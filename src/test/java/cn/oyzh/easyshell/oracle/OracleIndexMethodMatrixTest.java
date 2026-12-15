package cn.oyzh.easyshell.oracle;

import cn.oyzh.easyshell.db.index.ShellIndexHelper;
import cn.oyzh.easyshell.oracle.object.OracleIndex;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.fx.db.index.DBIndexMethodComboBox;
import javafx.application.Platform;
import org.junit.BeforeClass;
import org.junit.Test;

import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * Oracle 索引方式能力回归：表设计页不提供当前生成器无法落地的 FUNCTION 选项，
 * 但数据字典回读到真实函数索引时仍保留真实回显。
 *
 * <p>用户报告：把索引方式选为 FUNCTION 保存后，刷新回显变成 BTREE。根因是 Oracle 没有
 * {@code CREATE FUNCTION INDEX} 语法，函数索引需要把索引列写成表达式；当前表设计页只能
 * 选择普通列，生成器会忽略 FUNCTION 并以普通列创建，数据库目录因此回显 NORMAL → BTREE。
 * 修复后下拉只保留 BTREE/BITMAP 等可落地方式，已有真实函数索引仍补入回显。</p>
 *
 * @author oyzh
 * @since 2026-12-15
 */
public class OracleIndexMethodMatrixTest {

    @BeforeClass
    public static void setUp() {
        JavaFxToolkitSupport.ensureStarted();
    }

    @Test
    public void methodOptionsSeparateDisplayFromCreation() {
        List<String> options = ShellIndexHelper.oracleIndexMethodOptions(null);
        assertTrue("BTREE 应可选", options.contains("BTREE"));
        assertTrue("BITMAP 应可选", options.contains("BITMAP"));
        assertFalse("FUNCTION 不应作为可新建方式放出", options.contains("FUNCTION"));

        // 数据字典回读到真实函数索引时仍需保留真实值用于回显
        List<String> functionOptions = ShellIndexHelper.oracleIndexMethodOptions("FUNCTION");
        assertTrue("已有 FUNCTION 索引应保留真实回显", functionOptions.contains("FUNCTION"));
    }

    @Test
    public void uiMethodOptionsExcludeFunction() throws Throwable {
        DBIndexMethodComboBox box = runFx(() -> new OracleIndex().getMethodControl());
        List<String> items = runFx(() -> List.copyOf(box.getItems()));
        assertEquals("Oracle 下拉选项", List.of("", "BTREE", "BITMAP"), items);
        assertFalse("不应出现 FUNCTION", items.contains("FUNCTION"));

        OracleIndex function = new OracleIndex();
        function.type("FUNCTION-BASED NORMAL", 1);
        DBIndexMethodComboBox functionBox = runFx(function::getMethodControl);
        List<String> functionItems = runFx(() -> List.copyOf(functionBox.getItems()));
        assertTrue("真实函数索引应回显 FUNCTION", functionItems.contains("FUNCTION"));
    }

    @Test
    public void uiMethodBindsModel() throws Throwable {
        OracleIndex index = new OracleIndex();
        DBIndexMethodComboBox box = runFx(index::getMethodControl);
        runFx(() -> {
            box.getSelectionModel().select("BITMAP");
            return null;
        });
        assertEquals("模型方法应随选择更新为 BITMAP", "BITMAP", index.getMethod());
    }

    @Test
    public void catalogFunctionTypeStillMapped() {
        OracleIndex index = new OracleIndex();
        index.type("FUNCTION-BASED NORMAL", 1);
        assertEquals("FUNCTION", index.methodName());
    }

    private static <T> T runFx(Callable<T> task) throws Throwable {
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
        assertTrue("FX 任务超时", done.await(30, TimeUnit.SECONDS));
        if (error.get() != null) {
            throw error.get();
        }
        return result.get();
    }
}
