package cn.oyzh.easyshell.etcd;

import cn.oyzh.easyshell.etcd.ShellEtcdUtil;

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
public class ShellEtcdUtilTest {

    /**
     * 普通前缀的结束值应为末尾字节加一
     */
    @Test
    public void prefixEndIncrementsLastByte() {
        assertArrayEquals(new byte[]{'/', 'a', 'p', 'p', '0'}, ShellEtcdUtil.prefixEnd("/app/".getBytes(StandardCharsets.UTF_8)));
        assertArrayEquals(new byte[]{'a', 'b'}, ShellEtcdUtil.prefixEnd(new byte[]{'a', 'a'}));
    }

    /**
     * 末尾连续0xFF时应截断并进位
     */
    @Test
    public void prefixEndCarriesOverTrailingFF() {
        assertArrayEquals(new byte[]{'a', (byte) 0xff}, ShellEtcdUtil.prefixEnd(new byte[]{'a', (byte) 0xfe}));
        assertArrayEquals(new byte[]{'b'}, ShellEtcdUtil.prefixEnd(new byte[]{'a', (byte) 0xff}));
    }

    /**
     * 全0xFF与空前缀应回退为全量扫描结束值
     */
    @Test
    public void prefixEndFallsBackToAllKey() {
        assertArrayEquals(new byte[]{0}, ShellEtcdUtil.prefixEnd(new byte[]{(byte) 0xff, (byte) 0xff}));
        assertArrayEquals(new byte[]{0}, ShellEtcdUtil.prefixEnd(new byte[0]));
        assertArrayEquals(new byte[]{0}, ShellEtcdUtil.prefixEnd(null));
    }

    /**
     * 分页下一键应为末尾追加\0
     */
    @Test
    public void nextKeyAppendsZeroByte() {
        assertArrayEquals(new byte[]{'a', 0}, ShellEtcdUtil.nextKey(new byte[]{'a'}));
        assertArrayEquals(new byte[]{0}, ShellEtcdUtil.nextKey(null));
    }

    /**
     * base64与文本工具应可往返
     */
    @Test
    public void codecRoundTrip() {
        assertEquals("hello", ShellEtcdUtil.text(ShellEtcdUtil.decode(ShellEtcdUtil.encode("hello".getBytes(StandardCharsets.UTF_8)))));
        assertEquals("", ShellEtcdUtil.text(ShellEtcdUtil.decode(null)));
        assertEquals(0, ShellEtcdUtil.decode("").length);
        assertArrayEquals(new byte[0], ShellEtcdUtil.bytes(null));
        assertEquals("aGVsbG8=", ShellEtcdUtil.encode("hello".getBytes(StandardCharsets.UTF_8)));
        assertTrue(ShellEtcdUtil.decode("5Lit5paH").length > 0);
        assertEquals("中文", ShellEtcdUtil.text(ShellEtcdUtil.decode("5Lit5paH")));
    }

    /**
     * 新增键的完整键名应按父目录前缀与相对路径拼接
     */
    @Test
    public void resolveKeyJoinsParentPrefixAndInput() {
        assertEquals("/aa/bb", ShellEtcdUtil.resolveKey("/aa/", "bb"));
        assertEquals("/aa/bb/c", ShellEtcdUtil.resolveKey("/aa/", "bb/c"));
        assertEquals("/aa/bb", ShellEtcdUtil.resolveKey("/aa/", "/bb"));
        assertEquals("/aa/bb", ShellEtcdUtil.resolveKey("/aa/", "  /bb  "));
        assertEquals("aa/bb", ShellEtcdUtil.resolveKey(null, "aa/bb"));
        assertEquals("/aa/cc", ShellEtcdUtil.resolveKey("", "/aa/cc"));
        assertEquals("", ShellEtcdUtil.resolveKey("/aa/", ""));
        assertEquals("", ShellEtcdUtil.resolveKey("/aa/", "   "));
        assertEquals("", ShellEtcdUtil.resolveKey("/aa/", "/"));
    }
}