package cn.oyzh.easyshell.etcd;

import cn.oyzh.easyshell.dto.etcd.ShellEtcdAlarm;
import cn.oyzh.easyshell.dto.etcd.ShellEtcdHeader;
import cn.oyzh.easyshell.dto.etcd.ShellEtcdKV;
import cn.oyzh.easyshell.dto.etcd.ShellEtcdLease;
import cn.oyzh.easyshell.dto.etcd.ShellEtcdMember;
import cn.oyzh.easyshell.dto.etcd.ShellEtcdStatus;
import cn.oyzh.easyshell.dto.etcd.ShellEtcdVersion;
import com.alibaba.fastjson2.JSON;
import com.google.protobuf.ByteString;
import io.etcd.jetcd.ByteSequence;
import io.etcd.jetcd.KeyValue;
import io.etcd.jetcd.Response;
import io.etcd.jetcd.cluster.Member;
import io.etcd.jetcd.lease.LeaseGrantResponse;
import io.etcd.jetcd.lease.LeaseKeepAliveResponse;
import io.etcd.jetcd.lease.LeaseTimeToLiveResponse;
import io.etcd.jetcd.maintenance.AlarmMember;
import io.etcd.jetcd.maintenance.AlarmType;
import io.etcd.jetcd.maintenance.StatusResponse;
import org.junit.Test;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * etcd数据模型转换测试（jetcd gRPC响应 → 界面模型）
 * <p>
 * 说明：jetcd的gRPC消息类（io.etcd.jetcd.api.*）与对外响应类（io.etcd.jetcd.*）存在同名冲突，
 * 无法同时import，故仅在此处用全限定名构造底层gRPC消息，测试方法体保持简洁。
 *
 * @author oyzh
 * @since 2026-12-24
 */
public class ShellEtcdDtoTest {

    /**
     * 构造底层响应头gRPC消息
     *
     * @param clusterId 集群id（原始long）
     * @param memberId  成员id（原始long）
     * @param revision  revision
     * @param raftTerm  raft任期
     * @return 响应头gRPC消息
     */
    private static io.etcd.jetcd.api.ResponseHeader protoHeader(long clusterId, long memberId, long revision, long raftTerm) {
        return io.etcd.jetcd.api.ResponseHeader.newBuilder()
                .setClusterId(clusterId)
                .setMemberId(memberId)
                .setRevision(revision)
                .setRaftTerm(raftTerm)
                .build();
    }

    /**
     * 构造jetcd响应头（实现接口）
     *
     * @return 响应头
     */
    private static Response.Header header(long clusterId, long memberId, long revision, long raftTerm) {
        return new Response.Header() {
            @Override
            public long getClusterId() {
                return clusterId;
            }

            @Override
            public long getMemberId() {
                return memberId;
            }

            @Override
            public long getRevision() {
                return revision;
            }

            @Override
            public long getRaftTerm() {
                return raftTerm;
            }
        };
    }

    /**
     * 构造键值响应的gRPC消息
     *
     * @param key     键
     * @param value   值
     * @param lease   租约id
     * @param create  创建revision
     * @param mod     修改revision
     * @param version version
     * @return 键值gRPC消息
     */
    private static io.etcd.jetcd.api.KeyValue protoKv(byte[] key, byte[] value, long lease, long create, long mod, long version) {
        return io.etcd.jetcd.api.KeyValue.newBuilder()
                .setKey(ByteString.copyFrom(key))
                .setValue(ByteString.copyFrom(value))
                .setCreateRevision(create)
                .setModRevision(mod)
                .setVersion(version)
                .setLease(lease)
                .build();
    }

    /**
     * 构造租约授予响应的gRPC消息
     *
     * @param id  租约id
     * @param ttl ttl秒
     * @return 租约授予gRPC消息
     */
    private static io.etcd.jetcd.api.LeaseGrantResponse protoGrant(long id, long ttl) {
        return io.etcd.jetcd.api.LeaseGrantResponse.newBuilder().setID(id).setTTL(ttl).build();
    }

    /**
     * 构造租约续期响应的gRPC消息
     *
     * @param id  租约id
     * @param ttl ttl秒
     * @return 租约续期gRPC消息
     */
    private static io.etcd.jetcd.api.LeaseKeepAliveResponse protoKeepAlive(long id, long ttl) {
        return io.etcd.jetcd.api.LeaseKeepAliveResponse.newBuilder().setID(id).setTTL(ttl).build();
    }

