package cn.oyzh.easyshell.tabs.etcd.query;

import cn.oyzh.easyshell.dto.etcd.ShellEtcdLease;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.plus.gui.tabs.RichTab;

/**
 * etcd查询租约标签页
 *
 * @author oyzh
 * @since 2026-12-25
 */
public class ShellEtcdQueryLeaseTab extends RichTab {

    /**
     * 租约id
     */
    private String leaseId;

    /**
     * 初始化租约数据
     *
     * @param lease 租约
     */
    public void init(ShellEtcdLease lease) {
        this.leaseId = lease == null ? null : lease.getId();
        super.flush();
        this.controller().init(lease);
    }

    @Override
    protected String url() {
        return "/tabs/etcd/query/shellEtcdQueryLeaseTab.fxml";
    }

    @Override
    protected ShellEtcdQueryLeaseTabController controller() {
        return (ShellEtcdQueryLeaseTabController) super.controller();
    }

    @Override
    public String getTabTitle() {
        return ShellI18nHelper.etcdQueryTabTitle(ShellI18nHelper.etcdQueryTabLease(), this.leaseId);
    }

    @Override
    public void initNode() {
        this.setClosable(false);
        super.initNode();
    }

    /**
     * 创建etcd查询租约标签页
     *
     * @param lease 租约
     * @return etcd查询租约标签页
     */
    public static ShellEtcdQueryLeaseTab of(ShellEtcdLease lease) {
        ShellEtcdQueryLeaseTab tab = new ShellEtcdQueryLeaseTab();
        tab.init(lease);
        return tab;
    }
}