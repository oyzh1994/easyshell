package cn.oyzh.easyshell.tabs.db.table;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db.ShellDBInvalidUtil;
import cn.oyzh.easyshell.db.ShellDBModelUtil;
import cn.oyzh.easyshell.db.table.ShellDBTableDesignData;
import cn.oyzh.easyshell.db.table.ShellTableTarget;
import cn.oyzh.easyshell.db.base.ShellDBTriggerBase;
import cn.oyzh.easyshell.db.trigger.ShellTriggerHelper;
import cn.oyzh.easyshell.fx.db.ShellDBEditor;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.db.check.DBCheck;
import cn.oyzh.fx.db.check.DBChecks;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.column.DBColumns;
import cn.oyzh.fx.db.foreignKey.DBForeignKey;
import cn.oyzh.fx.db.foreignKey.DBForeignKeys;
import cn.oyzh.fx.db.index.DBIndex;
import cn.oyzh.fx.db.index.DBIndexs;
import cn.oyzh.fx.db.listener.DBStatusListener;
import cn.oyzh.fx.db.listener.DBStatusListenerManager;
import cn.oyzh.fx.db.object.DBNameObject;
import cn.oyzh.fx.db.object.DBObject;
import cn.oyzh.fx.db.param.DBTableAlertParam;
import cn.oyzh.fx.db.param.DBTableCreateParam;
import cn.oyzh.fx.db.table.DBTable;
import cn.oyzh.fx.db.trigger.DBTrigger;
import cn.oyzh.fx.db.trigger.DBTriggers;
import cn.oyzh.fx.db.ui.DBStatusTableView;
import cn.oyzh.fx.db.util.DBUtil;
import cn.oyzh.fx.plus.gui.tabs.ParentTabController;
import cn.oyzh.fx.plus.gui.tabs.RichTabController;
import cn.oyzh.fx.plus.gui.tabs.RichTabPane;
import cn.oyzh.fx.plus.gui.tabs.SubTabController;
import cn.oyzh.fx.plus.controls.box.FXVBox;
import cn.oyzh.fx.plus.controls.tab.FXTab;
import cn.oyzh.fx.plus.controls.table.FXTableColumn;
import cn.oyzh.fx.plus.controls.text.area.FXTextArea;
import cn.oyzh.fx.plus.ext.FXMLLoaderExt;
import cn.oyzh.fx.plus.ext.FXMLResult;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.node.NodeGroupUtil;
import cn.oyzh.fx.plus.node.NodeUtil;
import cn.oyzh.fx.plus.tableview.TableViewUtil;
import cn.oyzh.fx.plus.util.FXUtil;
import cn.oyzh.fx.plus.window.StageManager;
import cn.oyzh.i18n.I18nHelper;
import javafx.beans.value.ObservableValue;
import javafx.fxml.FXML;
import javafx.scene.Node;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * 统一表设计页内容组件。
 * <p>
 * 字段、检查、触发器、索引、外键、注释、预览为公共区；选项面板与字段额外信息面板
 * 由 {@link ShellTableTarget} 按方言动态加载；保存、预览与 H2/SQLite 表级约束
 * 等方言差异全部下沉到 Target。
 *
 * @author oyzh
 * @since 2026-12-11
 */
public class ShellDBTableDesignTabController extends ParentTabController {

    @FXML
    private RichTabPane tabPane;

    @FXML
    private FXTab columnTab;

    @FXML
    private FXTab indexTab;

    @FXML
    private FXTab foreignKeyTab;

    @FXML
    private FXTab triggerTab;

    @FXML
    private FXTab checkTab;

    @FXML
    private FXTab optionsTab;

    @FXML
    private FXTab commentTab;

    @FXML
    private FXTab previewTab;

    // 表格声明为 DBObject：DBColumn/DBIndex 等是接口，不能作为 DBStatusTableView<S extends DBObject> 的 S，
    // 具体方言对象在读取时按接口类型转型，写法与统一函数/过程页保持一致。
    @FXML
    private DBStatusTableView<DBObject> columnTable;

    @FXML
    private DBStatusTableView<DBObject> indexTable;

    @FXML
    private DBStatusTableView<DBObject> foreignKeyTable;

    @FXML
    private DBStatusTableView<DBObject> triggerTable;

    @FXML
    private DBStatusTableView<DBObject> checkTable;

    @FXML
    private FXTableColumn<?, ?> digitsColumn;

    @FXML
    private FXTableColumn<?, ?> columnUniqueColumn;

    @FXML
    private FXTableColumn<?, ?> columnCommentColumn;

    @FXML
    private FXTableColumn<?, ?> indexUniqueColumn;

    @FXML
    private FXTableColumn<?, ?> indexTypeColumn;

    @FXML
    private FXTableColumn<?, ?> indexMethodColumn;

    @FXML
    private FXTableColumn<?, ?> indexWhereColumn;

    @FXML
    private FXTableColumn<?, ?> indexCommentColumn;

