package cn.oyzh.easyshell.db;

import cn.oyzh.fx.db.DBClient;
import cn.oyzh.fx.db.DBException;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.conn.DBConnManager;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

/**
 * 安全重建原语已下沉到 fx-db 的 {@link DBClient}，保证失败时不丢失原对象。
 * 本测试直接驱动 DBClient 的默认实现，验证原语的删建顺序与补偿语义。
 *
 * @author oyzh
 * @since 2026-12-11
 */
public class ShellDdlRebuildTest {

    /**
     * 仅用于驱动 DBClient 默认方法的最小实现；重建原语不访问连接/方言。
     */
    private static class StubClient implements DBClient {
        @Override
        public DBDialect getDialect() {
            return null;
        }

        @Override
        public DBConnManager getConnManager() {
            return null;
        }

        @Override
        public Map<String, Object> getProperties() {
            return null;
        }

        @Override
        public boolean isReadonly() {
            return false;
        }

        @Override
        public void printSql(String sql) {
        }

        @Override
        public String selectProduct() {
            return null;
        }

        @Override
        public String selectVersion() {
            return null;
        }
    }

    private final DBClient client = new StubClient();

    /**
     * 先建后删：创建失败时不得删除旧对象。
     */
    @Test
    public void createFailureKeepsOldObject() {
        List<String> calls = new ArrayList<>();
        try {
            client.rebuildCreateFirst("trigger t",
                    () -> {
                        calls.add("create");
                        throw new IllegalStateException("duplicate name");
                    },
                    () -> calls.add("dropOld"),
                    () -> calls.add("dropNew"));
            fail("应抛出异常");
        } catch (DBException ex) {
            assertTrue(ex.getMessage().contains("original object is untouched"));
            assertSame(IllegalStateException.class, ex.getCause().getClass());
        }
        assertEquals(List.of("create"), calls);
    }

    /**
     * 先建后删：删除旧对象失败时补偿删除新建对象，避免新旧并存。
     */
    @Test
    public void dropFailureCompensatesNewObject() {
        List<String> calls = new ArrayList<>();
        RuntimeException dropError = new IllegalStateException("drop failed");
        try {
            client.rebuildCreateFirst("index i",
                    () -> calls.add("create"),
                    () -> {
                        calls.add("dropOld");
                        throw dropError;
                    },
                    () -> calls.add("dropNew"));
            fail("应抛出异常");
        } catch (DBException ex) {
            assertTrue(ex.getMessage().contains("failed after new object was created"));
            assertSame(dropError, ex.getCause());
        }
        assertEquals(List.of("create", "dropOld", "dropNew"), calls);
    }

    /**
     * 先建后删：补偿本身失败时作为 suppressed 附带，不影响主异常抛出。
     */
    @Test
    public void compensationFailureIsSuppressed() {
        List<String> calls = new ArrayList<>();
        RuntimeException compError = new IllegalStateException("compensation failed");
        try {
            client.rebuildCreateFirst("type ty",
                    () -> calls.add("create"),
                    () -> {
                        calls.add("dropOld");
                        throw new IllegalStateException("drop failed");
                    },
                    () -> {
                        calls.add("dropNew");
                        throw compError;
                    });
            fail("应抛出异常");
        } catch (DBException ex) {
            assertEquals(1, ex.getCause().getSuppressed().length);
            assertSame(compError, ex.getCause().getSuppressed()[0]);
        }
        assertEquals(List.of("create", "dropOld", "dropNew"), calls);
    }

    /**
     * 先删后建：创建失败时用旧定义恢复旧对象。
     */
    @Test
    public void dropFirstCreateFailureRestoresOldObject() {
        List<String> calls = new ArrayList<>();
        try {
            client.rebuildDropFirst("trigger t",
                    () -> calls.add("dropOld"),
                    () -> {
                        calls.add("create");
                        throw new IllegalStateException("invalid definition");
                    },
                    () -> calls.add("restoreOld"));
            fail("应抛出异常");
        } catch (DBException ex) {
            assertTrue(ex.getMessage().contains("restore attempted"));
        }
        assertEquals(List.of("dropOld", "create", "restoreOld"), calls);
    }

    /**
     * 先删后建：删除失败时不得尝试创建新对象。
     */
    @Test
    public void dropFirstDropFailureSkipsCreate() {
        List<String> calls = new ArrayList<>();
        try {
            client.rebuildDropFirst("type ty",
                    () -> {
                        calls.add("dropOld");
                        throw new IllegalStateException("dependency");
                    },
                    () -> calls.add("create"),
                    () -> calls.add("restoreOld"));
            fail("应抛出异常");
        } catch (DBException ex) {
            assertTrue(ex.getMessage().contains("Drop old"));
        }
        assertEquals(List.of("dropOld"), calls);
    }
}
