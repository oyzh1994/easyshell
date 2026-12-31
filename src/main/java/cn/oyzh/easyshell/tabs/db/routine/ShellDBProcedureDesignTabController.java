package cn.oyzh.easyshell.tabs.db.routine;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db.routine.ShellProcedureTarget;
import cn.oyzh.easyshell.event.db.procedure.ShellDBProcedureEventUtil;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.easyshell.query.ShellQueryEditor;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.db.listener.DBStatusListener;
import cn.oyzh.fx.db.listener.DBStatusListenerManager;
import cn.oyzh.fx.db.object.DBObject;
import cn.oyzh.fx.db.param.DBProcedureAlertParam;
import cn.oyzh.fx.db.param.DBProcedureCreateParam;
import cn.oyzh.fx.db.routine.DBProcedure;
import cn.oyzh.fx.db.routine.DBRoutine;
import cn.oyzh.fx.db.routine.DBRoutineParam;
import cn.oyzh.fx.db.ui.DBStatusTableView;
import cn.oyzh.fx.plus.gui.tabs.RichTabController;
import cn.oyzh.fx.plus.controls.box.FXVBox;
import cn.oyzh.fx.plus.controls.tab.FXTabPane;
import cn.oyzh.fx.plus.controls.tab.FixedTab;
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
import javafx.collections.ListChangeListener;
import javafx.fxml.FXML;
import javafx.scene.Node;
import cn.oyzh.easyshell.fx.db.ShellDBEditor;

/**
 * 统一存储过程设计页控制器。
 * <p>
 * 定义、参数、注释为公共区；高级特性由 {@link ShellProcedureTarget#procedureAdvancedFxml()}
 * 指向的方言面板动态加载；编辑器、SQL 预览、CRUD 由 Target 按方言分派。
 *
 * @author oyzh
 * @since 2026-12-11
 */
public class ShellDBProcedureDesignTabController extends RichTabController {

    @FXML
    private FixedTab definitionTab;

    @FXML
    private FixedTab paramsTab;

    @FXML
    private FXTabPane tabPane;

    @FXML
    private FXVBox advancedBox;

    @FXML
    private FixedTab advancedTab;

    @FXML
    private FixedTab previewTab;

    @FXML
    private DBStatusTableView<DBObject> paramTable;

    @FXML
    private FXTableColumn nameColumn;

    @FXML
    private FXTableColumn typeColumn;

    @FXML
    private FXTableColumn modeColumn;

    @FXML
    private FXTableColumn sizeColumn;

    @FXML
    private FXTableColumn digitsColumn;

    @FXML
    private FXTableColumn charsetColumn;

    @FXML
    private FXTableColumn collationColumn;

    @FXML
    private FXTableColumn valueColumn;

    @FXML
    private FXTextArea comment;

    @FXML
    private FixedTab commentTab;

    @FXML
    private ShellDBEditor preview;

    /**
     * 定义编辑器
     */
    private ShellQueryEditor definition;

    /**
     * 过程对象
     */
    private DBProcedure procedure;

    /**
     * 设计目标
     */
    private ShellProcedureTarget<?> target;

    /**
     * 方言高级面板
     */
    private ShellDBRoutineAdvanced advanced;

    /**
     * 数据监听器
     */
    private DBStatusListener listener;

    private boolean unsaved;
    private boolean newData;
    private boolean initiating;
    private String procedureName;

    /**
     * 初始化
     *
     * @param procedure 过程对象
     * @param target    设计目标
     */
    public void init(DBProcedure procedure, ShellProcedureTarget<?> target) {
        this.procedure = procedure;
        this.target = target;
        this.newData = procedure == null || procedure.isNew();
        if (this.procedure == null) {
            this.procedure = this.target.newProcedure();
        }
        StageManager.showMask(this.getWindow(), this::doInit);
    }

    /**
     * 重命名后原地重载：按新名称更新共享对象并重新加载信息。
     * <p>
     * 不走遮罩、不重复绑定监听，仅重新执行信息加载。树节点与本页共享同一对象，
     * 因此先按新名更新对象，定义查询才能命中重命名后的对象。
     *
     * @param newName 重命名后的新名称
     */
    public void reloadRenamed(String newName) {
        if (this.procedure == null) {
            return;
        }
        this.procedure.setName(newName);
        this.newData = false;
        this.initInfo();
    }

