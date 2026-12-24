package cn.oyzh.easyshell.tabs.etcd.query;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.easyshell.dto.etcd.ShellEtcdMember;
import cn.oyzh.easyshell.dto.etcd.ShellEtcdMemberItem;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.plus.controls.table.FXTableView;
import cn.oyzh.fx.plus.gui.tabs.RichTabController;
import javafx.fxml.FXML;

import java.util.ArrayList;
import java.util.List;

/**
 * etcd查询集群成员内容组件
 *
 * @author oyzh
 * @since 2026-12-25
 */
public class ShellEtcdQueryMemberTabController extends RichTabController {

    /**
     * 集群成员表格
     */
    @FXML
    private FXTableView<ShellEtcdMemberItem> memberTable;

    /**
     * 初始化集群成员数据
     *
     * @param members 集群成员列表
     */
    public void init(List<ShellEtcdMember> members) {
        String yes = ShellI18nHelper.etcdYes();
        String no = ShellI18nHelper.etcdNo();
        List<ShellEtcdMemberItem> items = new ArrayList<>();
        if (CollectionUtil.isNotEmpty(members)) {
            for (ShellEtcdMember member : members) {
                ShellEtcdMemberItem item = new ShellEtcdMemberItem();
                item.setId(member.getId());
                item.setName(member.getName());
                item.setPeerUrls(String.join(", ", member.getPeerURLs()));
                item.setClientUrls(String.join(", ", member.getClientURLs()));
                item.setLearner(member.isLearner() ? yes : no);
                items.add(item);
            }
        }
        this.memberTable.getItems().setAll(items);
    }
}