    @FXML
    private FXTableColumn<?, ?> fkDatabaseColumn;

    @FXML
    private FXVBox optionsBox;

    @FXML
    private FXVBox columnExtraBox;

    @FXML
    private FXTextArea tableComment;

    @FXML
    private ShellDBEditor preview;

    @FXML
    private ShellDBEditor triggerDefinition;

    private DBTable table;

    private ShellTableTarget<?> target;

    private ShellDBTableOptions options;

    private ShellDBTableColumnExtraController<?, ?> columnExtraController;

    private DBStatusListener listener;

    private boolean unsaved;

    private boolean newData;

    private boolean initiating;

    private String tableName;

    private String originalName;

    /**
     * 待选中的页签标识（后台初始化完成后应用）
     */
    private volatile String pendingTabId;

    /**
     * 待选中的子对象名称
     */
    private volatile String pendingItemName;

    /**
     * 是否已完成初始化
     */
    private volatile boolean initialized;

    /**
     * 初始化
     *
     * @param table  表对象
     * @param target 表设计目标
     */
    public void init(DBTable table, ShellTableTarget<?> target) {
        this.initialized = false;
        this.table = table;
        this.target = target;
        this.newData = table == null || table.isNew() || StringUtil.isBlank(table.getName());
        this.tableName = table == null ? null : table.getName();
        this.originalName = this.newData ? null : this.tableName;
        StageManager.showMask(this.getWindow(), this::doInit);
    }

    /**
     * 选中指定页签与子对象
     * <p>
     * 新建标签页的数据加载在后台线程完成，未初始化完成时先记录选中请求，
     * 待 {@link #doInit()} 加载完成后再应用；已打开的标签页则立即切换并选中。
     *
     * @param tabId    页签标识
     * @param itemName 子对象名称
     */
    public void selectSubItem(String tabId, String itemName) {
        this.pendingTabId = tabId;
        this.pendingItemName = itemName;
        if (this.initialized) {
            this.applyPendingSelection();
        }
    }

    /**
     * 应用待选中的页签与子对象
     */
    private void applyPendingSelection() {
        String tabId = this.pendingTabId;
        String itemName = this.pendingItemName;
        if (StringUtil.isBlank(tabId)) {
            return;
        }
        FXUtil.runWait(() -> {
            this.tabPane.selectTab(tabId);
            DBStatusTableView<DBObject> view = switch (tabId) {
                case "columnTab" -> this.columnTable;
                case "indexTab" -> this.indexTable;
                case "foreignKeyTab" -> this.foreignKeyTable;
                case "triggerTab" -> this.triggerTable;
                case "checkTab" -> this.checkTable;
                default -> null;
            };
            if (view == null || StringUtil.isBlank(itemName)) {
                return;
            }
            for (DBObject item : view.getItems()) {
                if (item instanceof DBNameObject named && StringUtil.equalsIgnoreCase(named.getName(), itemName)) {
                    view.getSelectionModel().select(item);
                    view.scrollTo(item);
                    break;
                }
            }
        });
    }

    /**
     * 重命名后按新名称原地重载（不走遮罩、不重复建面板）。
     * 表设计页按 {@link #tableName} 字段查询设计数据，因此必须同步更新该字段与原始名称。
     */
    public void reloadRenamed(String newName) {
        if (this.table == null) {
            return;
        }
        this.table.setName(newName);
        this.tableName = newName;
        this.originalName = newName;
        this.newData = false;
        this.initInfo();
    }

    private void doInit() {
        this.initColumnVisibility();
        this.initCommentTab();
        this.initPanels();
        this.initTables();
        this.initDBListener();
        this.initInfo();
        this.initialized = true;
        this.applyPendingSelection();
    }

    /**
     * 按方言隐藏不支持的列
     */
    private void initColumnVisibility() {
        this.setVisible(this.digitsColumn, this.target.showColumnDigits());
        this.setVisible(this.columnUniqueColumn, this.target.showColumnUnique());
        this.setVisible(this.columnCommentColumn, this.target.showColumnComment());
        this.setVisible(this.indexUniqueColumn, this.target.showIndexUnique());
        this.setVisible(this.indexTypeColumn, this.target.showIndexType());
        this.setVisible(this.indexMethodColumn, this.target.showIndexMethod());
        this.setVisible(this.indexWhereColumn, this.target.showIndexWhere());
        this.setVisible(this.indexCommentColumn, this.target.showIndexComment());
        this.setVisible(this.fkDatabaseColumn, this.target.showForeignKeyDatabase());
        if (!this.target.supportIndex()) {
            this.removeTab(this.indexTab);
        }
        if (!this.target.supportCheck()) {
            this.removeTabById("checkTab");
        }
        if (!this.target.supportForeignKey()) {
            this.removeTab(this.foreignKeyTab);
        }
        if (!this.target.supportTrigger()) {
            this.removeTab(this.triggerTab);
        }
    }