    private void doInit() {
        this.initDefinitionEditor();
        this.initCommentTab();
        this.initAdvancedPane();
        this.initParamTableStyle();
        this.initDBListener();
        this.initInfo();
    }

    private void initDefinitionEditor() {
        if (this.definition != null) {
            DBStatusListenerManager.unbindListener(this.definition, this.listener);
            this.definitionTab.content(this.definition);
        }
        // 不支持定义编辑器的方言（如 Derby 只能绑定外部 Java 方法）直接移除定义页签
        if (!this.target.supportRoutineDefinition()) {
            this.definition = null;
            if (this.definitionTab != null && this.tabPane != null) {
                this.tabPane.removeTab(this.definitionTab);
            }
            return;
        }
        this.definition = this.target.newDefinitionEditor();
        if (this.definition == null) {
            return;
        }
        this.definition.initNode();
        this.definition.setFlexWidth("100%");
        this.definition.setFlexHeight("100%");
        this.definitionTab.content(this.definition);
        this.definition.setLineNumbersEnabled(false);
        this.target.bindRoutineCompletion(this.definition);
    }

    /**
     * 按方言能力控制注释页签：当前只有 MySQL/MariaDB 的例程 DDL 会写入并回读注释，
     * 其余方言移除页签，避免编辑后保存无效。
     */
    private void initCommentTab() {
        if (!this.target.supportRoutineComment()) {
            this.tabPane.removeTab(this.commentTab);
        }
    }

    private void initAdvancedPane() {
        this.advancedBox.clearChild();
        this.advanced = null;
        String fxml = this.target.procedureAdvancedFxml();
        if (StringUtil.isBlank(fxml)) {
            this.tabPane.removeTab(this.advancedTab);
            return;
        }
        try {
            FXMLResult result = FXMLLoaderExt.loadFromUrl(fxml);
            if (result.getController() instanceof ShellDBRoutineAdvanced advanced) {
                this.advanced = advanced;
                if (result.getNode() instanceof Node node) {
                    this.advancedBox.addChild(node);
                }
            }
        } catch (Exception ex) {
            MessageBox.exception(ex, this.getWindow());
        }
    }

    private void initParamTableStyle() {
        if (!this.target.supportRoutineParams()) {
            if (this.paramsTab != null && this.tabPane != null) {
                this.tabPane.removeTab(this.paramsTab);
            }
            return;
        }
        boolean showCharset = this.target.showCharsetColumns();
        if (showCharset) {
            this.charsetColumn.display();
            this.collationColumn.display();
        } else {
            this.charsetColumn.disappear();
            this.collationColumn.disappear();
        }
        // 过程参数表统一展示 mode 列，选项按方言由参数对象构造
    }

    private void initDBListener() {
        if (this.listener != null) {
            this.listener.destroy();
            DBStatusListenerManager.unbindListener(this.comment, this.listener);
            if (this.definition != null) {
                DBStatusListenerManager.unbindListener(this.definition, this.listener);
            }
            if (this.advanced != null) {
                this.advanced.unbindChanged(this.listener);
            }
        }
        String name = (this.procedure == null ? "" : this.procedure.getSchema() + ":")
                + (this.procedure == null ? "" : this.procedure.getName());
        this.listener = new DBStatusListener(name) {
            @Override
            public void changed(ObservableValue<?> observable, Object oldValue, Object newValue) {
                initChangedFlag();
            }
        };
        DBStatusListenerManager.bindListener(this.comment, this.listener);
        if (this.definition != null) {
            DBStatusListenerManager.bindListener(this.definition, this.listener);
        }
        this.paramTable.setStatusListener(this.listener);
        if (this.advanced != null) {
            this.advanced.bindChanged(this.listener);
        }
    }

    private void initChangedFlag() {
        if (!this.initiating) {
            this.unsaved = true;
            this.flushTab();
        }
    }

