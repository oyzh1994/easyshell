package cn.oyzh.easyshell.tabs.memcached.query;

import cn.oyzh.easyshell.query.memcached.ShellMemcachedQueryResult;
import cn.oyzh.fx.plus.gui.tabs.RichTab;
import cn.oyzh.i18n.I18nHelper;

/**
 * memcached查询消息标签页
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellMemcachedQueryMsgTab extends RichTab {

    /**
     * 初始化消息数据
     *
     * @param result 查询结果
     */
    public void init(ShellMemcachedQueryResult result) {
        super.flush();
        this.controller().init(result);
    }

    @Override
    protected String url() {
        return "/tabs/memcached/query/shellMemcachedQueryMsgTab.fxml";
    }

    @Override
    protected ShellMemcachedQueryMsgTabController controller() {
        return (ShellMemcachedQueryMsgTabController) super.controller();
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
     * 创建memcached查询消息标签页
     *
     * @param result 查询结果
     * @return memcached查询消息标签页
     */
    public static ShellMemcachedQueryMsgTab of(ShellMemcachedQueryResult result) {
        ShellMemcachedQueryMsgTab tab = new ShellMemcachedQueryMsgTab();
        tab.init(result);
        return tab;
    }
}
