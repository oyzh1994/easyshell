package cn.oyzh.easyshell.fx.file;

import cn.oyzh.common.exception.ExceptionUtil;
import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.thread.ThreadUtil;
import cn.oyzh.common.util.ArrayUtil;
import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.NumberUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.exception.ShellException;
import cn.oyzh.easyshell.file.ShellFile;
import cn.oyzh.easyshell.file.ShellFileClient;
import cn.oyzh.easyshell.file.ShellFileDeleteTask;
import cn.oyzh.easyshell.file.ShellFileUtil;
import cn.oyzh.easyshell.s3.ShellS3ClientV2;
import cn.oyzh.easyshell.s3.ShellS3File;
import cn.oyzh.easyshell.sftp.ShellSFTPClient;
import cn.oyzh.easyshell.sftp.ShellSFTPFile;
import cn.oyzh.easyshell.sftp.ShellSFTPUtil;
import cn.oyzh.easyshell.ssh.ShellSSHUtil;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.easyshell.util.ShellViewFactory;
import cn.oyzh.fx.plus.gui.menu.MenuItemHelper;
import cn.oyzh.fx.plus.chooser.FXChooserHelper;
import cn.oyzh.fx.plus.controls.table.FXTableView;
import cn.oyzh.fx.plus.event.FXEventListener;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.keyboard.KeyboardUtil;
import cn.oyzh.fx.plus.menu.FXMenuItem;
import cn.oyzh.fx.plus.tableview.TableViewMouseSelectHelper;
import cn.oyzh.fx.plus.util.ClipboardUtil;
import cn.oyzh.fx.plus.window.StageManager;
import cn.oyzh.i18n.I18nHelper;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import javafx.scene.control.MenuItem;
import javafx.scene.control.SelectionMode;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import cn.oyzh.common.file.FileNameUtil;

import java.io.File;
import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import java.util.stream.Collectors;

/**
 * 文件表格视图基类
 *
 * @author oyzh
 * @since 2025-03-21
 */
public abstract class ShellFileTableView<C extends ShellFileClient<E>, E extends ShellFile> extends FXTableView<E> implements FXEventListener {

    /**
     * 开启加载动画
     */
    private boolean enabledLoading = false;

    /**
     * 是否开启加载动画
     *
     * @return 是否开启加载动画
     */
    public boolean isEnabledLoading() {
        return enabledLoading;
    }

    /**
     * 设置是否开启加载动画
     *
     * @param enabledLoading 是否开启加载动画
     */
    public void setEnabledLoading(boolean enabledLoading) {
        this.enabledLoading = enabledLoading;
    }

    @Override
    public void initNode() {
        super.initNode();
        this.getSelectionModel().setSelectionMode(SelectionMode.MULTIPLE);
    }

    /**
     * 鼠标辅助类持有
     */
    private WeakReference<TableViewMouseSelectHelper> mouseSelectHelperRef;

    @Override
    protected void initEvenListener() {
        super.initEvenListener();
        // 右键菜单事件
        this.onContextMenuRequested(e -> {
            List<? extends MenuItem> items = this.getMenuItems();
            if (CollectionUtil.isNotEmpty(items)) {
                this.showContextMenu(items, e.getScreenX(), e.getScreenY());
            } else {
                this.clearContextMenu();
            }
        });
        // 初始化鼠标多选辅助类
        TableViewMouseSelectHelper helper = TableViewMouseSelectHelper.install(this);
        this.mouseSelectHelperRef = new WeakReference<>(helper);
        // 鼠标事件处理
        this.addEventFilter(MouseEvent.MOUSE_CLICKED, this::onMouseClicked);
        // 快捷键
        this.addEventFilter(KeyEvent.KEY_PRESSED, event -> {
            // 删除
            if (KeyboardUtil.delete_keyCombination.match(event)) {
                this.deleteFile(this.getFilterSelectedItems());
                event.consume();
            } else if (KeyboardUtil.rename_keyCombination.match(event)) {// 重命名
                this.renameFile(this.getFilterSelectedItems());
                event.consume();
            } else if (KeyboardUtil.refresh_keyCombination.match(event)) {// 刷新
                this.loadFile();
                event.consume();
                //} else if (KeyboardUtil.info_keyCombination.match(event)) {// 文件信息
                //    this.fileInfo(this.getSelectedItem());
                //    event.consume();
                //} else if (KeyboardUtil.edit_keyCombination.match(event)) {// 编辑
                //    this.editFile(this.getSelectedItem());
                //    event.consume();
            }
        });
    }

    /**
     * 过滤内容
     */
    protected String filterText;

