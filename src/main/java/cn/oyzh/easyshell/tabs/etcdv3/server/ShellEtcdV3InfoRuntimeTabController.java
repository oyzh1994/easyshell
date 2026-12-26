package cn.oyzh.easyshell.tabs.etcdv3.server;

import cn.oyzh.easyshell.dto.etcdv3.ShellEtcdV3Metrics;
import cn.oyzh.easyshell.dto.etcdv3.ShellEtcdV3ServerSnapshot;
import cn.oyzh.easyshell.etcdv3.ShellEtcdV3Util;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.plus.property.KeyValueProperty;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * etcdv3端点运行时指标标签页控制器
 *
 * @author oyzh
 * @since 2026-12-27
 */
public class ShellEtcdV3InfoRuntimeTabController extends ShellEtcdV3InfoTabController {

    @Override
    protected List<KeyValueProperty<String, Object>> rows(ShellEtcdV3ServerSnapshot snapshot) {
        ShellEtcdV3Metrics metrics = snapshot.getMetrics();
        List<KeyValueProperty<String, Object>> rows = new ArrayList<>();
        rows.add(KeyValueProperty.of(ShellI18nHelper.etcdv3StatusLatency(), formatMillis(snapshot.getStatusLatencyMillis())));
        if (metrics == null) {
            rows.add(KeyValueProperty.of(ShellI18nHelper.etcdv3WalFsync(), "—"));
            rows.add(KeyValueProperty.of(ShellI18nHelper.etcdv3BackendCommitLabel(), "—"));
            rows.add(KeyValueProperty.of(ShellI18nHelper.etcdv3Memory(), "—"));
        } else {
            rows.add(KeyValueProperty.of(ShellI18nHelper.etcdv3WalFsync(),
                    metrics.getWalFsyncP99Millis() == null ? "—" : formatMillis(metrics.getWalFsyncP99Millis())));
            rows.add(KeyValueProperty.of(ShellI18nHelper.etcdv3BackendCommitLabel(),
                    metrics.getBackendCommitP99Millis() == null ? "—" : formatMillis(metrics.getBackendCommitP99Millis())));
            rows.add(KeyValueProperty.of(ShellI18nHelper.etcdv3Memory(),
                    metrics.getProcessResidentMemory() == null ? "—"
                            : ShellEtcdV3Util.formatSize(metrics.getProcessResidentMemory().longValue())));
        }
        Double cpu = snapshot.getCpuPercent();
        rows.add(KeyValueProperty.of(ShellI18nHelper.etcdv3CpuLabel(),
                cpu == null || !Double.isFinite(cpu) ? "—" : String.format(Locale.ROOT, "%.2f%%", cpu)));
        rows.add(KeyValueProperty.of(ShellI18nHelper.etcdv3Alarms(), String.valueOf(snapshot.getAlarms().size())));
        return rows;
    }
}