    /**
     * 在界面线程同步移除页签，确保初始化完成时页签集合已稳定
     *
     * @param tab 页签
     */
    private void removeTab(FXTab tab) {
        if (tab != null) {
            FXUtil.runWait(() -> this.tabPane.getTabs().remove(tab));
        }
    }

    /**
     * 在界面线程同步移除指定标识的页签，避免后台线程遍历页签集合产生并发修改
     *
     * @param tabId 页签标识
     */
    private void removeTabById(String tabId) {
        if (StringUtil.isNotBlank(tabId)) {
            FXUtil.runWait(() -> this.tabPane.getTabs().removeIf(tab -> StringUtil.equals(tabId, tab.getId())));
        }
    }

    /**
     * 按方言能力控制注释页签：SQLite 没有表注释，隐藏页签避免编辑后无法保存。
     */
    private void initCommentTab() {
        if (!this.target.supportTableComment()) {
            this.removeTab(this.commentTab);
        }
    }

    private void setVisible(FXTableColumn<?, ?> column, boolean visible) {
        FXUtil.runWait(() -> {
            if (visible) {
                NodeUtil.display(column);
            } else {
                NodeUtil.disappear(column);
            }
        });
    }

    /**
     * 动态加载方言选项面板与字段额外信息面板
     */
    private void initPanels() {
        this.optionsBox.clearChild();
        this.columnExtraBox.clearChild();
        this.options = null;
        this.columnExtraController = null;
        String optionsFxml = this.target.tableOptionsFxml();
        if (StringUtil.isNotBlank(optionsFxml)) {
            FXMLResult optionResult = FXMLLoaderExt.loadFromUrl(optionsFxml);
            if (optionResult.getController() instanceof ShellDBTableOptions tableOptions) {
                this.options = tableOptions;
                if (optionResult.getNode() instanceof Node node) {
                    this.optionsBox.addChild(node);
                }
            }
        } else {
            this.removeTab(this.optionsTab);
        }
        String extraFxml = this.target.tableColumnExtraFxml();
        if (StringUtil.isNotBlank(extraFxml)) {
            FXMLResult extraResult = FXMLLoaderExt.loadFromUrl(extraFxml);
            if (extraResult.getController() instanceof ShellDBTableColumnExtraController<?, ?> extraController) {
                this.columnExtraController = extraController;
                extraController.parent(this);
                this.attachTab(extraController);
            }
            if (extraResult.getNode() instanceof Node node) {
                this.columnExtraBox.addChild(node);
            }
        }
    }

    private void attachTab(SubTabController controller) {
        try {
            // Method method = RichTabController.class.getDeclaredMethod("setTab", FXTab.class);
            // method.setAccessible(true);
            // method.invoke(controller, this.getTab());
            // ReflectUtil.invoke(controller, "setTab", this.getTab());
            controller.setTab(this.getTab());
        } catch (Exception ignored) {
            // 子控件无法获取到外层 Tab 时仍可工作，仅影响弹窗提示的父窗口
        }
    }

    /**
     * 初始化表格行为与联动
     */
    private void initTables() {
        this.indexTable.setCtrlSAction(this::save);
        this.checkTable.setCtrlSAction(this::save);
        this.columnTable.setCtrlSAction(this::save);
        this.triggerTable.setCtrlSAction(this::save);
        this.foreignKeyTable.setCtrlSAction(this::save);
        // 选中触发器行时在下方只读展示完整定义
        this.triggerTable.selectedItemChanged((observable, oldValue, newValue) ->
                this.initTriggerDefinition(newValue instanceof DBTrigger trigger ? trigger : null));
        NodeUtil.nodeOnCtrlS(this.getTab() == null ? null : this.getTab().getContent(), this::save);
        NodeUtil.nodeOnCtrlS(this.tableComment, this::save);
        NodeUtil.nodeOnCtrlS(this.preview, this::save);

        this.columnTable.itemsProperty().get().addListener(
                (javafx.collections.ListChangeListener<DBObject>) change -> {
                    this.initIndexTable();
                    this.initForeignKeyTable();
                });
        this.indexTable.itemList().addListener(
                (javafx.collections.ListChangeListener<DBObject>) change -> this.initIndexTable());
        this.foreignKeyTable.itemList().addListener(
                (javafx.collections.ListChangeListener<DBObject>) change -> this.initForeignKeyTable());
        // DBStatusTableView 在 wasRemoved 分支只记录 deleteItems，没有触发 statusListener，
        // 删除检查/索引等既有行时页签不会变脏。这里统一补一层删除感知，覆盖五类子表。
        this.watchRemovals(this.columnTable);
        this.watchRemovals(this.indexTable);
        this.watchRemovals(this.foreignKeyTable);
        this.watchRemovals(this.triggerTable);
        this.watchRemovals(this.checkTable);
        this.columnTable.selectedIndexChanged((observable, oldValue, newValue) ->
                this.initColumnExtra(this.selected(this.columnTable, DBColumn.class)));
        this.tabPane.selectedItemChanged((observable, oldValue, newValue) -> {
            String tabId = newValue == null ? null : newValue.getId();
            if (StringUtil.equalsAny(tabId, "columnTab", "indexTab", "foreignKeyTab", "triggerTab", "checkTab")) {
                NodeGroupUtil.display(this.getTab(), "action1");
                if (this.newData) {
                    NodeGroupUtil.display(this.getTab(), "action2");
                }
            } else {
                NodeGroupUtil.disappear(this.getTab(), "action1");
                if (this.newData) {
                    NodeGroupUtil.disappear(this.getTab(), "action2");
                }
            }
            if (StringUtil.equals(tabId, "previewTab")) {
                this.initPreview();
            }
        });
    }