    /**
     * 设置过滤内容
     *
     * @param filterText 过滤内容
     */
    public void setFilterText(String filterText) {
        if (!StringUtil.equals(this.filterText, filterText)) {
            this.filterText = filterText;
            this.refreshFile();
        }
    }

    /**
     * 是否显示隐藏文件
     */
    protected boolean showHiddenFile;

    /**
     * 设置显示文件
     *
     * @param showHiddenFile 是否显示隐藏文件
     */
    public void setShowHiddenFile(boolean showHiddenFile) {
        this.showHiddenFile = showHiddenFile;
        this.refreshFile();
    }

    /**
     * 文件客户端
     */
    protected C client;

    /**
     * 获取客户端
     *
     * @return 文件客户端
     */
    public C getClient() {
        return client;
    }

    /**
     * 设置客户端
     *
     * @param client 客户端
     */
    public void setClient(C client) {
        this.client = client;
    }

    /**
     * 位置属性
     */
    private StringProperty locationProperty;

    /**
     * 获取位置
     *
     * @return 位置
     */
    public String getLocation() {
        return this.locationProperty == null ? null : this.locationProperty.get();
    }

    /**
     * 设置位置
     *
     * @param location 位置
     */
    protected void setLocation(String location) {
        if (!ShellSSHUtil.isSamePath(location, this.getLocation())) {
            location = ShellSSHUtil.correctPath(location);
            this.locationProperty().set(location);
        }
    }

    /**
     * 获取位置属性
     *
     * @return 位置属性
     */
    public StringProperty locationProperty() {
        if (this.locationProperty == null) {
            //            String workDir = null;
            //            try {
            //                workDir = this.getClient().workDir();
            //            } catch (Exception ex) {
            //                MessageBox.exception(ex, this.getWindow());
            //            }
            //            if (workDir != null) {
            //                this.locationProperty = new SimpleStringProperty(workDir);
            //            } else {
            this.locationProperty = new SimpleStringProperty();
            //            }
        }
        return this.locationProperty;
    }

    /**
     * 真实文件列表
     */
    protected List<E> files;

    /**
     * 加载状态锁
     */
    private final Object loadLock = new Object();

    /**
     * 是否执行加载中
     */
    private boolean loading;

    /**
     * 加载请求代次，递增表示取消当前加载并重新加载最新位置
     */
    private long loadGeneration;

    /**
     * 是否正在加载文件
     *
     * @return 结果
     */
    public boolean isLoading() {
        synchronized (this.loadLock) {
            return this.loading;
        }
    }

    /**
     * 加载是否已经过期
     *
     * @param generation 加载代次
     * @return 结果
     */
    private boolean isLoadCancelled(long generation) {
        synchronized (this.loadLock) {
            return generation != this.loadGeneration;
        }
    }

    /**
     * 加载文件
     * <p>
     * 不阻塞调用线程：已有加载任务执行时只递增代次，由当前任务在批次间感知后切换到最新位置。
     */
    public void loadFile() {
        synchronized (this.loadLock) {
            this.loadGeneration++;
            if (this.loading) {
                return;
            }
            this.loading = true;
        }
        // 禁用表格
        this.disable();
        // 文件加载可能耗时，统一在后台线程执行，避免阻塞调用线程（尤其是 FX 线程）
        ThreadUtil.start(this::doLoadFile);
    }

    /**
     * 执行文件加载任务
     */
    private void doLoadFile() {
        long generation;
        synchronized (this.loadLock) {
            generation = this.loadGeneration;
        }
        try {
            while (true) {
                long nextGeneration = 0;
                try {
                    this.clearItems();
                    this.loadFileInnerBatch(generation);
                    this.refresh();
                } catch (Exception ex) {
                    if (!this.isLoadCancelled(generation) && !ExceptionUtil.isInterrupt(ex) && !this.client.isClosed()) {
                        ex.printStackTrace();
                        MessageBox.exception(ex, this.getWindow());
                    }
                }
                synchronized (this.loadLock) {
                    if (generation != this.loadGeneration) {
                        nextGeneration = this.loadGeneration;
                    }
                }
                // 期间收到了新的加载请求，直接按最新位置重新加载
                if (nextGeneration != 0) {
                    generation = nextGeneration;
                    continue;
                }
                // 启用表格期间仍保持加载状态，新请求只会递增代次，由本任务继续处理
                this.enable();
                synchronized (this.loadLock) {
                    if (generation == this.loadGeneration) {
                        this.loading = false;
                        return;
                    }
                    nextGeneration = this.loadGeneration;
                }
                // 启用期间收到了新请求，重新禁用后继续加载
                this.disable();
                generation = nextGeneration;
            }
        } catch (Throwable ex) {
            JulLog.error("file load error", ex);
            synchronized (this.loadLock) {
                this.loading = false;
            }
            this.enable();
        }
    }

