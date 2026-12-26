package cn.oyzh.easyshell.tabs.etcdv3.query;

import cn.oyzh.easyshell.query.etcdv3.ShellEtcdV3QueryResult;
import cn.oyzh.fx.plus.gui.tabs.RichTab;
import cn.oyzh.i18n.I18nHelper;

/**
 * etcdv3查询消息标签页
 *
 * @author oyzh
 * @since 2026-12-25
 */
public class ShellEtcdV3QueryMsgTab extends RichTab {

    /**
     * 初始化消息数据
     *
     * @param result 查询结果
     */
    public void init(ShellEtcdV3QueryResult result) {
        super.flush();
        this.controller().init(result);
    }

    @Override
    protected String url() {
        return "/tabs/etcdv3/query/shellEtcdV3QueryMsgTab.fxml";
    }

    @Override
    protected ShellEtcdV3QueryMsgTabController controller() {
        return (ShellEtcdV3QueryMsgTabController) super.controller();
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
     * 创建etcdv3查询消息标签页
     *
     * @param result 查询结果
     * @return etcdv3查询消息标签页
     */
    public static ShellEtcdV3QueryMsgTab of(ShellEtcdV3QueryResult result) {
        ShellEtcdV3QueryMsgTab tab = new ShellEtcdV3QueryMsgTab();
        tab.init(result);
        return tab;
    }
}