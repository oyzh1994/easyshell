package cn.oyzh.easyshell.tabs.kvrocks.query;

import cn.oyzh.easyshell.query.kvrocks.ShellKVRocksQueryParam;
import cn.oyzh.easyshell.query.kvrocks.ShellKVRocksQueryResult;
import cn.oyzh.fx.plus.gui.tabs.RichTab;
import cn.oyzh.i18n.I18nHelper;

/**
 * redis查询消息tab
 *
 * @author oyzh
 * @since 2027-01-02
 */
public class ShellKVRocksQueryMsgTab extends RichTab {

    /**
     * 初始化查询消息
     *
     * @param param  查询参数
     * @param result 查询结果
     */
    public void init(ShellKVRocksQueryParam param, ShellKVRocksQueryResult result) {
        super.flush();
        this.controller().init(param, result);
    }

    @Override
    protected String url() {
        return "/tabs/kvrocks/query/shellKVRocksQueryMsgTab.fxml";
    }

    @Override
    public ShellKVRocksQueryMsgTabController controller() {
        return (ShellKVRocksQueryMsgTabController) super.controller();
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
    public static ShellKVRocksQueryMsgTab of(ShellKVRocksQueryParam param, ShellKVRocksQueryResult result) {
        ShellKVRocksQueryMsgTab tab = new ShellKVRocksQueryMsgTab();
        tab.init(param, result);
        return tab;
    }
}
