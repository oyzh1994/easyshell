package cn.oyzh.easyshell.tabs.etcdv3.query;

import cn.oyzh.easyshell.dto.etcdv3.ShellEtcdV3KV;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.plus.gui.tabs.RichTab;
import cn.oyzh.i18n.I18nHelper;

/**
 * etcdv3查询状态标签页
 *
 * @author oyzh
 * @since 2026-12-25
 */
public class ShellEtcdV3QueryStatTab extends RichTab {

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
    public void init(ShellEtcdV3KV kv, long leaseTtl) {
        this.key = kv == null ? "" : kv.keyText();
        super.flush();
        this.controller().init(kv, leaseTtl);
    }

    @Override
    protected String url() {
        return "/tabs/etcdv3/query/shellEtcdV3QueryStatTab.fxml";
    }

    @Override
    protected ShellEtcdV3QueryStatTabController controller() {
        return (ShellEtcdV3QueryStatTabController) super.controller();
    }

    @Override
    public String getTabTitle() {
        return ShellI18nHelper.etcdv3QueryTabTitle(I18nHelper.stat(), this.key);
    }

    @Override
    public void initNode() {
        this.setClosable(false);
        super.initNode();
    }

    /**
     * 创建etcdv3查询状态标签页
     *
     * @param kv       键值
     * @param leaseTtl 关联租约的剩余TTL（秒），小于0表示未获取或无租约
     * @return etcdv3查询状态标签页
     */
    public static ShellEtcdV3QueryStatTab of(ShellEtcdV3KV kv, long leaseTtl) {
        ShellEtcdV3QueryStatTab tab = new ShellEtcdV3QueryStatTab();
        tab.init(kv, leaseTtl);
        return tab;
    }
}