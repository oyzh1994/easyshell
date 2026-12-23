package cn.oyzh.easyshell.etcd;

import cn.oyzh.easyshell.dto.etcd.ShellEtcdAlarm;
import cn.oyzh.easyshell.dto.etcd.ShellEtcdHeader;
import cn.oyzh.easyshell.dto.etcd.ShellEtcdKV;
import cn.oyzh.easyshell.dto.etcd.ShellEtcdLease;
import cn.oyzh.easyshell.dto.etcd.ShellEtcdMember;
import cn.oyzh.easyshell.dto.etcd.ShellEtcdStatus;
import cn.oyzh.easyshell.dto.etcd.ShellEtcdVersion;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import org.junit.Test;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * etcd数据模型解析测试
 *
 * @author oyzh
 * @since 2026-12-24
 */
public class ShellEtcdDtoTest {

    /**
     * 解析json
     *
     * @param text json文本
     * @return json对象
     */
    private static JSONObject json(String text) {
        return JSON.parseObject(text);
    }

    /**
     * 告警成员ID应保持无符号64位字符串，不受long范围限制
     */
    @Test
    public void alarmKeepsUnsignedMemberId() {
        ShellEtcdAlarm alarm = ShellEtcdAlarm.parse(json("{\"memberID\":\"18446744073709551615\",\"alarm\":\"NOSPACE\"}"));
        assertNotNull(alarm);
        assertEquals("18446744073709551615", alarm.getMemberId());
        assertEquals("NOSPACE", alarm.getAlarm());
        assertNull("空json应返回null", ShellEtcdAlarm.parse(null));
    }

    /**
     * 响应头应保留超大集群ID与成员ID字符串
     */
    @Test
    public void headerKeepsUnsignedIds() {
        ShellEtcdHeader header = ShellEtcdHeader.parse(json(
                "{\"cluster_id\":\"14841639068965178418\",\"member_id\":\"10276657743932975437\","
                        + "\"revision\":\"12\",\"raft_term\":\"2\"}"));
        assertNotNull(header);
        assertEquals("14841639068965178418", header.getClusterId());
        assertEquals("10276657743932975437", header.getMemberId());
        assertEquals(12, header.getRevision());
        assertEquals(2, header.getRaftTerm());
        assertNull("空json应返回null", ShellEtcdHeader.parse(null));
    }

    /**
     * 键值解析应支持base64字节、租约判定与空安全
     */
    @Test
    public void kvParsesBase64AndLease() {
        String key = "a/b";
        byte[] value = new byte[]{0, 1, 2, (byte) 0xff};
        JSONObject json = new JSONObject();
        json.put("key", ShellEtcdUtil.encode(key.getBytes(StandardCharsets.UTF_8)));
        json.put("value", ShellEtcdUtil.encode(value));
        json.put("create_revision", 3);
        json.put("mod_revision", 5);
        json.put("version", 2);
        json.put("lease", "7587859404872468801");
        ShellEtcdKV kv = ShellEtcdKV.parse(json);
        assertNotNull(kv);
        assertEquals(key, kv.keyText());
        assertEquals(3, kv.getCreateRevision());
        assertEquals(5, kv.getModRevision());
        assertEquals(2, kv.getVersion());
        assertEquals("7587859404872468801", kv.getLease());
        assertTrue("非0租约应判定存在", kv.hasLease());
        assertEquals(4, kv.valueSize());
        assertTrue("二进制值应原样保留", Arrays.equals(value, kv.getValue()));
        // 无租约/0租约/空json
        JSONObject noLease = new JSONObject();
        noLease.put("key", ShellEtcdUtil.encode("k".getBytes(StandardCharsets.UTF_8)));
        ShellEtcdKV kv0 = ShellEtcdKV.parse(noLease);
        assertNotNull(kv0);
        assertFalse("缺省租约不应判定存在", kv0.hasLease());
        assertEquals("缺省值应为空", "", kv0.valueText());
        assertEquals(0, kv0.valueSize());
        noLease.put("lease", "0");
        assertFalse("0租约不应判定存在", ShellEtcdKV.parse(noLease).hasLease());
        noLease.put("lease", "");
        assertFalse("空租约不应判定存在", ShellEtcdKV.parse(noLease).hasLease());
        assertNull("空json应返回null", ShellEtcdKV.parse(null));
    }

