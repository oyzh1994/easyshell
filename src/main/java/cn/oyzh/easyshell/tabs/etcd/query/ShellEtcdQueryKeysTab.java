package cn.oyzh.easyshell.tabs.etcd.query;

import cn.oyzh.easyshell.dto.etcd.ShellEtcdKV;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.plus.gui.tabs.RichTab;

import java.util.List;

/**
 * etcd查询键列表标签页
 *
 * @author oyzh
 * @since 2026-12-25
 */
public class ShellEtcdQueryKeysTab extends RichTab {

    /**
     * 目标（键前缀）
     */
    private String target;

    /**
     * 初始化键列表数据
     *
     * @param kvs          键值列表
     * @param valuesLoaded 是否包含值
     * @param target       目标（键前缀）
     */
    public void init(List<ShellEtcdKV> kvs, boolean valuesLoaded, String target) {
        this.target = target;
        super.flush();
        this.controller().init(kvs, valuesLoaded);
    }

    @Override
    protected String url() {
        return "/tabs/etcd/query/shellEtcdQueryKeysTab.fxml";
    }

    @Override
    protected ShellEtcdQueryKeysTabController controller() {
        return (ShellEtcdQueryKeysTabController) super.controller();
    }

    @Override
    public String getTabTitle() {
        return ShellI18nHelper.etcdQueryTabTitle(ShellI18nHelper.etcdQueryTabKeys(), this.target);
    }

    @Override
    public void initNode() {
        this.setClosable(false);
        super.initNode();
    }

    /**
     * 创建etcd查询键列表标签页
     *
     * @param kvs          键值列表
     * @param valuesLoaded 是否包含值
     * @param target       目标（键前缀）
     * @return etcd查询键列表标签页
     */
    public static ShellEtcdQueryKeysTab of(List<ShellEtcdKV> kvs, boolean valuesLoaded, String target) {
        ShellEtcdQueryKeysTab tab = new ShellEtcdQueryKeysTab();
        tab.init(kvs, valuesLoaded, target);
        return tab;
    }
}