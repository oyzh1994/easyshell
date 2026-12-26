package cn.oyzh.easyshell.tabs.etcdv3.query;

import cn.oyzh.easyshell.dto.etcdv3.ShellEtcdV3Lease;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.plus.gui.tabs.RichTab;

/**
 * etcdv3查询租约标签页
 *
 * @author oyzh
 * @since 2026-12-25
 */
public class ShellEtcdV3QueryLeaseTab extends RichTab {

    /**
     * 租约id
     */
    private String leaseId;

    /**
     * 初始化租约数据
     *
     * @param lease 租约
     */
    public void init(ShellEtcdV3Lease lease) {
        this.leaseId = lease == null ? null : lease.getId();
        super.flush();
        this.controller().init(lease);
    }

    @Override
    protected String url() {
        return "/tabs/etcdv3/query/shellEtcdV3QueryLeaseTab.fxml";
    }

    @Override
    protected ShellEtcdV3QueryLeaseTabController controller() {
        return (ShellEtcdV3QueryLeaseTabController) super.controller();
    }

    @Override
    public String getTabTitle() {
        return ShellI18nHelper.etcdv3QueryTabTitle(ShellI18nHelper.etcdv3QueryTabLease(), this.leaseId);
    }

    @Override
    public void initNode() {
        this.setClosable(false);
        super.initNode();
    }

    /**
     * 创建etcdv3查询租约标签页
     *
     * @param lease 租约
     * @return etcdv3查询租约标签页
     */
    public static ShellEtcdV3QueryLeaseTab of(ShellEtcdV3Lease lease) {
        ShellEtcdV3QueryLeaseTab tab = new ShellEtcdV3QueryLeaseTab();
        tab.init(lease);
        return tab;
    }
}