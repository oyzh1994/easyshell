package cn.oyzh.easyshell.tabs.etcd.server;

import cn.oyzh.easyshell.dto.etcd.ShellEtcdMetrics;
import cn.oyzh.easyshell.dto.etcd.ShellEtcdServerSnapshot;
import cn.oyzh.easyshell.etcd.ShellEtcdUtil;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.plus.property.KeyValueProperty;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * etcd端点运行时指标标签页控制器
 *
 * @author oyzh
 * @since 2026-12-27
 */
public class ShellEtcdInfoRuntimeTabController extends ShellEtcdInfoTabController {

    @Override
    protected List<KeyValueProperty<String, Object>> rows(ShellEtcdServerSnapshot snapshot) {
        ShellEtcdMetrics metrics = snapshot.getMetrics();
        List<KeyValueProperty<String, Object>> rows = new ArrayList<>();
        rows.add(KeyValueProperty.of(ShellI18nHelper.etcdStatusLatency(), formatMillis(snapshot.getStatusLatencyMillis())));
        if (metrics == null) {
            rows.add(KeyValueProperty.of(ShellI18nHelper.etcdWalFsync(), "—"));
            rows.add(KeyValueProperty.of(ShellI18nHelper.etcdBackendCommitLabel(), "—"));
            rows.add(KeyValueProperty.of(ShellI18nHelper.etcdMemory(), "—"));
        } else {
            rows.add(KeyValueProperty.of(ShellI18nHelper.etcdWalFsync(),
                    metrics.getWalFsyncP99Millis() == null ? "—" : formatMillis(metrics.getWalFsyncP99Millis())));
            rows.add(KeyValueProperty.of(ShellI18nHelper.etcdBackendCommitLabel(),
                    metrics.getBackendCommitP99Millis() == null ? "—" : formatMillis(metrics.getBackendCommitP99Millis())));
            rows.add(KeyValueProperty.of(ShellI18nHelper.etcdMemory(),
                    metrics.getProcessResidentMemory() == null ? "—"
                            : ShellEtcdUtil.formatSize(metrics.getProcessResidentMemory().longValue())));
        }
        Double cpu = snapshot.getCpuPercent();
        rows.add(KeyValueProperty.of(ShellI18nHelper.etcdCpuLabel(),
                cpu == null || !Double.isFinite(cpu) ? "—" : String.format(Locale.ROOT, "%.2f%%", cpu)));
        rows.add(KeyValueProperty.of(ShellI18nHelper.etcdAlarms(), String.valueOf(snapshot.getAlarms().size())));
        return rows;
    }
}