package cn.oyzh.easyshell.tabs.etcd.query;

import cn.oyzh.easyshell.dto.etcd.ShellEtcdKV;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.plus.gui.tabs.RichTab;
import cn.oyzh.i18n.I18nHelper;

/**
 * etcd查询状态标签页
 *
 * @author oyzh
 * @since 2026-12-25
 */
public class ShellEtcdQueryStatTab extends RichTab {

    /**
     * 键
     */
    private String key;

    /**
     * 初始化状态数据
     *
     * @param kv       键值
     * @param leaseTtl 关联租约的剩余TTL（秒），小于0表示未获取或无租约
     */
    public void init(ShellEtcdKV kv, long leaseTtl) {
        this.key = kv == null ? "" : kv.keyText();
        super.flush();
        this.controller().init(kv, leaseTtl);
    }

    @Override
    protected String url() {
        return "/tabs/etcd/query/shellEtcdQueryStatTab.fxml";
    }

    @Override
    protected ShellEtcdQueryStatTabController controller() {
        return (ShellEtcdQueryStatTabController) super.controller();
    }

    @Override
    public String getTabTitle() {
        return ShellI18nHelper.etcdQueryTabTitle(I18nHelper.stat(), this.key);
    }

    @Override
    public void initNode() {
        this.setClosable(false);
        super.initNode();
    }

    /**
     * 创建etcd查询状态标签页
     *
     * @param kv       键值
     * @param leaseTtl 关联租约的剩余TTL（秒），小于0表示未获取或无租约
     * @return etcd查询状态标签页
     */
    public static ShellEtcdQueryStatTab of(ShellEtcdKV kv, long leaseTtl) {
        ShellEtcdQueryStatTab tab = new ShellEtcdQueryStatTab();
        tab.init(kv, leaseTtl);
        return tab;
    }
}