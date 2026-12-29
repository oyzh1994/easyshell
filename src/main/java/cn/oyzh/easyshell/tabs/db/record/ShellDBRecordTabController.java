package cn.oyzh.easyshell.tabs.db.record;

import cn.oyzh.common.dto.Paging;
import cn.oyzh.common.object.Destroyable;
import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.easyshell.db.record.ShellRecordTarget;
import cn.oyzh.easyshell.db.record.ShellRecordUtil;
import cn.oyzh.easyshell.domain.ShellSetting;
import cn.oyzh.easyshell.fx.db.record.ShellDBRecordColumn;
import cn.oyzh.easyshell.fx.db.record.ShellDBRecordTableView;
import cn.oyzh.easyshell.popups.db.ShellDBPageSettingPopupController;
import cn.oyzh.easyshell.store.ShellSettingStore;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.listener.DBStatusListener;
import cn.oyzh.fx.db.listener.DBStatusListenerManager;
import cn.oyzh.fx.db.object.DBObjectList;
import cn.oyzh.fx.db.record.DBRecord;
import cn.oyzh.fx.db.record.DBRecordData;
import cn.oyzh.fx.db.record.DBRecordFilter;
import cn.oyzh.fx.db.record.DBRecordStatusColumn;
import cn.oyzh.fx.plus.controls.box.FXHBox;
import cn.oyzh.fx.plus.controls.box.FXVBox;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import cn.oyzh.fx.plus.controls.table.FXTableColumn;
import cn.oyzh.fx.plus.gui.page.PageBox;
import cn.oyzh.fx.plus.gui.page.PageEvent;
import cn.oyzh.fx.plus.gui.tabs.RichTabController;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.node.NodeGroupUtil;
import cn.oyzh.fx.plus.node.NodeUtil;
import cn.oyzh.fx.plus.util.FXUtil;
import cn.oyzh.fx.plus.window.PopupAdapter;
import cn.oyzh.fx.plus.window.PopupManager;
import cn.oyzh.fx.plus.window.StageManager;
import cn.oyzh.i18n.I18nHelper;
import javafx.beans.value.ObservableValue;
import javafx.collections.ListChangeListener;
import javafx.event.Event;
import javafx.fxml.FXML;

import java.util.ArrayList;
import java.util.List;

