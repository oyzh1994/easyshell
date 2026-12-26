package cn.oyzh.easyshell.etcdv3;

import org.junit.Test;

import java.nio.charset.StandardCharsets;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * etcdv3工具测试
 *
 * @author oyzh
 * @since 2026-12-24
 */
public class ShellEtcdV3UtilTest {

    /**
     * 普通前缀的结束值应为末尾字节加一
     */
    @Test
    public void prefixEndIncrementsLastByte() {
        assertArrayEquals(new byte[]{'/', 'a', 'p', 'p', '0'}, ShellEtcdV3Util.prefixEnd("/app/".getBytes(StandardCharsets.UTF_8)));
        assertArrayEquals(new byte[]{'a', 'b'}, ShellEtcdV3Util.prefixEnd(new byte[]{'a', 'a'}));
    }

    /**
     * 末尾连续0xFF时应截断并进位
     */
    @Test
    public void prefixEndCarriesOverTrailingFF() {
        assertArrayEquals(new byte[]{'a', (byte) 0xff}, ShellEtcdV3Util.prefixEnd(new byte[]{'a', (byte) 0xfe}));
        assertArrayEquals(new byte[]{'b'}, ShellEtcdV3Util.prefixEnd(new byte[]{'a', (byte) 0xff}));
    }

    /**
     * 全0xFF与空前缀应回退为全量扫描结束值
     */
    @Test
    public void prefixEndFallsBackToAllKey() {
        assertArrayEquals(new byte[]{0}, ShellEtcdV3Util.prefixEnd(new byte[]{(byte) 0xff, (byte) 0xff}));
        assertArrayEquals(new byte[]{0}, ShellEtcdV3Util.prefixEnd(new byte[0]));
        assertArrayEquals(new byte[]{0}, ShellEtcdV3Util.prefixEnd(null));
    }

    /**
     * 分页下一键应为末尾追加\0
     */
    @Test
    public void nextKeyAppendsZeroByte() {
        assertArrayEquals(new byte[]{'a', 0}, ShellEtcdV3Util.nextKey(new byte[]{'a'}));
        assertArrayEquals(new byte[]{0}, ShellEtcdV3Util.nextKey(null));
    }

    /**
     * base64与文本工具应可往返
     */
    @Test
    public void codecRoundTrip() {
        assertEquals("hello", ShellEtcdV3Util.text(ShellEtcdV3Util.decode(ShellEtcdV3Util.encode("hello".getBytes(StandardCharsets.UTF_8)))));
        assertEquals("", ShellEtcdV3Util.text(ShellEtcdV3Util.decode(null)));
        assertEquals(0, ShellEtcdV3Util.decode("").length);
        assertArrayEquals(new byte[0], ShellEtcdV3Util.bytes(null));
        assertEquals("aGVsbG8=", ShellEtcdV3Util.encode("hello".getBytes(StandardCharsets.UTF_8)));
        assertTrue(ShellEtcdV3Util.decode("5Lit5paH").length > 0);
        assertEquals("中文", ShellEtcdV3Util.text(ShellEtcdV3Util.decode("5Lit5paH")));
    }

    /**
     * 新增键的完整键名应按父目录前缀与相对路径拼接
     */
    @Test
    public void resolveKeyJoinsParentPrefixAndInput() {
        assertEquals("/aa/bb", ShellEtcdV3Util.resolveKey("/aa/", "bb"));
        assertEquals("/aa/bb/c", ShellEtcdV3Util.resolveKey("/aa/", "bb/c"));
        assertEquals("/aa/bb", ShellEtcdV3Util.resolveKey("/aa/", "/bb"));
        assertEquals("/aa/bb", ShellEtcdV3Util.resolveKey("/aa/", "  /bb  "));
        assertEquals("aa/bb", ShellEtcdV3Util.resolveKey(null, "aa/bb"));
        assertEquals("/aa/cc", ShellEtcdV3Util.resolveKey("", "/aa/cc"));
        assertEquals("", ShellEtcdV3Util.resolveKey("/aa/", ""));
        assertEquals("", ShellEtcdV3Util.resolveKey("/aa/", "   "));
        assertEquals("", ShellEtcdV3Util.resolveKey("/aa/", "/"));
    }
}