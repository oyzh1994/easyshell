package cn.oyzh.easyshell.tabs.mongo.bucket;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.easyshell.mongo.column.MongoColumn;
import cn.oyzh.fx.db.column.DBColumns;

import cn.oyzh.common.dto.Paging;
import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.easyshell.domain.ShellSetting;
import cn.oyzh.easyshell.event.file.ShellFileDraggedEvent;
import cn.oyzh.easyshell.file.ShellFile;
import cn.oyzh.easyshell.file.ShellFileTask;
import cn.oyzh.easyshell.file.ShellFileTaskType;
import cn.oyzh.easyshell.file.ShellFileUtil;
import cn.oyzh.easyshell.fx.mongo.ShellMongoBucketFileTableView;
import cn.oyzh.easyshell.mongo.ShellMongoClient;
import cn.oyzh.easyshell.mongo.ShellMongoHelper;
import cn.oyzh.easyshell.mongo.bucket.MongoBucketFile;
import cn.oyzh.easyshell.mongo.record.MongoRecordFilter;
import cn.oyzh.easyshell.popups.mongo.ShellMongoPageSettingPopupController;
import cn.oyzh.easyshell.popups.mongo.ShellMongoRecordFilterPopupController;
import cn.oyzh.easyshell.store.ShellSettingStore;
import cn.oyzh.easyshell.trees.mongo.bucket.ShellMongoBucketTreeItem;
import cn.oyzh.easyshell.util.ShellViewFactory;
import cn.oyzh.event.EventSubscribe;
import cn.oyzh.fx.plus.gui.page.PageBox;
import cn.oyzh.fx.plus.gui.page.PageEvent;
import cn.oyzh.fx.plus.gui.tabs.RichTabController;
import cn.oyzh.fx.plus.gui.text.field.ClearableTextField;
import cn.oyzh.fx.plus.controls.box.FXVBox;
import cn.oyzh.fx.plus.controls.label.FXLabel;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import cn.oyzh.fx.plus.controls.svg.SVGLabel;
import cn.oyzh.fx.plus.controls.table.IconTableCell;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.keyboard.KeyboardUtil;
import cn.oyzh.fx.plus.window.PopupAdapter;
import cn.oyzh.fx.plus.window.PopupManager;
import cn.oyzh.fx.plus.window.StageManager;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.collections.ListChangeListener;
import javafx.fxml.FXML;
import javafx.scene.control.TableColumn;
import javafx.scene.input.KeyEvent;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

/**
 * mongodb表tab内容组件
 *
 * @author oyzh
 * @since 2026-06-29
 */
public class ShellMongoBucketRecordTabController extends RichTabController {

    /**
     * 根节点
     */
    @FXML
    private FXVBox root;

    /**
     * mongo客户端
     */
    private ShellMongoClient client;

    /**
     * mongodb树表节点
     */
    private ObjectProperty<ShellMongoBucketTreeItem> itemProperty;

    /**
     * 分页数据
     */
    private Paging<MongoBucketFile> pageData;

    /**
     * 记录过滤按钮
     */
    @FXML
    private SVGGlyph filter;

    /**
     * 上传/下载管理
     */
    @FXML
    private SVGLabel manage;

    /**
     * 数据分页组件
     */
    @FXML
    private PageBox<MongoBucketFile> pageBox;

    /**
     * 数据表单组件
     */
    @FXML
    private ShellMongoBucketFileTableView fileTable;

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
     * 过滤列表
     */
    private List<MongoRecordFilter> filters;

    /**
     * 字段列表
     */
    private DBColumns<MongoColumn> columns;

    /**
     * 设置
     */
    private final ShellSetting setting = ShellSettingStore.SETTING;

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
     * 执行初始化
     *
     * @param item mongodb存储桶节点
     */
    public void init(ShellMongoBucketTreeItem item) {
        this.client = item.client();
        this.columns = ShellMongoHelper.bucketColumns();
        this.fileTable.setClient(item.client());
        this.fileTable.setDbName(item.dbName());
        this.fileTable.setBucketName(item.bucketName());
        this.itemProperty = new SimpleObjectProperty<>(item);
        this.itemProperty.addListener((observable, oldValue, newValue) -> {
            if (newValue == null) {
                this.closeTab();
            }
        });
        item.parentProperty().addListener((observable, oldValue, newValue) -> {
            if (newValue == null) {
                this.closeTab();
            }
        });
        // 任务数量监听
        this.taskSizeListener = this.client.addTaskSizeListener(() -> {
            if (this.client.isTaskEmpty(this.taskTypes)) {
                this.manage.clear();
            } else {
                this.manage.text("(" + this.client.getTaskSize() + ")");
            }
            this.initCount(this.fileTable.getItemSize());
        }, this.taskTypes);
        this.reload();
    }

