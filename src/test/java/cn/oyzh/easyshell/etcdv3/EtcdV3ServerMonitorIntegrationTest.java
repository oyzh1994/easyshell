package cn.oyzh.easyshell.etcdv3;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.dto.etcdv3.ShellEtcdV3Alarm;
import cn.oyzh.easyshell.dto.etcdv3.ShellEtcdV3Metrics;
import cn.oyzh.easyshell.dto.etcdv3.ShellEtcdV3ServerSnapshot;
import cn.oyzh.easyshell.dto.etcdv3.ShellEtcdV3Status;
import cn.oyzh.easyshell.dto.etcdv3.ShellEtcdV3Version;
import cn.oyzh.easyshell.fx.etcdv3.ShellEtcdV3ServerMonitorPane;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.easyshell.tabs.etcdv3.server.ShellEtcdV3AlarmTabController;
import cn.oyzh.easyshell.tabs.etcdv3.server.ShellEtcdV3ClusterTabController;
import cn.oyzh.easyshell.tabs.etcdv3.server.ShellEtcdV3InfoTabController;
import cn.oyzh.easyshell.tabs.etcdv3.server.ShellEtcdV3MonitorTabController;
import cn.oyzh.easyshell.tabs.etcdv3.server.ShellEtcdV3ServerTabController;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.plus.controls.chart.FXLineChart;
import cn.oyzh.fx.plus.controls.label.FXLabel;
import cn.oyzh.fx.plus.controls.table.FXTableView;
import cn.oyzh.fx.plus.ext.FXMLResult;
import cn.oyzh.fx.plus.ext.FXMLLoaderExt;
import cn.oyzh.fx.plus.property.KeyValueProperty;
import javafx.application.Platform;
import org.junit.After;
import org.junit.Assume;
import org.junit.Before;
import org.junit.BeforeClass;
import org.junit.Test;

import java.io.IOException;
import java.lang.reflect.Field;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * etcdv3服务端监控真实集成测试（需本地 127.0.0.1:2379 运行 etcdv3）
 *
 * @author oyzh
 * @since 2026-12-25
 */
public class EtcdV3ServerMonitorIntegrationTest {

    /**
     * 测试键前缀
     */
    private static final String PREFIX = "easyshell-monitor-test/";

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
     * 启动JavaFx
     */
    @BeforeClass
    public static void startJavaFx() {
        JavaFxToolkitSupport.ensureStarted();
    }

