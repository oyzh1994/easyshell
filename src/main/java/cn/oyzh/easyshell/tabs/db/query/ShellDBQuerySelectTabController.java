package cn.oyzh.easyshell.tabs.db.query;

import cn.oyzh.common.object.Destroyable;
import cn.oyzh.common.util.TextUtil;
import cn.oyzh.easyshell.db.query.ShellQueryTarget;
import cn.oyzh.easyshell.domain.ShellQuery;
import cn.oyzh.easyshell.fx.db.record.ShellDBRecordColumn;
import cn.oyzh.fx.db.record.DBRecordStatusColumn;
import cn.oyzh.easyshell.fx.db.record.ShellDBRecordTableView;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.listener.DBStatusListener;
import cn.oyzh.fx.db.listener.DBStatusListenerManager;
import cn.oyzh.fx.db.object.DBObjectList;
import cn.oyzh.fx.db.query.DBQueryResult;
import cn.oyzh.fx.db.record.DBRecord;
import cn.oyzh.fx.db.util.DBUtil;
import cn.oyzh.fx.plus.gui.tabs.RichTabController;
import cn.oyzh.fx.plus.controls.box.FXVBox;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import cn.oyzh.fx.plus.controls.tab.FXTabPane;
import cn.oyzh.fx.plus.controls.table.FXTableColumn;
import cn.oyzh.fx.plus.controls.text.FXText;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.node.NodeGroupUtil;
import cn.oyzh.fx.plus.node.NodeUtil;
import cn.oyzh.fx.plus.window.StageManager;
import cn.oyzh.i18n.I18nHelper;
import javafx.beans.value.ObservableValue;
import javafx.collections.ListChangeListener;
import javafx.event.Event;
import javafx.fxml.FXML;

import java.util.ArrayList;
import java.util.List;

