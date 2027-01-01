package cn.oyzh.easyshell.tabs.memcached.query;

import cn.oyzh.easyshell.dto.memcached.ShellMemcachedKeyItem;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.plus.gui.tabs.RichTab;

import java.util.List;

/**
 * memcached查询键列表标签页
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellMemcachedQueryKeysTab extends RichTab {

    /**
     * 目标
     */
    private String target;

    /**
     * 初始化键列表数据
     *
     * @param keys   键列表
     * @param target 目标
     */
    public void init(List<ShellMemcachedKeyItem> keys, String target) {
        this.target = target;
        super.flush();
        this.controller().init(keys);
    }

    @Override
    protected String url() {
        return "/tabs/memcached/query/shellMemcachedQueryKeysTab.fxml";
    }

    @Override
    protected ShellMemcachedQueryKeysTabController controller() {
        return (ShellMemcachedQueryKeysTabController) super.controller();
    }

    @Override
    public String getTabTitle() {
        return ShellI18nHelper.memcachedQueryTabTitle(ShellI18nHelper.memcachedQueryTabKeys(), this.target == null ? "" : this.target);
    }

    @Override
    public void initNode() {
        this.closable(false);
        super.initNode();
    }

    /**
     * 创建memcached查询键列表标签页
     *
     * @param keys   键列表
     * @param target 目标
     * @return memcached查询键列表标签页
     */
    public static ShellMemcachedQueryKeysTab of(List<ShellMemcachedKeyItem> keys, String target) {
        ShellMemcachedQueryKeysTab tab = new ShellMemcachedQueryKeysTab();
        tab.init(keys, target);
        return tab;
    }
}
