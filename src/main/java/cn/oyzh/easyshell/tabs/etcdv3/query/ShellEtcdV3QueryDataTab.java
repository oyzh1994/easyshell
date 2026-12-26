package cn.oyzh.easyshell.tabs.etcdv3.query;

import cn.oyzh.easyshell.dto.etcdv3.ShellEtcdV3KV;
import cn.oyzh.easyshell.etcdv3.ShellEtcdV3Client;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.plus.gui.tabs.RichTab;
import cn.oyzh.i18n.I18nHelper;

/**
 * etcdv3查询数据标签页
 *
 * @author oyzh
 * @since 2026-12-25
 */
public class ShellEtcdV3QueryDataTab extends RichTab {

    /**
     * 键
     */
    private String key;

    /**
     * 初始化数据
     *
     * @param client etcdv3客户端
     * @param kv     键值
     */
    public void init(ShellEtcdV3Client client, ShellEtcdV3KV kv) {
        this.key = kv == null ? "" : kv.keyText();
        super.flush();
        this.controller().init(client, kv);
    }

    @Override
    protected String url() {
        return "/tabs/etcdv3/query/shellEtcdV3QueryDataTab.fxml";
    }

    @Override
    protected ShellEtcdV3QueryDataTabController controller() {
        return (ShellEtcdV3QueryDataTabController) super.controller();
    }

    @Override
    public String getTabTitle() {
        return ShellI18nHelper.etcdv3QueryTabTitle(I18nHelper.data(), this.key);
    }

    @Override
    public void initNode() {
        this.setClosable(false);
        super.initNode();
    }

    /**
     * 创建etcdv3查询数据标签页
     *
     * @param client etcdv3客户端
     * @param kv     键值
     * @return etcdv3查询数据标签页
     */
    public static ShellEtcdV3QueryDataTab of(ShellEtcdV3Client client, ShellEtcdV3KV kv) {
        ShellEtcdV3QueryDataTab tab = new ShellEtcdV3QueryDataTab();
        tab.init(client, kv);
        return tab;
    }
}