package cn.oyzh.easyshell.tabs.etcd.server;

import cn.oyzh.easyshell.dto.etcd.ShellEtcdServerSnapshot;
import cn.oyzh.easyshell.dto.etcd.ShellEtcdStatus;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.plus.property.KeyValueProperty;

import java.util.ArrayList;
import java.util.List;

/**
 * etcd端点Raft与集群标签页控制器
 *
 * @author oyzh
 * @since 2026-12-27
 */
public class ShellEtcdInfoRaftTabController extends ShellEtcdInfoTabController {

    @Override
    protected List<KeyValueProperty<String, Object>> rows(ShellEtcdServerSnapshot snapshot) {
        ShellEtcdStatus status = snapshot.getStatus();
        List<KeyValueProperty<String, Object>> rows = new ArrayList<>();
        rows.add(KeyValueProperty.of(ShellI18nHelper.etcdLeader(), value(snapshot.getLeaderName())));
        rows.add(KeyValueProperty.of(ShellI18nHelper.etcdMembers(), String.valueOf(snapshot.getMembers().size())));
        if (status == null) {
            rows.add(KeyValueProperty.of(ShellI18nHelper.etcdLearner(), "—"));
            rows.add(KeyValueProperty.of(ShellI18nHelper.etcdRaftTerm(), "—"));
            rows.add(KeyValueProperty.of(ShellI18nHelper.etcdRaftIndex(), "—"));
            rows.add(KeyValueProperty.of(ShellI18nHelper.etcdRaftAppliedIndex(), "—"));
            rows.add(KeyValueProperty.of(ShellI18nHelper.etcdRaftLagLabel(), "—"));
        } else {
            rows.add(KeyValueProperty.of(ShellI18nHelper.etcdLearner(),
                    status.isLearner() ? ShellI18nHelper.etcdYes() : ShellI18nHelper.etcdNo()));
            rows.add(KeyValueProperty.of(ShellI18nHelper.etcdRaftTerm(), String.valueOf(status.getRaftTerm())));
            rows.add(KeyValueProperty.of(ShellI18nHelper.etcdRaftIndex(), String.valueOf(status.getRaftIndex())));
            rows.add(KeyValueProperty.of(ShellI18nHelper.etcdRaftAppliedIndex(), String.valueOf(status.getRaftAppliedIndex())));
            rows.add(KeyValueProperty.of(ShellI18nHelper.etcdRaftLagLabel(), ShellI18nHelper.etcdRaftLagCount(snapshot.getApplyLag())));
        }
        return rows;
    }
}