    /**
     * 初始化
     */
    @Before
    public void setUp() {
        Assume.assumeTrue("本地 etcdv3(127.0.0.1:2379) 未运行，跳过集成测试", available());
        ShellConnect connect = new ShellConnect();
        connect.setType(ShellPrototype.ETCDV3);
        connect.setName("etcdv3-monitor-test");
        connect.setHost("127.0.0.1:2379");
        this.client = new ShellEtcdV3Client(connect);
        this.client.start(3000);
        this.client.deletePrefix(PREFIX);
        this.client.put(PREFIX + "key", "value".getBytes(StandardCharsets.UTF_8), null);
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
     * 测试真实etcdv3指标采集与快照
     */
    @Test
    public void collectMetricsAndSnapshot() {
        ShellEtcdV3Metrics metrics = this.client.metrics();
        assertNotNull("应能从本地etcdv3读取/metrics", metrics);
        assertTrue(metrics.isAvailable());
        assertEquals(Boolean.TRUE, metrics.getHasLeader());
        assertNotNull(metrics.getDbSize());
        assertTrue(metrics.getDbSize() > 0);
        assertNotNull(metrics.getKeysTotal());
        assertTrue(metrics.getKeysTotal() >= 1);
        assertNotNull(metrics.getProposalsApplied());
        assertNotNull(metrics.getProposalsFailed());
        assertNotNull(metrics.getProcessResidentMemory());
        assertTrue(metrics.getProcessResidentMemory() > 0);
        assertNotNull(metrics.getProcessCpuSeconds());
        assertNotNull(metrics.getWalFsyncP99Millis());
        assertTrue(metrics.getWalFsyncP99Millis() >= 0);
        assertNotNull(metrics.getBackendCommitP99Millis());
        assertTrue(metrics.getBackendCommitP99Millis() >= 0);

        ShellEtcdV3Status status = this.client.status();
        ShellEtcdV3Version version = this.client.version();
        ShellEtcdV3ServerSnapshot snapshot = this.buildSnapshot(status, version, metrics);
        assertTrue(snapshot.isHealthy());
        assertTrue(snapshot.hasLeader());
        assertNotNull(snapshot.getLeaderName());
        assertFalse(snapshot.getMembers().isEmpty());
        assertNotNull(snapshot.getKeyCount());
        assertTrue(snapshot.getKeyCount() >= 1);
        assertTrue(snapshot.getRevision() > 0);
        assertEquals(0, snapshot.getApplyLag());
    }

    /**
     * 测试关闭后的客户端不再读取指标
     */
    @Test
    public void metricsUnavailableAfterClose() {
        assertNotNull(this.client.metrics());
        this.client.close();
        assertNull(this.client.metrics());
    }

    /**
     * 测试服务端监控页面消费真实快照
     *
     * @throws Throwable 异常
     */
    @Test
    public void serverTabRendersSnapshot() throws Throwable {
        ShellEtcdV3ServerSnapshot snapshot = this.buildSnapshot(this.client.status(), this.client.version(), this.client.metrics());
        AtomicReference<Throwable> error = new AtomicReference<>();
        CountDownLatch latch = new CountDownLatch(1);
        Platform.runLater(() -> {
            try {
                FXMLResult result = FXMLLoaderExt.loadFromUrl("/tabs/etcdv3/server/shellEtcdV3ServerTab.fxml");
                assertNotNull(result);
                ShellEtcdV3ServerTabController controller = (ShellEtcdV3ServerTabController) result.getController();
                assertNotNull(controller);
                ShellEtcdV3ServerMonitorPane monitorPane = (ShellEtcdV3ServerMonitorPane) field(controller, "monitorPane");
                ShellEtcdV3MonitorTabController monitor = (ShellEtcdV3MonitorTabController) field(controller, "monitorController");
                ShellEtcdV3InfoTabController infoBasic = (ShellEtcdV3InfoTabController) field(controller, "infoBasicController");
                ShellEtcdV3InfoTabController infoStorage = (ShellEtcdV3InfoTabController) field(controller, "infoStorageController");
                ShellEtcdV3InfoTabController infoRaft = (ShellEtcdV3InfoTabController) field(controller, "infoRaftController");
                ShellEtcdV3InfoTabController infoRuntime = (ShellEtcdV3InfoTabController) field(controller, "infoRuntimeController");
                ShellEtcdV3ClusterTabController cluster = (ShellEtcdV3ClusterTabController) field(controller, "clusterController");
                ShellEtcdV3AlarmTabController alarms = (ShellEtcdV3AlarmTabController) field(controller, "alarmsController");
                monitorPane.update(snapshot);
                monitor.update(snapshot);
                infoBasic.update(snapshot);
                infoStorage.update(snapshot);
                infoRaft.update(snapshot);
                infoRuntime.update(snapshot);
                cluster.update(snapshot);
                alarms.update(snapshot);

                FXTableView<KeyValueProperty<String, Object>> basicTable = (FXTableView<KeyValueProperty<String, Object>>) field(infoBasic, "infoTable");
                assertEquals(snapshot.getStatus().getVersion(), rowValue(basicTable, ShellI18nHelper.etcdv3ServerVersion()));
                FXTableView<KeyValueProperty<String, Object>> storageTable = (FXTableView<KeyValueProperty<String, Object>>) field(infoStorage, "infoTable");
                assertEquals(String.valueOf(snapshot.getKeyCount()), rowValue(storageTable, ShellI18nHelper.etcdv3KeyCount()));
                FXTableView<KeyValueProperty<String, Object>> raftTable = (FXTableView<KeyValueProperty<String, Object>>) field(infoRaft, "infoTable");
                assertEquals(snapshot.getLeaderName(), rowValue(raftTable, ShellI18nHelper.etcdv3Leader()));
                FXTableView<KeyValueProperty<String, Object>> runtimeTable = (FXTableView<KeyValueProperty<String, Object>>) field(infoRuntime, "infoTable");
                assertEquals(String.valueOf(snapshot.getAlarms().size()), rowValue(runtimeTable, ShellI18nHelper.etcdv3Alarms()));
                FXLabel summary = (FXLabel) field(cluster, "summary");
                assertTrue(summary.getText().contains(String.valueOf(snapshot.getMembers().size())));
                FXTableView<ShellEtcdV3Alarm> alarmTable = (FXTableView<ShellEtcdV3Alarm>) field(alarms, "alarmTable");
                assertEquals(snapshot.getAlarms().size(), alarmTable.getItems().size());
                FXLineChart<?, ?> revisionChart = (FXLineChart<?, ?>) field(monitor, "revisionChart");
                assertNotNull(revisionChart.getChartData(0));
                assertFalse(revisionChart.getChartData(0).getData().isEmpty());
                FXLineChart<?, ?> dbChart = (FXLineChart<?, ?>) field(monitor, "dbChart");
                assertNotNull(dbChart.getChartData(0));
                assertEquals(2, dbChart.getData().size());
            } catch (Throwable ex) {
                error.set(ex);
            } finally {
                latch.countDown();
            }
        });
        assertTrue(latch.await(20, TimeUnit.SECONDS));
        if (error.get() != null) {
            throw error.get();
        }
    }

    /**
     * 构造快照
     *
     * @param status  状态
     * @param version 版本
     * @param metrics 指标
     * @return 快照
     */
    private ShellEtcdV3ServerSnapshot buildSnapshot(ShellEtcdV3Status status, ShellEtcdV3Version version, ShellEtcdV3Metrics metrics) {
        ShellEtcdV3ServerSnapshot snapshot = new ShellEtcdV3ServerSnapshot();
        snapshot.setEndpoint(this.client.endpoint());
        snapshot.setStatus(status);
        snapshot.setVersion(version);
        snapshot.setMembers(this.client.members());
        snapshot.setAlarms(this.client.alarms());
        snapshot.setAuthEnabled(this.client.authEnabled());
        snapshot.setMetrics(metrics);
        snapshot.setStatusLatencyMillis(1.2);
        snapshot.setAppliedRate(2.5);
        snapshot.setFailedRate(0);
        snapshot.setCpuPercent(1.5);
        snapshot.setTimestamp(System.currentTimeMillis());
        return snapshot;
    }

    /**
     * 获取表格行值
     *
     * @param table 表格
     * @param key   行键
     * @return 行值
     */
    private static Object rowValue(FXTableView<KeyValueProperty<String, Object>> table, String key) {
        for (KeyValueProperty<String, Object> row : table.getItems()) {
            if (key.equals(row.getKey())) {
                return row.getValue();
            }
        }
        return null;
    }

    /**
     * 获取字段值
     *
     * @param target 目标对象
     * @param name   字段名
     * @return 字段值
     * @throws Exception 异常
     */
    private static Object field(Object target, String name) throws Exception {
        Class<?> type = target.getClass();
        while (type != null && type != Object.class) {
            try {
                Field field = type.getDeclaredField(name);
                field.setAccessible(true);
                return field.get(target);
            } catch (NoSuchFieldException ex) {
                type = type.getSuperclass();
            }
        }
        throw new NoSuchFieldException(name);
    }
}