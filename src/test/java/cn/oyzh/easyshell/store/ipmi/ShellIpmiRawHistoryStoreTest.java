package cn.oyzh.easyshell.store.ipmi;

import cn.oyzh.store.jdbc.JdbcConst;
import cn.oyzh.store.jdbc.JdbcDialect;
import cn.oyzh.store.jdbc.JdbcManager;
import org.junit.AfterClass;
import org.junit.BeforeClass;
import org.junit.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * IPMI 原始命令本地历史存储测试：持久化、去重、连接隔离与超限驱逐。
 *
 * @author oyzh
 * @since 2026-12-18
 */
public class ShellIpmiRawHistoryStoreTest {

    /**
     * 工作目录
     */
    private static Path workDirectory;

    /**
     * 原有数据库文件
     */
    private static String previousDbFile;

    /**
     * 原有数据库方言属性
     */
    private static String previousDbDialect;

    /**
     * 原有数据库方言
     */
    private static JdbcDialect previousDialect;

    /**
     * 初始化临时数据库
     *
     * @throws Exception 异常
     */
    @BeforeClass
    public static void beforeClass() throws Exception {
        workDirectory = Files.createTempDirectory("easyshell-ipmi-raw-history-");
        previousDbFile = System.getProperty(JdbcConst.DB_FILE);
        previousDbDialect = System.getProperty(JdbcConst.DB_DIALECT);
        previousDialect = JdbcManager.dialect;
        JdbcManager.destroy();
        JdbcConst.dbFile(workDirectory.resolve("db").toString());
        JdbcConst.dbDialect(JdbcDialect.SQLITE);
        JdbcManager.dialect = JdbcDialect.SQLITE;
    }

    /**
     * 清理临时数据库
     *
     * @throws Exception 异常
     */
    @AfterClass
    public static void afterClass() throws Exception {
        JdbcManager.destroy();
        if (previousDbFile != null) {
            JdbcConst.dbFile(previousDbFile);
        } else {
            System.clearProperty(JdbcConst.DB_FILE);
        }
        if (previousDbDialect != null) {
            JdbcConst.dbDialect(JdbcDialect.valueOf(previousDbDialect));
        } else {
            System.clearProperty(JdbcConst.DB_DIALECT);
        }
        JdbcManager.dialect = previousDialect;
        if (workDirectory != null) {
            try (Stream<Path> paths = Files.walk(workDirectory)) {
                paths.sorted(Comparator.reverseOrder()).forEach(path -> {
                    try {
                        Files.deleteIfExists(path);
                    } catch (Exception ignored) {
                    }
                });
            }
        }
    }

    /**
     * 历史应本地持久化，重复执行命令仅保留最新且置顶，新实例仍可读取
     */
    @Test
    public void persistsDeduplicatesAndReloads() {
        ShellIpmiRawHistoryStore store = new ShellIpmiRawHistoryStore();
        String iid = "connect-persist";
        assertTrue(store.saveCommand(iid, "06 01"));
        assertTrue(store.saveCommand(iid, "0A 40"));
        assertTrue(store.saveCommand(iid, "00 01"));
        // 重复命令应去重并置顶
        assertTrue(store.saveCommand(iid, "06 01"));

        List<String> commands = store.loadCommands(iid);
        assertEquals(3, commands.size());
        assertEquals("06 01", commands.get(0));
        assertEquals("00 01", commands.get(1));
        assertEquals("0A 40", commands.get(2));

        // 模拟重启：重新构造存储实例后读取
        ShellIpmiRawHistoryStore reloaded = new ShellIpmiRawHistoryStore();
        assertEquals(commands, reloaded.loadCommands(iid));

        // 不同连接之间历史相互隔离
        assertEquals(0, reloaded.loadCommands("connect-other").size());
        assertTrue(reloaded.saveCommand("connect-other", "06 01"));
        List<String> other = reloaded.loadCommands("connect-other");
        assertEquals(1, other.size());
        assertEquals("06 01", other.get(0));
        assertEquals(commands, reloaded.loadCommands(iid));

        // 空白命令不记录
        assertFalse(reloaded.saveCommand(iid, "  "));
        assertEquals(commands, reloaded.loadCommands(iid));
    }

    /**
     * 达到上限后应驱逐最早记录，仅保留最近 MAX_SIZE 条
     */
    @Test
    public void evictsOldestRecordsBeyondLimit() {
        ShellIpmiRawHistoryStore store = new ShellIpmiRawHistoryStore();
        String iid = "connect-limit";
        int total = ShellIpmiRawHistoryStore.MAX_SIZE + 8;
        for (int i = 0; i < total; i++) {
            assertTrue(store.saveCommand(iid, String.format("0A 44 %02X", i)));
        }
        List<String> commands = store.loadCommands(iid);
        assertEquals(ShellIpmiRawHistoryStore.MAX_SIZE, commands.size());
        // 最新在前：最后一条命令排首位
        assertEquals(String.format("0A 44 %02X", total - 1), commands.get(0));
        // 最早被驱逐：前 8 条不再出现，第 9 条为当前最旧
        for (int i = 0; i < total - ShellIpmiRawHistoryStore.MAX_SIZE; i++) {
            String expired = String.format("0A 44 %02X", i);
            assertFalse("早期记录应被驱逐: " + expired, commands.contains(expired));
        }
        String oldestRetained = String.format("0A 44 %02X", total - ShellIpmiRawHistoryStore.MAX_SIZE);
        assertEquals("应保留最旧的未过期记录", oldestRetained, commands.get(commands.size() - 1));

        // 再次执行已驱逐的命令应重新进入历史并再次驱逐最早记录
        String reAdded = "0A 44 00";
        assertTrue(store.saveCommand(iid, reAdded));
        List<String> after = store.loadCommands(iid);
        assertEquals(ShellIpmiRawHistoryStore.MAX_SIZE, after.size());
        assertEquals(reAdded, after.get(0));
        assertFalse(after.contains(oldestRetained));

        // 存储层记录总数应与上限一致
        assertEquals(ShellIpmiRawHistoryStore.MAX_SIZE, store.selectList().stream()
                .filter(item -> iid.equals(item.getIid())).count());
    }
}
