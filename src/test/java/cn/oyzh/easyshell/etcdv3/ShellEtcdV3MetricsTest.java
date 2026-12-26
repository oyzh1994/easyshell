package cn.oyzh.easyshell.etcdv3;

import cn.oyzh.easyshell.dto.etcdv3.ShellEtcdV3Header;
import cn.oyzh.easyshell.dto.etcdv3.ShellEtcdV3Member;
import cn.oyzh.easyshell.dto.etcdv3.ShellEtcdV3Metrics;
import cn.oyzh.easyshell.dto.etcdv3.ShellEtcdV3ServerSnapshot;
import cn.oyzh.easyshell.dto.etcdv3.ShellEtcdV3Status;
import org.junit.Test;

import java.lang.reflect.Field;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * etcdv3监控指标解析与快照测试
 *
 * @author oyzh
 * @since 2026-12-25
 */
public class ShellEtcdV3MetricsTest {

    /**
     * 测试Prometheus指标解析
     */
    @Test
    public void parseMetrics() {
        String text = "# HELP etcd_server_has_leader Whether etcdv3 has a leader\n"
                + "etcd_server_has_leader 1\n"
                + "etcd_server_leader_changes_seen_total 3\n"
                + "etcd_mvcc_db_total_size_in_bytes 2.5e+06\n"
                + "etcd_mvcc_db_total_size_in_use_in_bytes 1048576\n"
                + "etcd_debugging_mvcc_keys_total 42\n"
                + "etcd_server_proposals_applied_total 1200\n"
                + "etcd_server_proposals_committed_total 1190\n"
                + "etcd_server_proposals_failed_total 5\n"
                + "etcd_server_slow_apply_total 1\n"
                + "process_resident_memory_bytes 5.8e+07\n"
                + "process_cpu_seconds_total 12.5\n"
                + "etcd_disk_wal_fsync_duration_seconds_bucket{le=\"0.008\"} 200\n"
                + "etcd_disk_wal_fsync_duration_seconds_bucket{le=\"0.004\"} 100\n"
                + "etcd_disk_wal_fsync_duration_seconds_bucket{le=\"+Inf\"} 200\n"
                + "etcd_disk_backend_commit_duration_seconds_bucket{le=\"0.002\"} 50\n"
                + "etcd_disk_backend_commit_duration_seconds_bucket{le=\"0.01\"} 100\n"
                + "etcd_disk_backend_commit_duration_seconds_bucket{le=\"+Inf\"} 100\n"
                + "malformed line\n"
                + "unknown_metric 123\n";
        ShellEtcdV3Metrics metrics = ShellEtcdV3Metrics.from(text);
        assertTrue(metrics.isAvailable());
        assertEquals(Boolean.TRUE, metrics.getHasLeader());
        assertEquals(Long.valueOf(3), metrics.getLeaderChanges());
        assertEquals(Long.valueOf(2500000), metrics.getDbSize());
        assertEquals(Long.valueOf(1048576), metrics.getDbSizeInUse());
        assertEquals(Long.valueOf(42), metrics.getKeysTotal());
        assertEquals(Long.valueOf(1200), metrics.getProposalsApplied());
        assertEquals(Long.valueOf(1190), metrics.getProposalsCommitted());
        assertEquals(Long.valueOf(5), metrics.getProposalsFailed());
        assertEquals(Long.valueOf(1), metrics.getSlowApply());
        assertEquals(58000000D, metrics.getProcessResidentMemory(), 0.1);
        assertEquals(12.5D, metrics.getProcessCpuSeconds(), 0.0001);
        assertEquals(8D, metrics.getWalFsyncP99Millis(), 0.0001);
        assertEquals(10D, metrics.getBackendCommitP99Millis(), 0.0001);
    }

    /**
     * 测试无+Inf桶时的P99回退
     */
    @Test
    public void percentileFallbackWithoutInf() {
        String text = "etcd_disk_wal_fsync_duration_seconds_bucket{le=\"0.001\"} 50\n"
                + "etcd_disk_wal_fsync_duration_seconds_bucket{le=\"0.01\"} 100\n";
        ShellEtcdV3Metrics metrics = ShellEtcdV3Metrics.from(text);
        assertTrue(metrics.isAvailable());
        assertEquals(10D, metrics.getWalFsyncP99Millis(), 0.0001);
        assertNull(metrics.getBackendCommitP99Millis());
    }

