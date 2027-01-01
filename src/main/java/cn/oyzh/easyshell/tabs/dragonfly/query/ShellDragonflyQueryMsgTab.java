package cn.oyzh.easyshell.tabs.dragonfly.query;

import cn.oyzh.easyshell.query.dragonfly.ShellDragonflyQueryParam;
import cn.oyzh.easyshell.query.dragonfly.ShellDragonflyQueryResult;
import cn.oyzh.fx.plus.gui.tabs.RichTab;
import cn.oyzh.i18n.I18nHelper;

/**
 * dragonfly查询消息tab
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellDragonflyQueryMsgTab extends RichTab {

    /**
     * 初始化查询消息
     *
     * @param param  查询参数
     * @param result 查询结果
     */
    public void init(ShellDragonflyQueryParam param, ShellDragonflyQueryResult result) {
        super.flush();
        this.controller().init(param, result);
    }

    @Override
    protected String url() {
        return "/tabs/dragonfly/query/shellDragonflyQueryMsgTab.fxml";
    }

    @Override
    public ShellDragonflyQueryMsgTabController controller() {
        return (ShellDragonflyQueryMsgTabController) super.controller();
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
    public static ShellDragonflyQueryMsgTab of(ShellDragonflyQueryParam param, ShellDragonflyQueryResult result) {
        ShellDragonflyQueryMsgTab tab = new ShellDragonflyQueryMsgTab();
        tab.init(param, result);
        return tab;
    }
}