    /**
     * 监听子表行删除并刷新未保存标记。
     *
     * @param table 子表
     */
    private void watchRemovals(DBStatusTableView<DBObject> table) {
        table.itemList().addListener((javafx.collections.ListChangeListener<DBObject>) change -> {
            while (change.next()) {
                if (change.wasRemoved() && !change.getRemoved().isEmpty()) {
                    this.initChangedFlag();
                    break;
                }
            }
        });
    }

    private void initIndexTable() {
        List<DBColumn> columns = this.typedItems(this.columnTable, DBColumn.class);
        for (DBIndex index : this.typedItems(this.indexTable, DBIndex.class)) {
            this.target.initDesignIndex(index, columns, this.designTableName());
        }
    }

    private void initForeignKeyTable() {
        List<DBColumn> columns = this.typedItems(this.columnTable, DBColumn.class);
        for (DBForeignKey foreignKey : this.typedItems(this.foreignKeyTable, DBForeignKey.class)) {
            this.target.initDesignForeignKey(foreignKey, columns, this.designTableName());
        }
    }

    private void initColumnExtra(DBColumn column) {
        if (this.columnExtraController == null) {
            return;
        }
        try {
            this.columnExtraController.initColumn(column, this.target.client());
        } catch (Exception ex) {
            MessageBox.exception(ex, this.getWindow());
        }
    }

    private void initDBListener() {
        if (this.listener != null) {
            this.columnTable.setStatusListener(null);
            this.indexTable.setStatusListener(null);
            this.foreignKeyTable.setStatusListener(null);
            this.triggerTable.setStatusListener(null);
            this.checkTable.setStatusListener(null);
            this.listener.destroy();
            DBStatusListenerManager.unbindListener(this.tableComment, this.listener);
            if (this.options != null) {
                this.options.unbindChanged(this.listener);
            }
        }
        this.listener = new DBStatusListener() {
            @Override
            public void changed(ObservableValue<?> observable, Object oldValue, Object newValue) {
                initChangedFlag();
            }
        };
        // 表格行的增删改与字段编辑都要反映到页签的未保存标记
        this.columnTable.setStatusListener(this.listener);
        this.indexTable.setStatusListener(this.listener);
        this.foreignKeyTable.setStatusListener(this.listener);
        this.triggerTable.setStatusListener(this.listener);
        this.checkTable.setStatusListener(this.listener);
        DBStatusListenerManager.bindListener(this.tableComment, this.listener);
        if (this.options != null) {
            this.options.bindChanged(this.listener);
        }
    }

    private void initChangedFlag() {
        if (!this.initiating) {
            this.unsaved = true;
            this.flushTab();
        }
    }

    /**
     * 当前完整定义展示对应的触发器
     */
    private DBTrigger triggerDefinitionTrigger;

    /**
     * 将选中触发器的完整定义只读展示到下方编辑器
     *
     * @param trigger 选中的触发器，未选中时为 null
     */
    private void initTriggerDefinition(DBTrigger trigger) {
        if (this.triggerDefinition == null) {
            return;
        }
        DBTrigger previous = this.triggerDefinitionTrigger;
        if (previous instanceof ShellDBTriggerBase previousBase && previous != trigger) {
            // 切换选中行时解除旧行的回调，避免旧行变更覆盖当前行的完整定义
            previousBase.setDefinitionChangeListener(null);
        }
        this.triggerDefinitionTrigger = trigger;
        if (trigger instanceof ShellDBTriggerBase base) {
            // 行内修改触发语句后同步刷新下方只读的完整定义
            base.setDefinitionChangeListener(() -> this.initTriggerDefinition(base));
        }
        String definition = trigger == null ? "" : ShellTriggerHelper.fullDefinition(trigger);
        this.triggerDefinition.text(definition == null ? "" : definition);
        this.triggerDefinition.setEditable(false);
        this.triggerDefinition.forgetHistory();
    }

