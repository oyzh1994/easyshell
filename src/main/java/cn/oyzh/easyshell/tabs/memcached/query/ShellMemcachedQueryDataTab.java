package cn.oyzh.easyshell.tabs.memcached.query;

import cn.oyzh.easyshell.dto.memcached.ShellMemcachedValue;
import cn.oyzh.easyshell.memcached.ShellMemcachedClient;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.plus.gui.tabs.RichTab;

/**
 * memcached查询数据标签页
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellMemcachedQueryDataTab extends RichTab {

    /**
     * 键
     */
    private String key;

    /**
     * 初始化数据
     *
     * @param client memcached客户端
     * @param value  键值
     */
    public void init(ShellMemcachedClient client, ShellMemcachedValue value) {
        this.key = value == null ? "" : value.getKey();
        super.flush();
        this.controller().init(client, value);
    }

    @Override
    protected String url() {
        return "/tabs/memcached/query/shellMemcachedQueryDataTab.fxml";
    }

    @Override
    protected ShellMemcachedQueryDataTabController controller() {
        return (ShellMemcachedQueryDataTabController) super.controller();
    }

    @Override
    public String getTabTitle() {
        return ShellI18nHelper.memcachedQueryTabTitle(ShellI18nHelper.memcachedQueryTabData(), this.key);
    }

    @Override
    public void initNode() {
        this.closable(false);
        super.initNode();
    }

    /**
     * 创建memcached查询数据标签页
     *
     * @param client memcached客户端
     * @param value  键值
     * @return memcached查询数据标签页
     */
    public static ShellMemcachedQueryDataTab of(ShellMemcachedClient client, ShellMemcachedValue value) {
        ShellMemcachedQueryDataTab tab = new ShellMemcachedQueryDataTab();
        tab.init(client, value);
        return tab;
    }
}
