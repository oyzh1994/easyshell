package cn.oyzh.easyshell.fx.zk;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.easyshell.dto.zk.ShellZKHistoryData;
import cn.oyzh.easyshell.event.zk.ShellZKEventUtil;
import cn.oyzh.easyshell.util.zk.ShellZKDataUtil;
import cn.oyzh.easyshell.zk.ShellZKClient;
import cn.oyzh.fx.plus.gui.menu.MenuItemHelper;
import cn.oyzh.fx.plus.controls.table.FXTableView;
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
 * ZooKeeper 历史数据表
 *
 * @author oyzh
 * @since 2025-09-06
 */
public class ShellZKHistoryDataTableView extends FXTableView<ShellZKHistoryData> {

    /**
     * 节点路径
     */
    private String nodePath;

    /**
     * 客户端
     */
    private ShellZKClient client;

    /**
     * 加载完成回调（参数为历史版本数量）
     */
    private Consumer<Integer> onLoaded;

    /**
     * 初始化
     *
     * @param client   客户端
     * @param nodePath 节点路径
     */
    public void init(ShellZKClient client, String nodePath) {
        this.client = client;
        this.nodePath = nodePath;
        this.refreshData();
    }

    /**
     * 获取节点路径
     *
     * @return 节点路径
     */
    public String getNodePath() {
        return nodePath;
    }

    /**
     * 设置加载完成回调
     *
     * @param onLoaded 回调（参数为历史版本数量）
     */
    public void setOnLoaded(Consumer<Integer> onLoaded) {
        this.onLoaded = onLoaded;
    }

    /**
     * 通知历史版本数量变化
     */
    private void fireLoaded() {
        if (this.onLoaded != null) {
            FXUtil.runWait(() -> {
                int count = this.getItems() == null ? 0 : this.getItems().size();
                this.onLoaded.accept(count);
            });
        }
    }

    /**
     * 获取客户端
     *
     * @return 客户端
     */
    public ShellZKClient getClient() {
        return client;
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

        ShellZKHistoryData data = this.getSelectedItem();
        FXMenuItem refreshHistory = MenuItemHelper.refreshHistory(this::refreshData);
        items.add(refreshHistory);

        FXMenuItem deleteHistory = MenuItemHelper.deleteHistory(() -> this.deleteData(data));
        deleteHistory.setDisable(data == null);
        items.add(deleteHistory);
        //
        //        FXMenuItem viewHistory = MenuItemHelper.view1History( () -> this.viewData(data));
        //        viewHistory.setDisable(data == null);
        //        items.add(viewHistory);

        FXMenuItem restoreHistory = MenuItemHelper.restoreHistory(() -> this.restoreData(data));
        restoreHistory.setDisable(data == null);
        items.add(restoreHistory);

        return items;
    }

    /**
     * 刷新数据
     */
    public void refreshData() {
        StageManager.showMask(this.getWindow(), () -> {
            this.setItem(ShellZKDataUtil.listHistory(this.nodePath, this.client));
            this.fireLoaded();
        });
    }

    /**
     * 删除历史
     *
     * @param data 数据
     */
    public void deleteData(ShellZKHistoryData data) {
        if (MessageBox.confirm(I18nHelper.deleteHistory(), this.getWindow())) {
            StageManager.showMask(this.getWindow(), () -> {
                ShellZKDataUtil.deleteHistory(this.nodePath, data.getSaveTime(), this.client);
                this.removeItem(data);
                this.fireLoaded();
            });
        }
    }

    //    /**
    //     * 查看历史
    //     *
    //     * @param data 树
    //     */
    //    public void viewData(ShellZKHistoryData data) {
    //        StageManager.showMask(this.getWindow(), () -> {
    //            try {
    //                byte[] bytes = ShellZKDataUtil.getHistory(this.nodePath, data.getSaveTime(), this.client);
    //                ShellZKViewFactory.zkHistoryView(this.nodePath, bytes, this.stage());
    //            } catch (Exception ex) {
    //                ex.printStackTrace();
    //                MessageBox.exception(ex, this.getWindow());
    //            }
    //        });
    //    }

    /**
     * 还原历史
     *
     * @param data 数据
     */
    public void restoreData(ShellZKHistoryData data) {
        StageManager.showMask(this.getWindow(), () -> {
            try {
                byte[] bytes = ShellZKDataUtil.getHistory(this.nodePath, data.getSaveTime(), this.client);
                this.client.setData(this.nodePath, bytes);
                //                MessageBox.info(I18nHelper.operationSuccess());
                ShellZKEventUtil.zkHistoryRestoreUpdated(this.client, this.nodePath);
            } catch (Exception ex) {
                JulLog.error("Exception caught", ex);
                MessageBox.exception(ex, this.getWindow());
            }
        });
    }

    //    @Override
    //    public void destroy() {
    //        this.client = null;
    //        this.nodePath = null;
    //        super.destroy();
    //    }

}
