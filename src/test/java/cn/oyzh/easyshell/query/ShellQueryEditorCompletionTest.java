package cn.oyzh.easyshell.query;

import cn.oyzh.easyshell.query.mysql.ShellMysqlQueryEditor;
import javafx.application.Platform;
import org.junit.BeforeClass;
import org.junit.Test;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * 查询编辑器补全上下文测试。
 *
 * <p>视图、函数、事件等设计页直接用查询编辑器承载 SQL，但没有查询页目标。
 * 编辑器不绑定上下文时补全只拿得到关键字（表名永远搜不到），
 * 这里校验绑定入口把连接标识、索引作用域、激活与就绪判断都接到编辑器上，
 * 并保证不支持的来源不会把已有上下文弄脏。</p>
 *
 * @author oyzh
 * @since 2026-12-09
 */
public class ShellQueryEditorCompletionTest {

    /**
     * 初始化 JavaFX 环境
     *
     * @throws Exception 异常
     */
    @BeforeClass
    public static void setUp() throws Exception {
        CountDownLatch startup = new CountDownLatch(1);
        try {
            Platform.startup(startup::countDown);
        } catch (IllegalStateException ex) {
            startup.countDown();
        }
        assertTrue("JavaFX toolkit startup timed out", startup.await(20, TimeUnit.SECONDS));
    }

    /**
     * 绑定上下文后连接标识、作用域、激活与就绪判断都要生效
     */
    @Test
    public void bindCompletionCarriesContext() {
        ShellMysqlQueryEditor editor = new ShellMysqlQueryEditor();
        // 未绑定时没有连接上下文，也不等待索引
        assertNull(editor.connectId());
        assertNull(editor.scopeName());
        assertTrue("未绑定时不应阻塞补全", editor.isIndexReady());

        AtomicBoolean activated = new AtomicBoolean();
        editor.bindCompletion("conn-1", "demo", () -> activated.set(true), () -> false);
        assertEquals("conn-1", editor.connectId());
        assertEquals("demo", editor.scopeName());
        // 索引未加载完成时补全要等待，等待期间首次输入会触发激活
        assertFalse(editor.isIndexReady());
        editor.activateIndex();
        assertTrue("激活入口应被调用", activated.get());

        editor.bindCompletion("conn-1", "demo", () -> activated.set(false), () -> true);
        assertTrue("索引就绪后不再等待", editor.isIndexReady());
    }

    /**
     * 来源不是受支持的树节点时，绑定必须是空操作
     */
    @Test
    public void bindCompletionIgnoresUnsupportedSource() {
        ShellMysqlQueryEditor editor = new ShellMysqlQueryEditor();
        editor.bindCompletion((Object) new Object());
        assertNull(editor.connectId());
        assertNull(editor.scopeName());
        assertNull(editor.target());

        editor.bindCompletion((Object) null);
        assertNull(editor.connectId());
        assertNull(editor.scopeName());
        assertNull(editor.target());
    }
}
