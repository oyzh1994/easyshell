package cn.oyzh.easyshell.tabs.memcached.node;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.memcached.ShellMemcachedClient;
import cn.oyzh.easyshell.trees.memcached.ShellMemcachedTreeView;
import cn.oyzh.fx.plus.controls.tab.FXTabPane;
import cn.oyzh.fx.plus.gui.tabs.ParentTabController;
import cn.oyzh.fx.plus.gui.tabs.RichTabController;
import javafx.fxml.FXML;

import java.util.List;

/**
 * memcached键标签页控制器
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellMemcachedKeyTabController extends ParentTabController {

    /**
     * 标签页组件
     */
    @FXML
    private FXTabPane tabPane;

    /**
     * 数据页签控制器
     */
    @FXML
    private ShellMemcachedKeyDataTabController dataTabController;

    /**
     * hex页签控制器
     */
    @FXML
    private ShellMemcachedKeyHexTabController hexTabController;

    /**
     * 获取memcached客户端
     *
     * @return memcached客户端
     */
    public ShellMemcachedClient getClient() {
        return this.dataTabController == null ? null : this.dataTabController.getClient();
    }

    /**
     * 获取键
     *
     * @return 键
     */
    public String key() {
        return this.dataTabController == null ? null : this.dataTabController.key();
    }

    /**
     * 是否有未保存的数据
     *
     * @return 结果
     */
    public boolean hasUnsavedData() {
        return this.dataTabController != null && this.dataTabController.hasUnsavedData();
    }

    /**
     * 获取当前键值原始字节
     *
     * @return 原始字节
     */
    public byte[] valueBytes() {
        return this.dataTabController == null ? null : this.dataTabController.valueBytes();
    }

    /**
     * 初始化
     *
     * @param client   memcached客户端
     * @param key      键
     * @param treeView 键树
     */
    public void init(ShellMemcachedClient client, String key, ShellMemcachedTreeView treeView) {
        this.dataTabController.init(client, key, treeView);
    }

    /**
     * 刷新TTL（不重新加载键值内容，避免覆盖未保存的编辑）
     */
    public void refreshTtl() {
        this.dataTabController.refreshTtl();
    }

    /**
     * 重新加载键数据
     *
     * @param confirm 是否确认放弃未保存数据
     */
    public void reloadData(boolean confirm) {
        if (this.dataTabController != null) {
            this.dataTabController.reloadData(confirm);
        }
    }

    /**
     * 刷新hex视图
     */
    public void refreshHex() {
        if (this.hexTabController != null && this.tabPane != null && StringUtil.equals("hexTab", this.tabPane.getSelectTabId())) {
            this.hexTabController.initHex();
        }
    }

    @Override
    protected void bindListeners() {
        super.bindListeners();
        // 页签切换事件
        this.tabPane.selectedItemChanged((observable, oldValue, newValue) -> {
            if (newValue != null && StringUtil.equals("hexTab", this.tabPane.getSelectTabId())) {
                this.hexTabController.initHex();
            }
        });
    }

    @Override
    public List<? extends RichTabController> getSubControllers() {
        return List.of(
                this.dataTabController,
                this.hexTabController
        );
    }
}