/**
 * 统一数据库记录标签页控制器。
 * <p>
 * 表记录和视图记录共用此控制器，可编辑性、主键、列来源及增删改查由
 * {@link ShellRecordTarget} 委托。Mongo 文档页不复用本控制器。
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class ShellDBRecordTabController extends RichTabController {

    /**
     * 根节点
     */
    @FXML
    private FXVBox root;

    /**
     * 新增/删除按钮容器
     */
    @FXML
    private FXHBox editButtons;

    /**
     * 导入/导出按钮容器
     */
    @FXML
    private FXHBox importExportBox;

    /**
     * 导入按钮，仅表记录可用
     */
    @FXML
    private SVGGlyph importBtn;

    /**
     * 记录过滤按钮
     */
    @FXML
    private SVGGlyph filter;

    /**
     * 缺少主键警告
     */
    @FXML
    private SVGGlyph missPrimaryKey;

    /**
     * 应用按钮
     */
    @FXML
    private SVGGlyph apply;

    /**
     * 抛弃按钮
     */
    @FXML
    private SVGGlyph discard;

    /**
     * 数据分页组件
     */
    @FXML
    private PageBox<DBRecord> pageBox;

    /**
     * 数据表格
     */
    @FXML
    private ShellDBRecordTableView<DBRecord> recordTable;

    /**
     * 记录页目标
     */
    private ShellRecordTarget target;

    /**
     * 分页数据
     */
    private Paging<DBRecord> pageData;

    /**
     * 过滤条件
     */
    private List<DBRecordFilter> filters;

    /**
     * 字段集合
     */
    private List<? extends DBColumn> columns;

    /**
     * 记录变更监听器
     */
    private DBStatusListener changeListener;

    /**
     * 设置
     */
    private final ShellSetting setting = ShellSettingStore.SETTING;

    /**
     * 初始化
     *
     * @param target 记录页目标
     */
    public void init(ShellRecordTarget target) {
        this.target = target;
        boolean editable = target != null && target.editable();
        this.editButtons.setVisible(editable);
        this.editButtons.setManaged(editable);
        boolean view = target != null && target.view();
        // 不支持的方言直接隐藏导入/导出入口，避免点击后抛 unsupported data provider（通用 JDBC 已提供适配器）
        boolean importExport = target != null && target.importExport();
        this.importExportBox.setVisible(importExport);
        this.importExportBox.setManaged(importExport);
        // 导入仅表支持，视图仅导出
        this.importBtn.setVisible(!view);
        this.importBtn.setManaged(!view);
        this.apply.setVisible(editable);
        this.apply.setManaged(editable);
        this.discard.setVisible(editable);
        this.discard.setManaged(editable);
        this.reload();
        this.initChangeListener(target);
    }

    /**
     * 注册记录变更监听器：单元格变更后启用「应用」按钮，Ctrl+S 也走同一启用判断。
     *
     * @param target 记录页目标
     */
    private void initChangeListener(ShellRecordTarget target) {
        if (target != null && target.editable() && this.changeListener == null) {
            // 键值必须和记录属性（XxxRecordProperty#setChanged）查询的键一致：
            // 那里用的是「库/模式名:表名」，多拼 :table/:view 后缀就查不到监听器，
            // 单元格改完 apply 一直是禁用状态（Ctrl+S 也被 apply 的启用判断挡住）。
            String key = target.scope() + ":" + target.objectName();
            this.changeListener = new DBStatusListener(key) {
                @Override
                public void changed(ObservableValue<?> observable, Object oldValue, Object newValue) {
                    ShellDBRecordTabController.this.apply.enable();
                }
            };
        }
    }

    /**
     * 获取记录页目标
     *
     * @return 目标
     */
    public ShellRecordTarget getTarget() {
        return this.target;
    }

    /**
     * 对象重命名后原地刷新记录页。
     *
     * @param newName 新对象名称
     */
    public void reloadRenamed(String newName) {
        if (this.target == null) {
            return;
        }
        this.target.updateObjectName(newName);
        // 变更监听键包含表名，重命名后需要按新名称重新绑定
        DBStatusListenerManager.removeListener(this.changeListener);
        this.changeListener = null;
        this.initChangeListener(this.target);
        if (this.getTab() != null) {
            this.getTab().flushTitle();
        }
        this.reload();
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
        if (this.target == null) {
            return;
        }
        try {
            this.columns = this.target.columns();
            this.initColumns(this.columns);
            this.initDataList(0);
            // 只读目标（如 SQLite 视图）不能更新/删除记录，缺少主键警告对其无意义，避免误报。
            this.missPrimaryKey.setVisible(ShellRecordUtil.shouldWarnMissingPrimaryKey(this.target.editable(), this.columns));
            this.filter.setActive(CollectionUtil.isNotEmpty(this.enabledFilters()));
            this.apply.disable();
        } catch (Exception ex) {
            MessageBox.exception(ex, this.getWindow());
        }
    }

    /**
     * 初始化数据列表
     *
     * @param pageNo 页码
     */
    private void initDataList(long pageNo) {
        this.pageData = this.target.selectPage(pageNo, this.setting.getRecordPageLimit(), this.enabledFilters());
        this.pageBox.setPaging(this.pageData);
        this.initRecords(this.pageData == null ? null : this.pageData.dataList());
    }

    /**
     * 初始化数据列表，带遮罩板
     *
     * @param pageNo 页码
     */
    private void initDataListByMask(long pageNo) {
        StageManager.showMask(this.getWindow(), () -> this.initDataList(pageNo));
    }

    /**
     * 获取已启用的过滤条件
     *
     * @return 过滤条件
     */
    private List<DBRecordFilter> enabledFilters() {
        if (CollectionUtil.isNotEmpty(this.filters)) {
            return this.filters.stream().filter(DBRecordFilter::isEnabled).toList();
        }
        return null;
    }

    /**
     * 初始化计数
     *
     * @param count 计数
     */
    private void initCount(long count) {
        this.pageData = new Paging<>(this.recordTable.itemList(), this.pageData.limit(), count);
        this.pageBox.setPaging(this.pageData);
    }

    /**
     * 初始化列
     *
     * @param columns 字段集合
     */
    private void initColumns(List<? extends DBColumn> columns) {
        List<FXTableColumn<DBRecord, Object>> columnList = new ArrayList<>();
        columnList.add(new DBRecordStatusColumn());
        if (CollectionUtil.isNotEmpty(columns)) {
            for (DBColumn column : columns) {
                columnList.add(new ShellDBRecordColumn<>(column));
            }
        }
        this.recordTable.setColumn(columnList);
    }

    /**
     * 初始化记录
     *
     * @param records 数据
     */
    private void initRecords(List<? extends DBRecord> records) {
        this.recordTable.setItem(records);
    }

    /**
     * 添加记录
     */
    @FXML
    private void addRecord() {
        if (this.target == null || !this.target.editable()) {
            return;
        }
        DBRecord record = this.target.newRecord();
        if (record == null) {
            return;
        }
        record.setCreated(true);
        if (CollectionUtil.isNotEmpty(this.columns)) {
            for (DBColumn column : this.columns) {
                Object value = column.supportDefaultValue()
                        ? ShellRecordUtil.normalizeNewRecordDefault(
                        column.getDefaultValue(), this.target.getDialect()) : null;
                record.putValue(column, value);
            }
        }
        this.recordTable.addItem(record);
        this.recordTable.clearSelection();
        this.recordTable.selectLast();
        this.initCount(this.pageData.count() + 1);
    }

    /**
     * 应用变更
     */
    @FXML
    private void apply() {
        if (!this.apply.isEnable()) {
            return;
        }
        Runnable func = () -> FXUtil.runWait(() -> {
            try {
                this.doApply();
                this.apply.disable();
            } catch (Exception ex) {
                MessageBox.exception(ex, this.getWindow());
            }
        });
        StageManager.showMask(this.getWindow(), func);
    }

    /**
     * 执行应用
     *
     * @throws Exception 异常
     */
    private void doApply() throws Exception {
        List<DBRecord> created = new ArrayList<>();
        List<DBRecord> changed = new ArrayList<>();
        for (DBRecord record : new ArrayList<>(this.recordTable.getItems())) {
            if (DBObjectList.isCreated(record)) {
                created.add(record);
            } else if (DBObjectList.isChanged(record)) {
                changed.add(record);
            }
        }
        // 自引用外键表批量新增时，子行可能排在父行前面；
        // 先按可插入顺序落库，避免合法的同批父子记录被外键约束拒绝。
        this.insertCreatedRecords(created);
        for (DBRecord record : changed) {
            this.updateRecord(record);
            record.clearStatus();
        }
    }

    /**
     * 批量插入新增记录，外键冲突的行延后到后续轮次重试。
     *
     * @param records 新增记录
     */
    private void insertCreatedRecords(List<DBRecord> records) throws Exception {
        List<DBRecord> pending = new ArrayList<>(records);
        while (!pending.isEmpty()) {
            List<DBRecord> deferred = new ArrayList<>();
            Exception passError = null;
            int inserted = 0;
            for (DBRecord record : pending) {
                try {
                    this.insertRecord(record);
                    record.clearStatus();
                    inserted++;
                } catch (Exception ex) {
                    if (pending.size() > 1 && ShellRecordUtil.isForeignKeyViolation(ex)) {
                        deferred.add(record);
                        if (passError == null) {
                            passError = ex;
                        }
                    } else {
                        throw ex;
                    }
                }
            }
            if (deferred.isEmpty()) {
                return;
            }
            if (inserted == 0) {
                throw passError;
            }
            pending = deferred;
        }
    }

    /**
     * 插入记录
     *
     * @param record 记录
     */
    private void insertRecord(DBRecord record) {
        DBColumn primaryKeyColumn = this.target.primaryKey();
        Object key = primaryKeyColumn == null ? null : this.target.createKey(primaryKeyColumn, record);
        this.target.insert(record.getRecordData(), key);
        if (key != null) {
            ShellRecordUtil.copyValues(record, this.target.select(key));
        }
    }

    /**
     * 更新记录
     *
     * @param record 记录
     */
    private void updateRecord(DBRecord record) {
        DBColumn primaryKeyColumn = this.target.primaryKey();
        Object key = primaryKeyColumn == null ? null : this.target.createKey(primaryKeyColumn, record);
        if (key != null) {
            DBRecordData data = record.getChangedRecordData();
            if (primaryKeyColumn != null && !record.isColumnChanged(primaryKeyColumn.getName())) {
                data.remove(primaryKeyColumn.getName());
            }
            this.target.update(data, key);
            ShellRecordUtil.copyValues(record, this.target.select(key));
        } else {
            this.target.updateByOriginal(record.getChangedRecordData(), record.getOriginalRecordData());
        }
    }

    /**
     * 丢弃变更
     */
    @FXML
    private void discard() {
        try {
            DBRecord discardRecord = null;
            for (DBRecord record : this.recordTable.getItems()) {
                if (record.isCreated()) {
                    discardRecord = record;
                } else if (record.isChanged()) {
                    record.discard();
                }
            }
            this.recordTable.removeItem(discardRecord);
            this.apply.disable();
            this.initCount(this.pageData.count() - 1);
        } catch (Exception ex) {
            MessageBox.exception(ex, this.getWindow());
        }
    }

    /**
     * 过滤记录
     */
    @FXML
    private void filter() {
        if (this.target == null) {
            return;
        }
        this.target.openFilter(this.filter, this.filters, filters -> {
            this.setFilters(filters);
            this.reload();
        });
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
     * @param event 分页跳转事件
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
        PopupAdapter popup = PopupManager.parsePopup(ShellDBPageSettingPopupController.class);
        popup.showPopup(this.pageBox.getSettingBtn());
        int limit = this.setting.getRecordPageLimit();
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
        if (this.target == null || !this.target.editable()) {
            return;
        }
        List<DBRecord> records = new ArrayList<>(this.recordTable.getSelectedItems());
        if (!MessageBox.confirm(ShellI18nHelper.confirmDeleteRecord(), this.getWindow())) {
            return;
        }
        StageManager.showMask(this.getWindow(), () -> this.deleteRecords(records));
    }

    /**
     * 删除记录
     *
     * @param records 记录
     */
    private void deleteRecords(List<DBRecord> records) {
        try {
            boolean success = false;
            for (DBRecord record : records) {
                success = this.deleteRecord(record);
                if (!success) {
                    break;
                }
            }
            if (success) {
                this.recordTable.removeItem(records);
                this.initCount(this.pageData.count() - records.size());
            } else {
                MessageBox.warnToast(I18nHelper.operationFail(), this.getWindow());
            }
        } catch (Exception ex) {
            MessageBox.exception(ex, this.getWindow());
        }
    }

    /**
     * 删除记录
     *
     * @param record 记录
     * @return 结果
     */
    private boolean deleteRecord(DBRecord record) {
        if (record.isCreated()) {
            return true;
        }
        DBColumn primaryKeyColumn = this.target.primaryKey();
        Object key = primaryKeyColumn == null ? null : this.target.createKey(primaryKeyColumn, record);
        boolean success = this.target.delete(record.getOriginalRecordData(), key) == 1;
        if (success && record instanceof Destroyable destroyable) {
            destroyable.destroy();
        }
        return success;
    }

    /**
     * 导入数据
     */
    @FXML
    private void importData() {
        if (this.target != null) {
            this.target.importData();
        }
    }

    /**
     * 导出数据
     */
    @FXML
    private void exportData() {
        if (this.target != null) {
            this.target.exportData();
        }
    }

    /**
     * 设置过滤条件
     *
     * @param filters 过滤条件
     */
    public void setFilters(List<DBRecordFilter> filters) {
        this.filters = filters;
    }

    /**
     * 获取过滤条件
     *
     * @return 过滤条件
     */
    public List<DBRecordFilter> getFilters() {
        return this.filters;
    }

    @Override
    public void onTabClosed(Event event) {
        super.onTabClosed(event);
        DBStatusListenerManager.removeListener(this.changeListener);
    }

    @Override
    protected void bindListeners() {
        super.bindListeners();
        this.missPrimaryKey.disableTheme();
        this.discard.disableProperty().bind(this.apply.disableProperty());
        this.apply.disabledProperty().addListener((observable, oldValue, newValue) -> {
            if (newValue) {
                NodeGroupUtil.enable(this.root, "action2");
            } else {
                NodeGroupUtil.disable(this.root, "action2");
            }
        });
        this.recordTable.getItems().addListener((ListChangeListener<DBRecord>) c -> {
            if (c.next() && c.wasAdded()) {
                for (DBRecord row : c.getAddedSubList()) {
                    if (DBObjectList.isCreated(row)) {
                        this.apply.enable();
                        break;
                    }
                }
            }
        });
        this.recordTable.selectedItemChanged((observable, oldValue, newValue) -> {
            if (newValue != null && this.target != null && this.target.editable()) {
                newValue.setEditable(true);
            }
        });
        this.recordTable.setCtrlSAction(this::apply);
        NodeUtil.nodeOnCtrlS(this.root, this::apply);
    }
}
