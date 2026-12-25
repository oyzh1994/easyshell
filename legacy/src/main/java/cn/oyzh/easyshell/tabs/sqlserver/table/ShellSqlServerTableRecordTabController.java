//import cn.oyzh.fx.db.column.DBColumns;
//package cn.oyzh.easyshell.tabs.sqlserver.table;
//
//import cn.oyzh.common.dto.Paging;
//import cn.oyzh.common.util.CollectionUtil;
//import cn.oyzh.easyshell.sqlserver.object.SqlServerColumn;
//import cn.oyzh.easyshell.sqlserver.column.DBColumns<SqlServerColumn>;
//import cn.oyzh.easyshell.sqlserver.object.SqlServerRecord;
//import cn.oyzh.easyshell.sqlserver.object.SqlServerRecordFilter;
//import cn.oyzh.easyshell.sqlserver.object.SqlServerRecordPrimaryKey;
//import cn.oyzh.easyshell.domain.ShellSetting;
//import cn.oyzh.easyshell.fx.db.record.ShellDBRecordColumn;
//import cn.oyzh.easyshell.fx.db.record.ShellDBRecordTableView;
//import cn.oyzh.easyshell.popups.db.ShellDBRecordFilterPopupController;
//import cn.oyzh.easyshell.popups.db.ShellDBPageSettingPopupController;
//import cn.oyzh.easyshell.store.ShellSettingStore;
//import cn.oyzh.easyshell.trees.sqlserver.table.ShellSqlServerTableTreeItem;
//import cn.oyzh.easyshell.util.sqlserver.ShellSqlServerViewFactory;
//import cn.oyzh.fx.db.object.DBObjectList;
//import cn.oyzh.fx.db.record.DBRecordData;
//import cn.oyzh.fx.db.listener.DBStatusListener;
//import cn.oyzh.fx.db.listener.DBStatusListenerManager;
//import cn.oyzh.fx.db.ui.DBStatusColumn;
//import cn.oyzh.fx.db.util.DBUtil;
//import cn.oyzh.fx.plus.page.gui.PageBox;
//import cn.oyzh.fx.plus.page.gui.PageEvent;
//import cn.oyzh.fx.plus.tabs.gui.RichTabController;
//import cn.oyzh.fx.plus.controls.box.FXVBox;
//import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
//import cn.oyzh.fx.plus.controls.table.FXTableColumn;
//import cn.oyzh.fx.plus.information.MessageBox;
//import cn.oyzh.fx.plus.node.NodeGroupUtil;
//import cn.oyzh.fx.plus.node.NodeUtil;
//import cn.oyzh.fx.plus.window.PopupAdapter;
//import cn.oyzh.fx.plus.window.PopupManager;
//import cn.oyzh.fx.plus.window.StageManager;
//import cn.oyzh.easyshell.util.ShellI18nHelper;
//import cn.oyzh.i18n.I18nHelper;
//import javafx.beans.property.ObjectProperty;
//import javafx.beans.property.SimpleObjectProperty;
//import javafx.beans.value.ObservableValue;
//import javafx.collections.ListChangeListener;
//import javafx.event.Event;
//import javafx.fxml.FXML;
//
//import java.util.ArrayList;
//import java.util.List;
//import cn.oyzh.fx.db.record.DBRecordFilter;
//import java.util.function.Supplier;
//
///**
// * db表tab内容组件
// *
// * @author oyzh
// * @since 2025-11-06
// */
//public class ShellSqlServerTableRecordTabController extends RichTabController {
//
//    /**
//     * 根节点
//     */
//    @FXML
//    private FXVBox root;
//
//    /**
//     * db树表节点
//     */
//    private ObjectProperty<ShellSqlServerTableTreeItem> itemProperty;
//
//    /**
//     * 分页数据
//     */
//    private Paging<SqlServerRecord> pageData;
//
//    /**
//     * 记录过滤按钮
//     */
//    @FXML
//    private SVGGlyph filter;
//
//    /**
//     * 缺少主键警告
//     */
//    @FXML
//    private SVGGlyph missPrimaryKey;
//
//    /**
//     * 数据分页组件
//     */
//    @FXML
//    private PageBox<SqlServerRecord> pageBox;
//
//    /**
//     * 数据表单组件
//     */
//    @FXML
//    private ShellDBRecordTableView<SqlServerRecord> recordTable;
//
//    /**
//     * 过滤列表
//     */
//    private List<SqlServerRecordFilter> filters;
//
//    /**
//     * 应用
//     */
//    @FXML
//    private SVGGlyph apply;
//
//    /**
//     * 抛弃
//     */
//    @FXML
//    private SVGGlyph discard;
//
//    /**
//     * 记录变更监听器
//     */
//    private DBStatusListener changeListener;
//
//    /**
//     * 字段列表
//     */
//    private DBColumns<SqlServerColumn> columns;
//
//    /**
//     * 设置
//     */
//    private final ShellSetting setting = ShellSettingStore.SETTING;
//
//    /**
//     * 执行初始化
//     *
//     * @param item db树表节点
//     */
//    public void init(ShellSqlServerTableTreeItem item) {
//        this.itemProperty = new SimpleObjectProperty<>(item);
//        this.itemProperty.addListener((observable, oldValue, newValue) -> {
//            if (newValue == null) {
//                this.closeTab();
//            }
//        });
//        item.parentProperty().addListener((observable, oldValue, newValue) -> {
//            if (newValue == null) {
//                this.closeTab();
//            }
//        });
//        this.reload();
//        if (this.changeListener == null) {
//            this.changeListener = new DBStatusListener(this.getItem().schema() + ":" + this.getItem().tableName()) {
//                @Override
//                public void changed(ObservableValue<?> observable, Object oldValue, Object newValue) {
//                    apply.enable();
//                }
//            };
//        }
//    }
//
//    /**
//     * 获取树节点
//     *
//     * @return 树节点
//     */
//    public ShellSqlServerTableTreeItem getItem() {
//        return this.itemProperty.get();
//    }
//
//    /**
//     * 初始化数据列表
//     *
//     * @param pageNo 数据页码
//     */
//    private void initDataList(long pageNo) {
//        try {
//            this.pageData = this.getItem().recordPage(pageNo, this.setting.getRecordPageLimit(), this.enabledFilters(), this.columns);
//            this.pageBox.setPaging(this.pageData);
//            this.initRecords(this.pageData.dataList());
//        } catch (Exception ex) {
//            MessageBox.exception(ex, this.getWindow());
//        }
//    }
//
//    /**
//     * 初始化数据列表，带遮罩板
//     *
//     * @param pageNo 数据页码
//     */
//    private void initDataListByMask(long pageNo) {
//        StageManager.showMask(this.getWindow(), () -> this.initDataList(pageNo));
//    }
//
//    /**
//     * 获取已启用的表过滤条件
//     *
//     * @return 已启用的表过滤条件
//     */
//    private List<SqlServerRecordFilter> enabledFilters() {
//        if (CollectionUtil.isNotEmpty(this.filters)) {
//            return this.filters.stream().filter(SqlServerRecordFilter::isEnabled).toList();
//        }
//        return null;
//    }
//
//    /**
//     * 初始化计数
//     *
//     * @param count 计数
//     */
//    private void initCount(long count) {
//        this.pageData = new Paging<>(this.recordTable.itemList(), this.pageData.limit(), count);
//        this.pageBox.setPaging(this.pageData);
//    }
//
//    /**
//     * 初始化列
//     *
//     * @param columns 列数据
//     */
//    private void initColumns(DBColumns<SqlServerColumn> columns) {
//        // 设置字段列表
//        this.columns = columns;
//        // 数据列集合
//        List<FXTableColumn<SqlServerRecord, Object>> columnList = new ArrayList<>();
//        DBStatusColumn<SqlServerRecord> statusColumn = new DBStatusColumn<>();
//        columnList.add(statusColumn);
//        for (SqlServerColumn column : columns) {
//            ShellDBRecordColumn<SqlServerRecord> tableColumn = new ShellDBRecordColumn<>(column);
//            tableColumn.setPrefWidth(DBUtil.suitableColumnWidth(column));
//            columnList.add(tableColumn);
//        }
//        this.recordTable.setColumn(columnList);
//    }
//
//    /**
//     * 初始化记录
//     *
//     * @param records 数据
//     */
//    private void initRecords(List<SqlServerRecord> records) {
//        this.recordTable.setItem(records);
//    }
//
//    /**
//     * 添加记录
//     */
//    @FXML
//    private void addRecord() {
//        SqlServerRecord record = new SqlServerRecord(new DBColumns<>(this.columns));
//        record.setCreated(true);
//        for (SqlServerColumn column : record.getColumns()) {
//            Object val = null;
//            if (column.supportDefaultValue()) {
//                val = column.getDefaultValue();
//            }
//            record.putValue(column, val);
//        }
//        this.recordTable.addItem(record);
//        this.recordTable.clearSelection();
//        this.recordTable.selectLast();
//        // 初始化计数
//        this.initCount(this.pageData.count() + 1);
//    }
//
//    /**
//     * 插入记录
//     *
//     * @param record 记录
//     */
//    private void insertRecord(SqlServerRecord record) {
//        DBRecordData recordData = record.getRecordData();
//        SqlServerRecordPrimaryKey primaryKey = this.initPrimaryKey(record);
//        if (primaryKey != null) {
//            this.getItem().insertRecord(recordData, primaryKey);
//            // 处理回显
//            record.copy(this.getItem().selectRecord(primaryKey));
//        } else {
//            this.getItem().insertRecord(recordData);
//        }
//    }
//
//    /**
//     * 更改记录
//     *
//     * @param record 记录
//     */
//    private void updateRecord(SqlServerRecord record) {
//        // 获取主键
//        SqlServerRecordPrimaryKey primaryKey = this.initPrimaryKey(record);
//        // 主键存在，则根据主键更新
//        if (primaryKey != null) {
//            // 记录数据
//            DBRecordData recordData = record.getChangedRecordData();
//            // 如果主键未变更，则移除主键数据
//            if (!record.isColumnChanged(primaryKey.getColumnName())) {
//                recordData.remove(primaryKey.getColumnName());
//            }
//            // 更新行
//            this.getItem().updateRecord(recordData, primaryKey);
//            // 处理回显
//            record.copy(this.getItem().selectRecord(primaryKey));
//        } else {// 主键不存在，则根据所有字段更新
//            // 变更数据
//            DBRecordData changedRecordData = record.getChangedRecordData();
//            // 原始数据
//            DBRecordData originalRecordData = record.getOriginalRecordData();
//            // 更新行
//            this.getItem().updateRecord(changedRecordData, originalRecordData);
//        }
//    }
//
//    /**
//     * 初始化主键
//     *
//     * @param record 记录
//     * @return 主键
//     */
//    private SqlServerRecordPrimaryKey initPrimaryKey(SqlServerRecord record) {
//        SqlServerColumn primaryKeyColumn = this.getItem().getPrimaryKey();
//        // 主键
//        if (primaryKeyColumn != null) {
//            SqlServerRecordPrimaryKey primaryKey = new SqlServerRecordPrimaryKey();
//            primaryKey.init(primaryKeyColumn, record);
//            return primaryKey;
//        }
//        // 序列
//        for (SqlServerColumn column : record.getColumns()) {
//            if (column.isDefaultValueSequence()) {
//                SqlServerRecordPrimaryKey primaryKey = new SqlServerRecordPrimaryKey();
//                primaryKey.init(column, record);
//                return primaryKey;
//            }
//        }
//        return null;
//    }
//
//    /**
//     * 应用变更
//     */
//    @FXML
//    private void apply() {
//        if (this.apply.isEnable()) {
//            try {
//                List<SqlServerRecord> records = this.recordTable.getItems();
//                for (SqlServerRecord record : records) {
//                    if (DBObjectList.isCreated(record)) {
//                        this.insertRecord(record);
//                        record.clearStatus();
//                    } else if (DBObjectList.isChanged(record)) {
//                        this.updateRecord(record);
//                        record.clearStatus();
//                    }
//                }
//                this.apply.disable();
//            } catch (Exception ex) {
//                MessageBox.exception(ex, this.getWindow());
//            }
//        }
//    }
//
//    /**
//     * 丢弃变更
//     */
//    @FXML
//    private void discard() {
//        try {
//            SqlServerRecord discardRecord = null;
//            for (SqlServerRecord record : this.recordTable.getItems()) {
//                if (record.isCreated()) {
//                    discardRecord = record;
//                } else if (record.isChanged()) {
//                    record.discard();
//                }
//            }
//            this.recordTable.removeItem(discardRecord);
//            this.apply.disable();
//            // 初始化计数
//            this.initCount(this.pageData.count() - 1);
//        } catch (Exception ex) {
//            MessageBox.exception(ex, this.getWindow());
//        }
//    }
//
//    /**
//     * 刷新记录
//     */
//    @FXML
//    public void reload() {
//        StageManager.showMask(this.getWindow(), this::doReload);
//    }
//
//    /**
//     * 刷新记录，实际业务
//     */
//    private void doReload() {
//        try {
////            // 检查是否有未保存的数据
////            if (this.apply.isEnable() && !MessageBox.confirm(I18nHelper.unsavedAndContinue(), this.getWindow())) {
////                return;
////            }
//            // 初始化字段
//            this.initColumns(new DBColumns<>(this.getItem().columns()));
//            // 初始化数据
//            this.initDataList(0);
//            // 判断是否缺少主键列
//            this.missPrimaryKey.setVisible(!this.columns.hasPrimaryKey() && !this.columns.isDefaultValueSequence());
//            // 设置过滤激活
//            this.filter.setActive(CollectionUtil.isNotEmpty(this.enabledFilters()));
//            // 禁用组件
//            this.apply.disable();
//        } catch (Exception ex) {
//            MessageBox.exception(ex, this.getWindow());
//        }
//    }
//
//    /**
//     * 过滤记录
//     */
//    @FXML
//    private void filter() {
//        try {
//            PopupAdapter popup = PopupManager.parsePopup(ShellDBRecordFilterPopupController.class);
//            popup.setProp("item", this.getItem());
//            popup.setProp("filterSupplier", (Supplier<DBRecordFilter>) SqlServerRecordFilter::new);
//            popup.setProp("filters", this.filters);
//            popup.showPopup(this.filter);
//            popup.setSubmitHandler(filters -> {
//                this.setFilters((List<SqlServerRecordFilter>) filters);
//                this.reload();
//            });
//        } catch (Exception ex) {
//            ex.printStackTrace();
//        }
//    }
//
//    /**
//     * 下一页
//     */
//    @FXML
//    private void nextPage() {
//        this.initDataListByMask(this.pageData.nextPage());
//    }
//
//    /**
//     * 上一页
//     */
//    @FXML
//    private void prevPage() {
//        this.initDataListByMask(this.pageData.prevPage());
//    }
//
//    /**
//     * 尾页
//     */
//    @FXML
//    private void lastPage() {
//        this.initDataListByMask(this.pageData.lastPage());
//    }
//
//    /**
//     * 首页
//     */
//    @FXML
//    private void firstPage() {
//        this.initDataListByMask(0);
//    }
//
//    /**
//     * 跳页
//     *
//     * @param event 跳页事件
//     */
//    @FXML
//    private void pageJump(PageEvent.PageJumpEvent event) {
//        this.initDataListByMask(event.getPage());
//    }
//
//    /**
//     * 页码设置
//     */
//    @FXML
//    private void pageSetting() {
//        PopupAdapter popup = PopupManager.parsePopup(ShellDBPageSettingPopupController.class);
//        popup.showPopup(this.pageBox.getSettingBtn());
//        int limit = this.setting.getRecordPageLimit();
//        popup.setSubmitHandler(o -> {
//            if (o instanceof Integer l && l != limit) {
//                this.firstPage();
//            }
//        });
//    }
//
//    // /**
//    //  * 删除记录
//    //  */
//    // @EventSubscribe
//    // private void deleteRecord(RecordDeleteEvent event) {
//    //     if (this.recordTable.hasRecord(event.data())) {
//    //         this.doDeleteRecord(event.data());
//    //     }
//    // }
//
//    /**
//     * 删除记录
//     */
//    @FXML
//    private void deleteRecord() {
//        // try {
//        // SqlServerRecord record = this.recordTable.getSelectedItem();
//        //     if (record == null) {
//        //         return;
//        //     }
//        //     if (!MessageBox.confirm(I18nHelper.deleteRecord() + "?", this.getWindow())) {
//        //         return;
//        //     }
//        //     // 如果是新增的数据，直接删除
//        //     boolean success;
//        //     if (record.isCreated()) {
//        //         success = true;
//        //     } else {
//        //         // 获取主键
//        //         SqlServerRecordPrimaryKey primaryKey = this.initPrimaryKey(record);
//        //         // 主键存在，则根据主键删除
//        //         if (primaryKey != null) {
//        //             success = this.getItem().deleteRecord(primaryKey) == 1;
//        //         } else {// 主键不存在，则根据所有字段更新
//        //             // 所有字段数据
//        //             SqlServerRecordData recordData = record.getOriginalRecordData();
//        //             // 删除行
//        //             success = this.getItem().deleteRecord(recordData) == 1;
//        //         }
//        //     }
//        //     // 操作成功
//        //     if (success) {
//        //         this.recordTable.removeItem(record);
//        //     } else {// 操作失败
//        //         MessageBox.warnToast(I18nHelper.operationFail(), this.getWindow());
//        //     }
//        // } catch (Exception ex) {
//        //     MessageBox.exception(ex, this.getWindow());
//        // }
//        List<SqlServerRecord> records = new ArrayList<>(this.recordTable.getSelectedItems());
//        if (!MessageBox.confirm(ShellI18nHelper.confirmDeleteRecord(), this.getWindow())) {
//            return;
//        }
//        StageManager.showMask(this.getWindow(), () -> this.deleteRecords(records));
//    }
//
//    /**
//     * 删除记录
//     *
//     * @param records 记录
//     */
//    private void deleteRecords(List<SqlServerRecord> records) {
//        try {
//            boolean success = false;
//            for (SqlServerRecord record : records) {
//                success = this.deleteRecord(record);
//                if (!success) {
//                    break;
//                }
//            }
//            // 操作成功
//            if (success) {
//                this.recordTable.removeItem(records);
//                // 初始化计数
//                this.initCount(this.pageData.count() - records.size());
//            } else {// 操作失败
//                MessageBox.warnToast(I18nHelper.operationFail(), this.getWindow());
//            }
//        } catch (Exception ex) {
//            MessageBox.exception(ex, this.getWindow());
//        }
//    }
//
//    /**
//     * 删除记录
//     *
//     * @param record 记录
//     * @return 结果
//     */
//    private boolean deleteRecord(SqlServerRecord record) {
//        // 如果是新增的数据，直接删除
//        boolean success;
//        if (record.isCreated()) {
//            success = true;
//        } else {
//            // 获取主键
//            SqlServerRecordPrimaryKey primaryKey = this.initPrimaryKey(record);
//            // 主键存在，则根据主键删除
//            if (primaryKey != null) {
//                success = this.getItem().deleteRecord(primaryKey) == 1;
//            } else {// 主键不存在，则根据所有字段更新
//                // 所有字段数据
//                DBRecordData recordData = record.getOriginalRecordData();
//                // 删除行
//                success = this.getItem().deleteRecord(recordData) == 1;
//            }
//            if (success) {
//                record.destroy();
//            }
//        }
//        return success;
//    }
//
//    @Override
//    public void onTabClosed(Event event) {
//        super.onTabClosed(event);
//        //        this.recordTable.destroy();
//        DBStatusListenerManager.removeListener(this.changeListener);
//    }
//
//    @Override
//    protected void bindListeners() {
//        super.bindListeners();
//        this.missPrimaryKey.disableTheme();
//        this.discard.disableProperty().bind(this.apply.disableProperty());
//        this.apply.disabledProperty().addListener((observable, oldValue, newValue) -> {
//            if (newValue) {
//                NodeGroupUtil.enable(this.root, "action2");
//            } else {
//                NodeGroupUtil.disable(this.root, "action2");
//            }
//        });
//        this.recordTable.getItems().addListener((ListChangeListener<SqlServerRecord>) c -> {
//            if (c.next() && c.wasAdded()) {
//                List<? extends SqlServerRecord> rows = c.getAddedSubList();
//                for (SqlServerRecord row : rows) {
//                    if (DBObjectList.isCreated(row)) {
//                        this.apply.enable();
//                        break;
//                    }
//                }
//            }
//        });
//        this.recordTable.selectedItemChanged((observable, oldValue, newValue) -> {
//            if (newValue != null) {
//                newValue.setEditable(true);
//            }
//            //            this.recordTable.refresh();;
//        });
//        this.recordTable.setCtrlSAction(this::apply);
//        NodeUtil.nodeOnCtrlS(this.root, this::apply);
//    }
//
//    // @Override
//    // public void initialize(URL url, ResourceBundle resourceBundle) {
//    //     try {
//    //         super.initialize(url, resourceBundle);
//    //         // this.missPrimaryKey.managedBindVisible();
//    //         this.missPrimaryKey.disableTheme();
//    //         this.discard.disableProperty().bind(this.apply.disableProperty());
//    //         this.apply.disabledProperty().addListener((observable, oldValue, newValue) -> {
//    //             if (newValue) {
//    //                 NodeGroupUtil.enable(this.root, "action2");
//    //             } else {
//    //                 NodeGroupUtil.disable(this.root, "action2");
//    //             }
//    //         });
//    //         this.recordTable.getItems().addListener((ListChangeListener<SqlServerRecord>) c -> {
//    //             if (c.next() && c.wasAdded()) {
//    //                 List<? extends SqlServerRecord> rows = c.getAddedSubList();
//    //                 for (SqlServerRecord row : rows) {
//    //                     if (DBObjectList.isCreated(row)) {
//    //                         this.apply.enable();
//    //                         break;
//    //                     }
//    //                 }
//    //             }
//    //         });
//    //         this.recordTable.selectedItemChanged((observable, oldValue, newValue) -> {
//    //             if (newValue != null) {
//    //                 newValue.setEditable(true);
//    //             }
//    //             this.recordTable.refresh();
//    //         });
//    //         this.recordTable.setCtrlSAction(this::apply);
//    //         NodeUtil.nodeOnCtrlS(this.root, this::apply);
//    //     } catch (Exception ex) {
//    //         ex.printStackTrace();
//    //     }
//    // }
//
//    /**
//     * 获取过滤条件
//     *
//     * @return 过滤条件
//     */
//    public List<SqlServerRecordFilter> getFilters() {
//        return filters;
//    }
//
//    /**
//     * 设置过滤条件
//     *
//     * @param filters 过滤条件
//     */
//    public void setFilters(List<SqlServerRecordFilter> filters) {
//        this.filters = filters;
//    }
//
//    /**
//     * 导入数据
//     */
//    @FXML
//    private void importData() {
//        ShellSqlServerViewFactory.importData(this.getItem().client(), this.getItem().schema());
//    }
//
//    /**
//     * 导出数据
//     */
//    @FXML
//    private void exportData() {
//        ShellSqlServerViewFactory.exportData(this.getItem().client(), this.getItem().schema(), this.getItem().tableName());
//    }
//
//    //    @Override
//    //    public void destroy() {
//    //        this.recordTable.destroy();
//    //        super.destroy();
//    //    }
//}
//
