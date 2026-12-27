package cn.oyzh.easyshell.fx.mongo;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.thread.ThreadLocalUtil;
import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.easyshell.file.ShellFileDeleteTask;
import cn.oyzh.easyshell.file.ShellFileUploadTask;
import cn.oyzh.easyshell.fx.file.ShellFileTableView;
import cn.oyzh.easyshell.mongo.ShellMongoClient;
import cn.oyzh.easyshell.mongo.bucket.MongoBucketFile;
import cn.oyzh.easyshell.util.mongo.ShellMongoViewFactory;
import cn.oyzh.fx.plus.gui.menu.MenuItemHelper;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.window.StageAdapter;
import cn.oyzh.i18n.I18nHelper;
import javafx.collections.ListChangeListener;
import javafx.scene.control.MenuItem;
import org.bson.types.ObjectId;

import java.io.File;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * MongoDB桶文件表格视图
 *
 * @author oyzh
 * @since 2026-07-02
 */
public class ShellMongoBucketFileTableView extends ShellFileTableView<ShellMongoClient, MongoBucketFile> {

    /**
     * 上传任务监听器
     */
    private ListChangeListener<ShellFileUploadTask> uploadTaskListener = change -> {
        change.next();
        if (change.wasRemoved()) {
            for (ShellFileUploadTask task : change.getRemoved()) {
                if (!task.isFailed() && !task.isCanceled()) {
                    String bucketName = ThreadLocalUtil.getVal("bucketName");
                    if (Objects.equals(bucketName, this.bucketName)) {
                        ObjectId id = ThreadLocalUtil.getVal("id");
                        String dbName = ThreadLocalUtil.getVal("dbName");
                        MongoBucketFile file = this.client.selectBucketRecord(dbName, bucketName, id);
                        this.addItem(file);
                    }
                }
            }
        }
    };

    /**
     * 删除任务监听器
     */
    private ListChangeListener<ShellFileDeleteTask> deleteTaskListener = change -> {
        change.next();
        if (change.wasRemoved()) {
            for (ShellFileDeleteTask task : change.getRemoved()) {
                if (!task.isFailed() && !task.isCanceled()) {
                    MongoBucketFile file = (MongoBucketFile) task.getRemoteFile();
                    if (Objects.equals(file.getBucketName(), this.bucketName)) {
                        this.removeItem(task.getRemoteFile());
                    }
                }
            }
        }
    };

    @Override
    public void setClient(ShellMongoClient client) {
        super.setClient(client);
        this.client.uploadTasks().addListener(this.uploadTaskListener);
        this.client.deleteTasks().addListener(this.deleteTaskListener);
    }

    /**
     * 数据库名称
     */
    private String dbName;

    /**
     * 设置数据库名称
     *
     * @param dbName 数据库名称
     */
    public void setDbName(String dbName) {
        this.dbName = dbName;
    }

    /**
     * 桶名称
     */
    private String bucketName;

    /**
     * 设置桶名称
     *
     * @param bucketName 桶名称
     */
    public void setBucketName(String bucketName) {
        this.bucketName = bucketName;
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
        // 上传入口显式指定“混合 + 多选”；普通“选择文件”默认 FILE + 单选
        MenuItem uploadFile = MenuItemHelper.uploadFile(this::uploadFile);
        menuItems.add(uploadFile);
        List<MongoBucketFile> files = new ArrayList<>(this.getSelectedItems());
        if (CollectionUtil.isNotEmpty(files)) {
            MenuItem downloadFile = MenuItemHelper.downloadFile(() -> this.downloadFile(files));
            menuItems.add(downloadFile);
            if (files.size() == 1) {
                MongoBucketFile file = files.getFirst();
                MenuItem viewDocument = MenuItemHelper.view1File(() -> this.viewFile(file));
                menuItems.add(viewDocument);
                menuItems.add(MenuItemHelper.separator());
                MenuItem editFile = MenuItemHelper.editFile(() -> this.editFile(file));
                menuItems.add(editFile);
                MenuItem editDocument = MenuItemHelper.editDocument(() -> this.editDocument(file));
                menuItems.add(editDocument);
            }
            MenuItem renameFile = MenuItemHelper.renameFile(() -> this.renameFile(files));
            menuItems.add(renameFile);
            MenuItem deleteFile = MenuItemHelper.deleteDocument(() -> this.deleteFile(files));
            menuItems.add(deleteFile);
        }
        return menuItems;
    }

    /**
     * 编辑文档
     *
     * @param record 桶文件
     */
    public void editDocument(MongoBucketFile record) {
        try {
            if (record == null) {
                return;
            }
            StageAdapter adapter = ShellMongoViewFactory.bucketDocumentUpdate(record);
            if (adapter == null) {
                return;
            }
            MongoBucketFile r = adapter.getProp("document");
            if (r == null) {
                return;
            }
            // 修改数据
            if (this.client.updateBucketRecord(r) != 1) {
                MessageBox.warn(I18nHelper.updateDocumentFail(), this.getWindow());
            } else {
                record.setFileName(r.getFileName());
                record.setMetadata(r.getMetadata());
                this.refresh();
            }
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            MessageBox.exception(ex, this.getWindow());
        }
    }

    @Override
    public void uploadFile(List<File> files, Consumer<Boolean> callback) {
        List<File> list = new ArrayList<>();
        for (File file : files) {
            if (file.isFile()) {
                list.add(file);
            }
        }
        super.uploadFile(list, callback);
    }

    @Override
    public String getLocation() {
        return this.dbName + "@" + this.bucketName;
    }

    @Override
    public void setItem(Collection<?> items) {
        this.files = new ArrayList<>();
        for (Object item : items) {
            if (!this.files.contains(item)) {
                this.files.add((MongoBucketFile) item);
            }
        }
        super.setItem(this.doFilter(files));
    }

    @Override
    public void addItem(Object item) {
        super.addItem(item);
        if (!this.files.contains(item)) {
            this.files.add((MongoBucketFile) item);
        }
    }

    @Override
    public void addItem(List<?> items) {
        super.addItem(items);
        for (Object item : items) {
            if (!this.files.contains(item)) {
                this.files.add((MongoBucketFile) item);
            }
        }
    }

    @Override
    public Object removeItem(int index) {
        Object item = super.removeItem(index);
        this.files.remove((MongoBucketFile) item);
        return item;
    }

    @Override
    public void removeItem(Object item) {
        super.removeItem(item);
        this.files.remove((MongoBucketFile) item);
    }

    @Override
    public void removeItem(List<?> items) {
        super.removeItem(items);
        this.files.removeAll(items);
    }

    @Override
    public void refreshFile() {
        this.setItem(this.files);
    }

    @Override
    public void initNode() {
        this.files = new ArrayList<>();
        super.initNode();
    }

    @Override
    public void destroy() {
        if (this.client != null) {
            this.client.uploadTasks().removeListener(this.uploadTaskListener);
            this.client.deleteTasks().removeListener(this.deleteTaskListener);
            this.uploadTaskListener = null;
            this.deleteTaskListener = null;
        }
        super.destroy();
    }
}
