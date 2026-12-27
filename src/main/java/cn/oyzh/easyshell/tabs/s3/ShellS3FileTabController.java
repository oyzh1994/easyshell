package cn.oyzh.easyshell.tabs.s3;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.event.file.ShellFileDraggedEvent;
import cn.oyzh.easyshell.file.ShellFile;
import cn.oyzh.easyshell.file.ShellFileTask;
import cn.oyzh.easyshell.file.ShellFileTaskType;
import cn.oyzh.easyshell.file.ShellFileUtil;
import cn.oyzh.easyshell.fx.file.ShellFileLocationTextField;
import cn.oyzh.easyshell.fx.s3.ShellS3FileTableView;
import cn.oyzh.easyshell.s3.ShellS3ClientV2;
import cn.oyzh.easyshell.s3.ShellS3File;
import cn.oyzh.easyshell.util.ShellViewFactory;
import cn.oyzh.event.EventSubscribe;
import cn.oyzh.fx.plus.gui.tabs.SubTabController;
import cn.oyzh.fx.plus.gui.text.field.ClearableTextField;
import cn.oyzh.fx.plus.controls.label.FXLabel;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import cn.oyzh.fx.plus.controls.svg.SVGLabel;
import cn.oyzh.fx.plus.controls.tab.FXTab;
import cn.oyzh.fx.plus.controls.table.IconTableCell;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.keyboard.KeyboardUtil;
import javafx.collections.ListChangeListener;
import javafx.fxml.FXML;
import javafx.scene.control.TableColumn;
import javafx.scene.input.KeyEvent;

import java.io.File;
import java.util.List;

/**
 * s3文件标签页内容组件
 *
 * @author oyzh
 * @since 2025-03-05
 */
public class ShellS3FileTabController extends SubTabController {

    /**
     * 根节点
     */
    @FXML
    private FXTab root;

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
     * 创建文件
     */
    @FXML
    private SVGGlyph touchFile;

    /**
     * 上传文件夹
     */
    // 上传文件夹按钮已移除，保留字段待清理。
//    @FXML
//    private SVGGlyph uploadDir;

    /**
     * 上传文件
     */
    @FXML
    private SVGGlyph uploadFile;

    /**
     * 删除文件
     */
    @FXML
    private SVGGlyph deleteFile;

    /**
     * 文件表格
     */
    @FXML
    private ShellS3FileTableView fileTable;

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

    @Override
    public ShellS3TabController parent() {
        return (ShellS3TabController) super.parent();
    }

    /**
     * 获取客户端
     *
     * @return 客户端
     */
    public ShellS3ClientV2 client() {
        return this.parent().client();
    }

    /**
     * 任务数量监听器
     */
    private ListChangeListener<ShellFileTask> taskSizeListener;

    /**
     * 任务类型
     */
    private final List<ShellFileTaskType> taskTypes = List.of(ShellFileTaskType.UPLOAD, ShellFileTaskType.DOWNLOAD);

    /**
     * 初始化
     */
    public void init() {
        ShellS3ClientV2 client = this.client();
        this.fileTable.setClient(client);
        this.fileTable.refreshFile();
        // 任务数量监听
        this.taskSizeListener = client.addTaskSizeListener(() -> {
            if (client.isTaskEmpty(this.taskTypes)) {
                this.manage.clear();
            } else {
                this.manage.text("(" + client.getTaskSize() + ")");
            }
        }, this.taskTypes);
        // 设置收藏处理
        this.location.setFileCollectSupplier(() -> ShellFileUtil.fileCollect(this.client()));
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
            this.initFileAction();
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
            if (!StringUtil.equals(path, "/") && !path.endsWith("/")) {
                path += "/";
            }
            this.fileTable.cd(path);
        });
        // 快捷键
        this.root.getContent().addEventFilter(KeyEvent.KEY_PRESSED, event -> {
            if (KeyboardUtil.search_keyCombination.match(event)) {
                this.filterFile.requestFocus();
            }
        });
        // 监听信息
        this.fileTable.itemList().addListener((ListChangeListener<ShellS3File>) c -> {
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
     * 初始化文件操作
     */
    private void initFileAction() {
        this.touchFile.setDisable(!this.fileTable.isSupportTouchAction());
//        this.uploadDir.setDisable(!this.fileTable.isSupportUploadAction());
        this.uploadFile.setDisable(!this.fileTable.isSupportUploadAction());
        this.deleteFile.setDisable(!this.fileTable.isSupportDeleteAction());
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
     * 创建文件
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
     * 管理上传、下载
     */
    @FXML
    private void manage() {
        ShellViewFactory.fileManage(this.client());
    }

    @Override
    public void destroy() {
//        this.fileTable.destroy();
        this.client().removeTaskSizeListener(this.taskSizeListener, this.taskTypes);
        super.destroy();
    }
}