    /**
     * 加载数据
     */
    private void initInfo() {
        this.initiating = true;
        try {
            if (this.preview != null) {
                this.preview.setDialect(this.target.getDialect());
            }
            if (this.triggerDefinition != null) {
                this.triggerDefinition.setDialect(this.target.getDialect());
            }
            if (this.newData) {
                this.unsaved = true;
                if (this.table == null) {
                    this.table = this.target.newTable();
                }
                this.table.setDbName(this.target.dbName());
                this.table.setSchema(this.target.schema());
                this.tableComment.clear();
                this.columnTable.setItem(new ArrayList<>());
                this.indexTable.setItem(new ArrayList<>());
                this.foreignKeyTable.setItem(new ArrayList<>());
                this.triggerTable.setItem(new ArrayList<>());
                this.checkTable.setItem(new ArrayList<>());
                NodeGroupUtil.display(this.getTab(), "action2");
                NodeGroupUtil.disappear(this.getTab(), "action3");
            } else {
                ShellDBTableDesignData data = new ShellDBTableDesignData();
                this.target.loadDesignData(data, this.tableName);
                this.table = data.getTable() == null ? this.table : data.getTable();
                if (!this.target.supportIndex(this.table)) {
                    this.tabPane.removeTab(this.indexTab);
                }
                this.tableComment.text(StringUtil.blankToDefault(data.getComment(), ""));
                this.columnTable.setItem(this.objects(ShellDBModelUtil.copyList(data.getColumns())));
                this.indexTable.setItem(this.objects(ShellDBModelUtil.copyList(data.getIndexes())));
                this.foreignKeyTable.setItem(this.objects(ShellDBModelUtil.copyList(data.getForeignKeys())));
                this.triggerTable.setItem(this.objects(ShellDBModelUtil.copyList(data.getTriggers())));
                this.checkTable.setItem(this.objects(ShellDBModelUtil.copyList(data.getChecks())));
                NodeGroupUtil.disappear(this.getTab(), "action2");
                NodeGroupUtil.display(this.getTab(), "action3");
                this.columnTable.selectFirst();
                if (!this.triggerTable.getItems().isEmpty()) {
                    this.triggerTable.selectFirst();
                }
            }
            this.initTriggerDefinition(this.selected(this.triggerTable, DBTrigger.class));
            if (this.options != null) {
                this.options.init(this.target, this.table, this.newData);
            }
            this.resetTable();
            this.initColumnExtra(this.selected(this.columnTable, DBColumn.class));
            this.initPreview();
        } catch (Exception ex) {
            MessageBox.exception(ex, this.getWindow());
        } finally {
            FXUtil.runPulse(() -> this.initiating = false);
        }
    }

    private void resetTable() throws Exception {
        this.columnTable.reset();
        this.indexTable.reset();
        this.foreignKeyTable.reset();
        this.triggerTable.reset();
        this.checkTable.reset();
    }

    private DBTableCreateParam<?> createParam() {
        DBTable temp = this.buildTable();
        DBTableCreateParam<?> param = this.target.createTableDesignParam(temp,
                this.buildColumns(), this.buildIndexes(), this.buildForeignKeys(),
                this.buildTriggers(), this.buildChecks());
        if (param.tableName() == null) {
            param.setTableName(this.designTableName());
        }
        this.fillColumnScope(param.getColumns(), param.dbName(), param.tableName());
        return param;
    }

    private DBTableAlertParam<?> alertParam() {
        DBTable temp = this.buildTable();
        temp.setOriginalName(this.originalName);
        DBTableAlertParam<?> param = this.target.alterTableDesignParam(temp,
                this.buildColumns(), this.buildIndexes(), this.buildForeignKeys(),
                this.buildTriggers(), this.buildChecks());
        param.getTable().setOriginalName(this.originalName);
        this.fillColumnScope(param.getColumns(), param.dbName(), param.tableName());
        return param;
    }

    /**
     * 构造表对象
     *
     * @return 表对象
     */
    private DBTable buildTable() {
        DBTable temp = this.target.newTable();
        if (this.table != null) {
            // 必须先复制数据库读回的原始快照，再以界面值调用 setter：
            // putData 会拿原始快照计算变更标记，isXxxChanged() 才能反映真实修改；
            // 若只复制 currentData()，原始快照缺失会让所有表级选项/注释都被判为未变更。
            temp.originalData().putAll(this.table.originalData());
            temp.currentData().putAll(this.table.currentData());
            temp.setOriginalName(this.table.originalName());
        }
        temp.setName(this.table == null ? null : this.table.getName());
        temp.setDbName(this.target.dbName());
        temp.setSchema(this.target.schema());
        // 空文本归一为 null，避免数据库原值为 null 时把未修改的注释判成「清空」
        temp.setComment(StringUtil.blankToDefault(this.tableComment.getTextTrim(), null));
        if (this.options != null) {
            // 选项面板只在界面值与当前值不同时调用 setter，
            // 配合上面的原始快照即可区分「未变更」与「已变更」。
            this.options.apply(temp);
        }
        return temp;
    }

    private void fillColumnScope(DBColumns<? extends DBColumn> columns, String dbName, String tableName) {
        if (columns == null) {
            return;
        }
        for (DBColumn column : columns) {
            column.setDbName(dbName);
            column.setTableName(tableName);
        }
    }

