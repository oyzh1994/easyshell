package cn.oyzh.easyshell.tabs.etcdv3.query;

import cn.oyzh.easyshell.dto.etcdv3.ShellEtcdV3Status;
import cn.oyzh.easyshell.dto.etcdv3.ShellEtcdV3Version;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.plus.gui.tabs.RichTab;
import cn.oyzh.i18n.I18nHelper;

/**
 * etcdv3查询信息标签页（端点状态、版本信息）
 *
 * @author oyzh
 * @since 2026-12-25
 */
public class ShellEtcdV3QueryInfoTab extends RichTab {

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
    public void initStatus(String endpoint, ShellEtcdV3Status status) {
        this.title = ShellI18nHelper.etcdv3QueryTabTitle(ShellI18nHelper.etcdv3ServerTabInfo(), endpoint);
        super.flush();
        this.controller().init(ShellEtcdV3QueryInfoTabController.statusRows(endpoint, status));
    }

    /**
     * 初始化版本信息
     *
     * @param version 版本信息
     */
    public void initVersion(ShellEtcdV3Version version) {
        this.title = I18nHelper.version();
        super.flush();
        this.controller().init(ShellEtcdV3QueryInfoTabController.versionRows(version));
    }

    @Override
    protected String url() {
        return "/tabs/etcdv3/query/shellEtcdV3QueryInfoTab.fxml";
    }

    @Override
    protected ShellEtcdV3QueryInfoTabController controller() {
        return (ShellEtcdV3QueryInfoTabController) super.controller();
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
     * 创建etcdv3查询端点状态标签页
     *
     * @param endpoint 端点地址
     * @param status   端点状态
     * @return etcdv3查询信息标签页
     */
    public static ShellEtcdV3QueryInfoTab ofStatus(String endpoint, ShellEtcdV3Status status) {
        ShellEtcdV3QueryInfoTab tab = new ShellEtcdV3QueryInfoTab();
        tab.initStatus(endpoint, status);
        return tab;
    }

    /**
     * 创建etcdv3查询版本信息标签页
     *
     * @param version 版本信息
     * @return etcdv3查询信息标签页
     */
    public static ShellEtcdV3QueryInfoTab ofVersion(ShellEtcdV3Version version) {
        ShellEtcdV3QueryInfoTab tab = new ShellEtcdV3QueryInfoTab();
        tab.initVersion(version);
        return tab;
    }
}