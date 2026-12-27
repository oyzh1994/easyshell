package cn.oyzh.easyshell.tabs.mongo.query;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.util.TextUtil;
import cn.oyzh.easyshell.data.mongo.dto.ShellMongoDataExportCollection;
import cn.oyzh.easyshell.domain.ShellQuery;
import cn.oyzh.easyshell.fx.mongo.ShellMongoRecordColumn;
import cn.oyzh.easyshell.fx.mongo.ShellMongoRecordTableView;
import cn.oyzh.easyshell.mongo.column.MongoColumn;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.easyshell.mongo.record.MongoRecord;
import cn.oyzh.easyshell.query.mongo.ShellMongoExecuteResult;
import cn.oyzh.easyshell.trees.mongo.database.ShellMongoDatabaseTreeItem;
import cn.oyzh.easyshell.util.mongo.ShellMongoRecordUtil;
import cn.oyzh.easyshell.util.mongo.ShellMongoViewFactory;
import cn.oyzh.fx.db.object.DBObjectList;
import cn.oyzh.fx.db.listener.DBStatusListener;
import cn.oyzh.fx.db.listener.DBStatusListenerManager;
import cn.oyzh.fx.db.ui.DBStatusColumn;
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
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.i18n.I18nHelper;
import javafx.beans.value.ObservableValue;
import javafx.collections.ListChangeListener;
import javafx.event.Event;
import javafx.fxml.FXML;
import org.bson.BsonValue;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * MongoDB 查询结果标签页控制器
 *
 * @author oyzh
 * @since 2026-06-29
 */
public class ShellMongoQuerySelectTabController extends RichTabController {

    /**
     * 根节点
     */
    @FXML
    private FXVBox root;

    /**
     * 脚本组件
     */
    @FXML
    private FXText script;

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
    private ShellMongoRecordTableView recordTable;

    /**
     * 数据库树节点
     */
    private ShellMongoDatabaseTreeItem dbItem;

    /**
     * 执行结果
     */
    private ShellMongoExecuteResult result;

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
     * 记录变更监听器
     */
    private DBStatusListener changeListener;

    /**
     * 字段列表
     */
    private DBColumns<MongoColumn> columns;

    /**
     * 执行初始化
     *
     * @param result 执行结果
     * @param dbItem mongodb树表节点
     */
    public void init(ShellMongoExecuteResult result, ShellMongoDatabaseTreeItem dbItem) {
        this.result = result;
        this.dbItem = dbItem;
        dbItem.parentProperty().addListener((observable, oldValue, newValue) -> {
            if (newValue == null) {
                this.closeTab();
            }
        });
        this.reload();
        if (result.isUpdatable()) {
            if (this.changeListener == null) {
                this.changeListener = new DBStatusListener(this.result.dbName() + ":" + this.result.tableName()) {
                    @Override
                    public void changed(ObservableValue<?> observable, Object oldValue, Object newValue) {
                        apply.enable();
                    }
                };
            }
            this.add.display();
            this.apply.display();
            this.delete.display();
            this.discard.display();
        }
    }

    /**
     * 初始化数据列表
     */
    private void initDataList() {
        if (this.result == null || this.result.getRecords() == null) {
            return;
        }
        try {
            List<MongoRecord> records = this.result.getRecords();
            // 更新字段
            this.updateColumns(records);
            // 初始化数据
            this.initRecords(records);
            // 纠正记录
            this.correctRecords();
            // 初始化脚本信息
            this.script.text(TextUtil.toSingleLine(this.result.getContent()));
            this.used.text(ShellI18nHelper.queryTime(this.result.getUsedMs()));
            // 初始化计数
            this.initCount(this.result.getCount());
        } catch (Exception ex) {
            MessageBox.exception(ex, this.getWindow());
        }
    }

    /**
     * 初始化数据列表，带遮罩板
     */
    private void initDataListByMask() {
        StageManager.showMask(this.getWindow(), this::initDataList);
    }

