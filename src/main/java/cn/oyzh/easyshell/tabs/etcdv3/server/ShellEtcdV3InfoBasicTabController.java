package cn.oyzh.easyshell.tabs.etcdv3.server;

import cn.oyzh.easyshell.dto.etcdv3.ShellEtcdV3ServerSnapshot;
import cn.oyzh.easyshell.dto.etcdv3.ShellEtcdV3Status;
import cn.oyzh.easyshell.dto.etcdv3.ShellEtcdV3Version;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.plus.property.KeyValueProperty;

import java.util.ArrayList;
import java.util.List;

/**
 * etcdv3端点基本信息标签页控制器
 *
 * @author oyzh
 * @since 2026-12-27
 */
public class ShellEtcdV3InfoBasicTabController extends ShellEtcdV3InfoTabController {

    @Override
    protected List<KeyValueProperty<String, Object>> rows(ShellEtcdV3ServerSnapshot snapshot) {
        ShellEtcdV3Status status = snapshot.getStatus();
        ShellEtcdV3Version versionInfo = snapshot.getVersion();
        String serverVersion = status != null && status.getVersion() != null ? status.getVersion()
                : (versionInfo == null ? null : versionInfo.getServerVersion());
        String clusterVersion = versionInfo == null ? null : versionInfo.getClusterVersion();
        String clusterId = status == null || status.getHeader() == null ? null : status.getHeader().getClusterId();
        String memberId = status == null || status.getHeader() == null ? null : status.getHeader().getMemberId();
        List<KeyValueProperty<String, Object>> rows = new ArrayList<>();
        rows.add(KeyValueProperty.of(ShellI18nHelper.etcdv3ServerVersion(), value(serverVersion)));
        rows.add(KeyValueProperty.of(ShellI18nHelper.etcdv3ClusterVersion(), value(clusterVersion)));
        rows.add(KeyValueProperty.of(ShellI18nHelper.etcdv3ClusterId(), value(clusterId)));
        rows.add(KeyValueProperty.of(ShellI18nHelper.etcdv3MemberId(), value(memberId)));
        rows.add(KeyValueProperty.of(ShellI18nHelper.etcdv3Endpoint(), value(snapshot.getEndpoint())));
        rows.add(KeyValueProperty.of(ShellI18nHelper.etcdv3AuthStatus(),
                snapshot.isAuthEnabled() ? ShellI18nHelper.etcdv3Enabled() : ShellI18nHelper.etcdv3Disabled()));
        return rows;
    }
}