    /**
     * 取表格中指定接口类型的全部当前项（含无效项，供校验使用）。
     */
    private <T> List<T> typedItems(DBStatusTableView<DBObject> view, Class<T> type) {
        List<T> result = new ArrayList<>();
        for (DBObject item : view.getItems()) {
            if (type.isInstance(item)) {
                result.add(type.cast(item));
            }
        }
        return result;
    }

    /**
     * 取当前有效项及已删除项（供保存使用）。
     */
    private <T> List<T> items(DBStatusTableView<DBObject> view, Class<T> type) {
        List<T> result = new ArrayList<>();
        for (T item : this.typedItems(view, type)) {
            if (!((DBObject) item).isDeleted() && !this.isInvalid(item)) {
                result.add(item);
            }
        }
        if (CollectionUtil.isNotEmpty(view.getDeleteItems())) {
            for (DBObject item : view.getDeleteItems()) {
                if (type.isInstance(item)) {
                    result.add(type.cast(item));
                }
            }
        }
        return result;
    }

    private boolean isInvalid(Object item) {
        if (item instanceof DBColumn column) {
            return column.isInvalid();
        }
        if (item instanceof DBIndex index) {
            return index.isInvalid();
        }
        if (item instanceof DBForeignKey foreignKey) {
            return foreignKey.isInvalid();
        }
        if (item instanceof DBTrigger trigger) {
            return trigger.isInvalid();
        }
        if (item instanceof DBCheck check) {
            return check.isInvalid();
        }
        return false;
    }

    private <T> T selected(DBStatusTableView<DBObject> view, Class<T> type) {
        DBObject item = view.getSelectedItem();
        return type.isInstance(item) ? type.cast(item) : null;
    }

    /**
     * 将接口声明的模型对象写入只接受 DBObject 的表格。
     */
    private void addObject(DBStatusTableView<DBObject> view, Object model) {
        if (model instanceof DBObject item) {
            view.addItem(item);
        }
    }

    /**
     * 把接口声明的模型列表转成 DBObject 列表。方言实现均继承 DBObject。
     */
    private List<DBObject> objects(List<?> models) {
        List<DBObject> result = new ArrayList<>();
        if (models != null) {
            for (Object model : models) {
                if (model instanceof DBObject item) {
                    result.add(item);
                }
            }
        }
        return result;
    }

    private DBColumns<DBColumn> buildColumns() {
        return new DBColumns<>(this.items(this.columnTable, DBColumn.class));
    }

    private DBIndexs<DBIndex> buildIndexes() {
        DBIndexs<DBIndex> result = new DBIndexs<>();
        result.addAll(this.items(this.indexTable, DBIndex.class));
        return result;
    }

    private DBForeignKeys<DBForeignKey> buildForeignKeys() {
        if (!this.target.supportForeignKey()) {
            return null;
        }
        DBForeignKeys<DBForeignKey> result = new DBForeignKeys<>();
        result.addAll(this.items(this.foreignKeyTable, DBForeignKey.class));
        return result;
    }

    private DBTriggers<DBTrigger> buildTriggers() {
        if (!this.target.supportTrigger()) {
            return null;
        }
        DBTriggers<DBTrigger> result = new DBTriggers<>();
        result.addAll(this.items(this.triggerTable, DBTrigger.class));
        return result;
    }

    private DBChecks<DBCheck> buildChecks() {
        if (!this.target.supportCheck()) {
            return null;
        }
        DBChecks<DBCheck> result = new DBChecks<>();
        result.addAll(this.items(this.checkTable, DBCheck.class));
        return result;
    }

    @FXML
    private void refresh() {
        if (!MessageBox.confirm(ShellI18nHelper.confirmRefreshData(), this.getWindow())) {
            return;
        }
        try {
            this.init(this.table, this.target);
            this.flushTab();
        } catch (Exception ex) {
            MessageBox.exception(ex, this.getWindow());
        }
    }

    /**
     * 保存进行中标记。Ctrl+S 可能从表格单元格与窗口快捷键同时触发，
     * 并发执行两次 SQLite 重建表会互相冲突，正在进行时直接忽略第二次保存。
     */
    private final AtomicBoolean saving = new AtomicBoolean(false);

    @FXML
    private void save() {
        if (!this.saving.compareAndSet(false, true)) {
            return;
        }
        try {
            StageManager.showMask(this.getWindow(), () -> {
                try {
                    this.doSave();
                } finally {
                    this.saving.set(false);
                }
            });
        } catch (Exception ex) {
            this.saving.set(false);
            throw ex;
        }
    }