    /**
     * 租约解析应覆盖嵌套结果、关联键与空安全
     */
    @Test
    public void leaseParsesAllShapes() {
        ShellEtcdLease grant = ShellEtcdLease.parseGrant(json("{\"ID\":\"18446744073709551615\",\"TTL\":\"60\"}"));
        assertEquals("18446744073709551615", grant.getId());
        assertEquals(60, grant.getTtl());
        assertEquals(60, grant.getGrantedTtl());
        ShellEtcdLease kept = ShellEtcdLease.parseKeepAlive(json("{\"result\":{\"ID\":\"18446744073709551615\",\"TTL\":\"30\"}}"));
        assertNotNull(kept);
        assertEquals("18446744073709551615", kept.getId());
        assertEquals(30, kept.getTtl());
        ShellEtcdLease ttl = ShellEtcdLease.parseTimeToLive(json(
                "{\"ID\":\"7\",\"TTL\":\"45\",\"grantedTTL\":\"60\",\"keys\":[\"YQ==\",\"Yg==\"]}"));
        assertEquals("7", ttl.getId());
        assertEquals(45, ttl.getTtl());
        assertEquals(60, ttl.getGrantedTtl());
        assertEquals(2, ttl.getKeys().size());
        assertEquals("YQ==", ttl.getKeys().get(0));
        assertNull("空json应返回null", ShellEtcdLease.parseKeepAlive(null));
        assertNotNull("空json应返回空对象", ShellEtcdLease.parseGrant(null));
        assertNotNull("空json应返回空对象", ShellEtcdLease.parseTimeToLive(null));
        assertTrue("空json关联键应为空", ShellEtcdLease.parseTimeToLive(null).getKeys().isEmpty());
    }

    /**
     * 版本解析应支持空json
     */
    @Test
    public void versionParsesNullSafe() {
        ShellEtcdVersion version = ShellEtcdVersion.parse(json("{\"etcdserver\":\"3.5.17\",\"etcdcluster\":\"3.5.0\"}"));
        assertEquals("3.5.17", version.getServerVersion());
        assertEquals("3.5.0", version.getClusterVersion());
        ShellEtcdVersion empty = ShellEtcdVersion.parse(null);
        assertNotNull(empty);
        assertNull(empty.getServerVersion());
        assertNull(empty.getClusterVersion());
    }

    /**
     * 集群成员解析应覆盖地址列表、学习者与leader判定
     */
    @Test
    public void memberParsesUrlsAndLeader() {
        ShellEtcdMember member = ShellEtcdMember.parse(json(
                "{\"ID\":\"10276657743932975437\",\"name\":\"node-1\","
                        + "\"peerURLs\":[\"http://127.0.0.1:2380\"],"
                        + "\"clientURLs\":[\"http://127.0.0.1:2379\"],\"isLearner\":true}"));
        assertNotNull(member);
        assertEquals("10276657743932975437", member.getId());
        assertEquals("node-1", member.getName());
        assertEquals("http://127.0.0.1:2380", member.getPeerURLs().get(0));
        assertEquals("http://127.0.0.1:2379", member.primaryClientURL());
        assertTrue("应识别学习者", member.isLearner());
        assertTrue("应与leaderID匹配", member.isLeader("10276657743932975437"));
        assertFalse("不匹配的leaderID不应判定为leader", member.isLeader("1"));
        assertFalse("空leaderID不应判定为leader", member.isLeader(null));
        ShellEtcdMember empty = ShellEtcdMember.parse(json("{}"));
        assertNotNull(empty);
        assertTrue(empty.getPeerURLs().isEmpty());
        assertTrue(empty.getClientURLs().isEmpty());
        assertNull("无客户端地址时应返回null", empty.primaryClientURL());
        assertFalse(empty.isLearner());
        assertNull("空json应返回null", ShellEtcdMember.parse(null));
    }

    /**
     * 端点状态解析应覆盖统计字段与空安全
     */
    @Test
    public void statusParsesFields() {
        ShellEtcdStatus status = ShellEtcdStatus.parse(json(
                "{\"header\":{\"cluster_id\":\"1\",\"member_id\":\"2\",\"revision\":\"9\",\"raft_term\":\"3\"},"
                        + "\"version\":\"3.5.17\",\"dbSize\":\"20480\",\"leader\":\"2\",\"raftIndex\":\"15\","
                        + "\"raftTerm\":\"3\",\"raftAppliedIndex\":\"15\",\"dbSizeInUse\":\"10240\",\"isLearner\":false}"));
        assertNotNull(status);
        assertNotNull(status.getHeader());
        assertEquals(9, status.getHeader().getRevision());
        assertEquals("3.5.17", status.getVersion());
        assertEquals(20480, status.getDbSize());
        assertEquals(10240, status.getDbSizeInUse());
        assertEquals("2", status.getLeader());
        assertEquals(15, status.getRaftIndex());
        assertEquals(15, status.getRaftAppliedIndex());
        assertEquals(3, status.getRaftTerm());
        assertFalse(status.isLearner());
        ShellEtcdStatus empty = ShellEtcdStatus.parse(null);
        assertNotNull(empty);
        assertNull(empty.getHeader());
        assertNull(empty.getVersion());
        assertNull(empty.getLeader());
    }
}