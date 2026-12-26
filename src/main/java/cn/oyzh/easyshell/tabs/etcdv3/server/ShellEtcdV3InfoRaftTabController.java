package cn.oyzh.easyshell.tabs.etcdv3.server;

import cn.oyzh.easyshell.dto.etcdv3.ShellEtcdV3ServerSnapshot;
import cn.oyzh.easyshell.dto.etcdv3.ShellEtcdV3Status;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.plus.property.KeyValueProperty;

import java.util.ArrayList;
import java.util.List;

/**
 * etcdv3端点Raft与集群标签页控制器
 *
 * @author oyzh
 * @since 2026-12-27
 */
public class ShellEtcdV3InfoRaftTabController extends ShellEtcdV3InfoTabController {

    @Override
    protected List<KeyValueProperty<String, Object>> rows(ShellEtcdV3ServerSnapshot snapshot) {
        ShellEtcdV3Status status = snapshot.getStatus();
        List<KeyValueProperty<String, Object>> rows = new ArrayList<>();
        rows.add(KeyValueProperty.of(ShellI18nHelper.etcdv3Leader(), value(snapshot.getLeaderName())));
        rows.add(KeyValueProperty.of(ShellI18nHelper.etcdv3Members(), String.valueOf(snapshot.getMembers().size())));
        if (status == null) {
            rows.add(KeyValueProperty.of(ShellI18nHelper.etcdv3Learner(), "—"));
            rows.add(KeyValueProperty.of(ShellI18nHelper.etcdv3RaftTerm(), "—"));
            rows.add(KeyValueProperty.of(ShellI18nHelper.etcdv3RaftIndex(), "—"));
            rows.add(KeyValueProperty.of(ShellI18nHelper.etcdv3RaftAppliedIndex(), "—"));
            rows.add(KeyValueProperty.of(ShellI18nHelper.etcdv3RaftLagLabel(), "—"));
        } else {
            rows.add(KeyValueProperty.of(ShellI18nHelper.etcdv3Learner(),
                    status.isLearner() ? ShellI18nHelper.etcdv3Yes() : ShellI18nHelper.etcdv3No()));
            rows.add(KeyValueProperty.of(ShellI18nHelper.etcdv3RaftTerm(), String.valueOf(status.getRaftTerm())));
            rows.add(KeyValueProperty.of(ShellI18nHelper.etcdv3RaftIndex(), String.valueOf(status.getRaftIndex())));
            rows.add(KeyValueProperty.of(ShellI18nHelper.etcdv3RaftAppliedIndex(), String.valueOf(status.getRaftAppliedIndex())));
            rows.add(KeyValueProperty.of(ShellI18nHelper.etcdv3RaftLagLabel(), ShellI18nHelper.etcdv3RaftLagCount(snapshot.getApplyLag())));
        }
        return rows;
    }
}