package cn.oyzh.easyshell.tabs.etcd.query;

import cn.oyzh.easyshell.query.etcd.ShellEtcdQueryResult;
import cn.oyzh.fx.plus.gui.tabs.RichTab;
import cn.oyzh.i18n.I18nHelper;

/**
 * etcd查询消息标签页
 *
 * @author oyzh
 * @since 2026-12-25
 */
public class ShellEtcdQueryMsgTab extends RichTab {

    /**
     * 初始化消息数据
     *
     * @param result 查询结果
     */
    public void init(ShellEtcdQueryResult result) {
        super.flush();
        this.controller().init(result);
    }

    @Override
    protected String url() {
        return "/tabs/etcd/query/shellEtcdQueryMsgTab.fxml";
    }

    @Override
    protected ShellEtcdQueryMsgTabController controller() {
        return (ShellEtcdQueryMsgTabController) super.controller();
    }

    @Override
    public String getTabTitle() {
        return I18nHelper.message();
    }

    @Override
    public void initNode() {
        this.setClosable(false);
        super.initNode();
    }

    /**
     * 创建etcd查询消息标签页
     *
     * @param result 查询结果
     * @return etcd查询消息标签页
     */
    public static ShellEtcdQueryMsgTab of(ShellEtcdQueryResult result) {
        ShellEtcdQueryMsgTab tab = new ShellEtcdQueryMsgTab();
        tab.init(result);
        return tab;
    }
}