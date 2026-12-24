package cn.oyzh.easyshell.tabs.etcd.query;

import cn.oyzh.easyshell.dto.etcd.ShellEtcdMember;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.plus.gui.tabs.RichTab;

import java.util.List;

/**
 * etcd查询集群成员标签页
 *
 * @author oyzh
 * @since 2026-12-25
 */
public class ShellEtcdQueryMemberTab extends RichTab {

    /**
     * 初始化集群成员数据
     *
     * @param members 集群成员列表
     */
    public void init(List<ShellEtcdMember> members) {
        super.flush();
        this.controller().init(members);
    }

    @Override
    protected String url() {
        return "/tabs/etcd/query/shellEtcdQueryMemberTab.fxml";
    }

    @Override
    protected ShellEtcdQueryMemberTabController controller() {
        return (ShellEtcdQueryMemberTabController) super.controller();
    }

    @Override
    public String getTabTitle() {
        return ShellI18nHelper.etcdServerTabCluster();
    }

    @Override
    public void initNode() {
        this.setClosable(false);
        super.initNode();
    }

    /**
     * 创建etcd查询集群成员标签页
     *
     * @param members 集群成员列表
     * @return etcd查询集群成员标签页
     */
    public static ShellEtcdQueryMemberTab of(List<ShellEtcdMember> members) {
        ShellEtcdQueryMemberTab tab = new ShellEtcdQueryMemberTab();
        tab.init(members);
        return tab;
    }
}