    /**
     * 执行 initInfo 操作。
     */
    protected void initInfo() {
        this.initiating = true;
        if (this.preview != null) {
            this.preview.setDialect(this.target.getDialect());
        }
        if (this.newData) {
            this.unsaved = true;
            this.comment.clear();
            if (this.definition != null) {
                this.definition.text(this.target.newProcedureDefinition());
                this.definition.forgetHistory();
            }
            this.paramTable.setItem(null);
            NodeGroupUtil.disappear(this.getTab(), "action3");
        } else {
            DBProcedure loaded = this.target.designSelectProcedure(this.procedure.getName(), this.specificName());
            // 过程已被删除或标识过期时查询不到，保留当前对象继续展示，避免后续空指针
            if (loaded != null) {
                this.procedure = loaded;
            }
            DBRoutine rs = this.procedure instanceof DBRoutine s ? s : null;
            this.comment.text(rs == null ? null : rs.getComment());
            if (this.definition != null) {
                this.definition.text(rs == null ? null : rs.getDefinition());
                this.definition.forgetHistory();
            }
            if (rs != null) {
                this.paramTable.setItem(routineParams(rs));
            }
            NodeGroupUtil.display(this.getTab(), "action3");
        }
        if (this.advanced != null) {
            this.advanced.init(this.target, (DBRoutine) this.procedure, this.newData);
        }
        FXUtil.runPulse(() -> this.initiating = false);
    }

    @SuppressWarnings("unchecked")
    private java.util.List<DBObject> routineParams(DBRoutine routine) {
        Object params = null;
        try {
            params = routine.getClass().getMethod("getParams").invoke(routine);
        } catch (Exception ignored) {
        }
        return params instanceof java.util.List<?> list ? (java.util.List<DBObject>) list : null;
    }

    @FXML
    private void refresh() {
        if (!MessageBox.confirm(ShellI18nHelper.confirmRefreshData(), this.getWindow())) {
            return;
        }
        try {
            this.init(this.procedure, this.target);
            this.flushTab();
        } catch (Exception ex) {
            MessageBox.exception(ex, this.getWindow());
        }
    }

    @FXML
    private void save() {
        StageManager.showMask(this.getWindow(), this::doSave);
    }

    private void doSave() {
        try {
            DBProcedure temp = this.tempData();
            if (this.advanced != null) {
                String validation = this.advanced.validate(temp instanceof DBRoutine rs ? rs : null);
                if (StringUtil.isNotBlank(validation)) {
                    MessageBox.error(validation, this.getWindow());
                    return;
                }
            }
            if (this.newData) {
                this.procedureName = MessageBox.prompt(I18nHelper.pleaseInputProcedureName(), this.procedureName, this.getWindow());
                if (this.procedureName == null) {
                    return;
                }
                temp.setName(this.procedureName);
            } else {
                this.procedureName = temp.getName();
            }
            if (this.newData) {
                String specificName = this.target.designCreateProcedure(temp);
                DBProcedure created = this.target.designSelectProcedure(this.procedureName, specificName);
                // 同步新对象标识，避免 initInfo 按纯函数名回读命中旧重载
                if (created instanceof DBRoutine createdRoutine && temp instanceof DBRoutine tempRoutine) {
                    tempRoutine.setSpecificName(createdRoutine.getSpecificName());
                }
                this.target.addProcedureNode(created);
                this.initDBListener();
            } else {
                this.target.designAlertProcedure(temp);
                // 发布结构变更事件刷新树节点：重建过程会更换 OID，不刷新会保留旧标识
                if (this.target instanceof ShellDBTreeItem<?, ?> item) {
                    ShellDBProcedureEventUtil.procedureAlerted(temp, item);
                }
            }
            this.unsaved = false;
            this.newData = false;
            this.procedure = temp;
            this.initInfo();
            this.paramTable.reset();
            this.initPreview();
        } catch (Exception ex) {
            MessageBox.exception(ex, this.getWindow());
        } finally {
            this.flushTab();
        }
    }

    private DBProcedure tempData() {
        DBProcedure temp = this.target.newProcedure();
        if (this.procedure != null) {
            temp.setName(this.procedure.getName());
            if (StringUtil.isNotBlank(this.procedure.getDbName())) {
                temp.setDbName(this.procedure.getDbName());
            }
            if (StringUtil.isNotBlank(this.procedure.getSchema())) {
                temp.setSchema(this.procedure.getSchema());
            }
        }
        temp.setParams(this.tableParams());
        if (StringUtil.isNotBlank(this.specificName())) {
            temp.setSpecificName(this.specificName());
        }
        temp.setDefinition(this.definition == null ? null : this.definition.getTextTrim());
        temp.setComment(this.comment.getTextTrim());
        if (this.advanced != null) {
            this.advanced.apply(temp);
        }
        return temp;
    }

    private java.util.List<DBRoutineParam> tableParams() {
        java.util.List<DBRoutineParam> params = new java.util.ArrayList<>();
        for (DBObject item : this.paramTable.itemList()) {
            if (item instanceof DBRoutineParam param) {
                params.add(param);
            }
        }
        return params;
    }