    /**
     * 获取树节点
     *
     * @return 树节点
     */
    public ShellMongoBucketTreeItem getItem() {
        return this.itemProperty.get();
    }

    /**
     * 初始化数据列表
     *
     * @param pageNo 数据页码
     */
    private void initDataList(long pageNo) {
        try {
            this.pageData = this.getItem().recordPage(pageNo, this.setting.getMongoRecordPageLimit(), this.enabledFilters(), this.columns);
            this.pageBox.setPaging(this.pageData);
            List<MongoBucketFile> records = this.pageData.dataList();
            this.fileTable.setItem(records);
            //            //  初始化字段
            //            if (records.isEmpty()) {
            //                this.initColumns(this.getItem().bucketColumns());
            //            } else {
            //                this.initColumns(records.getFirst().getColumns());
            //            }
            // 初始化数据
            //            this.initRecords(records);
        } catch (Exception ex) {
            MessageBox.exception(ex, this.getWindow());
        }
    }

    /**
     * 初始化数据列表，带遮罩板
     *
     * @param pageNo 数据页码
     */
    private void initDataListByMask(long pageNo) {
        StageManager.showMask(this.getWindow(), () -> this.initDataList(pageNo));
    }

    /**
     * 获取已启用的表过滤条件
     *
     * @return 已启用的表过滤条件
     */
    private List<MongoRecordFilter> enabledFilters() {
        if (CollectionUtil.isNotEmpty(this.filters)) {
            return this.filters.stream().filter(MongoRecordFilter::isEnabled).toList();
        }
        return null;
    }

    /**
     * 初始化计数
     *
     * @param count 计数
     */
    private void initCount(long count) {
        this.pageData = new Paging<>(this.fileTable.itemList(), this.pageData.limit(), count);
        this.pageBox.setPaging(this.pageData);
    }

    //    /**
    //     * 初始化列
    //     *
    //     * @param columns 列数据
    //     */
    //    private void initColumns(DBColumns<MongoColumn> columns) {
    //        // 非首次，忽略
    //        if (this.columns != null) {
    //            return;
    //        }
    //        // 设置字段列表
    //        this.columns = columns;
    //        // 数据列集合
    //        List<FXTableColumn<MongoRecord, Object>> columnList = new ArrayList<>();
    //        for (MongoColumn column : columns) {
    //            ShellMongoRecordColumn recordColumn = new ShellMongoRecordColumn(column, 0);
    //            if (recordColumn.getName().equals("uploadDate")) {
    //                recordColumn.setPrefWidth(170);
    //            } else if (recordColumn.getName().equals("filename")) {
    //                recordColumn.setPrefWidth(220);
    //            } else if (recordColumn.getName().equals("metadata")) {
    //                recordColumn.setPrefWidth(150);
    //                //            } else if (recordColumn.getName().equals("md5")) {
    //                //                recordColumn.setPrefWidth(240);
    //            } else {
    //                recordColumn.setPrefWidth(ShellMongoRecordUtil.suitableColumnWidth(column));
    //            }
    //            columnList.add(recordColumn);
    //        }
    //        this.fileTable.setColumn(columnList);
    //    }
    //
    //    /**
    //     * 初始化记录
    //     *
    //     * @param records 数据
    //     */
    //    private void initRecords(List<MongoRecord> records) {
    //        this.fileTable.setItem(records);
    //    }

    /**
     * 编辑文档
     */
    @FXML
    private void editDocument() {
        //        try {
        //            MongoBucketFile record = this.fileTable.getSelectedItem();
        //            if (record == null) {
        //                return;
        //            }
        //            StageAdapter adapter = ShellMongoViewFactory.bucketDocumentUpdate(record);
        //            if (adapter == null) {
        //                return;
        //            }
        //            MongoBucketFile r = adapter.getProp("document");
        //            if (r == null) {
        //                return;
        //            }
        //            // 修改数据
        //            if (this.getItem().updateRecord(r) != 1) {
        //                MessageBox.warn(I18nHelper.updateDocumentFail());
        //            } else {
        //                //                record.putValue("filename", r.getValue("filename"));
        //                //                record.putValue("metadata", r.getProperty("metadata").getOriginal());
        //                record.setFileName(r.getFileName());
        //                record.setMetadata(r.getMetadata());
        //                //                record.putValue("contentType", r.getValue("contentType"));
        //                this.fileTable.refresh();
        //            }
        //        } catch (Exception ex) {
        //            ex.printStackTrace();
        //            MessageBox.exception(ex, this.getWindow());
        //        }
        this.fileTable.editDocument(this.fileTable.getSelectedItem());
    }