    private void doSave() {
        try {
            if (!this.validate()) {
                return;
            }
            if (this.newData) {
                this.tableName = MessageBox.prompt(I18nHelper.pleaseInputTableName(), this.tableName, this.getWindow());
                if (this.tableName == null) {
                    return;
                }
                this.tableName = this.tableName.trim();
                if (StringUtil.isBlank(this.tableName)) {
                    MessageBox.warn(I18nHelper.pleaseInputTableName(), this.getWindow());
                    return;
                }
                this.table.setName(this.tableName);
            } else {
                this.tableName = this.table.getName();
            }
            if (this.newData) {
                DBTableCreateParam<?> param = this.createParam();
                DBTable created = this.target.createTableDesign(param);
                if (created != null) {
                    this.table = created;
                    this.target.getTableTypeChild().addTable(created);
                }
            } else {
                this.target.alterTableDesign(this.originalName, this.alertParam());
            }
            this.unsaved = false;
            this.newData = false;
            this.originalName = this.tableName;
            this.initInfo();
            this.flushTab();
        } catch (Exception ex) {
            MessageBox.exception(ex, this.getWindow());
        } finally {
            this.flushTab();
        }
    }

    private boolean validate() {
        List<DBColumn> columns = this.typedItems(this.columnTable, DBColumn.class);
        for (DBColumn item : columns) {
            if (!item.isDeleted() && item.isInvalid()) {
                this.tabPane.selectTab("columnTab");
                MessageBox.warn(ShellDBInvalidUtil.invalidColumn(item, columns), this.getWindow());
                return false;
            }
        }
        List<DBIndex> indexes = this.typedItems(this.indexTable, DBIndex.class);
        for (DBIndex item : indexes) {
            if (!item.isDeleted() && item.isInvalid()) {
                this.tabPane.selectTab("indexTab");
                MessageBox.warn(ShellDBInvalidUtil.invalidIndex(item, indexes), this.getWindow());
                return false;
            }
        }
        if (this.target.supportForeignKey()) {
            List<DBForeignKey> foreignKeys = this.typedItems(this.foreignKeyTable, DBForeignKey.class);
            for (DBForeignKey item : foreignKeys) {
                if (!item.isDeleted() && item.isInvalid()) {
                    this.tabPane.selectTab("foreignKeyTab");
                    MessageBox.warn(ShellDBInvalidUtil.invalidForeignKey(item, foreignKeys), this.getWindow());
                    return false;
                }
            }
        }
        if (this.target.supportTrigger()) {
            List<DBTrigger> triggers = this.typedItems(this.triggerTable, DBTrigger.class);
            for (DBTrigger item : triggers) {
                if (!item.isDeleted() && item.isInvalid()) {
                    this.tabPane.selectTab("triggerTab");
                    MessageBox.warn(ShellDBInvalidUtil.invalidTrigger(item, triggers), this.getWindow());
                    return false;
                }
            }
        }
        if (this.target.supportCheck()) {
            List<DBCheck> checks = this.typedItems(this.checkTable, DBCheck.class);
            for (DBCheck item : checks) {
                if (!item.isDeleted() && item.isInvalid()) {
                    this.tabPane.selectTab("checkTab");
                    MessageBox.warn(ShellDBInvalidUtil.invalidCheck(item, checks), this.getWindow());
                    return false;
                }
            }
        }
        return true;
    }

    @FXML
    private void doAdd() {
        if (this.tabPane.isSelectedTab("columnTab")) {
            DBColumn column = this.target.newColumn();
            this.target.initDesignColumn(column);
            this.addObject(this.columnTable, column);
            this.columnTable.selectLast();
        } else if (this.tabPane.isSelectedTab("indexTab")) {
            DBIndex index = this.target.newIndex();
            index.setCreated(true);
            this.target.initDesignIndex(index, this.typedItems(this.columnTable, DBColumn.class), this.designTableName());
            this.addObject(this.indexTable, index);
            this.indexTable.selectLast();
        } else if (this.tabPane.isSelectedTab("foreignKeyTab")) {
            DBForeignKey foreignKey = this.target.newForeignKey();
            foreignKey.setName(DBUtil.genForeignKeyName());
            foreignKey.setCreated(true);
            this.target.initDesignForeignKey(foreignKey, this.typedItems(this.columnTable, DBColumn.class), this.designTableName());
            this.addObject(this.foreignKeyTable, foreignKey);
            this.foreignKeyTable.selectLast();
        } else if (this.tabPane.isSelectedTab("triggerTab")) {
            DBTrigger trigger = this.target.newTrigger();
            trigger.setCreated(true);
            this.target.initDesignTrigger(trigger, this.designTableName());
            this.addObject(this.triggerTable, trigger);
            this.triggerTable.selectLast();
        } else if (this.tabPane.isSelectedTab("checkTab")) {
            DBCheck check = this.target.newCheck();
            check.setName(DBUtil.genCheckName());
            this.target.initDesignCheck(check);
            this.addObject(this.checkTable, check);
            this.checkTable.selectLast();
        }
    }

