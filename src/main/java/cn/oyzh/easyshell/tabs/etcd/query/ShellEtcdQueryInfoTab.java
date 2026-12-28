package cn.oyzh.easyshell.tabs.etcd.query;

import cn.oyzh.easyshell.dto.etcd.ShellEtcdStatus;
import cn.oyzh.easyshell.dto.etcd.ShellEtcdVersion;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.plus.gui.tabs.RichTab;
import cn.oyzh.i18n.I18nHelper;

/**
 * etcd查询信息标签页（端点状态、版本信息）
 *
 * @author oyzh
 * @since 2026-12-25
 */
public class ShellEtcdQueryInfoTab extends RichTab {

    /**
     * 标题
     */
    private String title;

    /**
     * 初始化端点状态
     *
     * @param endpoint 端点地址
     * @param status   端点状态
     */
    public void initStatus(String endpoint, ShellEtcdStatus status) {
        this.title = ShellI18nHelper.etcdQueryTabTitle(ShellI18nHelper.etcdServerTabInfo(), endpoint);
        super.flush();
        this.controller().init(ShellEtcdQueryInfoTabController.statusRows(endpoint, status));
    }

    /**
     * 初始化版本信息
     *
     * @param version 版本信息
     */
    public void initVersion(ShellEtcdVersion version) {
        this.title = I18nHelper.version();
        super.flush();
        this.controller().init(ShellEtcdQueryInfoTabController.versionRows(version));
    }

    @Override
    protected String url() {
        return "/tabs/etcd/query/shellEtcdQueryInfoTab.fxml";
    }

    @Override
    protected ShellEtcdQueryInfoTabController controller() {
        return (ShellEtcdQueryInfoTabController) super.controller();
    }

    @Override
    public String getTabTitle() {
        return this.title;
    }

    @Override
    public void initNode() {
        this.setClosable(false);
        super.initNode();
    }

    /**
     * 创建etcd查询端点状态标签页
     *
     * @param endpoint 端点地址
     * @param status   端点状态
     * @return etcd查询信息标签页
     */
    public static ShellEtcdQueryInfoTab ofStatus(String endpoint, ShellEtcdStatus status) {
        ShellEtcdQueryInfoTab tab = new ShellEtcdQueryInfoTab();
        tab.initStatus(endpoint, status);
        return tab;
    }

    /**
     * 创建etcd查询版本信息标签页
     *
     * @param version 版本信息
     * @return etcd查询信息标签页
     */
    public static ShellEtcdQueryInfoTab ofVersion(ShellEtcdVersion version) {
        ShellEtcdQueryInfoTab tab = new ShellEtcdQueryInfoTab();
        tab.initVersion(version);
        return tab;
    }
}