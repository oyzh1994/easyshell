package cn.oyzh.easyshell.tabs.ftp;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.thread.ThreadUtil;
import cn.oyzh.common.util.IOUtil;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.event.file.ShellFileDraggedEvent;
import cn.oyzh.easyshell.file.ShellFile;
import cn.oyzh.easyshell.file.ShellFileTask;
import cn.oyzh.easyshell.file.ShellFileTaskType;
import cn.oyzh.easyshell.file.ShellFileUtil;
import cn.oyzh.easyshell.ftp.ShellFTPClient;
import cn.oyzh.easyshell.ftp.ShellFTPFile;
import cn.oyzh.easyshell.fx.file.ShellFileLocationTextField;
import cn.oyzh.easyshell.fx.ftp.ShellFTPFileTableView;
import cn.oyzh.easyshell.internal.ShellConnState;
import cn.oyzh.easyshell.store.ShellConnectStore;
import cn.oyzh.easyshell.tabs.ShellBaseTabController;
import cn.oyzh.easyshell.util.ShellClientUtil;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.easyshell.util.ShellViewFactory;
import cn.oyzh.event.EventSubscribe;
import cn.oyzh.fx.plus.gui.svg.label.HiddenSVGLabel;
import cn.oyzh.fx.plus.gui.text.field.ClearableTextField;
import cn.oyzh.fx.plus.controls.box.FXVBox;
import cn.oyzh.fx.plus.controls.label.FXLabel;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import cn.oyzh.fx.plus.controls.svg.SVGLabel;
import cn.oyzh.fx.plus.controls.table.IconTableCell;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.keyboard.KeyboardUtil;
import cn.oyzh.fx.plus.window.StageManager;
import cn.oyzh.i18n.I18nHelper;
import javafx.collections.ListChangeListener;
import javafx.event.Event;
import javafx.fxml.FXML;
import javafx.scene.control.TableColumn;
import javafx.scene.input.KeyEvent;

import java.io.File;
import java.util.List;

/**
 * ftp组件
 *
 * @author oyzh
 * @since 2025-03-05
 */
public class ShellFTPTabController extends ShellBaseTabController {

    /**
     * 根节点
     */
    @FXML
    private FXVBox root;

    /**
     * 当前位置
     */
    @FXML
    private ShellFileLocationTextField location;

    /**
     * 上传/下载管理
     */
    @FXML
    private SVGLabel manage;

    /**
     * 刷新文件
     */
    @FXML
    private SVGGlyph refreshFile;

    /**
     * 删除文件
     */
    @FXML
    private SVGGlyph deleteFile;

    /**
     * 隐藏文件
     */
    @FXML
    private HiddenSVGLabel hiddenPane;

    /**
     * 文件表格
     */
    @FXML
    private ShellFTPFileTableView fileTable;

    /**
     * 文件过滤
     */
    @FXML
    private ClearableTextField filterFile;

    /**
     * 文件信息
     */
    @FXML
    private FXLabel fileInfo;

    /**
     * 文件名
     */
    @FXML
    private TableColumn<ShellFile, ?> fileName;

    /**
     * 连接储存
     */
    private final ShellConnectStore connectStore = ShellConnectStore.INSTANCE;

    /**
     * ftp客户端
     */
    private ShellFTPClient client;

    /**
     * 获取客户端
     *
     * @return 客户端
     */
    public ShellFTPClient client() {
        return this.client;
    }

    /**
     * 获取shell连接
     *
     * @return shell连接
     */
    public ShellConnect shellConnect() {
        return this.client.getShellConnect();
    }

    /**
     * 任务数量监听器
     */
    private ListChangeListener<ShellFileTask> taskSizeListener;

    // 任务类型
    /**
     * 任务类型列表
     */
    private final List<ShellFileTaskType> taskTypes = List.of(ShellFileTaskType.UPLOAD, ShellFileTaskType.DOWNLOAD);

    /**
     * 初始化
     *
     * @param shellConnect shell连接
     */
    public void init(ShellConnect shellConnect) {
        this.client = ShellClientUtil.newClient(shellConnect);
        // 监听连接状态
        this.client.addStateListener((observableValue, shellConnState, t1) -> {
            if (t1 == ShellConnState.INTERRUPTED) {
                MessageBox.warn(ShellI18nHelper.connectSuspended(this.client.connectName()), this.getWindow());
            }
        });
        StageManager.showMask(this.getWindow(),
                () -> {
                    try {
                        if (!this.client.isConnected()) {
                            this.client.start();
                        }
                        if (ThreadUtil.isInterrupted()) {
                            return;
                        }
                        if (!this.client.isConnected()) {
                            this.client.close();
                            MessageBox.warn(I18nHelper.connectFail(), this.getWindow());
                            this.closeTab();
                            return;
                        }
                        this.hideLeft();
                        this.fileTable.setClient(this.client);
                        // 显示隐藏文件
                        this.showHiddenFile(this.shellConnect().isShowHiddenFile());
                        // 任务数量监听
                        this.taskSizeListener = this.client.addTaskSizeListener(() -> {
                            if (this.client.isTaskEmpty(this.taskTypes)) {
                                this.manage.clear();
                            } else {
                                this.manage.text("(" + this.client.getTaskSize() + ")");
                            }
                        }, this.taskTypes);
                    } catch (Throwable ex) {
                        if (!ThreadUtil.isInterrupted()) {
                            JulLog.error("Exception caught", ex);
                            MessageBox.exception(ex, this.getWindow());
                        }
                        this.closeTab();
                    }
                },
                this::closeTab
        );
    }