    /**
     * 更新字段
     *
     * @param records 记录列表
     */
    private void updateColumns(List<MongoRecord> records) {
        boolean changed = false;
        DBColumns<MongoColumn> columnList = this.columns;
        if (columnList == null) {
            columnList = new DBColumns<>();
            changed = true;
        }

        Set<String> colNames = new HashSet<>();
        for (MongoRecord record : records) {
            DBColumns<MongoColumn> mongoColumns = record.getColumns();
            for (MongoColumn mongoColumn : mongoColumns) {
                MongoColumn column = columnList.column(mongoColumn.getName());
                if (column == null) {
                    column = new MongoColumn();
                    column.copy(mongoColumn);
                    columnList.add(column);
                    changed = true;
                }
                colNames.add(mongoColumn.getName());
            }
        }

        List<MongoColumn> delList = new ArrayList<>();
        for (MongoColumn column : columnList) {
            if (!colNames.contains(column.getName())) {
                delList.add(column);
                changed = true;
            }
        }

        columnList.removeAll(delList);

        if (changed) {
            this.initColumns(columnList);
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
    private void initColumns(DBColumns<MongoColumn> columns) {
        // 设置字段列表
        this.columns = columns;
        if (this.columns == null) {
            this.recordTable.clearColumn();
            return;
        }
        // 数据列集合
        List<FXTableColumn<MongoRecord, Object>> columnList = new ArrayList<>();
        DBStatusColumn<MongoRecord> statusColumn = new DBStatusColumn<>();
        columnList.add(statusColumn);
        for (MongoColumn column : columns) {
            ShellMongoRecordColumn tableColumn = new ShellMongoRecordColumn(column);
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
    private void initRecords(List<MongoRecord> records) {
        this.recordTable.setItem(records);
    }

    /**
     * 纠正记录
     *
     */
    private void correctRecords() {
        List<MongoRecord> records = this.recordTable.getItems();
        for (MongoRecord record : records) {
            record.correctColumns(this.columns);
        }
    }

    /**
     * 添加记录
     */
    @FXML
    private void addRecord() {
        try {
            MongoRecord lastItem = (MongoRecord) this.recordTable.lastItem();
            if (lastItem != null) {
//                this.addDocument();
//            } else {
                DBColumns<MongoColumn> columns = ShellMongoRecordUtil.copyColumns(this.columns);
                MongoRecord record = new MongoRecord(columns);
                record.setCreated(true);
                for (MongoColumn column : columns) {
                    record.putValue(column, column.getDefaultValue());
                }
                this.recordTable.addItem(record);
                this.recordTable.selectLast();
                // 初始化计数
                this.initCount(this.recordTable.getItemSize());
            }
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            MessageBox.exception(ex, this.getWindow());
        }
    }

//    /**
//     * 添加文档
//     */
//    @FXML
//    private void addDocument() {
//    }

    /**
     * 插入记录
     *
     * @param record 记录
     */
    private void insertRecord(MongoRecord record) {
        BsonValue _id = this.dbItem.insertCollectionRecord(record);
        record.set_id(_id);
    }

    /**
     * 更改记录
     *
     * @param record 记录
     */
    private void updateRecord(MongoRecord record) {
        // 更新行
        long result = this.dbItem.updateCollectionRecord(record);
        // 更新字段
        if (result == 1) {
            // 更新字段
            this.updateColumns(this.recordTable.getItems());
            // 纠正记录
            this.correctRecords();
        } else {// 操作失败
            MessageBox.warn(I18nHelper.updateDocumentFail(), this.getWindow());
        }
    }

    /**
     * 应用变更
     */
    @FXML
    private void apply() {
        if (this.apply.isEnable()) {
            try {
                List<MongoRecord> records = this.recordTable.getItems();
                for (MongoRecord record : records) {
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
            MongoRecord discardRecord = null;
            for (MongoRecord record : this.recordTable.getItems()) {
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
    public void reload() {
        StageManager.showMask(this.getWindow(), this::doReload);
    }

    /**
     * 刷新记录，实际业务
     */
    private void doReload() {
        try {
//            // 检查是否有未保存的数据
//            if (this.apply.isEnable() && !MessageBox.confirm(I18nHelper.unsavedAndContinue(), this.getWindow())) {
//                return;
//            }
            // 执行查询
            this.result = this.dbItem.executeSingleScript(this.result.getContent());
            // 初始化数据
            this.initDataListByMask();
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
            ShellMongoDataExportCollection exportTable = new ShellMongoDataExportCollection();
            exportTable.setSelected(true);
            exportTable.setName(query.getName());
            exportTable.columns(this.result.columnList());
            exportTable.setRecords(this.result.getRecords());
            ShellMongoViewFactory.exportData(this.dbItem.client(), this.result.dbName(), null, 1, exportTable);
        } catch (Exception ex) {
            MessageBox.exception(ex, this.getWindow());
        }
    }

    /**
     * 删除记录
     */
    @FXML
    private void deleteRecord() {
        if (!MessageBox.confirm(ShellI18nHelper.confirmDeleteDocument(), this.getWindow())) {
            return;
        }
        List<MongoRecord> records = new ArrayList<>(this.recordTable.getSelectedItems());
        StageManager.showMask(this.getWindow(), () -> this.deleteRecords(records));
    }

    /**
     * 删除记录
     *
     * @param records 记录
     */
    private void deleteRecords(List<MongoRecord> records) {
        try {
            boolean success = false;
            for (MongoRecord record : records) {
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
     * 删除记录
     *
     * @param record 记录
     * @return 结果
     */
    private boolean deleteRecord(MongoRecord record) {
        boolean success;
        // 如果是新增的数据，直接删除
        if (record.isCreated()) {
            success = true;
        } else {
            success = this.dbItem.deleteCollectionRecord(record) == 1;
        }
        // 操作成功
        if (success) {
            this.recordTable.removeItem(record);
        } else {// 操作失败
            MessageBox.warnToast(I18nHelper.operationFail(), this.getWindow());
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
        this.discard.disableProperty().bind(this.apply.disableProperty());
        this.apply.disabledProperty().addListener((observable, oldValue, newValue) -> {
            if (newValue) {
                NodeGroupUtil.enable(this.root, "action2");
            } else {
                NodeGroupUtil.disable(this.root, "action2");
            }
        });
        this.recordTable.getItems().addListener((ListChangeListener<MongoRecord>) c -> {
            if (c.next() && c.wasAdded()) {
                List<? extends MongoRecord> rows = c.getAddedSubList();
                for (MongoRecord row : rows) {
                    if (DBObjectList.isCreated(row)) {
                        this.apply.enable();
                        break;
                    }
                }
            }
        });
        this.recordTable.selectedItemChanged((observable, oldValue, newValue) -> {
            if (newValue != null) {
                newValue.setEditable(true);
            }
            //            this.recordTable.refresh();;
        });
        this.recordTable.setCtrlSAction(this::apply);
        NodeUtil.nodeOnCtrlS(this.root, this::apply);
    }
}