    private void initPreview() {
        if (this.preview == null) {
            return;
        }
        DBProcedure temp = this.tempData();
        String sql;
        if (this.newData) {
            DBProcedureCreateParam<DBProcedure> param = new DBProcedureCreateParam<>(this.target.dbName(), this.target.schema());
            param.setProcedure(temp);
            if (StringUtil.isBlank(param.getProcedureName())) {
                param.setProcedureName("Unnamed_Procedure");
            }
            sql = this.target.createProcedureSql(param);
        } else {
            DBProcedureAlertParam<DBProcedure> param = new DBProcedureAlertParam<>(this.target.dbName(), this.target.schema());
            param.setProcedure(temp);
            sql = this.target.alertProcedureSql(param);
        }
        this.preview.text(sql);
    }

    @FXML
    private void addParam() {
        if (!this.target.supportRoutineParams()) {
            return;
        }
        try {
            DBRoutineParam param = this.target.newRoutineParam(false);
            this.target.initRoutineParam(param, false);
            param.setCreated(true);
            this.paramTable.addItem((DBObject) param);
            this.paramTable.selectLast();
        } catch (Exception ex) {
            MessageBox.exception(ex, this.getWindow());
        }
    }

    @FXML
    private void deleteParam() {
        try {
            DBObject selected = this.paramTable.getSelectedItem();
            DBRoutineParam param = selected instanceof DBRoutineParam p ? p : null;
            if (param != null) {
                if (!param.isCreated() && !MessageBox.confirm(ShellI18nHelper.confirmDelete(param.getName()), this.getWindow())) {
                    return;
                }
                this.paramTable.getItems().remove(selected);
                if (param.isCreated()) {
                    this.paramTable.removeItem(selected);
                } else {
                    param.setDeleted(true);
                }
            }
        } catch (Exception ex) {
            MessageBox.exception(ex, this.getWindow());
        }
    }

    @FXML
    private void moveParamUp() {
        try {
            TableViewUtil.moveUp(this.paramTable);
        } catch (Exception ex) {
            MessageBox.exception(ex, this.getWindow());
        }
    }

    @FXML
    private void moveParamDown() {
        try {
            TableViewUtil.moveDown(this.paramTable);
        } catch (Exception ex) {
            MessageBox.exception(ex, this.getWindow());
        }
    }

    /**
     * 获取Procedure。
     *
     * @return 处理结果。
     */
    public DBProcedure getProcedure() {
        return this.procedure;
    }

    /**
     * 获取具体名称（DB2 重载例程用，其余方言返回空）
     *
     * @return 具体名称
     */
    public String specificName() {
        return this.procedure instanceof DBRoutine rs && StringUtil.isNotBlank(rs.getSpecificName())
                ? rs.getSpecificName() : null;
    }

    /**
     * 获取目标。
     *
     * @return 处理结果。
     */
    public ShellProcedureTarget<?> getTarget() {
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

    /**
     * 设置Unsaved。
     *
     * @param unsaved 参数 unsaved。
     */
    public void setUnsaved(boolean unsaved) {
        this.unsaved = unsaved;
    }

    @Override
    protected void bindListeners() {
        super.bindListeners();
        this.paramTable.itemList().addListener((ListChangeListener<DBObject>) c -> {
            while (c.next() && (c.wasAdded() || c.wasReplaced())) {
                this.initParamClient();
            }
        });
        this.initParamClient();

        NodeUtil.nodeOnCtrlS(this.getTab() == null ? null : this.getTab().getContent(), this::save);
        if (this.definition != null) {
            NodeUtil.nodeOnCtrlS(this.definition, this::save);
        }
        NodeUtil.nodeOnCtrlS(this.comment, this::save);
        NodeUtil.nodeOnCtrlS(this.preview, this::save);
        this.paramTable.setCtrlSAction(this::save);

        this.tabPane.selectedItemChanged((observable, oldTab, newTab) -> {
            if (newTab == this.paramsTab) {
                NodeGroupUtil.display(this.getTab(), "param");
            } else {
                NodeGroupUtil.disappear(this.getTab(), "param");
            }
            if (newTab == this.previewTab) {
                this.initPreview();
            }
        });
    }

    private void initParamClient() {
        for (DBObject item : this.paramTable.itemList()) {
            if (item instanceof DBRoutineParam param) {
                this.target.initRoutineParam(param, false);
            }
        }
    }
}
