package cn.oyzh.easyshell.tabs.etcd.server;

import cn.oyzh.easyshell.dto.etcd.ShellEtcdServerSnapshot;
import cn.oyzh.easyshell.dto.etcd.ShellEtcdStatus;
import cn.oyzh.easyshell.dto.etcd.ShellEtcdVersion;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.plus.property.KeyValueProperty;

import java.util.ArrayList;
import java.util.List;

/**
 * etcd端点基本信息标签页控制器
 *
 * @author oyzh
 * @since 2026-12-27
 */
public class ShellEtcdInfoBasicTabController extends ShellEtcdInfoTabController {

    @Override
    protected List<KeyValueProperty<String, Object>> rows(ShellEtcdServerSnapshot snapshot) {
        ShellEtcdStatus status = snapshot.getStatus();
        ShellEtcdVersion versionInfo = snapshot.getVersion();
        String serverVersion = status != null && status.getVersion() != null ? status.getVersion()
                : (versionInfo == null ? null : versionInfo.getServerVersion());
        String clusterVersion = versionInfo == null ? null : versionInfo.getClusterVersion();
        String clusterId = status == null || status.getHeader() == null ? null : status.getHeader().getClusterId();
        String memberId = status == null || status.getHeader() == null ? null : status.getHeader().getMemberId();
        List<KeyValueProperty<String, Object>> rows = new ArrayList<>();
        rows.add(KeyValueProperty.of(ShellI18nHelper.etcdServerVersion(), value(serverVersion)));
        rows.add(KeyValueProperty.of(ShellI18nHelper.etcdClusterVersion(), value(clusterVersion)));
        rows.add(KeyValueProperty.of(ShellI18nHelper.etcdClusterId(), value(clusterId)));
        rows.add(KeyValueProperty.of(ShellI18nHelper.etcdMemberId(), value(memberId)));
        rows.add(KeyValueProperty.of(ShellI18nHelper.etcdEndpoint(), value(snapshot.getEndpoint())));
        rows.add(KeyValueProperty.of(ShellI18nHelper.etcdAuthStatus(),
                snapshot.isAuthEnabled() ? ShellI18nHelper.etcdEnabled() : ShellI18nHelper.etcdDisabled()));
        return rows;
    }
}