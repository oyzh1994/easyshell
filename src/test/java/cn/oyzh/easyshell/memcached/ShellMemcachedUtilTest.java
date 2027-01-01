package cn.oyzh.easyshell.memcached;

import cn.oyzh.easyshell.dto.memcached.ShellMemcachedInfo;
import cn.oyzh.easyshell.dto.memcached.ShellMemcachedKeyItem;
import cn.oyzh.easyshell.dto.memcached.ShellMemcachedValue;
import cn.oyzh.easyshell.exception.ShellException;
import org.junit.Test;

import java.nio.charset.StandardCharsets;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

/**
 * Memcached 工具类与 DTO 单元测试
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellMemcachedUtilTest {

    @Test
    public void keyValidation() {
        assertTrue(ShellMemcachedUtil.isValidKey("foo"));
        assertTrue(ShellMemcachedUtil.isValidKey("中文键_1"));
        assertFalse(ShellMemcachedUtil.isValidKey(""));
        assertFalse(ShellMemcachedUtil.isValidKey(null));
        assertFalse(ShellMemcachedUtil.isValidKey("a b"));
        assertFalse(ShellMemcachedUtil.isValidKey("a\nb"));
        assertFalse(ShellMemcachedUtil.isValidKey("a\u007fb"));
        StringBuilder max = new StringBuilder();
        for (int i = 0; i < 250; i++) {
            max.append('a');
        }
        assertTrue(ShellMemcachedUtil.isValidKey(max.toString()));
        assertFalse(ShellMemcachedUtil.isValidKey(max + "b"));
        ShellException ex = assertThrows(ShellException.class, () -> ShellMemcachedUtil.validateKey("bad key"));
        assertTrue(ex.getMessage().contains("250"));
        assertThrows(ShellException.class, () -> ShellMemcachedUtil.validateKey(" "));
        assertThrows(ShellException.class, () -> ShellMemcachedUtil.validateKey(null));
    }

    @Test
    public void decodeMetaKey() {
        assertNull(ShellMemcachedUtil.decodeMetaKey(null));
        assertEquals("plain", ShellMemcachedUtil.decodeMetaKey("plain"));
        assertEquals("hello world", ShellMemcachedUtil.decodeMetaKey("hello%20world"));
        assertEquals("中文", ShellMemcachedUtil.decodeMetaKey("%E4%B8%AD%E6%96%87"));
        assertEquals("100%", ShellMemcachedUtil.decodeMetaKey("100%"));
        assertEquals("bad%zz", ShellMemcachedUtil.decodeMetaKey("bad%zz"));
    }

    @Test
    public void parseMetaDumpLine() {
        long now = 1_700_000_000_000L;
        assertNull(ShellMemcachedUtil.parseMetaDumpLine(null, now));
        assertNull(ShellMemcachedUtil.parseMetaDumpLine("END", now));
        assertNull(ShellMemcachedUtil.parseMetaDumpLine("key= #1", now));
        assertNull(ShellMemcachedUtil.parseMetaDumpLine("key=bad exp=abc", now));
        ShellMemcachedKeyItem item = ShellMemcachedUtil.parseMetaDumpLine(
                "key=foo%20bar exp=1700000100 la=1700000000 cas=12 fetch=yes cls=1 size=68 flags=7", now);
        assertNotNull(item);
        assertEquals("foo bar", item.getKey());
        assertEquals(1_700_000_100_000L, item.getExpireAt());
        assertEquals(Long.valueOf(100), item.getTtlSeconds());
        assertEquals(1_700_000_000_000L, item.getLastAccessAt());
        assertEquals(12, item.getCas());
        assertEquals(Boolean.TRUE, item.getFetched());
        assertEquals(1, item.getCls());
        assertEquals(68, item.getSize());
        assertEquals(7, item.getFlags());
        assertTrue(item.hasTtl());
        ShellMemcachedKeyItem never = ShellMemcachedUtil.parseMetaDumpLine(
                "key=bar exp=-1 la=0 cas=1 fetch=no cls=2 size=5", now);
        assertNotNull(never);
        assertEquals("bar", never.getKey());
        assertEquals(-1, never.getExpireAt());
        assertEquals(Long.valueOf(-1), never.getTtlSeconds());
        assertEquals(-1, never.getLastAccessAt());
        assertEquals(Boolean.FALSE, never.getFetched());
        assertTrue(never.hasTtl());
    }

    @Test
    public void parseCachedumpLine() {
        long now = 1_700_000_000_000L;
        assertNull(ShellMemcachedUtil.parseCachedumpLine(null, now));
        assertNull(ShellMemcachedUtil.parseCachedumpLine("END", now));
        assertNull(ShellMemcachedUtil.parseCachedumpLine("ITEM bad", now));
        ShellMemcachedKeyItem item = ShellMemcachedUtil.parseCachedumpLine("ITEM foo [12 b; 1700000060 s] 123", now);
        assertNotNull(item);
        assertEquals("foo", item.getKey());
        assertEquals(12, item.getSize());
        assertEquals(1_700_000_060_000L, item.getExpireAt());
        assertEquals(Long.valueOf(60), item.getTtlSeconds());
        assertEquals(123, item.getCas());
        ShellMemcachedKeyItem legacy = ShellMemcachedUtil.parseCachedumpLine("ITEM bar [3 b; 0 s]", now);
        assertNotNull(legacy);
        assertEquals("bar", legacy.getKey());
        assertEquals(-1, legacy.getExpireAt());
        assertEquals(Long.valueOf(-1), legacy.getTtlSeconds());
        assertTrue(legacy.hasTtl());
    }

    @Test
    public void formatHelpers() {
        assertEquals("—", ShellMemcachedUtil.formatSize(-1));
        assertEquals("0 B", ShellMemcachedUtil.formatSize(0));
        assertEquals("1023 B", ShellMemcachedUtil.formatSize(1023));
        assertEquals("1.00 KB", ShellMemcachedUtil.formatSize(1024));
        assertEquals("1.50 MB", ShellMemcachedUtil.formatSize(1024 * 1024 * 3 / 2));
        assertEquals("1.00 GB", ShellMemcachedUtil.formatSize(1024L * 1024 * 1024));
        assertEquals("0s", ShellMemcachedUtil.formatUptime(0));
        assertEquals("0s", ShellMemcachedUtil.formatUptime(-5));
        assertEquals("45s", ShellMemcachedUtil.formatUptime(45));
        assertEquals("1m 5s", ShellMemcachedUtil.formatUptime(65));
        assertEquals("1h 1m 5s", ShellMemcachedUtil.formatUptime(3665));
        assertEquals("1d 0h 1m 5s", ShellMemcachedUtil.formatUptime(86465));
        assertEquals("—", ShellMemcachedUtil.formatTtl(null));
        assertEquals("∞", ShellMemcachedUtil.formatTtl(-1L));
        assertEquals("1m 0s", ShellMemcachedUtil.formatTtl(60L));
        assertTrue(ShellMemcachedUtil.isErrorLine("ERROR"));
        assertTrue(ShellMemcachedUtil.isErrorLine("CLIENT_ERROR bad command"));
        assertTrue(ShellMemcachedUtil.isErrorLine("SERVER_ERROR out of memory"));
        assertFalse(ShellMemcachedUtil.isErrorLine("STORED"));
        assertFalse(ShellMemcachedUtil.isErrorLine(null));
    }

    @Test
    public void valueDto() {
        ShellMemcachedValue value = new ShellMemcachedValue();
        value.setKey("k");
        value.setFlags(3);
        value.setValue("你好".getBytes(StandardCharsets.UTF_8));
        assertEquals("k", value.getKey());
        assertEquals(3, value.getFlags());
        assertEquals("你好", value.valueText());
        assertEquals(6, value.valueSize());
        assertFalse(value.hasCas());
        value.setCas(0);
        assertTrue(value.hasCas());
        value.setValue(null);
        assertEquals("", value.valueText());
        assertEquals(0, value.valueSize());
    }

    @Test
    public void infoDto() {
        ShellMemcachedInfo info = new ShellMemcachedInfo();
        info.setVersion("1.6.47");
        info.setStats(Map.ofEntries(
                Map.entry("uptime", "3665"),
                Map.entry("curr_connections", "5"),
                Map.entry("total_connections", "10"),
                Map.entry("curr_items", "2"),
                Map.entry("total_items", "4"),
                Map.entry("bytes", "128"),
                Map.entry("limit_maxbytes", "1073741824"),
                Map.entry("cmd_get", "3"),
                Map.entry("cmd_set", "1"),
                Map.entry("get_hits", "2"),
                Map.entry("get_misses", "1"),
                Map.entry("evictions", "0"),
                Map.entry("expired_unfetched", "1"),
                Map.entry("threads", "4"),
                Map.entry("not_number", "abc")));
        assertEquals("1.6.47", info.getVersion());
        assertEquals("3665", info.text("uptime"));
        assertEquals(3665, info.uptime());
        assertEquals(5, info.currConnections());
        assertEquals(10, info.totalConnections());
        assertEquals(2, info.currItems());
        assertEquals(4, info.totalItems());
        assertEquals(128, info.bytes());
        assertEquals(1073741824L, info.limitMaxBytes());
        assertEquals(3, info.cmdGet());
        assertEquals(1, info.cmdSet());
        assertEquals(2, info.getHits());
        assertEquals(1, info.getMisses());
        assertEquals(0, info.evictions());
        assertEquals(1, info.expiredUnfetched());
        assertEquals(4, info.threads());
        assertEquals(0, info.number("missing"));
        assertEquals(0, info.number("not_number"));
        assertEquals(0, info.number(""));
        assertEquals(200.0 / 3, info.hitRate(), 1e-9);
        ShellMemcachedInfo empty = new ShellMemcachedInfo();
        assertEquals(0, empty.hitRate(), 0);
    }
}
