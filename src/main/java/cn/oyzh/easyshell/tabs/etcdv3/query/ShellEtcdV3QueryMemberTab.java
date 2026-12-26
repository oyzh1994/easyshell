package cn.oyzh.easyshell.tabs.etcdv3.query;

import cn.oyzh.easyshell.dto.etcdv3.ShellEtcdV3Member;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.plus.gui.tabs.RichTab;

import java.util.List;

/**
 * etcdv3查询集群成员标签页
 *
 * @author oyzh
 * @since 2026-12-25
 */
public class ShellEtcdV3QueryMemberTab extends RichTab {

    /**
     * 初始化集群成员数据
     *
     * @param members 集群成员列表
     */
    public void init(List<ShellEtcdV3Member> members) {
        super.flush();
        this.controller().init(members);
    }

    @Override
    protected String url() {
        return "/tabs/etcdv3/query/shellEtcdV3QueryMemberTab.fxml";
    }

    @Override
    protected ShellEtcdV3QueryMemberTabController controller() {
        return (ShellEtcdV3QueryMemberTabController) super.controller();
    }

    @Override
    public String getTabTitle() {
        return ShellI18nHelper.etcdv3ServerTabCluster();
    }

    @Override
    public void initNode() {
        this.setClosable(false);
        super.initNode();
    }

    /**
     * 创建etcdv3查询集群成员标签页
     *
     * @param members 集群成员列表
     * @return etcdv3查询集群成员标签页
     */
    public static ShellEtcdV3QueryMemberTab of(List<ShellEtcdV3Member> members) {
        ShellEtcdV3QueryMemberTab tab = new ShellEtcdV3QueryMemberTab();
        tab.init(members);
        return tab;
    }
}