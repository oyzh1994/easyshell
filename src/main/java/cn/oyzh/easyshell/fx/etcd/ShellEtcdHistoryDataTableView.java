package cn.oyzh.easyshell.fx.etcd;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.easyshell.dto.etcd.ShellEtcdHistoryData;
import cn.oyzh.easyshell.dto.etcd.ShellEtcdHistoryResult;
import cn.oyzh.easyshell.dto.etcd.ShellEtcdKV;
import cn.oyzh.easyshell.etcd.ShellEtcdClient;
import cn.oyzh.easyshell.exception.ShellReadonlyOperationException;
import cn.oyzh.easyshell.trees.etcd.ShellEtcdTreeView;
import cn.oyzh.fx.plus.controls.table.FXTableView;
import cn.oyzh.fx.plus.gui.menu.MenuItemHelper;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.menu.FXMenuItem;
import cn.oyzh.fx.plus.util.FXUtil;
import cn.oyzh.fx.plus.window.StageManager;
import cn.oyzh.i18n.I18nHelper;
import javafx.scene.control.MenuItem;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * etcd键历史版本表
 *
 * @author oyzh
 * @since 2026-12-25
 */
public class ShellEtcdHistoryDataTableView extends FXTableView<ShellEtcdHistoryData> {

    /**
     * 客户端
     */
    private ShellEtcdClient client;

    /**
     * 键
     */
    private String key;

    /**
     * 键树
     */
    private ShellEtcdTreeView treeView;

    /**
     * 加载完成回调
     */
    private Consumer<ShellEtcdHistoryResult> onLoaded;

    /**
     * 初始化
     *
     * @param client   客户端
     * @param key      键
     * @param treeView 键树
     */
    public void init(ShellEtcdClient client, String key, ShellEtcdTreeView treeView) {
        this.client = client;
        this.key = key;
        this.treeView = treeView;
        this.refreshData();
    }

    /**
     * 获取客户端
     *
     * @return 客户端
     */
    public ShellEtcdClient getClient() {
        return client;
    }

    /**
     * 获取键
     *
     * @return 键
     */
    public String getKey() {
        return key;
    }

    /**
     * 设置加载完成回调
     *
     * @param onLoaded 回调
     */
    public void setOnLoaded(Consumer<ShellEtcdHistoryResult> onLoaded) {
        this.onLoaded = onLoaded;
    }

    @Override
    public void initNode() {
        super.initNode();
        this.setOnContextMenuRequested(e -> {
            List<? extends MenuItem> menuItems = this.getMenuItems();
            if (CollectionUtil.isNotEmpty(menuItems)) {
                this.showContextMenu(menuItems, e.getScreenX(), e.getScreenY());
            } else {
                this.clearContextMenu();
            }
        });
    }

    @Override
    public List<? extends MenuItem> getMenuItems() {
        List<MenuItem> items = new ArrayList<>();
        ShellEtcdHistoryData data = this.getSelectedItem();
        FXMenuItem refreshHistory = MenuItemHelper.refreshHistory(this::refreshData);
        items.add(refreshHistory);
        FXMenuItem restoreHistory = MenuItemHelper.restoreHistory(() -> this.restoreData(data));
        restoreHistory.setDisable(data == null || data.isDeleted() || this.readonly());
        items.add(restoreHistory);
        return items;
    }

    /**
     * 是否只读
     *
     * @return 结果
     */
    private boolean readonly() {
        return this.client != null && this.client.getShellConnect() != null && this.client.getShellConnect().isReadonly();
    }

    /**
     * 刷新数据
     */
    public void refreshData() {
        if (this.client == null || this.key == null) {
            return;
        }
        StageManager.showMask(this.getWindow(), () -> {
            try {
                ShellEtcdHistoryResult result = this.client.keyHistory(this.key);
                this.setItem(result.getHistories());
                FXUtil.runWait(() -> {
                    if (this.onLoaded != null) {
                        this.onLoaded.accept(result);
                    }
                });
            } catch (Exception ex) {
                FXUtil.runLater(() -> MessageBox.exception(ex, this.getWindow()));
            }
        });
    }

    /**
     * 还原历史版本（将历史值写回键，保留当前租约）
     *
     * @param data 历史数据
     */
    public void restoreData(ShellEtcdHistoryData data) {
        if (data == null || data.isDeleted() || this.client == null || this.key == null) {
            return;
        }
        if (this.readonly()) {
            MessageBox.warn(new ShellReadonlyOperationException().getMessage(), this.getWindow());
            return;
        }
        StageManager.showMask(this.getWindow(), () -> {
            try {
                // 保留当前键的租约（若存在），避免还原值后丢失TTL
                ShellEtcdKV current = this.client.get(this.key);
                String leaseId = current != null && current.hasLease() ? current.getLease() : null;
                byte[] bytes = data.getData() == null ? new byte[0] : data.getData();
                this.client.put(this.key, bytes, leaseId);
                ShellEtcdKV updated = this.client.get(this.key);
                // 刷新历史列表
                ShellEtcdHistoryResult result = this.client.keyHistory(this.key);
                this.setItem(result.getHistories());
                FXUtil.runWait(() -> {
                    if (this.onLoaded != null) {
                        this.onLoaded.accept(result);
                    }
                    if (this.treeView != null) {
                        if (current == null) {
                            this.treeView.reloadAllAsync(this.key);
                        } else if (updated != null) {
                            this.treeView.refreshKeyNode(this.key, updated);
                            this.treeView.refreshKeyData(this.key);
                        }
                    }
                    MessageBox.okToast(I18nHelper.operationSuccess(), this.getWindow());
                });
            } catch (Exception ex) {
                FXUtil.runLater(() -> MessageBox.exception(ex, this.getWindow()));
            }
        });
    }
}