    /**
     * 查看文档
     *
     */
    @FXML
    public void viewDocument() {
        //        MongoBucketFile record = this.fileTable.getSelectedItem();
        //        if (record == null) {
        //            return;
        //        }
        //        String filename = record.getFileName();
        //        String extName = FileNameUtil.extName(filename);
        //        String type = ShellFileUtil.fileViewable(extName);
        //        ShellMongoViewFactory.fileView(record, this.getItem().client(), type);
        //        this.fileTable.refresh();
        this.fileTable.viewFile(this.fileTable.getSelectedItem());
    }

    /**
     * 刷新记录
     */
    @FXML
    public void reload() {
        StageManager.showMask(this.getWindow(), this::doReload);
    }

    /**
     * 刷新记录，实际业务
     */
    private void doReload() {
        try {
            // 初始化数据
            this.initDataListByMask(0);
            // 设置过滤激活
            this.filter.setActive(CollectionUtil.isNotEmpty(this.enabledFilters()));
        } catch (Exception ex) {
            MessageBox.exception(ex, this.getWindow());
        }
    }

    /**
     * 过滤记录
     */
    @FXML
    private void filter() {
        try {
            PopupAdapter popup = PopupManager.parsePopup(ShellMongoRecordFilterPopupController.class);
            popup.setProp("item", this.getItem());
            popup.setProp("filters", this.filters);
            popup.setProp("columns", this.columns);
            popup.showPopup(this.filter);
            popup.setSubmitHandler(filters -> {
                this.setFilters((List<MongoRecordFilter>) filters);
                this.reload();
            });
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
        }
    }

    /**
     * 下一页
     */
    @FXML
    private void nextPage() {
        this.initDataListByMask(this.pageData.nextPage());
    }

    /**
     * 上一页
     */
    @FXML
    private void prevPage() {
        this.initDataListByMask(this.pageData.prevPage());
    }

    /**
     * 尾页
     */
    @FXML
    private void lastPage() {
        this.initDataListByMask(this.pageData.lastPage());
    }

    /**
     * 首页
     */
    @FXML
    private void firstPage() {
        this.initDataListByMask(0);
    }

    /**
     * 跳页
     *
     * @param event 事件
     */
    @FXML
    private void pageJump(PageEvent.PageJumpEvent event) {
        this.initDataListByMask(event.getPage());
    }

    /**
     * 页码设置
     */
    @FXML
    private void pageSetting() {
        PopupAdapter popup = PopupManager.parsePopup(ShellMongoPageSettingPopupController.class);
        popup.showPopup(this.pageBox.getSettingBtn());
        int limit = this.setting.getMongoRecordPageLimit();
        popup.setSubmitHandler(o -> {
            if (o instanceof Integer l && l != limit) {
                this.firstPage();
            }
        });
    }

    /**
     * 删除记录
     */
    @FXML
    private void deleteRecord() {
        List<MongoBucketFile> records = new ArrayList<>(this.fileTable.getSelectedItems());
        //        this.fileTable.deleteFile(records, () -> {
        //            this.initCount(this.pageData.count() - records.size());
        //        });
        this.fileTable.deleteFile(records);
    }

    //    /**
    //     * 删除记录
    //     *
    //     * @param records 记录
    //     */
    //    private void deleteRecords(List<MongoBucketFile> records) {
    //        try {
    //            boolean success = false;
    //            for (MongoBucketFile record : records) {
    //                success = this.deleteRecord(record);
    //                if (!success) {
    //                    break;
    //                }
    //            }
    //            // 操作成功
    //            if (success) {
    //                this.fileTable.removeItem(records);
    //                this.initCount(this.pageData.count() - records.size());
    //            } else {// 操作失败
    //                MessageBox.warnToast(I18nHelper.operationFail(), this.getWindow());
    //            }
    //        } catch (Exception ex) {
    //            MessageBox.exception(ex, this.getWindow());
    //        }
    //    }

    //    /**
    //     * 删除记录
    //     *
    //     * @param record 记录
    //     * @return 结果
    //     */
    //    private boolean deleteRecord(MongoBucketFile record) {
    //        boolean success = this.getItem().deleteRecord(record) == 1;
    //        // 操作成功
    //        if (success) {
    //            this.fileTable.removeItem(record);
    //        } else {// 操作失败
    //            MessageBox.warnToast(I18nHelper.operationFail(), this.getWindow());
    //        }
    //        return success;
    //    }

