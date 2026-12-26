package cn.oyzh.easyshell.tabs.etcdv3.server;

import cn.oyzh.easyshell.dto.etcdv3.ShellEtcdV3Member;
import cn.oyzh.easyshell.dto.etcdv3.ShellEtcdV3MemberItem;
import cn.oyzh.easyshell.dto.etcdv3.ShellEtcdV3ServerSnapshot;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.plus.controls.label.FXLabel;
import cn.oyzh.fx.plus.controls.table.FXTableView;
import cn.oyzh.fx.plus.gui.tabs.SubTabController;
import javafx.fxml.FXML;

import java.util.ArrayList;
import java.util.List;

/**
 * etcdv3集群成员标签页控制器
 *
 * @author oyzh
 * @since 2026-12-25
 */
public class ShellEtcdV3ClusterTabController extends SubTabController {

    /**
     * 汇总标签
     */
    @FXML
    private FXLabel summary;

    /**
     * 集群成员表格
     */
    @FXML
    private FXTableView<ShellEtcdV3MemberItem> memberTable;

    @Override
    public ShellEtcdV3ServerTabController parent() {
        return (ShellEtcdV3ServerTabController) super.parent();
    }

    /**
     * 使用最新快照刷新集群成员
     *
     * @param snapshot 快照
     */
    public void update(ShellEtcdV3ServerSnapshot snapshot) {
        if (snapshot == null) {
            return;
        }
        List<ShellEtcdV3Member> members = snapshot.getMembers();
        this.summary.text(ShellI18nHelper.etcdv3ClusterSummary(members.size(), snapshot.getLearnerCount()));
        String yes = ShellI18nHelper.etcdv3Yes();
        String no = ShellI18nHelper.etcdv3No();
        String leaderId = snapshot.getLeaderId();
        List<ShellEtcdV3MemberItem> items = new ArrayList<>(members.size());
        for (ShellEtcdV3Member member : members) {
            ShellEtcdV3MemberItem item = new ShellEtcdV3MemberItem();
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