    /**
     * 构造成员gRPC消息
     *
     * @param id        成员id
     * @param name      成员名
     * @param peerUrls  peer地址
     * @param clientUrls 客户端地址
     * @param learner   是否学习者
     * @return 成员gRPC消息
     */
    private static io.etcd.jetcd.api.Member protoMember(long id, String name, String[] peerUrls, String[] clientUrls, boolean learner) {
        io.etcd.jetcd.api.Member.Builder builder = io.etcd.jetcd.api.Member.newBuilder()
                .setID(id)
                .setName(name)
                .setIsLearner(learner);
        for (String url : peerUrls) {
            builder.addPeerURLs(url);
        }
        for (String url : clientUrls) {
            builder.addClientURLs(url);
        }
        return builder.build();
    }

    /**
     * 构造端点状态gRPC消息
     *
     * @return 状态gRPC消息
     */
    private static io.etcd.jetcd.api.StatusResponse protoStatus() {
        return io.etcd.jetcd.api.StatusResponse.newBuilder()
                .setHeader(protoHeader(1L, 2L, 9L, 3L))
                .setVersion("3.5.17")
                .setDbSize(20480L)
                .setLeader(2L)
                .setRaftIndex(15L)
                .setRaftTerm(3L)
                .setRaftAppliedIndex(15L)
                .setDbSizeInUse(10240L)
                .setIsLearner(false)
                .build();
    }

    /**
     * 告警成员ID应保持无符号64位字符串，不受long范围限制
     */
    @Test
    public void alarmKeepsUnsignedMemberId() {
        ShellEtcdAlarm alarm = ShellEtcdAlarm.from(new AlarmMember(-1L, AlarmType.NOSPACE));
        assertNotNull(alarm);
        assertEquals("18446744073709551615", alarm.getMemberId());
        assertEquals("NOSPACE", alarm.getAlarm());
        assertNotNull("未知类型不应报错", ShellEtcdAlarm.from(new AlarmMember(1L, AlarmType.UNRECOGNIZED)));
        assertNull("空响应应返回null", ShellEtcdAlarm.from(null));
    }

    /**
     * 响应头应保留超大集群ID与成员ID字符串
     */
    @Test
    public void headerKeepsUnsignedIds() {
        // long 负数即 uint64 高位为1的值：-1 → 18446744073709551615
        ShellEtcdHeader converted = ShellEtcdHeader.from(header(-1L, -2L, 12L, 2L));
        assertNotNull(converted);
        assertEquals("18446744073709551615", converted.getClusterId());
        assertEquals("18446744073709551614", converted.getMemberId());
        assertEquals(12, converted.getRevision());
        assertEquals(2, converted.getRaftTerm());
        assertNull("空响应应返回null", ShellEtcdHeader.from(null));
    }

    /**
     * 键值转换应支持二进制值、无符号租约ID与空安全
     */
    @Test
    public void kvConvertsBinaryAndLease() {
        String key = "a/b";
        byte[] value = new byte[]{0, 1, 2, (byte) 0xff};
        ShellEtcdKV kv = ShellEtcdKV.from(new KeyValue(
                protoKv(key.getBytes(StandardCharsets.UTF_8), value, -1L, 3, 5, 2), ByteSequence.EMPTY));
        assertNotNull(kv);
        assertEquals(key, kv.keyText());
        assertEquals(3, kv.getCreateRevision());
        assertEquals(5, kv.getModRevision());
        assertEquals(2, kv.getVersion());
        assertEquals("18446744073709551615", kv.getLease());
        assertTrue("非0租约应判定存在", kv.hasLease());
        assertEquals(4, kv.valueSize());
        assertTrue("二进制值应原样保留", Arrays.equals(value, kv.getValue()));
        // 无租约/0租约
        ShellEtcdKV kv0 = ShellEtcdKV.from(new KeyValue(
                protoKv("k".getBytes(StandardCharsets.UTF_8), new byte[0], 0L, 0, 0, 0), ByteSequence.EMPTY));
        assertNotNull(kv0);
        assertNull("0租约应映射为null", kv0.getLease());
        assertFalse("缺省租约不应判定存在", kv0.hasLease());
        assertEquals("缺省值应为空", "", kv0.valueText());
        assertEquals(0, kv0.valueSize());
        assertNull("空响应应返回null", ShellEtcdKV.from(null));
    }

