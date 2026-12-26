package cn.oyzh.easyshell.tabs.etcdv3.query;

import cn.oyzh.easyshell.dto.etcdv3.ShellEtcdV3KV;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.plus.gui.tabs.RichTab;

import java.util.List;

/**
 * etcdv3查询键列表标签页
 *
 * @author oyzh
 * @since 2026-12-25
 */
public class ShellEtcdV3QueryKeysTab extends RichTab {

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
    public void init(List<ShellEtcdV3KV> kvs, boolean valuesLoaded, String target) {
        this.target = target;
        super.flush();
        this.controller().init(kvs, valuesLoaded);
    }

    @Override
    protected String url() {
        return "/tabs/etcdv3/query/shellEtcdV3QueryKeysTab.fxml";
    }

    @Override
    protected ShellEtcdV3QueryKeysTabController controller() {
        return (ShellEtcdV3QueryKeysTabController) super.controller();
    }

    @Override
    public String getTabTitle() {
        return ShellI18nHelper.etcdv3QueryTabTitle(ShellI18nHelper.etcdv3QueryTabKeys(), this.target);
    }

    @Override
    public void initNode() {
        this.setClosable(false);
        super.initNode();
    }

    /**
     * 创建etcdv3查询键列表标签页
     *
     * @param kvs          键值列表
     * @param valuesLoaded 是否包含值
     * @param target       目标（键前缀）
     * @return etcdv3查询键列表标签页
     */
    public static ShellEtcdV3QueryKeysTab of(List<ShellEtcdV3KV> kvs, boolean valuesLoaded, String target) {
        ShellEtcdV3QueryKeysTab tab = new ShellEtcdV3QueryKeysTab();
        tab.init(kvs, valuesLoaded, target);
        return tab;
    }
}