    /**
     * 上传记录
     */
    @FXML
    private void uploadRecord() {
        //        File file = FXChooserHelper.choose(I18nHelper.pleaseSelectFile(), FXChooserHelper.allExtensionFilter());
        //        if (file == null) {
        //            return;
        //        }
        //        StageManager.showMask(this.getWindow(), () -> {
        //            try {
        //                ObjectId _id = this.getItem().uploadRecord(file);
        //                if (_id == null) {
        //                    MessageBox.warn(I18nHelper.uploadFileFailed());
        //                    return;
        //                }
        //                MongoRecord record = this.getItem().selectRecord(_id);
        //                if (record == null) {
        //                    MessageBox.warn(I18nHelper.uploadFileFailed());
        //                    return;
        //                }
        //                this.fileTable.addItem(record);
        //                this.fileTable.selectLast();
        //                this.initCount(this.fileTable.getItemSize());
        //            } catch (Exception ex) {
        //                MessageBox.exception(ex, this.getWindow());
        //            }
        //        });
        //        this.fileTable.uploadFile(() -> {
        //            this.initCount(this.fileTable.getItemSize());
        //        });
        //        this.fileTable.uploadFile(() -> {
        //            this.initCount(this.fileTable.getItemSize());
        //        });
        this.fileTable.uploadFile();
    }

    /**
     * 下载记录
     */
    @FXML
    private void downloadRecord() {
        //        MongoBucketFile record = this.fileTable.getSelectedItem();
        //        if (record == null) {
        //            return;
        //        }
        //        String extName = record.getExtName();
        //        String fileName = record.getFileName();
        //        FileExtensionFilter extensionFilter;
        //        if (StringUtil.isNotBlank(extName)) {
        //            extensionFilter = FXChooserHelper.newExtensionFilter(extName);
        //        } else {
        //            extensionFilter = FXChooserHelper.allExtensionFilter();
        //        }
        //        File file = FXChooserHelper.save(I18nHelper.pleaseSelectFile(), fileName, extensionFilter);
        //        if (file == null) {
        //            return;
        //        }
        //        StageManager.showMask(this.getWindow(), () -> {
        //            try {
        //                Object _id = record.getId();
        //                this.getItem().downloadRecord(_id, file.getPath());
        //            } catch (Exception ex) {
        //                MessageBox.exception(ex, this.getWindow());
        //            }
        //        });
        this.fileTable.downloadFile(new ArrayList<>(this.fileTable.getFilterSelectedItems()));
    }

    /**
     * 管理上传、下载
     */
    @FXML
    private void manage() {
        ShellViewFactory.fileManage(this.client);
    }

//    /**
//     * 文件列表监听器
//     */
//    private ListChangeListener<MongoBucketFile> fileListListener = (ListChangeListener<MongoBucketFile>) c -> {
//        this.fileInfo.text(this.fileTable.fileInfo());
//    };

    @Override
    protected void bindListeners() {
        super.bindListeners();
        // 图标处理
        this.fileName.setCellFactory(col -> new IconTableCell<>(ShellFileUtil::getIcon));
        // 文件过滤
        this.filterFile.addTextChangeListener((observableValue, aBoolean, t1) -> {
            try {
                this.fileTable.setFilterText(t1);
            } catch (Exception ex) {
                MessageBox.exception(ex, this.getWindow());
            }
        });
        // 快捷键
        this.root.addEventFilter(KeyEvent.KEY_PRESSED, event -> {
            if (KeyboardUtil.search_keyCombination.match(event)) {
                this.filterFile.requestFocus();
            }
        });
        // 监听信息
        this.fileTable.itemList().addListener((ListChangeListener<MongoBucketFile>) c -> {
            this.fileInfo.text(this.fileTable.fileInfo());
        });
        // 绑定提示快捷键
        this.filterFile.setTipKeyCombination(KeyboardUtil.search_keyCombination);
    }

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
     * 获取过滤条件
     *
     * @return 过滤条件
     */
    public List<MongoRecordFilter> getFilters() {
        return filters;
    }

    /**
     * 设置过滤条件
     *
     * @param filters 过滤条件
     */
    public void setFilters(List<MongoRecordFilter> filters) {
        this.filters = filters;
    }

    @Override
    public void destroy() {
//        this.fileTable.itemList().removeListener(this.fileListListener);
        this.client.removeTaskSizeListener(this.taskSizeListener, this.taskTypes);
        this.fileTable.destroy();
        super.destroy();
    }
}