    /**
     * 测试空指标与无效指标
     */
    @Test
    public void invalidMetrics() {
        ShellEtcdV3Metrics empty = ShellEtcdV3Metrics.from(null);
        assertFalse(empty.isAvailable());
        assertNull(empty.getHasLeader());
        assertNull(empty.getWalFsyncP99Millis());
        ShellEtcdV3Metrics malformed = ShellEtcdV3Metrics.from("# only comments\nbad metric\nfoo bar\n");
        assertFalse(malformed.isAvailable());
        ShellEtcdV3Metrics zero = ShellEtcdV3Metrics.from("etcd_disk_wal_fsync_duration_seconds_bucket{le=\"+Inf\"} 0\n");
        assertTrue(zero.isAvailable());
        assertEquals(0D, zero.getWalFsyncP99Millis(), 0.0001);
    }

    /**
     * 测试监控快照派生信息
     *
     * @throws Exception 异常
     */
    @Test
    public void snapshotDerivedFields() throws Exception {
        ShellEtcdV3ServerSnapshot snapshot = new ShellEtcdV3ServerSnapshot();
        ShellEtcdV3Header header = new ShellEtcdV3Header();
        Field clusterId = ShellEtcdV3Header.class.getDeclaredField("clusterId");
        clusterId.setAccessible(true);
        clusterId.set(header, "cluster-1");
        Field revision = ShellEtcdV3Header.class.getDeclaredField("revision");
        revision.setAccessible(true);
        revision.setLong(header, 100L);
        ShellEtcdV3Status status = new ShellEtcdV3Status();
        Field statusHeader = ShellEtcdV3Status.class.getDeclaredField("header");
        statusHeader.setAccessible(true);
        statusHeader.set(status, header);
        setField(status, "leader", "11");
        setField(status, "raftIndex", 300L);
        setField(status, "raftAppliedIndex", 280L);
        setField(status, "dbSize", 2048L);
        setField(status, "dbSizeInUse", 1024L);
        snapshot.setStatus(status);
        ShellEtcdV3Member leader = new ShellEtcdV3Member();
        setField(leader, "id", "11");
        setField(leader, "name", "node-1");
        ShellEtcdV3Member learner = new ShellEtcdV3Member();
        setField(learner, "id", "12");
        setField(learner, "name", "node-2");
        setField(learner, "learner", true);
        snapshot.setMembers(List.of(leader, learner));
        ShellEtcdV3Metrics metrics = ShellEtcdV3Metrics.from("etcd_debugging_mvcc_keys_total 7\n");
        snapshot.setMetrics(metrics);
        assertTrue(snapshot.isHealthy());
        assertTrue(snapshot.hasLeader());
        assertEquals("node-1", snapshot.getLeaderName());
        assertEquals(leader, snapshot.getLeaderMember());
        assertEquals(20L, snapshot.getApplyLag());
        assertEquals(7L, snapshot.getKeyCount().longValue());
        assertEquals(1, snapshot.getLearnerCount());
        assertEquals(100L, snapshot.getRevision());

        setField(status, "leader", "0");
        assertFalse(snapshot.hasLeader());
        assertFalse(snapshot.isHealthy());
        assertNull(snapshot.getLeaderName());
        assertNull(snapshot.getLeaderMember());
        snapshot.setStatus(null);
        assertFalse(snapshot.isHealthy());
        assertEquals(0L, snapshot.getApplyLag());
        assertNotNull(snapshot.getMembers());
    }

    /**
     * 设置字段值
     *
     * @param target 目标对象
     * @param name   字段名
     * @param value  值
     * @throws Exception 异常
     */
    private static void setField(Object target, String name, Object value) throws Exception {
        Field field = target.getClass().getDeclaredField(name);
        field.setAccessible(true);
        field.set(target, value);
    }
}