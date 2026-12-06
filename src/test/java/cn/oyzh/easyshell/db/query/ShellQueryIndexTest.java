package cn.oyzh.easyshell.db.query;

import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

/**
 * 查询索引作用域测试。
 * <p>
 * 索引按「库+模式」作用域保存，不同作用域的数据互不干扰，
 * 补全时仅使用当前作用域的对象。
 */
public class ShellQueryIndexTest {

    /**
     * 执行scopesAreIsolatedFromEachOther处理
     */
    @Test
    public void scopesAreIsolatedFromEachOther() {
        ShellQueryIndex<String, String, String, String, String, String, String> index = new ShellQueryIndex<>();
        ShellQueryIndex.Scope<String, String, String, String, String, String> first = index.use("db1.schema1");
        ShellQueryIndex.Scope<String, String, String, String, String, String> second = index.use("db1.schema2");

        assertNotSame(first, second);
        first.tables().add("t1");
        second.tables().add("t2");

        assertEquals(List.of("t2"), index.tables());
        assertEquals("db1.schema2", index.currentScope());

        // 切回第一个作用域，数据仍在
        index.use("db1.schema1");
        assertEquals(List.of("t1"), index.tables());
        assertEquals("db1.schema1", index.currentScope());
    }

    /**
     * 执行默认值作用域IsUsedBeforeActivation处理
     */
    @Test
    public void defaultScopeIsUsedBeforeActivation() {
        ShellQueryIndex<String, String, String, String, String, String, String> index = new ShellQueryIndex<>();
        assertTrue(index.tables().isEmpty());
        assertTrue(index.views().isEmpty());
        assertTrue(index.functions().isEmpty());
        assertTrue(index.procedures().isEmpty());
        assertTrue(index.sequences().isEmpty());
        assertTrue(index.events().isEmpty());
        assertNull(index.currentScope());
    }

    /**
     * 执行same作用域ReusesSame索引处理
     */
    @Test
    public void sameScopeReusesTheSameIndex() {
        ShellQueryIndex<String, String, String, String, String, String, String> index = new ShellQueryIndex<>();
        ShellQueryIndex.Scope<String, String, String, String, String, String> first = index.use("db.schema");
        first.tables().add("t1");
        first.setLoaded(true);

        ShellQueryIndex.Scope<String, String, String, String, String, String> second = index.use("db.schema");
        assertSame(first, second);
        assertTrue(second.isLoaded());
        assertEquals(List.of("t1"), index.tables());
    }

    /**
     * 清空Resets作用域数据
     */
    @Test
    public void clearResetsScopeData() {
        ShellQueryIndex<String, String, String, String, String, String, String> index = new ShellQueryIndex<>();
        ShellQueryIndex.Scope<String, String, String, String, String, String> scope = index.use("db.schema");
        scope.tables().add("t1");
        scope.views().add("v1");
        scope.functions().add("f1");
        scope.procedures().add("p1");
        scope.sequences().add("s1");
        scope.events().add("e1");

        scope.clear();

        assertTrue(scope.tables().isEmpty());
        assertTrue(scope.views().isEmpty());
        assertTrue(scope.functions().isEmpty());
        assertTrue(scope.procedures().isEmpty());
        assertTrue(scope.sequences().isEmpty());
        assertTrue(scope.events().isEmpty());
    }
}