    @Override
    public void onTabClosed(Event event) {
        super.onTabClosed(event);
        IOUtil.closeAsync(this.client);
        // 保存设置
        this.connectStore.update(this.shellConnect());
    }

    @Override
    protected void bindListeners() {
        // 监听位置
        this.fileTable.locationProperty().addListener((observableValue, aBoolean, t1) -> {
            if (t1 == null) {
                this.location.clear();
            } else {
                this.location.text(t1);
            }
        });
        // 文件过滤
        this.filterFile.addTextChangeListener((observableValue, aBoolean, t1) -> {
            try {
                this.fileTable.setFilterText(t1);
            } catch (Exception ex) {
                MessageBox.exception(ex, this.getWindow());
            }
        });
        // 路径跳转
        this.location.setOnJumpLocation(path -> {
            this.fileTable.cd(path);
        });
        // 快捷键
        this.root.addEventFilter(KeyEvent.KEY_PRESSED, event -> {
            if (KeyboardUtil.search_keyCombination.match(event)) {
                this.filterFile.requestFocus();
            }
        });
        // 监听信息
        this.fileTable.itemList().addListener((ListChangeListener<ShellFTPFile>) c -> {
            this.fileInfo.text(this.fileTable.fileInfo());
        });
        // 绑定提示快捷键
        this.filterFile.setTipKeyCombination(KeyboardUtil.search_keyCombination);
        this.deleteFile.setTipKeyCombination(KeyboardUtil.delete_keyCombination);
        this.refreshFile.setTipKeyCombination(KeyboardUtil.refresh_keyCombination);
        // 图标处理
        this.fileName.setCellFactory(col -> new IconTableCell<>(ShellFileUtil::getIcon));
        super.bindListeners();
    }

    /**
     * 刷新文件
     */
    @FXML
    private void refreshFile() {
        try {
            this.fileTable.loadFile();
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            MessageBox.exception(ex, this.getWindow());
        }
    }

    /**
     * 删除文件
     */
    @FXML
    private void deleteFile() {
        try {
            this.fileTable.deleteFile(this.fileTable.getSelectedItems());
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            MessageBox.exception(ex, this.getWindow());
        }
    }

    /**
     * 返回上级目录
     */
    @FXML
    private void returnDir() {
        try {
            this.fileTable.returnDir();
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            MessageBox.exception(ex, this.getWindow());
        }
    }

    /**
     * 进入home目录
     */
    @FXML
    private void intoHome() {
        try {
            this.fileTable.intoHome();
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            MessageBox.exception(ex, this.getWindow());
        }
    }

    /**
     * 新建目录
     */
    @FXML
    private void mkdir() {
        this.fileTable.createDir();
    }

    /**
     * 新建文件
     */
    @FXML
    private void touchFile() {
        this.fileTable.touch();
    }

    /**
     * 上传文件
     */
    @FXML
    private void uploadFile() {
        // 上传入口显式指定“混合 + 多选”；普通“选择文件”默认 FILE + 单选
        this.fileTable.uploadFile();
    }

    // 上传文件夹按钮已移除：上传文件菜单统一为“混合 + 多选”，保留原入口待清理。
//    /**
//     * 上传文件夹
//     */
//    @FXML
//    private void uploadFolder() {
//        this.fileTable.uploadFolder();
//    }

    /**
     * 文件拖拽事件
     *
     * @param event 事件
     */
    @EventSubscribe
    private void draggedFile(ShellFileDraggedEvent event) {
        try {
            // 判断是否选中
            if (!this.getTab().isSelected()) {
                return;
            }
            List<File> files = event.data();
            this.fileTable.uploadFile(files);
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            MessageBox.exception(ex, this.getWindow());
        }
    }

    /**
     * 隐藏文件
     */
    @FXML
    private void hiddenFile() {
        this.showHiddenFile(this.hiddenPane.isHidden());
    }

    /**
     * 管理上传、下载
     */
    @FXML
    private void manage() {
        ShellViewFactory.fileManage(this.client);
    }

    /**
     * 显示隐藏文件
     *
     * @param showHidden 是否显示隐藏文件
     */
    private void showHiddenFile(boolean showHidden) {
        if (!showHidden) {
            this.hiddenPane.hidden();
            this.fileTable.setShowHiddenFile(false);
            this.hiddenPane.setTipText(I18nHelper.showHiddenFiles());
        } else {
            this.hiddenPane.show();
            this.fileTable.setShowHiddenFile(true);
            this.hiddenPane.setTipText(I18nHelper.doNotShowHiddenFiles());
        }
        this.shellConnect().setShowHiddenFile(showHidden);
        // this.setting.setShowHiddenFile(hidden);
        // this.settingStore.update(this.setting);
    }

    @Override
    public void destroy() {
        //        this.fileTable.destroy();
        this.client.removeTaskSizeListener(this.taskSizeListener, this.taskTypes);
        super.destroy();
    }
}
