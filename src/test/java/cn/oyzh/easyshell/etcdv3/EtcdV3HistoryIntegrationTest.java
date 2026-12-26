package cn.oyzh.easyshell.etcdv3;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.dto.etcdv3.ShellEtcdV3HistoryData;
import cn.oyzh.easyshell.dto.etcdv3.ShellEtcdV3HistoryResult;
import cn.oyzh.easyshell.internal.ShellPrototype;
import org.junit.After;
import org.junit.Assume;
import org.junit.Before;
import org.junit.Test;

import java.io.IOException;
import java.lang.reflect.Field;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * etcdv3键历史版本真实集成测试（需本地 127.0.0.1:2379 运行 etcdv3）
 *
 * @author oyzh
 * @since 2026-12-25
 */
public class EtcdV3HistoryIntegrationTest {

    /**
     * 测试用键前缀
     */
    private static final String PREFIX = "easyshell-history-test/";

    /**
     * 客户端
     */
    private ShellEtcdV3Client client;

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
        connect.setName("etcdv3-history-test");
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
     * 校验通过etcdv3 MVCC历史回放得到键的完整版本记录
     */
    @Test
    public void keyHistoryReturnsVersions() {
        String key = PREFIX + "a";
        this.client.put(key, bytes("v1"), null);
        this.client.put(key, bytes("v2"), null);
        this.client.put(key, bytes("v3"), null);
        this.client.delete(key);
        ShellEtcdV3HistoryResult result = this.client.keyHistory(key);
        List<ShellEtcdV3HistoryData> histories = result.getHistories();
        assertFalse(result.isCompacted());
        assertEquals(4, histories.size());
        // 最新在前：DELETE -> v3 -> v2 -> v1
        assertTrue(histories.get(0).isDeleted());
        assertEquals("DELETE", histories.get(0).getEventType());
        assertEquals(0, histories.get(0).getDataLength());
        assertNull(histories.get(0).getData());
        assertEquals("v3", text(histories.get(1)));
        assertEquals("v2", text(histories.get(2)));
        assertEquals("v1", text(histories.get(3)));
        assertEquals(3, histories.get(1).getVersion());
        assertEquals(2, histories.get(2).getVersion());
        assertEquals(1, histories.get(3).getVersion());
        // 首次创建的版本一致
        long createRevision = histories.get(3).getCreateRevision();
        assertTrue(createRevision > 0);
        assertEquals(createRevision, histories.get(2).getCreateRevision());
        assertEquals(createRevision, histories.get(1).getCreateRevision());
        // revision严格倒序
        for (int i = 0; i < histories.size() - 1; i++) {
            assertTrue(histories.get(i).getRevision() > histories.get(i + 1).getRevision());
        }
    }

    /**
     * 校验删除后重建键的历史完整保留
     */
    @Test
    public void keyHistoryAcrossRecreate() {
        String key = PREFIX + "recreate";
        this.client.put(key, bytes("v1"), null);
        this.client.delete(key);
        this.client.put(key, bytes("v2"), null);
        ShellEtcdV3HistoryResult result = this.client.keyHistory(key);
        List<ShellEtcdV3HistoryData> histories = result.getHistories();
        assertEquals(3, histories.size());
        assertEquals("v2", text(histories.get(0)));
        assertEquals(1, histories.get(0).getVersion());
        assertTrue(histories.get(1).isDeleted());
        assertEquals("v1", text(histories.get(2)));
        assertEquals(1, histories.get(2).getVersion());
        assertTrue(histories.get(0).getCreateRevision() > histories.get(2).getCreateRevision());
    }

    /**
     * 校验二进制值历史原样读取
     */
    @Test
    public void keyHistoryKeepsBinaryValue() {
        String key = PREFIX + "bin";
        byte[] value = new byte[]{0x00, 0x01, 0x7F, (byte) 0x80, (byte) 0xFF};
        this.client.put(key, value, null);
        ShellEtcdV3HistoryResult result = this.client.keyHistory(key);
        assertEquals(1, result.getHistories().size());
        assertArrayEquals(value, result.getHistories().get(0).getData());
        assertEquals(value.length, result.getHistories().get(0).getDataLength());
    }

    /**
     * 校验不存在键返回空历史
     */
    @Test
    public void keyHistoryForMissingKeyIsEmpty() {
        ShellEtcdV3HistoryResult result = this.client.keyHistory(PREFIX + "missing");
        assertTrue(result.getHistories().isEmpty());
        assertFalse(result.isCompacted());
    }

    /**
     * 校验压缩后的历史仅返回压缩点之后的版本
     *
     * @throws Exception 异常
     */
    @Test
    public void keyHistoryAfterCompaction() throws Exception {
        String key = PREFIX + "compact";
        this.client.put(key, bytes("old"), null);
        ShellEtcdV3HistoryData old = this.client.keyHistory(key).getHistories().get(0);
        this.client.put(key, bytes("new"), null);
        // 通过底层jetcd客户端压缩到旧版本，模拟服务端开启自动压缩
        Field clientField = ShellEtcdV3Client.class.getDeclaredField("client");
        clientField.setAccessible(true);
        io.etcd.jetcd.Client rawClient = (io.etcd.jetcd.Client) clientField.get(this.client);
        rawClient.getKVClient().compact(old.getRevision()).get();
        ShellEtcdV3HistoryResult result = this.client.keyHistory(key);
        assertTrue(result.isCompacted());
        assertTrue(result.getCompactedRevision() >= old.getRevision());
        assertEquals(1, result.getHistories().size());
        assertEquals("new", text(result.getHistories().get(0)));
    }

    /**
     * 文本转换
     *
     * @param history 历史数据
     * @return 文本
     */
    private static String text(ShellEtcdV3HistoryData history) {
        return new String(history.getData(), StandardCharsets.UTF_8);
    }

    /**
     * 字节转换
     *
     * @param text 文本
     * @return 字节
     */
    private static byte[] bytes(String text) {
        return text.getBytes(StandardCharsets.UTF_8);
    }
}