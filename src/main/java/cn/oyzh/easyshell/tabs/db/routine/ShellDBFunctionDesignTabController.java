package cn.oyzh.easyshell.tabs.db.routine;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db.routine.ShellFunctionTarget;
import cn.oyzh.easyshell.event.db.function.ShellDBFunctionEventUtil;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.easyshell.fx.db.ShellDBEnumTextFiled;
import cn.oyzh.easyshell.query.ShellQueryEditor;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.db.listener.DBStatusListener;
import cn.oyzh.fx.db.listener.DBStatusListenerManager;
import cn.oyzh.fx.db.object.DBObject;
import cn.oyzh.fx.db.param.DBFunctionAlertParam;
import cn.oyzh.fx.db.param.DBFunctionCreateParam;
import cn.oyzh.fx.db.routine.DBFunction;
import cn.oyzh.fx.db.routine.DBRoutine;
import cn.oyzh.fx.db.routine.DBRoutineParam;
import cn.oyzh.fx.db.ui.DBCharsetComboBox;
import cn.oyzh.fx.db.ui.DBFiledTypeComboBox;
import cn.oyzh.fx.db.ui.DBStatusTableView;
import cn.oyzh.fx.plus.gui.tabs.RichTabController;
import cn.oyzh.fx.plus.gui.text.field.NumberTextField;
import cn.oyzh.fx.plus.controls.box.FXHBox;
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
 * 统一函数设计页控制器。
 * <p>
 * 定义、参数、返回值、注释为公共区；高级特性由 {@link ShellFunctionTarget#functionAdvancedFxml()}
 * 指向的方言面板动态加载；编辑器、SQL 预览、CRUD 由 Target 按方言分派。
 *
 * @author oyzh
 * @since 2026-12-11
 */
public class ShellDBFunctionDesignTabController extends RichTabController {

    /**
     * 定义编辑器所在页签（运行时填充编辑器）
     */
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
    private FXTableColumn<?, ?> nameColumn;

    @FXML
    private FXTableColumn<?, ?> typeColumn;

    @FXML
    private FXTableColumn<?, ?> modeColumn;

    @FXML
    private FXTableColumn<?, ?> sizeColumn;

    @FXML
    private FXTableColumn<?, ?> digitsColumn;

    @FXML
    private FXTableColumn<?, ?> charsetColumn;

    @FXML
    private FXTableColumn<?, ?> collationColumn;

    @FXML
    private FXTableColumn<?, ?> valueColumn;

    @FXML
    private DBFiledTypeComboBox returnType;

    @FXML
    private NumberTextField returnSize;

    @FXML
    private NumberTextField returnDigits;

    /**
     * 返回值字符集整行（标签 + 下拉框），无字符集能力时整行隐藏
     */
    @FXML
    private FXHBox returnCharsetBox;

    @FXML
    private DBCharsetComboBox returnCharset;

    @FXML
    private ShellDBEnumTextFiled returnValues;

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
     * 函数对象
     */
    private DBFunction function;

    /**
     * 设计目标
     */
    private ShellFunctionTarget<?> target;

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
    private String functionName;

    /**
     * 初始化
     *
     * @param function 函数对象
     * @param target   设计目标
     */
    public void init(DBFunction function, ShellFunctionTarget<?> target) {
        this.function = function;
        this.target = target;
        this.newData = function == null || function.isNew();
        if (this.function == null) {
            this.function = this.target.newFunction();
        }
        // showMask 的回调由遮罩在后台线程执行，doInit 内部直接操作 JavaFX 控件
        // （TableColumn#setVisible、编辑器与参数表填充等）。保留原 doInit 实现，
        // 在这里把回调整体切回 FX 线程，避免初始化阶段抛 Not on FX application thread。
        StageManager.showMask(this.getWindow(), () -> FXUtil.runWait(this::doInit));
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
        if (this.function == null) {
            return;
        }
        this.function.setName(newName);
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

    /**
     * 初始化定义编辑器
     */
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

    /**
     * 初始化方言高级面板
     */
    private void initAdvancedPane() {
        this.advancedBox.clearChild();
        this.advanced = null;
        String fxml = this.target.functionAdvancedFxml();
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

    /**
     * 按方言调整参数表列显隐
     */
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
        // 函数/过程参数表统一展示 mode 列；函数下拉只给 IN（由参数对象按 functionParam 构造）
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
        String name = (this.function == null ? "" : this.function.getSchema() + ":")
                + (this.function == null ? "" : this.function.getName());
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
        this.returnType.setDialect(this.target.getDialect());
        if (this.preview != null) {
            this.preview.setDialect(this.target.getDialect());
        }
        if (this.newData) {
            this.unsaved = true;
            this.comment.clear();
            if (this.definition != null) {
                this.definition.text(this.target.newFunctionDefinition());
                this.definition.forgetHistory();
            }
            this.paramTable.setItem(null);
            NodeGroupUtil.disappear(this.getTab(), "action3");
        } else {
            DBFunction loaded = this.target.designSelectFunction(this.function.getName(), this.specificName());
            // 函数已被删除或标识过期时查询不到，保留当前对象继续展示，
            // 避免后续 advanced.init 等位置拿到 null 抛空指针
            if (loaded != null) {
                this.function = loaded;
            }
            DBRoutine rs = this.function instanceof DBRoutine s ? s : null;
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
        this.initReturnInfo();
        if (this.advanced != null) {
            this.advanced.init(this.target, (DBRoutine) this.function, this.newData);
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

    /**
     * 初始化返回值区（读取公共参数字段并按类型启用）
     */
    private void initReturnInfo() {
        DBRoutineParam rp = this.function == null ? null : this.target.getReturnParam(this.function);
        if (rp != null) {
            this.returnType.select(rp.getType());
            if (rp.getSize() != null) {
                this.returnSize.setValue(rp.getSize());
            }
            if (rp.getDigits() != null) {
                this.returnDigits.setValue(rp.getDigits());
            }
            if (StringUtil.isNotBlank(rp.getCharset())) {
                this.returnCharset.select(rp.getCharset());
            }
            if (StringUtil.isNotBlank(rp.getValue())) {
                this.returnValues.setValues(java.util.List.of(rp.getValue().split(",")));
            }
        }
        // 即使方言无返回值参数，也要按能力隐藏字符集整行，避免留下禁用占位。
        this.applyReturnEnable();
    }

    /**
     * 按方言能力与返回值类型启用/禁用长度、小数、字符集、值字段。
     * <p>
     * 字符集整行（标签+下拉框）在无字符集方言或类型不支持时直接隐藏，
     * 而不是留下灰色的禁用控件。
     */
    private void applyReturnEnable() {
        String type = this.returnType.getValue();
        boolean charset = showReturnCharsetRow(this.target.showCharsetColumns(), this.returnType.supportCharset());
        boolean size = this.returnType.supportSize();
        boolean digits = this.returnType.supportDigits();
        boolean value = this.returnType.supportValue();
        this.returnCharset.setDisable(!charset);
        this.returnSize.setDisable(!size);
        this.returnDigits.setDisable(!digits);
        this.returnValues.setDisable(!value);
        this.returnCharsetBox.setVisible(charset);
        this.returnCharsetBox.setManaged(charset);
        if (StringUtil.isBlank(type)) {
            this.returnSize.setDisable(true);
            this.returnDigits.setDisable(true);
            this.returnValues.setDisable(true);
        }
    }

    /**
     * 返回值字符集整行是否可见：方言支持字符集列且当前类型支持字符集。
     *
     * @param dialectSupportsCharset 方言是否支持字符集列（MySQL/MariaDB 为 true）
     * @param typeSupportsCharset    当前返回值类型是否支持字符集
     * @return 是否展示字符集整行
     */
    static boolean showReturnCharsetRow(boolean dialectSupportsCharset, boolean typeSupportsCharset) {
        return dialectSupportsCharset && typeSupportsCharset;
    }

    @FXML
    private void refresh() {
        if (!MessageBox.confirm(ShellI18nHelper.confirmRefreshData(), this.getWindow())) {
            return;
        }
        try {
            this.init(this.function, this.target);
            this.flushTab();
        } catch (Exception ex) {
            MessageBox.exception(ex, this.getWindow());
        }
    }

    @FXML
    private void save() {
        // 与 init 同理：doSave 会读取输入控件、弹输入框、回读函数并刷新树/参数表，
        // 全部属于 FX 线程操作；保存失败时尤其不能让后续 initInfo 在后台线程崩溃，
        // 否则 ORA-00955 提示会被 Not on FX application thread 级联异常淹没。
        StageManager.showMask(this.getWindow(), this::doSave);
    }

    private void doSave() {
        try {
            DBFunction temp = this.tempData();
            if (this.advanced != null) {
                String validation = this.advanced.validate(temp instanceof DBRoutine rs ? rs : null);
                if (StringUtil.isNotBlank(validation)) {
                    MessageBox.error(validation, this.getWindow());
                    return;
                }
            }
            String functionValidation = this.target.validateFunction(temp);
            if (StringUtil.isNotBlank(functionValidation)) {
                MessageBox.error(functionValidation, this.getWindow());
                return;
            }
            if (this.newData) {
                this.functionName = MessageBox.prompt(I18nHelper.pleaseInputFunctionName(), this.functionName, this.getWindow());
                if (this.functionName == null) {
                    return;
                }
                temp.setName(this.functionName);
            } else {
                this.functionName = temp.getName();
            }
            if (this.newData) {
                String specificName = this.target.designCreateFunction(temp);
                DBFunction created = this.target.designSelectFunction(this.functionName, specificName);
                // 同步新对象标识，避免 initInfo 按纯函数名回读命中旧重载
                if (created instanceof DBRoutine createdRoutine && temp instanceof DBRoutine tempRoutine) {
                    tempRoutine.setSpecificName(createdRoutine.getSpecificName());
                }
                this.target.getFunctionTypeChild().addFunction(created);
                this.initDBListener();
            } else {
                this.target.designAlertFunction(temp);
                // 发布结构变更事件刷新树节点：openGauss 等方言重建函数会更换 OID，
                // 树节点不刷新会保留旧标识，再次从树打开设计页时会查询不到函数
                if (this.target instanceof ShellDBTreeItem<?, ?> item) {
                    ShellDBFunctionEventUtil.functionAlerted(temp, item);
                }
            }
            this.unsaved = false;
            this.newData = false;
            this.function = temp;
            this.initInfo();
            this.paramTable.reset();
            this.initPreview();
        } catch (Exception ex) {
            MessageBox.exception(ex, this.getWindow());
        } finally {
            this.flushTab();
        }
    }

    private DBFunction tempData() {
        DBFunction temp = this.target.newFunction();
        if (this.function != null) {
            temp.setName(this.function.getName());
            if (StringUtil.isNotBlank(this.function.getDbName())) {
                temp.setDbName(this.function.getDbName());
            }
            if (StringUtil.isNotBlank(this.function.getSchema())) {
                temp.setSchema(this.function.getSchema());
            }
        }
        temp.setParams(this.tableParams());
        if (StringUtil.isNotBlank(this.specificName())) {
            temp.setSpecificName(this.specificName());
        }
        String definition = this.definition == null ? null : this.definition.getTextTrim();
        temp.setDefinition(this.target.normalizeFunctionDefinition(temp, definition));
        temp.setComment(this.comment.getTextTrim());
        if (this.advanced != null) {
            this.advanced.apply(temp);
        }
        if (!this.newData) {
            this.target.applyOriginalFunctionParams(temp, this.function);
        }
        this.target.setReturnParam(temp, this.buildReturnParam());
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

    private DBRoutineParam buildReturnParam() {
        try {
            DBRoutineParam rp = this.target.newReturnParam();
            rp.setType(this.returnType.getValue());
            if (this.returnSize.isEnable()) {
                rp.setSize(this.returnSize.getIntValue());
            }
            if (this.returnDigits.isEnable()) {
                rp.setDigits(this.returnDigits.getIntValue());
            }
            if (this.returnCharset.isEnable()) {
                rp.setCharset(this.returnCharset.getSelectedItem());
            }
            if (this.returnValues.isEnable() && StringUtil.isNotBlank(this.returnValues.getTextTrim())) {
                rp.setValue(this.returnValues.getTextTrim());
            }
            return rp;
        } catch (UnsupportedOperationException ignore) {
        }
        return null;
    }

    private void initPreview() {
        if (this.preview == null) {
            return;
        }
        DBFunction temp = this.tempData();
        String sql;
        if (this.newData) {
            DBFunctionCreateParam<DBFunction> param = new DBFunctionCreateParam<>(this.target.dbName(), this.target.schema());
            param.setFunction(temp);
            if (StringUtil.isBlank(param.getFunctionName())) {
                param.setFunctionName("Unnamed_Function");
            }
            sql = this.target.createFunctionSql(param);
        } else {
            DBFunctionAlertParam<DBFunction> param = new DBFunctionAlertParam<>(this.target.dbName(), this.target.schema());
            param.setFunction(temp);
            sql = this.target.alertFunctionSql(param);
        }
        this.preview.text(sql);
    }

    @FXML
    private void addParam() {
        if (!this.target.supportRoutineParams()) {
            return;
        }
        try {
            DBRoutineParam param = this.target.newRoutineParam(true);
            this.target.initRoutineParam(param, true);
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
     * 获取Function。
     *
     * @return 处理结果。
     */
    public DBFunction getFunction() {
        return this.function;
    }

    /**
     * 获取具体名称（DB2 重载例程用，其余方言返回空）
     *
     * @return 具体名称
     */
    public String specificName() {
        return this.function instanceof DBRoutine rs && StringUtil.isNotBlank(rs.getSpecificName())
                ? rs.getSpecificName() : null;
    }

    /**
     * 获取目标。
     *
     * @return 处理结果。
     */
    public ShellFunctionTarget<?> getTarget() {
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

        this.returnType.selectedItemChanged((observable, oldValue, newValue) -> this.applyReturnEnable());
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
                this.target.initRoutineParam(param, true);
            }
        }
    }
}
