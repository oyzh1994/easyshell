package cn.oyzh.easyshell.fx.s3;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.easyshell.s3.ShellS3Bucket;
import cn.oyzh.easyshell.s3.ShellS3ClientV2;
import cn.oyzh.easyshell.util.ShellViewFactory;
import cn.oyzh.fx.plus.gui.menu.MenuItemHelper;
import cn.oyzh.fx.plus.controls.table.FXTableView;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.window.StageAdapter;
import cn.oyzh.fx.plus.window.StageManager;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import javafx.scene.control.MenuItem;

import java.util.ArrayList;
import java.util.List;

/**
 * S3桶列表视图
 *
 * @author oyzh
 * @since 2025-06-16
 */
public class ShellS3BucketTableView extends FXTableView<ShellS3Bucket> {

    /**
     * S3客户端
     */
    private ShellS3ClientV2 client;

    /**
     * 设置S3客户端
     *
     * @param client S3客户端
     */
    public void setClient(ShellS3ClientV2 client) {
        this.client = client;
    }

    @Override
    protected void initEvenListener() {
        super.initEvenListener();
        // 右键菜单事件
        this.setOnContextMenuRequested(e -> {
            List<? extends MenuItem> items = this.getMenuItems();
            if (CollectionUtil.isNotEmpty(items)) {
                this.showContextMenu(items, e.getScreenX() , e.getScreenY());
            } else {
                this.clearContextMenu();
            }
        });
    }

    @Override
    public List<? extends MenuItem> getMenuItems() {
        List<MenuItem> menuItems = new ArrayList<>();
        MenuItem add = MenuItemHelper.addBucket( this::addBucket);
        menuItems.add(add);
        MenuItem refresh = MenuItemHelper.refreshBucket( this::loadBucket);
        menuItems.add(refresh);
        ShellS3Bucket bucket = this.getSelectedItem();
        if (bucket != null) {
            menuItems.add(MenuItemHelper.separator());
            MenuItem update = MenuItemHelper.updateBucket( () -> this.updateBucket(bucket));
            menuItems.add(update);
            MenuItem delete = MenuItemHelper.deleteBucket( () -> this.deleteBucket(bucket, false));
            menuItems.add(delete);
            MenuItem forceDelete = MenuItemHelper.forceDeleteBucket( () -> this.deleteBucket(bucket, true));
            menuItems.add(forceDelete);
        }
        return menuItems;
    }

    /**
     * 加载桶
     */
    public void loadBucket() {
        try {
            if (this.client != null) {
                StageManager.showMask(this.getWindow(), () -> {
                    try {
                        List<ShellS3Bucket> buckets = this.client.listBuckets();
                        this.setItem(buckets);
                    } catch (Exception ex) {
                        JulLog.error("Exception caught", ex);
                        MessageBox.exception(ex, this.getWindow());
                    }
                });
            }
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            MessageBox.exception(ex, this.getWindow());
        }
    }

    /**
     * 删除桶
     *
     * @param bucket 桶
     * @param force  强制
     */
    public void deleteBucket(ShellS3Bucket bucket, boolean force) {
        if (bucket != null && MessageBox.confirm(ShellI18nHelper.confirmDeleteBucket(bucket.getName()), this.getWindow())) {
            StageManager.showMask(this.getWindow(), () -> {
                try {
                    this.client.deleteBucket(bucket, force);
                    this.loadBucket();
                } catch (Exception ex) {
                    JulLog.error("Exception caught", ex);
                    MessageBox.exception(ex, this.getWindow());
                }
            });
        }
    }

    /**
     * 添加桶
     */
    public void addBucket() {
        try {
            StageAdapter adapter = ShellViewFactory.addS3Bucket(this.client);
            if (adapter == null) {
                return;
            }
            ShellS3Bucket bucket = adapter.getProp("bucket");
            if (bucket != null) {
                this.loadBucket();
            }
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            MessageBox.exception(ex, this.getWindow());
        }
    }

    /**
     * 修改桶
     *
     * @param bucket 桶
     */
    public void updateBucket(ShellS3Bucket bucket) {
        try {
            StageAdapter adapter = ShellViewFactory.updateS3Bucket(this.client, bucket);
            if (adapter != null) {
                this.refresh();
            }
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            MessageBox.exception(ex, this.getWindow());
        }
    }
}