    /**
     * 批量加载文件，内部实现
     *
     * @throws Exception 异常
     */
    protected void loadFileInnerBatch() throws Exception {
        long generation;
        synchronized (this.loadLock) {
            generation = this.loadGeneration;
        }
        this.loadFileInnerBatch(generation);
    }

    /**
     * 批量加载文件，内部实现
     *
     * @param generation 加载代次
     * @throws Exception 异常
     */
    protected void loadFileInnerBatch(long generation) throws Exception {
        String currPath = this.getLocation();
        if (currPath == null) {
            if (this.client.isWorkDirSupport()) {
                this.setLocation(this.client.workDir());
            } else {
                this.setLocation("/");
            }
            currPath = this.getLocation();
        } else if (currPath.isBlank()) {
            currPath = "/";
        }
        if (JulLog.isInfoEnabled()) {
            JulLog.info("current path: {}", currPath);
        }
        // 重建列表
        this.files = new ArrayList<>();
        // 批量加载
        this.client.lsFileBatch(currPath, list -> this.addFile(generation, list), 10);
    }

    /**
     * 添加文件
     *
     * @param f1 文件
     */
    private void addFile(E f1) {
        this.addFiles(List.of(f1));
    }

    /**
     * 添加加载的文件
     *
     * @param generation 加载代次
     * @param list       文件列表
     */
    private void addFile(long generation, List<E> list) {
        // 加载已过期，中断加载
        if (this.isLoadCancelled(generation)) {
            throw new ShellException("interrupt");
        }
        this.addFiles(list);
    }

    /**
     * 添加文件到列表
     *
     * @param list 文件列表
     */
    private void addFiles(List<E> list) {
        // 为空
        if (list.isEmpty()) {
            return;
        }
        // 添加到列表
        this.files.addAll(list);
        // 进行排序
        this.sortFile();
        // 更新列表
        this.setItem(this.doFilter(this.files));
    }

    /**
     * 刷新文件
     */
    public void refreshFile() {
        // 防止重复执行
        if (this.isLoading()) {
            return;
        }
        if (this.files == null) {
            this.loadFile();
        } else {
            this.setItem(this.doFilter(this.files));
        }
        super.refresh();
    }

    /**
     * 重载文件
     */
    public void reloadFile() {
        try {
            this.clearItems();
            this.loadFileInnerBatch();
            super.refresh();
        } catch (Exception ex) {
            ex.printStackTrace();
        }
    }

    /**
     * 进行过滤
     *
     * @param files 文件列表
     * @return 过滤后的文件
     */
    protected List<E> doFilter(List<E> files) {
        if (CollectionUtil.isNotEmpty(files)) {
            return files.stream().filter(this::filterFile).sorted((o1, o2) -> {
                int order1 = o1.getFileOrder();
                int order2 = o2.getFileOrder();
                if (order1 < 0 && order2 == 0) {
                    return -1;
                }
                if (order1 == 0 && order2 < 0) {
                    return 1;
                }
                if (order1 < order2) {
                    return -1;
                }
                if (order1 > order2) {
                    return 1;
                }
                return o1.getFileName().compareTo(o2.getFileName());
            }).collect(Collectors.toList());
        }
        return new CopyOnWriteArrayList<>(files);
    }

    /**
     * 排序文件
     */
    protected void sortFile() {
        this.files = this.files.stream().sorted((o1, o2) -> {
            int order1 = o1.getFileOrder();
            int order2 = o2.getFileOrder();
            if (order1 < 0 && order2 == 0) {
                return -1;
            }
            if (order1 == 0 && order2 < 0) {
                return 1;
            }
            if (order1 < order2) {
                return -1;
            }
            if (order1 > order2) {
                return 1;
            }
            return o1.getFileName().compareTo(o2.getFileName());
        }).collect(Collectors.toList());
        this.setItem(this.files);
    }

    /**
     * 进行过滤
     *
     * @param file 文件
     * @return 是否保留
     */
    protected boolean filterFile(E file) {
        if (file == null) {
            return false;
        }
        if (file.isCurrentFile()) {
            return false;
        }
        if (this.currentIsRootDirectory() && file.isReturnDirectory()) {
            return false;
        }
        // 除了加载阶段，隐藏文件要被过滤掉
        if (!this.showHiddenFile && file.isHiddenFile()) {
            return false;
        }
        if (StringUtil.isNotEmpty(this.filterText) && !StringUtil.containsIgnoreCase(file.getFileName(), this.filterText)) {
            return false;
        }
        return true;
    }

    /**
     * 检查是否无效
     *
     * @param files 文件列表
     * @return 结果
     */
    protected boolean checkInvalid(List<E> files) {
        for (E file : files) {
            if (this.checkInvalid(file)) {
                return true;
            }
        }
        return false;
    }

