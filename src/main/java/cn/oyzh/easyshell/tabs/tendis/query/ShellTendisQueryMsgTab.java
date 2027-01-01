package cn.oyzh.easyshell.tabs.tendis.query;

import cn.oyzh.easyshell.query.tendis.ShellTendisQueryParam;
import cn.oyzh.easyshell.query.tendis.ShellTendisQueryResult;
import cn.oyzh.fx.plus.gui.tabs.RichTab;
import cn.oyzh.i18n.I18nHelper;

/**
 * redis查询消息tab
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellTendisQueryMsgTab extends RichTab {

    /**
     * 初始化查询消息
     *
     * @param param  查询参数
     * @param result 查询结果
     */
    public void init(ShellTendisQueryParam param, ShellTendisQueryResult result) {
        super.flush();
        this.controller().init(param, result);
    }

    @Override
    protected String url() {
        return "/tabs/tendis/query/shellTendisQueryMsgTab.fxml";
    }

    @Override
    public ShellTendisQueryMsgTabController controller() {
        return (ShellTendisQueryMsgTabController) super.controller();
    }

    @Override
    public String getTabTitle() {
        return I18nHelper.message();
    }

    @Override
    public void initNode() {
        this.closable(false);
        super.initNode();
    }

    /**
     * 创建查询消息tab
     *
     * @param param  查询参数
     * @param result 查询结果
     * @return 查询消息tab
     */
    public static ShellTendisQueryMsgTab of(ShellTendisQueryParam param, ShellTendisQueryResult result) {
        ShellTendisQueryMsgTab tab = new ShellTendisQueryMsgTab();
        tab.init(param, result);
        return tab;
    }
}