    @FXML
    private void doDelete() {
        try {
            if (this.tabPane.isSelectedTab("columnTab")) {
                this.removeItem(this.columnTable, this.columnTable.getSelectedItem());
            } else if (this.tabPane.isSelectedTab("indexTab")) {
                this.removeItem(this.indexTable, this.indexTable.getSelectedItem());
            } else if (this.tabPane.isSelectedTab("foreignKeyTab")) {
                this.removeItem(this.foreignKeyTable, this.foreignKeyTable.getSelectedItem());
            } else if (this.tabPane.isSelectedTab("triggerTab")) {
                this.removeItem(this.triggerTable, this.triggerTable.getSelectedItem());
            } else if (this.tabPane.isSelectedTab("checkTab")) {
                this.removeItem(this.checkTable, this.checkTable.getSelectedItem());
            }
        } catch (Exception ex) {
            MessageBox.exception(ex, this.getWindow());
        }
    }

    private void removeItem(DBStatusTableView<DBObject> view, DBObject item) {
        if (item == null) {
            return;
        }
        String name = item instanceof DBNameObject named ? named.getName() : null;
        if (!item.isCreated() && !MessageBox.confirm(ShellI18nHelper.confirmDelete(name), this.getWindow())) {
            return;
        }
        view.removeItem(item);
        item.setDeleted(true);
    }

    @FXML
    private void doMoveUp() {
        try {
            if (this.tabPane.isSelectedTab("columnTab")) {
                TableViewUtil.moveUp(this.columnTable);
            } else if (this.tabPane.isSelectedTab("indexTab")) {
                TableViewUtil.moveUp(this.indexTable);
            } else if (this.tabPane.isSelectedTab("foreignKeyTab")) {
                TableViewUtil.moveUp(this.foreignKeyTable);
            } else if (this.tabPane.isSelectedTab("triggerTab")) {
                TableViewUtil.moveUp(this.triggerTable);
            } else if (this.tabPane.isSelectedTab("checkTab")) {
                TableViewUtil.moveUp(this.checkTable);
            }
        } catch (Exception ex) {
            MessageBox.exception(ex, this.getWindow());
        }
    }

    @FXML
    private void doMoveDown() {
        try {
            if (this.tabPane.isSelectedTab("columnTab")) {
                TableViewUtil.moveDown(this.columnTable);
            } else if (this.tabPane.isSelectedTab("indexTab")) {
                TableViewUtil.moveDown(this.indexTable);
            } else if (this.tabPane.isSelectedTab("foreignKeyTab")) {
                TableViewUtil.moveDown(this.foreignKeyTable);
            } else if (this.tabPane.isSelectedTab("triggerTab")) {
                TableViewUtil.moveDown(this.triggerTable);
            } else if (this.tabPane.isSelectedTab("checkTab")) {
                TableViewUtil.moveDown(this.checkTable);
            }
        } catch (Exception ex) {
            MessageBox.exception(ex, this.getWindow());
        }
    }

    private void initPreview() {
        try {
            String sql;
            if (this.newData) {
                DBTableCreateParam<?> param = this.createParam();
                this.fillColumnScope(param.getColumns(), param.dbName(), this.designTableName());
                sql = this.target.createTableDesignSql(param);
            } else {
                sql = this.target.alterTableDesignSql(this.alertParam());
            }
            this.preview.text(sql);
        } catch (Exception ex) {
            this.preview.text("-- " + ex.getMessage());
        }
    }

    private String designTableName() {
        return StringUtil.blankToDefault(this.tableName(), "Unnamed_Table");
    }

    /**
     * 获取表名称
     *
     * @return 表名称
     */
    public String tableName() {
        return this.table == null ? this.tableName : this.table.getName();
    }

    /**
     * 执行 scope 操作。
     *
     * @return 处理结果。
     */
    public String scope() {
        if (this.target == null) {
            return null;
        }
        return StringUtil.isBlank(this.target.schema()) ? this.target.dbName() : this.target.schema();
    }

    /**
     * 获取目标。
     *
     * @return 处理结果。
     */
    public ShellTableTarget<?> getTarget() {
        return this.target;
    }

    /**
     * 判断是否Unsaved。
     *
     * @return 判断结果。
     */
    public boolean isUnsaved() {
        return this.unsaved;
    }

    @Override
    public List<? extends RichTabController> getSubControllers() {
        if (this.columnExtraController instanceof RichTabController controller) {
            return List.of(controller);
        }
        return List.of();
    }

    @Override
    public void destroy() {
        if (this.listener != null) {
            this.columnTable.setStatusListener(null);
            this.indexTable.setStatusListener(null);
            this.foreignKeyTable.setStatusListener(null);
            this.triggerTable.setStatusListener(null);
            this.checkTable.setStatusListener(null);
            DBStatusListenerManager.unbindListener(this.tableComment, this.listener);
            if (this.options != null) {
                this.options.unbindChanged(this.listener);
            }
            this.listener.destroy();
        }
        if (this.preview != null) {
            this.preview.destroy();
        }
        if (this.triggerDefinitionTrigger instanceof ShellDBTriggerBase base) {
            base.setDefinitionChangeListener(null);
            this.triggerDefinitionTrigger = null;
        }
        if (this.triggerDefinition != null) {
            this.triggerDefinition.destroy();
        }
        super.destroy();
    }
}