    /**
     * 检查是否无效
     *
     * @param file 文件
     * @return 结果
     */
    protected boolean checkInvalid(E file) {
        return !file.isNormal() || file.isWaiting();
    }

    /**
     * 收藏文件
     *
     * @param file 文件
     */
    protected void collectFile(E file) {
        if (file != null && !this.checkInvalid(file)) {
            ShellFileUtil.collectFile(this.client, file);
        }
    }

    /**
     * 取消收藏文件
     *
     * @param file 文件
     */
    protected void unCollectFile(E file) {
        if (file != null && !this.checkInvalid(file)) {
            ShellFileUtil.unCollectFile(this.client, file);
        }
    }

    /**
     * 显示文件信息
     *
     * @param file 文件
     */
    protected void fileInfo(E file) {
        if (file != null && !this.checkInvalid(file)) {
            ShellViewFactory.fileInfo(file, this.getWindow());
        }
    }

    /**
     * 复制文件路径
     *
     * @param file 文件
     */
    protected void copyFilePath(E file) {
        ClipboardUtil.copy(file.getFilePath());
    }

    /**
     * 鼠标点击事件
     *
     * @param event 事件
     */
    protected void onMouseClicked(MouseEvent event) {
        try {
            // 清空选区
            if (this.mouseSelectHelperRef != null && this.mouseSelectHelperRef.get() != null) {
                this.mouseSelectHelperRef.get().clearRectangle();
            }
            // 鼠标后退
            if (event.getButton() == MouseButton.BACK && event.getClickCount() == 1) {
                this.back();
                return;
            }
            List<E> files = this.getSelectedItems();
            if (files == null) {
                return;
            }
            if (files.size() != 1) {
                return;
            }
            // 鼠标前进
            if (event.getButton() == MouseButton.FORWARD && event.getClickCount() == 1) {
                this.forward();
                return;
            }
            // 鼠标按键
            if (event.getButton() == MouseButton.PRIMARY && event.getClickCount() == 2) {
                E file = files.getFirst();
                // sftp处理链接
                if (file instanceof ShellSFTPFile sftpFile) {
                    if (sftpFile.isLink() && sftpFile.getLinkAttrs() == null) {
                        ShellSFTPClient sftpClient = (ShellSFTPClient) this.client;
                        ShellSFTPUtil.realpath(sftpFile, sftpClient);
                    }
                }
                if (file.isDirectory()) {
                    this.intoDir(file);
                } else if (file.isFile()) {
                    this.viewFile(file);
                }
            }
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, this.getWindow());
        }
    }

    /**
     * 当前是否根目标
     *
     * @return 结果
     */
    public boolean currentIsRootDirectory() {
        return "/".equals(this.getLocation());
    }

    /**
     * 进入目录
     *
     * @param file 文件
     */
    public void intoDir(E file) {
        // 返回上一级
        if (file.isReturnDirectory()) {
            this.returnDir();
            return;
        }
        // 等待中的文件，则忽略
        if (file.isWaiting()) {
            return;
        }
        // 进入目录
        this.intoDir(file.getFilePath());
    }

    /**
     * 进入目录
     *
     * @param filePath 文件路径
     */
    public void intoDir(String filePath) {
        if (ShellSSHUtil.isSamePath(this.getLocation(), filePath)) {
            return;
        }
        // 目录切换，取消删除任务
        if (!this.client.isDeleteTaskEmpty()) {
            List<ShellFileDeleteTask> deleteTasks = new ArrayList<>(this.client.deleteTasks());
            for (ShellFileDeleteTask deleteTask : deleteTasks) {
                deleteTask.cancel();
            }
        }
        // 更新目录
        this.setLocation(filePath);
        // 加载文件
        this.loadFile();
    }

    /**
     * 后退
     */
    public void back() {
        String location = this.getLocation();
        String parent = FileNameUtil.parent(location);
        this.intoDir(parent);
    }

    /**
     * 前进
     */
    public void forward() {
        List<E> files = this.getSelectedItems();
        if (files.size() != 1) {
            return;
        }
        E file = files.getFirst();
        if (!file.isDirectory()) {
            return;
        }
        this.intoDir(file);
    }

    /**
     * 返回上一级
     */
    public void returnDir() {
        if (this.currentIsRootDirectory()) {
            return;
        }
        String currPath = this.getLocation();
        if (currPath.endsWith("/")) {
            currPath = currPath.substring(0, currPath.length() - 1);
        }
        currPath = currPath.substring(0, currPath.lastIndexOf("/") + 1);
        this.intoDir(currPath);
    }

    /**
     * 文件是否存在
     *
     * @param fileName 文件名
     * @return 结果
     */
    public boolean existFile(String fileName) {
        if (this.files == null) {
            return false;
        }
        Optional<E> optional = this.files.parallelStream().filter(f -> StringUtil.equals(fileName, f.getFileName())).findAny();
        return optional.isPresent();
    }

    /**
     * 删除文件
     *
     * @param files 文件列表
     */
    public void deleteFile(List<E> files) {
        if (CollectionUtil.isEmpty(files)) {
            return;
        }
        // 过滤文件
        files = files.stream().filter(f -> !this.checkInvalid(f)).collect(Collectors.toList());
        if (CollectionUtil.isEmpty(files)) {
            return;
        }
        if (files.size() == 1) {
            E file = files.getFirst();
            if (file.isDirectory() && !MessageBox.confirm(ShellI18nHelper.confirmDeleteDir(file.getFileName()), this.getWindow())) {
                return;
            }
            if (!file.isDirectory() && !MessageBox.confirm(ShellI18nHelper.confirmDeleteFile(file.getFileName()), this.getWindow())) {
                return;
            }
        } else if (!MessageBox.confirm(ShellI18nHelper.fileTip2(), this.getWindow())) {
            return;
        }
        try {
            List<E> fList = new CopyOnWriteArrayList<>(files);
            for (E file : fList) {
                // 隐藏文件
                if (file.isHiddenFile() && !MessageBox.confirm(file.getFileName() + " " + ShellI18nHelper.fileTip1(), this.getWindow())) {
                    continue;
                }
                // 执行删除
                this.client.doDelete(file);
                // 取消收藏
                ShellFileUtil.unCollectFile(this.client, file);
            }
            this.refreshFile();
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, this.getWindow());
        }
    }

    /**
     * 文件权限
     *
     * @param file 文件
     */
    public void filePermission(E file) {
        if (this.checkInvalid(file)) {
            return;
        }
        ShellViewFactory.filePermission(file, this.client, this.getWindow());
        // 更新表格
        this.refresh();
    }

    /**
     * 重命名文件
     *
     * @param files 文件列表
     */
    public void renameFile(List<E> files) {
        try {
            if (CollectionUtil.isEmpty(files)) {
                return;
            }
            E file = files.getFirst();
            if (this.checkInvalid(file)) {
                return;
            }
            String newName = MessageBox.prompt(I18nHelper.pleaseInputContent(), file.getFileName(), this.getWindow());
            String name = file.getFileName();
            if (newName == null || StringUtil.equals(name, newName)) {
                return;
            }
            // String filePath = FileNameUtil.concat(file.getParentPath(), name);
            // String newPath = FileNameUtil.concat(file.getParentPath(), newName);
            StageManager.showMask(this.getWindow(), () -> {
                try {
                    if (this.client.rename(file, newName)) {
                        file.setFileName(newName);
                        this.refreshFile();
                    } else {
                        MessageBox.warn(I18nHelper.operationFail(), this.getWindow());
                    }
                } catch (Exception ex) {
                    ex.printStackTrace();
                    MessageBox.exception(ex, this.getWindow());
                }
            });
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, this.getWindow());
        }
    }

    /**
     * 进入目录
     *
     * @param filePath 文件路径
     */
    public void cd(String filePath) {
        if (!StringUtil.isBlank(filePath)) {
            try {
                filePath = this.client.resolvePath(filePath);
                if (this.client.exist(filePath)) {
                    this.intoDir(filePath);
                } else {
                    JulLog.warn("filePath:{} not exists", filePath);
                }
            } catch (Exception ex) {
                if (!this.client.isClosed()) {
                    ex.printStackTrace();
                    MessageBox.exception(ex, this.getWindow());
                }
            }
        }
    }

    /**
     * 查看文件
     *
     * @param file 文件
     */
    public void viewFile(E file) {
        if (file == null || !file.isFile()) {
            return;
        }
        if (file.getFileSize() > 100 * 1024 * 1024 && !MessageBox.confirm(I18nHelper.fileTooLargeAndContinue(), this.getWindow())) {
            return;
        }
        String type = ShellFileUtil.fileViewable(file.getExtName());
        ShellViewFactory.fileView(file, this.client, type);
        this.onFileSaved(file);
    }

    /**
     * 编辑文件
     *
     * @param file 文件
     */
    public void editFile(E file) {
        if (!ShellFileUtil.fileEditable(file)) {
            return;
        }
        ShellViewFactory.fileEdit(file, this.client);
        this.onFileSaved(file);
    }

    /**
     * 创建文件
     */
    public void touch() {
        try {
            String name = MessageBox.prompt(I18nHelper.pleaseInputFileName(), this.getWindow());
            this.touch(name);
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, this.getWindow());
        }
    }

    /**
     * 创建文件
     *
     * @param name 文件名
     * @throws Exception 异常
     */
    public void touch(String name) throws Exception {
        if (StringUtil.isEmpty(name)) {
            return;
        }
        name = name.trim();
        if (this.existFile(name) && !MessageBox.confirm(ShellI18nHelper.fileTip4(), this.getWindow())) {
            return;
        }
        String filePath = FileNameUtil.concat(this.getLocation(), name);
        this.client.touch(filePath);
        E file = this.client.fileInfo(filePath);
        this.files.add(file);
        this.refreshFile();
    }

    /**
     * 创建文件夹
     */
    public void createDir() {
        try {
            String name = MessageBox.prompt(I18nHelper.pleaseInputDirName(), this.getWindow());
            this.createDir(name);
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, this.getWindow());
        }
    }

    /**
     * 创建文件夹
     *
     * @param name 文件名
     * @throws Exception 异常
     */
    public void createDir(String name) throws Exception {
        if (!this.client.isCreateDirSupport()) {
            return;
        }
        if (StringUtil.isEmpty(name)) {
            return;
        }
        name = name.trim();
        if (this.existFile(name) && !MessageBox.confirm(ShellI18nHelper.fileTip5(), this.getWindow())) {
            return;
        }
        String dirPath = FileNameUtil.concat(this.getLocation(), name);
        this.client.createDir(dirPath);
        E file = this.client.fileInfo(dirPath);
        this.files.add(file);
        this.refreshFile();
    }

    /**
     * 文件新增事件
     *
     * @param filePath 文件路径
     */
    public void onFileAdded(String filePath) {
        try {
            String location = this.getLocation();
            String pPath = FileNameUtil.parent(filePath);
            if (pPath != null && pPath.endsWith("/")) {
                pPath = pPath.substring(0, pPath.length() - 1);
            }
            if (location.endsWith("/")) {
                location = location.substring(0, location.length() - 1);
            }
            // 判断是否跟当前目录一致
            if (!StringUtil.equals(pPath, location)) {
                return;
            }
            // 获取文件信息
            E file = this.client.fileInfo(filePath);
            if (file == null) {
                return;
            }
            // 移除已存在的文件
            this.files.parallelStream().filter(f -> StringUtil.equals(filePath, f.getFilePath())).findAny().ifPresent(f -> this.files.remove(f));
            // 添加文件
            this.addFile(file);
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, this.getWindow());
        }
    }

    /**
     * 文件保存事件
     *
     * @param file 文件
     */
    public void onFileSaved(ShellFile file) {
        if (this.existFile(file.getFileName())) {
            this.refresh();
        }
    }

    /**
     * 文件删除事件
     *
     * @param remoteFile 文件
     */
    public void onFileDeleted(String remoteFile) {
        Optional<E> optional = this.files.parallelStream().filter(f -> StringUtil.equals(remoteFile, f.getFilePath())).findAny();
        if (optional.isPresent()) {
            this.files.remove(optional.get());
            this.refreshFile();
        }
    }

    /**
     * 上传文件：不再区分文件或文件夹，统一一次选择。
     * <p>
     * 普通“选择文件”入口默认 FILE + 单选；上传入口显式指定 MIXED + 多选。
     */
    public void uploadFile() {
        try {
            List<File> files = FXChooserHelper.chooseMixed(this.getWindow(), I18nHelper.pleaseSelectFile(),
                    true, false, List.of());
            this.uploadFile(files);
        } catch (Exception ex) {
            ex.printStackTrace();
            MessageBox.exception(ex, this.getWindow());
        }
    }

    // 上传文件夹入口已由 uploadFile()（混合 + 多选）取代，保留原实现待清理。
