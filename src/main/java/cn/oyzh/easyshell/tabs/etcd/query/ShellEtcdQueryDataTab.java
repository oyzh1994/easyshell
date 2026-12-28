package cn.oyzh.easyshell.tabs.etcd.query;

import cn.oyzh.easyshell.dto.etcd.ShellEtcdKV;
import cn.oyzh.easyshell.etcd.ShellEtcdClient;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.plus.gui.tabs.RichTab;
import cn.oyzh.i18n.I18nHelper;

/**
 * etcd查询数据标签页
 *
 * @author oyzh
 * @since 2026-12-25
 */
public class ShellEtcdQueryDataTab extends RichTab {

    /**
     * 键
     */
    private String key;

    /**
     * 初始化数据
     *
     * @param client etcd客户端
     * @param kv     键值
     */
    public void init(ShellEtcdClient client, ShellEtcdKV kv) {
        this.key = kv == null ? "" : kv.keyText();
        super.flush();
        this.controller().init(client, kv);
    }

    @Override
    protected String url() {
        return "/tabs/etcd/query/shellEtcdQueryDataTab.fxml";
    }

    @Override
    protected ShellEtcdQueryDataTabController controller() {
        return (ShellEtcdQueryDataTabController) super.controller();
    }

    @Override
    public String getTabTitle() {
        return ShellI18nHelper.etcdQueryTabTitle(I18nHelper.data(), this.key);
    }

    @Override
    public void initNode() {
        this.setClosable(false);
        super.initNode();
    }

    /**
     * 创建etcd查询数据标签页
     *
     * @param client etcd客户端
     * @param kv     键值
     * @return etcd查询数据标签页
     */
    public static ShellEtcdQueryDataTab of(ShellEtcdClient client, ShellEtcdKV kv) {
        ShellEtcdQueryDataTab tab = new ShellEtcdQueryDataTab();
        tab.init(client, kv);
        return tab;
    }
}