/**
 * 统一数据库查询结果标签页控制器，负责查询结果的展示与记录的增删改操作。
 * <p>
 * 各数据库共用此控制器，记录的增删改与导出由
 * {@link ShellQueryTarget} 委托。
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class ShellDBQuerySelectTabController extends RichTabController {

    /**
     * 根节点
     */
    @FXML
    private FXVBox root;

    /**
     * sql组件
     */
    @FXML
    private FXText sql;

    /**
     * 耗时组件
     */
    @FXML
    private FXText used;

    /**
     * 计数组件
     */
    @FXML
    private FXText count;

    /**
     * 数据表单组件
     */
    @FXML
    private ShellDBRecordTableView<DBRecord> recordTable;

    /**
     * 查询页目标
     */
    private ShellQueryTarget target;

    /**
     * 执行结果
     */
    private DBQueryResult result;

    /**
     * 新增
     */
    @FXML
    private SVGGlyph add;

    /**
     * 删除
     */
    @FXML
    private SVGGlyph delete;

    /**
     * 应用
     */
    @FXML
    private SVGGlyph apply;

    /**
     * 抛弃
     */
    @FXML
    private SVGGlyph discard;

    /**
     * 导出
     */
    @FXML
    private SVGGlyph export;

    /**
     * 记录变更监听器
     */
    private DBStatusListener changeListener;

    /**
     * 字段列表
     */
    private List<? extends DBColumn> columns;

    /**
     * 执行初始化
     *
     * @param result 执行结果
     * @param target 查询页目标
     */
    public void init(DBQueryResult result, ShellQueryTarget target) {
        this.result = result;
        this.target = target;
        // 不支持的方言隐藏结果导出入口，避免点击静默无响应（通用 JDBC 已提供导出适配器）
        if (!target.exportable()) {
            this.export.setVisible(false);
            this.export.setManaged(false);
        }
        if (result.isUpdatable()) {
            if (this.changeListener == null) {
                this.changeListener = new DBStatusListener(target.scope(result) + ":" + result.tableName()) {
                    @Override
                    public void changed(ObservableValue<?> observable, Object oldValue, Object newValue) {
                        apply.enable();
                    }
                };
            }
            // 部分按钮显示处理
            if (result.isFullColumn()) {
                this.add.display();
            }
            this.apply.display();
            this.delete.display();
            this.discard.display();
        }
        this.initDataList();
    }

    /**
     * 初始化数据列表
     */
    private void initDataList() {
        try {
            // 初始化字段
            this.initColumns(this.result.columnList());
            // 初始化数据
            this.initRecords(this.result.getRecords());
            // 初始化sql信息
            this.sql.text(TextUtil.toSingleLine(this.result.getContent()));
            this.used.text(ShellI18nHelper.queryTime(this.result.getUsedMs()));
            // 初始化计数
            this.initCount(this.result.getCount());
        } catch (Exception ex) {
            MessageBox.exception(ex, this.getWindow());
        }
    }

    /**
     * 初始化计数
     *
     * @param count 计数
     */
    private void initCount(int count) {
        this.count.text(ShellI18nHelper.queryTotal(count));
    }

    /**
     * 初始化列
     *
     * @param columns 列数据
     */
    private void initColumns(List<? extends DBColumn> columns) {
        // 设置字段列表
        this.columns = columns;
        // 数据列集合
        List<FXTableColumn<DBRecord, Object>> columnList = new ArrayList<>();
        DBRecordStatusColumn statusColumn = new DBRecordStatusColumn();
        columnList.add(statusColumn);
        for (DBColumn column : columns) {
            ShellDBRecordColumn<DBRecord> tableColumn = new ShellDBRecordColumn<>(column);
            tableColumn.setPrefWidth(DBUtil.suitableColumnWidth(column));
            columnList.add(tableColumn);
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
        DBRecord record = this.target.createRecord(this.columns);
        if (record == null) {
            return;
        }
        record.setCreated(true);
        for (DBColumn column : this.columns) {
            Object val = null;
            if (column.supportDefaultValue()) {
                val = column.getDefaultValue();
            }
            record.putValue(column, val);
        }
        this.recordTable.addItem(record);
        this.recordTable.selectLast();
        // 初始化计数
        this.initCount(this.recordTable.getItemSize());
    }

    /**
     * 插入记录
     *
     * @param record 记录
     */
    private void insertRecord(DBRecord record) {
        this.target.insertRecord(record, this.result);
    }

    /**
     * 更改记录
     *
     * @param record 记录
     */
    private void updateRecord(DBRecord record) {
        this.target.updateRecord(record, this.result);
    }

    /**
     * 应用变更
     */
    @FXML
    private void apply() {
        if (this.apply.isEnable()) {
            try {
                List<DBRecord> records = this.recordTable.getItems();
                for (DBRecord record : records) {
                    if (DBObjectList.isCreated(record)) {
                        this.insertRecord(record);
                        record.clearStatus();
                    } else if (DBObjectList.isChanged(record)) {
                        this.updateRecord(record);
                        record.clearStatus();
                    }
                }
                this.apply.disable();
            } catch (Exception ex) {
                MessageBox.exception(ex, this.getWindow());
            }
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
            // 初始化计数
            this.initCount(this.recordTable.getItemSize());
        } catch (Exception ex) {
            MessageBox.exception(ex, this.getWindow());
        }
    }

    /**
     * 刷新记录
     */
    @FXML
    private void reload() {
        try {
            // 检查是否有未保存的数据
            if (this.apply.isEnable() && !MessageBox.confirm(I18nHelper.unsavedAndContinue(), this.getWindow())) {
                return;
            }
            // 执行查询
            this.result = this.target.executeSingleSql(this.result.getContent());
            // 初始化数据
            this.initDataList();
            // 禁用组件
            this.apply.disable();
        } catch (Exception ex) {
            MessageBox.exception(ex, this.getWindow());
        }
    }

    /**
     * 导出记录
     */
    @FXML
    private void exportRecord() {
        try {
            FXTabPane tabPane = (FXTabPane) this.getTabPane();
            ShellQuery query = tabPane.getProp("query");
            if (query.getName() == null) {
                query.setName(I18nHelper.unnamedQuery());
            }
            this.target.exportData(this.result, query.getName());
        } catch (Exception ex) {
            MessageBox.exception(ex, this.getWindow());
        }
    }

    /**
     * 删除记录
     */
    @FXML
    private void deleteRecord() {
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
            // 操作成功
            if (success) {
                this.recordTable.removeItem(records);
                // 初始化计数
                this.initCount(this.recordTable.getItemSize());
            } else {// 操作失败
                MessageBox.warnToast(I18nHelper.operationFail(), this.getWindow());
            }
        } catch (Exception ex) {
            MessageBox.exception(ex, this.getWindow());
        }
    }

    /**
     * 删除表记录
     *
     * @param record 表记录
     * @return 结果
     */
    private boolean deleteRecord(DBRecord record) {
        // 如果是新增的数据，直接删除
        boolean success;
        if (record.isCreated()) {
            success = true;
        } else {
            success = this.target.deleteRecord(record, this.result);
        }
        if (success && record instanceof Destroyable destroyable) {
            destroyable.destroy();
        }
        return success;
    }

    @Override
    public void onTabClosed(Event event) {
        super.onTabClosed(event);
        DBStatusListenerManager.removeListener(this.changeListener);
    }

    @Override
    protected void bindListeners() {
        super.bindListeners();
        this.recordTable.selectedItemChanged((observable, oldValue, newValue) -> {
            if (newValue != null) {
                newValue.setEditable(true);
            }
        });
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
                List<? extends DBRecord> rows = c.getAddedSubList();
                for (DBRecord row : rows) {
                    if (DBObjectList.isCreated(row)) {
                        this.apply.enable();
                        break;
                    }
                }
            }
        });
        this.recordTable.setCtrlSAction(this::apply);
        NodeUtil.nodeOnCtrlS(this.root, this::apply);
    }
}
