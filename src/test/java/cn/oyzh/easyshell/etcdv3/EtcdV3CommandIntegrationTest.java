package cn.oyzh.easyshell.etcdv3;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.dto.etcdv3.ShellEtcdV3KV;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.query.etcdv3.ShellEtcdV3QueryResult;
import cn.oyzh.easyshell.terminal.etcdv3.EtcdV3CommandExecutor;
import cn.oyzh.easyshell.terminal.etcdv3.EtcdV3CommandResult;
import cn.oyzh.easyshell.terminal.etcdv3.EtcdV3CommandTokenizer;
import org.junit.After;
import org.junit.Assume;
import org.junit.Before;
import org.junit.Test;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * etcdv3 命令执行器与查询脚本真实集成测试（需本地 127.0.0.1:2379 运行 etcdv3）
 *
 * @author oyzh
 * @since 2026-12-25
 */
public class EtcdV3CommandIntegrationTest {

    /**
     * 测试用键前缀
     */
    private static final String PREFIX = "easyshell-command-test/";

    /**
     * 客户端
     */
    private ShellEtcdV3Client client;

    /**
     * 执行器
     */
    private final EtcdV3CommandExecutor executor = new EtcdV3CommandExecutor();

    /**
     * 检查本地etcdv3是否可用
     *
     * @return 是否可用
     */
    private static boolean available() {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress("127.0.0.1", 2379), 800);
            return true;
        } catch (IOException ex) {
            return false;
        }
    }

    /**
     * 初始化
     */
    @Before
    public void setUp() {
        Assume.assumeTrue("本地 etcdv3(127.0.0.1:2379) 未运行，跳过集成测试", available());
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.ETCDV3);
        connect.setName("etcdv3-command-test");
        connect.setHost("127.0.0.1:2379");
        this.client = new ShellEtcdV3Client(connect);
        this.client.start(3000);
        this.client.deletePrefix(PREFIX);
    }

    /**
     * 清理
     */
    @After
    public void tearDown() {
        if (this.client != null) {
            if (this.client.isConnected()) {
                try {
                    this.client.deletePrefix(PREFIX);
                } catch (Exception ignored) {
                }
            }
            this.client.close();
        }
    }

    /**
     * 校验分词器支持引号与转义
     */
    @Test
    public void tokenizerSupportsQuotes() {
        List<String> args = EtcdV3CommandTokenizer.tokenize("put \"a b\" 'c d' --ttl 10");
        assertEquals(List.of("put", "a b", "c d", "--ttl", "10"), args);
    }

    /**
     * 校验真实 etcdv3 上各类命令执行结果
     *
     * @throws Exception 异常
     */
    @Test
    public void commandsExecuteAgainstRealEtcdV3() throws Exception {
        // put + get
        String putResult = this.executor.execute(this.client, List.of("put", PREFIX + "a", "v1"));
        assertEquals("OK", putResult);
        String getResult = this.executor.execute(this.client, List.of("get", PREFIX + "a"));
        assertTrue(getResult, getResult.contains(PREFIX + "a"));
        assertTrue(getResult, getResult.contains("v1"));
        // 引号值
        this.executor.execute(this.client, EtcdV3CommandTokenizer.tokenize("put " + PREFIX + "b \"hello world\""));
        ShellEtcdV3KV b = this.client.get(PREFIX + "b");
        assertNotNull(b);
        assertEquals("hello world", b.valueText());
        // ls / get --prefix / --keys-only
        String ls = this.executor.execute(this.client, List.of("ls", PREFIX));
        assertTrue(ls, ls.contains(PREFIX + "a"));
        assertTrue(ls, ls.contains(PREFIX + "b"));
        String prefixGet = this.executor.execute(this.client, List.of("get", PREFIX, "--prefix"));
        assertTrue(prefixGet, prefixGet.contains(PREFIX + "a"));
        assertTrue(prefixGet, prefixGet.contains("hello world"));
        String keysOnly = this.executor.execute(this.client, List.of("get", PREFIX, "--prefix", "--keys-only"));
        assertTrue(keysOnly, keysOnly.contains(PREFIX + "a"));
        assertFalse(keysOnly, keysOnly.contains("hello world"));
        String limited = this.executor.execute(this.client, List.of("get", PREFIX, "--prefix", "--keys-only", "--limit", "1"));
        assertEquals(1, limited.split("\\n").length);
        // del
        String del = this.executor.execute(this.client, List.of("del", PREFIX + "a"));
        assertEquals("Deleted keys: 1", del);
        assertTrue(this.executor.execute(this.client, List.of("get", PREFIX + "a")).startsWith("Key not found"));
        // 前缀删除
        this.executor.execute(this.client, List.of("put", PREFIX + "c", "v3"));
        String delPrefix = this.executor.execute(this.client, List.of("del", PREFIX, "--prefix"));
        assertTrue(delPrefix, delPrefix.startsWith("Deleted keys:"));
        assertTrue(this.client.keys(PREFIX).isEmpty());
    }

    /**
     * 校验租约命令与元数据命令
     *
     * @throws Exception 异常
     */
    @Test
    public void leaseAndMetadataCommandsExecute() throws Exception {
        String put = this.executor.execute(this.client,
                List.of("put", PREFIX + "ttl", "x", "--ttl", "30"));
        assertEquals("OK", put);
        ShellEtcdV3KV kv = this.client.get(PREFIX + "ttl");
        assertNotNull(kv);
        assertTrue(kv.hasLease());
        String ttlResult = this.executor.execute(this.client, List.of("lease", "timetolive", kv.getLease()));
        assertTrue(ttlResult, ttlResult.contains("leaseID: " + kv.getLease()));
        assertTrue(ttlResult, ttlResult.contains(PREFIX + "ttl"));
        String revoke = this.executor.execute(this.client, List.of("lease", "revoke", kv.getLease()));
        assertTrue(revoke, revoke.contains("revoked"));
        assertNull(this.client.get(PREFIX + "ttl"));

        String status = this.executor.execute(this.client, List.of("status"));
        assertTrue(status, status.contains("version:"));
        assertTrue(status, status.contains("leader:"));
        String version = this.executor.execute(this.client, List.of("version"));
        assertTrue(version, version.contains("server:"));
        String members = this.executor.execute(this.client, List.of("member", "list"));
        assertTrue(members, members.contains("id="));
        String alarms = this.executor.execute(this.client, List.of("alarm", "list"));
        assertTrue(alarms, alarms.contains("No alarms found") || alarms.contains("memberId="));
        String help = this.executor.execute(this.client, List.of("help", "put"));
        assertTrue(help, help.contains("--ttl"));
        String clear = this.executor.execute(this.client, List.of("clear"));
        assertEquals("", clear);

        // 非法命令或参数
        try {
            this.executor.execute(this.client, List.of("unknown-command"));
            throw new AssertionError("expected IllegalArgumentException");
        } catch (IllegalArgumentException ex) {
            assertTrue(ex.getMessage().contains("Unknown command"));
        }
        try {
            this.executor.execute(this.client, List.of("get"));
            throw new AssertionError("expected IllegalArgumentException");
        } catch (IllegalArgumentException ex) {
            assertTrue(ex.getMessage().contains("Usage"));
        }
    }

    /**
     * 校验查询脚本执行与逐行错误定位
     */
    @Test
    public void queryScriptExecutionAndLineError() {
        String script = "# comment\nput " + PREFIX + "q/v1 hello\nls " + PREFIX + "\n";
        ShellEtcdV3QueryResult result = ShellEtcdV3QueryResult.execute(this.client, script);
        assertTrue(result.getMessage(), result.isSuccess());
        assertTrue(result.getOutput(), result.getOutput().contains("etcdv3> put " + PREFIX + "q/v1 hello"));
        assertTrue(result.getOutput(), result.getOutput().contains("OK"));
        assertTrue(result.getOutput(), result.getOutput().contains(PREFIX + "q/v1"));

        ShellEtcdV3QueryResult failed = ShellEtcdV3QueryResult.execute(this.client,
                "put " + PREFIX + "q/v2 world\nbad-command arg\n");
        assertFalse(failed.isSuccess());
        assertTrue(failed.getMessage(), failed.getMessage().startsWith("Line 2:"));
        assertTrue(failed.getMessage(), failed.getMessage().contains("Unknown command"));
        assertNotNull(this.client.get(PREFIX + "q/v2"));
    }

    /**
     * 校验命令结构化结果与查询结果页数据来源
     */
    @Test
    public void commandResultsCarryStructuredData() throws Exception {
        // 单键 get：键值 + 租约TTL
        this.executor.execute(this.client, List.of("put", PREFIX + "r/v1", "hello"));
        this.executor.execute(this.client, List.of("put", PREFIX + "r/t", "leased", "--ttl", "30"));
        EtcdV3CommandResult single = this.executor.executeResult(this.client, List.of("get", PREFIX + "r/v1"));
        assertNotNull(single.getKv());
        assertEquals("hello", single.getKv().valueText());
        EtcdV3CommandResult leased = this.executor.executeResult(this.client, List.of("get", PREFIX + "r/t"));
        assertNotNull(leased.getKv());
        assertTrue(leased.getKv().hasLease());
        assertTrue("expected remaining ttl > 0", leased.getLeaseTtl() > 0);
        // 不存在的键不产生键值页数据
        EtcdV3CommandResult missing = this.executor.executeResult(this.client, List.of("get", PREFIX + "r/none"));
        assertNull(missing.getKv());
        assertTrue(missing.getOutput().startsWith("Key not found"));
        // 前缀 get / keys-only / ls
        EtcdV3CommandResult prefixGet = this.executor.executeResult(this.client, List.of("get", PREFIX + "r/", "--prefix"));
        assertNotNull(prefixGet.getKvs());
        assertEquals(2, prefixGet.getKvs().size());
        assertTrue(prefixGet.isValuesLoaded());
        EtcdV3CommandResult prefixKeys = this.executor.executeResult(this.client, List.of("get", PREFIX + "r/", "--prefix", "--keys-only"));
        assertNotNull(prefixKeys.getKvs());
        assertEquals(2, prefixKeys.getKvs().size());
        assertFalse(prefixKeys.isValuesLoaded());
        EtcdV3CommandResult ls = this.executor.executeResult(this.client, List.of("ls", PREFIX + "r/"));
        assertNotNull(ls.getKvs());
        assertEquals(2, ls.getKvs().size());
        assertFalse(ls.isValuesLoaded());
        // status / version / member / alarm
        EtcdV3CommandResult status = this.executor.executeResult(this.client, List.of("status"));
        assertNotNull(status.getStatus());
        assertNotNull(status.getStatus().getVersion());
        assertNotNull(status.getTarget());
        EtcdV3CommandResult version = this.executor.executeResult(this.client, List.of("version"));
        assertNotNull(version.getVersion());
        assertNotNull(version.getVersion().getServerVersion());
        EtcdV3CommandResult members = this.executor.executeResult(this.client, List.of("member", "list"));
        assertNotNull(members.getMembers());
        assertFalse(members.getMembers().isEmpty());
        EtcdV3CommandResult alarms = this.executor.executeResult(this.client, List.of("alarm", "list"));
        assertNotNull(alarms.getAlarms());
        // lease：grant / timetolive
        EtcdV3CommandResult grant = this.executor.executeResult(this.client, List.of("lease", "grant", "30"));
        assertNotNull(grant.getLease());
        assertNotNull(grant.getLease().getId());
        this.client.revokeLease(grant.getLease().getId());
        String leasedKey = this.client.get(PREFIX + "r/t").getLease();
        EtcdV3CommandResult leaseInfo = this.executor.executeResult(this.client, List.of("lease", "timetolive", leasedKey));
        assertNotNull(leaseInfo.getLease());
        assertEquals(leasedKey, leaseInfo.getLease().getId());
        assertTrue(leaseInfo.getLease().getKeys().contains(PREFIX + "r/t"));
        this.client.revokeLease(leasedKey);
        // 无信息页的命令只产生消息输出
        EtcdV3CommandResult put = this.executor.executeResult(this.client, List.of("put", PREFIX + "r/v2", "x"));
        assertNull(put.getKv());
        assertNull(put.getKvs());
        assertNull(put.getStatus());
        assertEquals("OK", put.getOutput());
        // 查询脚本按行收集结构化结果，错误行保留已成功执行的结果
        ShellEtcdV3QueryResult result = ShellEtcdV3QueryResult.execute(this.client,
                "get " + PREFIX + "r/v1\nstatus\nversion\nmember list\nalarm list\n");
        assertTrue(result.getMessage(), result.isSuccess());
        assertEquals(5, result.getCommands().size());
        assertNotNull(result.getCommands().get(0).getKv());
        assertNotNull(result.getCommands().get(1).getStatus());
        assertNotNull(result.getCommands().get(2).getVersion());
        assertNotNull(result.getCommands().get(3).getMembers());
        assertNotNull(result.getCommands().get(4).getAlarms());
        ShellEtcdV3QueryResult failed = ShellEtcdV3QueryResult.execute(this.client,
                "get " + PREFIX + "r/v1\nbad-command arg\n");
        assertFalse(failed.isSuccess());
        assertTrue(failed.getMessage().startsWith("Line 2:"));
        assertEquals(1, failed.getCommands().size());
        assertNotNull(failed.getCommands().get(0).getKv());
    }
}