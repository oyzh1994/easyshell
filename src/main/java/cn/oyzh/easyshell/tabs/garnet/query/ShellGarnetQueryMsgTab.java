package cn.oyzh.easyshell.tabs.garnet.query;

import cn.oyzh.easyshell.query.garnet.ShellGarnetQueryParam;
import cn.oyzh.easyshell.query.garnet.ShellGarnetQueryResult;
import cn.oyzh.fx.plus.gui.tabs.RichTab;
import cn.oyzh.i18n.I18nHelper;

/**
 * redis查询消息tab
 *
 * @author oyzh
 * @since 2027-01-02
 */
public class ShellGarnetQueryMsgTab extends RichTab {

    /**
     * 初始化查询消息
     *
     * @param param  查询参数
     * @param result 查询结果
     */
    public void init(ShellGarnetQueryParam param, ShellGarnetQueryResult result) {
        super.flush();
        this.controller().init(param, result);
    }

    @Override
    protected String url() {
        return "/tabs/garnet/query/shellGarnetQueryMsgTab.fxml";
    }

    @Override
    public ShellGarnetQueryMsgTabController controller() {
        return (ShellGarnetQueryMsgTabController) super.controller();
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
    public static ShellGarnetQueryMsgTab of(ShellGarnetQueryParam param, ShellGarnetQueryResult result) {
        ShellGarnetQueryMsgTab tab = new ShellGarnetQueryMsgTab();
        tab.init(param, result);
        return tab;
    }
}