    /**
     * 租约转换应覆盖授予、续期、存活时间与空安全
     */
    @Test
    public void leaseConvertsAllShapes() {
        ShellEtcdLease grant = ShellEtcdLease.fromGrant(new LeaseGrantResponse(protoGrant(-1L, 60)));
        assertEquals("18446744073709551615", grant.getId());
        assertEquals(60, grant.getTtl());
        assertEquals(60, grant.getGrantedTtl());
        ShellEtcdLease kept = ShellEtcdLease.fromKeepAlive(new LeaseKeepAliveResponse(protoKeepAlive(7L, 30)));
        assertNotNull(kept);
        assertEquals("7", kept.getId());
        assertEquals(30, kept.getTtl());
        io.etcd.jetcd.api.LeaseTimeToLiveResponse ttlApi = io.etcd.jetcd.api.LeaseTimeToLiveResponse.newBuilder()
                .setID(7L)
                .setTTL(45)
                .setGrantedTTL(60)
                .addKeys(ByteString.copyFromUtf8("a"))
                .addKeys(ByteString.copyFromUtf8("中文"))
                .build();
        ShellEtcdLease ttl = ShellEtcdLease.fromTimeToLive(new LeaseTimeToLiveResponse(ttlApi));
        assertEquals("7", ttl.getId());
        assertEquals(45, ttl.getTtl());
        assertEquals(60, ttl.getGrantedTtl());
        assertEquals(2, ttl.getKeys().size());
        assertEquals("关联键应为原始键文本", "a", ttl.getKeys().get(0));
        assertEquals("中文", ttl.getKeys().get(1));
        assertNull("空响应应返回null", ShellEtcdLease.fromKeepAlive(null));
        assertNotNull("空响应应返回空对象", ShellEtcdLease.fromGrant(null));
        assertNotNull("空响应应返回空对象", ShellEtcdLease.fromTimeToLive(null));
        assertTrue("空响应关联键应为空", ShellEtcdLease.fromTimeToLive(null).getKeys().isEmpty());
    }

    /**
     * 版本转换应支持gRPC状态与HTTP /version两种来源
     */
    @Test
    public void versionConvertsBothSources() {
        // HTTP /version 返回服务端与集群版本
        ShellEtcdVersion version = ShellEtcdVersion.parse(JSON.parseObject("{\"etcdserver\":\"3.5.17\",\"etcdcluster\":\"3.5.0\"}"));
        assertEquals("3.5.17", version.getServerVersion());
        assertEquals("3.5.0", version.getClusterVersion());
        ShellEtcdVersion empty = ShellEtcdVersion.parse(null);
        assertNotNull(empty);
        assertNull(empty.getServerVersion());
        assertNull(empty.getClusterVersion());
        // gRPC 状态只提供服务端版本，集群版本留空
        ShellEtcdVersion fromStatus = ShellEtcdVersion.from(new StatusResponse(protoStatus()));
        assertEquals("3.5.17", fromStatus.getServerVersion());
        assertNull(fromStatus.getClusterVersion());
        assertNotNull(ShellEtcdVersion.from(null));
        assertNull(ShellEtcdVersion.from(null).getServerVersion());
    }

    /**
     * 集群成员转换应覆盖地址列表、学习者与无符号ID
     */
    @Test
    public void memberConvertsUrlsAndLearner() {
        Member member = new Member(protoMember(-3L, "node-1",
                new String[]{"http://127.0.0.1:2380"}, new String[]{"http://127.0.0.1:2379"}, true));
        ShellEtcdMember converted = ShellEtcdMember.from(member);
        assertNotNull(converted);
        assertEquals("18446744073709551613", converted.getId());
        assertEquals("node-1", converted.getName());
        assertEquals("http://127.0.0.1:2380", converted.getPeerURLs().get(0));
        assertEquals("http://127.0.0.1:2379", converted.primaryClientURL());
        assertTrue("应识别学习者", converted.isLearner());
        assertTrue("应与leaderID匹配", converted.isLeader("18446744073709551613"));
        assertFalse("不匹配的leaderID不应判定为leader", converted.isLeader("1"));
        assertFalse("空leaderID不应判定为leader", converted.isLeader(null));
        ShellEtcdMember empty = ShellEtcdMember.from(new Member(protoMember(0L, "", new String[0], new String[0], false)));
        assertNotNull(empty);
        assertTrue(empty.getPeerURLs().isEmpty());
        assertTrue(empty.getClientURLs().isEmpty());
        assertNull("无客户端地址时应返回null", empty.primaryClientURL());
        assertFalse(empty.isLearner());
        assertNull("空响应应返回null", ShellEtcdMember.from(null));
    }

    /**
     * 端点状态转换应覆盖统计字段与空安全
     */
    @Test
    public void statusConvertsFields() {
        ShellEtcdStatus status = ShellEtcdStatus.from(new StatusResponse(protoStatus()));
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
        ShellEtcdStatus empty = ShellEtcdStatus.from(null);
        assertNotNull(empty);
        assertNull(empty.getHeader());
        assertNull(empty.getVersion());
        assertNull(empty.getLeader());
    }
}