//    /**
//     * 上传文件夹
//     */
//    public void uploadFolder() {
//        try {
//            File file = FXChooserHelper.choose(I18nHelper.pleaseSelectDirectory());
//            this.uploadFile(file);
//        } catch (Exception ex) {
//            ex.printStackTrace();
//            MessageBox.exception(ex, this.getWindow());
//        }
//    }

    /**
     * 上传文件
     *
     * @param file 文件
     */
    public void uploadFile(File file) {
        if (file != null && file.exists()) {
            this.uploadFile(Collections.singletonList(file));
        }
    }

    /**
     * 上传文件
     *
     * @param file     文件
     * @param callback 回调函数
     */
    public void uploadFile(File file, Consumer<Boolean> callback) {
        if (file != null && file.exists()) {
            this.uploadFile(Collections.singletonList(file), callback);
        }
    }

    /**
     * 上传文件
     *
     * @param files 文件列表
     */
    public void uploadFile(List<File> files) {
        this.uploadFile(files, null);
    }

    /**
     * 上传文件
     *
     * @param files    文件列表
     * @param callback 回调函数
     */
    public void uploadFile(List<File> files, Consumer<Boolean> callback) {
        if (CollectionUtil.isEmpty(files)) {
            return;
        }
        // 检查要上传的文件是否存在
        for (File file : files) {
            if (this.existFile(file.getName())) {
                if (!MessageBox.confirm(ShellI18nHelper.fileTip3(), this.getWindow())) {
                    return;
                }
                break;
            }
        }
        for (File file : files) {
            this.client.doUpload(file, this.getLocation(), callback);
        }
        MessageBox.okToast(I18nHelper.addedToUploadList(), this.getWindow());
    }

    /**
     * 分享文件
     *
     * @param file 文件
     */
    public void shareFile(ShellS3File file) {
        if (file == null || !file.isFile()) {
            return;
        }
        ShellViewFactory.shareFile((ShellS3ClientV2) this.client, file);
    }

    /**
     * 下载文件
     *
     * @param files 文件列表
     */
    public void downloadFile(List<E> files) {
        if (CollectionUtil.isEmpty(files)) {
            return;
        }
        files = files.stream().filter(f -> !this.checkInvalid(f)).collect(Collectors.toList());
        if (CollectionUtil.isEmpty(files)) {
            return;
        }
        File dir = FXChooserHelper.chooseDownload(I18nHelper.pleaseSelectDirectory());
        if (dir != null && dir.isDirectory() && dir.exists()) {
            String[] fileArr = dir.list();
            // 检查文件是否存在
            if (ArrayUtil.isNotEmpty(fileArr)) {
                for (String f1 : fileArr) {
                    Optional<E> file = files.parallelStream().filter(f -> StringUtil.equalsIgnoreCase(f.getFileName(), f1)).findAny();
                    if (file.isPresent()) {
                        if (!MessageBox.confirm(ShellI18nHelper.fileTip6(), this.getWindow())) {
                            return;
                        }
                        break;
                    }
                }
            }
            for (E file : files) {
                this.client.doDownload(file, dir);
            }
            MessageBox.okToast(I18nHelper.addedToDownloadList(), this.getWindow());
        }
    }

    /**
     * 进入home目录
     *
     * @throws Exception 异常
     */
    public void intoHome() throws Exception {
        if (this.client.isWorkDirSupport()) {
            this.intoDir(this.client.workDir());
        } else {
            this.intoDir("/");
        }
    }

    @Override
    public List<? extends MenuItem> getMenuItems() {
        List<E> files = this.getFilterSelectedItems();
        List<MenuItem> menuItems = new ArrayList<>();
        // 创建文件
        if (this.isSupportTouchAction()) {
            FXMenuItem touchFile = MenuItemHelper.touchFile(this::touch);
            menuItems.add(touchFile);
        }
        // 创建文件夹
        if (this.isSupportMkdirAction()) {
            FXMenuItem createDir =  MenuItemHelper.mkdir(this::createDir);
            menuItems.add(createDir);
        }
        // 分割菜单
        if (!menuItems.isEmpty()) {
            menuItems.add(MenuItemHelper.separator());
        }
        if (files.size() == 1) {
            E file = files.getFirst();
            // 编辑文件
            if (ShellFileUtil.fileEditable(file)) {
                FXMenuItem editFile = MenuItemHelper.editFile(() -> this.editFile(file));
                menuItems.add(editFile);
            }
            // 查看文件
            if (file.isFile()) {
                FXMenuItem viewFile = MenuItemHelper.view1File(() -> this.viewFile(file));
                menuItems.add(viewFile);
            }
            // 收藏文件
            if (file.isDirectory() && this.client.iid() != null) {
                if (ShellFileUtil.isFileCollect(this.client, file)) {
                    FXMenuItem unCollectFile = MenuItemHelper.unCollect(() -> this.unCollectFile(file));
                    menuItems.add(unCollectFile);
                } else {
                    FXMenuItem collectFile = MenuItemHelper.collectFile(() -> this.collectFile(file));
                    menuItems.add(collectFile);
                }
            }
            // 文件信息
            if (this.isSupportFileInfoAction()) {
                FXMenuItem fileInfo = MenuItemHelper.fileInfo(() -> this.fileInfo(file));
                // fileInfo.setAccelerator(KeyboardUtil.info_keyCombination);
                menuItems.add(fileInfo);
            }
            // 复制路径
            FXMenuItem copyFilePath = MenuItemHelper.copyFilePath(() -> this.copyFilePath(file));
            menuItems.add(copyFilePath);
            // 重命名文件
            if (this.isSupportRenameAction() && file.isFile()) {
                FXMenuItem renameFile = MenuItemHelper.renameFile(() -> this.renameFile(files));
                renameFile.accelerator(KeyboardUtil.rename_keyCombination);
                menuItems.add(renameFile);
            } else if (this.isSupportRenameDirAction() && file.isDirectory()) { // 重命名目录
                FXMenuItem renameDir = MenuItemHelper.renameDir(() -> this.renameFile(files));
                renameDir.accelerator(KeyboardUtil.rename_keyCombination);
                menuItems.add(renameDir);
            }
            // 文件权限
            if (this.isSupportPermissionAction()) {
                FXMenuItem filePermission = MenuItemHelper.filePermission(() -> this.filePermission(file));
                menuItems.add(filePermission);
            }
            menuItems.add(MenuItemHelper.separator());
        }
        // 刷新文件
        FXMenuItem refreshFile = MenuItemHelper.refreshFile(this::loadFile);
        refreshFile.accelerator(KeyboardUtil.refresh_keyCombination);
        menuItems.add(refreshFile);
        // 删除文件
        if (!files.isEmpty()) {
            if (this.isSupportDeleteAction()) {
                FXMenuItem deleteFile = MenuItemHelper.deleteFile(() -> this.deleteFile(files));
                deleteFile.accelerator(KeyboardUtil.delete_keyCombination);
                menuItems.add(deleteFile);
            }
        }
        return menuItems;
    }

    /**
     * 获取过滤的选中列表
     *
     * @return 过滤的选中列表
     */
    public List<E> getFilterSelectedItems() {
        List<E> list = super.getSelectedItems();
        return list.stream().filter(f -> !this.checkInvalid(f)).collect(Collectors.toList());
    }

    // /**
    //  * 是否支持操作
    //  *
    //  * @param action 操作
    //  * @return 结果
    //  */
    // public boolean isSupportAction(String action) {
    //     return true;
    // }

    /**
     * 是否支持创建文件操作
     *
     * @return 是否支持创建文件操作
     */
    public boolean isSupportTouchAction() {
        // return this.isSupportAction("touch");
        return true;
    }

    /**
     * 是否支持创建目录操作
     *
     * @return 是否支持创建目录操作
     */
    public boolean isSupportMkdirAction() {
        // return this.isSupportAction("mkdir");
        return true;
    }

    /**
     * 是否支持文件信息操作
     *
     * @return 是否支持文件信息操作
     */
    public boolean isSupportFileInfoAction() {
        // return this.isSupportAction("fileInfo");
        return true;
    }

    /**
     * 是否支持下载操作
     *
     * @return 是否支持下载操作
     */
    public boolean isSupportDownloadAction() {
        // return this.isSupportAction("download");
        return true;
    }

    /**
     * 是否支持上传操作
     *
     * @return 是否支持上传操作
     */
    public boolean isSupportUploadAction() {
        // return this.isSupportAction("upload");
        return true;
    }

    /**
     * 是否支持重命名文件操作
     *
     * @return 是否支持重命名文件操作
     */
    public boolean isSupportRenameAction() {
        // return this.isSupportAction("rename");
        return true;
    }

    /**
     * 是否支持重命名目录操作
     *
     * @return 是否支持重命名目录操作
     */
    public boolean isSupportRenameDirAction() {
        return true;
    }

    /**
     * 是否支持删除操作
     *
     * @return 是否支持删除操作
     */
    public boolean isSupportDeleteAction() {
        // return this.isSupportAction("delete");
        return true;
    }

    /**
     * 是否支持权限操作
     *
     * @return 是否支持权限操作
     */
    public boolean isSupportPermissionAction() {
        // return this.isSupportAction("permission");
        return true;
    }

    /**
     * 获取文件总大小
     *
     * @return 总大小
     */
    public long totalSize() {
        long size = 0;
        for (E item : this.getItems()) {
            size += item.getFileSize();
        }
        return size;
    }

    /**
     * 获取文件信息
     *
     * @return 文件信息
     */
    public String fileInfo() {
        long size = this.totalSize();
        return ShellI18nHelper.fileInfo(this.getItemSize(), NumberUtil.formatSize(size, 2));
    }

    /**
     * 初始化上传菜单：单个“上传文件”入口，不再区分文件与文件夹。
     * <p>
     * 普通“选择文件”入口默认 FILE + 单选；上传入口显式指定 MIXED + 多选。
     *
     * @return 上传菜单项
     */
    protected MenuItem initUploadMenu() {
        return MenuItemHelper.uploadFile(this::uploadFile);
    }

    @Override
    public void destroy() {
        if (this.locationProperty != null) {
            this.locationProperty.unbind();
            this.locationProperty = null;
        }
        super.destroy();
    }
}
