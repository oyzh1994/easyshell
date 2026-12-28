package cn.oyzh.easyshell.tabs.etcd.server;

import cn.oyzh.easyshell.dto.etcd.ShellEtcdMember;
import cn.oyzh.easyshell.dto.etcd.ShellEtcdMemberItem;
import cn.oyzh.easyshell.dto.etcd.ShellEtcdServerSnapshot;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.plus.controls.label.FXLabel;
import cn.oyzh.fx.plus.controls.table.FXTableView;
import cn.oyzh.fx.plus.gui.tabs.SubTabController;
import javafx.fxml.FXML;

import java.util.ArrayList;
import java.util.List;

/**
 * etcd集群成员标签页控制器
 *
 * @author oyzh
 * @since 2026-12-25
 */
public class ShellEtcdClusterTabController extends SubTabController {

    /**
     * 汇总标签
     */
    @FXML
    private FXLabel summary;

    /**
     * 集群成员表格
     */
    @FXML
    private FXTableView<ShellEtcdMemberItem> memberTable;

    @Override
    public ShellEtcdServerTabController parent() {
        return (ShellEtcdServerTabController) super.parent();
    }

    /**
     * 使用最新快照刷新集群成员
     *
     * @param snapshot 快照
     */
    public void update(ShellEtcdServerSnapshot snapshot) {
        if (snapshot == null) {
            return;
        }
        List<ShellEtcdMember> members = snapshot.getMembers();
        this.summary.text(ShellI18nHelper.etcdClusterSummary(members.size(), snapshot.getLearnerCount()));
        String yes = ShellI18nHelper.etcdYes();
        String no = ShellI18nHelper.etcdNo();
        String leaderId = snapshot.getLeaderId();
        List<ShellEtcdMemberItem> items = new ArrayList<>(members.size());
        for (ShellEtcdMember member : members) {
            ShellEtcdMemberItem item = new ShellEtcdMemberItem();
            item.setId(member.getId());
            item.setName(member.getName());
            item.setPeerUrls(String.join(", ", member.getPeerURLs()));
            item.setClientUrls(String.join(", ", member.getClientURLs()));
            item.setLeader(member.isLeader(leaderId) ? yes : no);
            item.setLearner(member.isLearner() ? yes : no);
            items.add(item);
        }
        this.memberTable.getItems().setAll(items);
    }

    /**
     * 刷新集群信息
     */
    @FXML
    private void refreshCluster() {
        this.parent().refreshAsync();
    }
}