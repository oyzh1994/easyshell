package cn.oyzh.easyshell.tabs.sqlite.function;

import cn.oyzh.easyshell.event.db.function.ShellDBFunctionEventUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.fx.db.ShellDBEditor;
import cn.oyzh.easyshell.fx.sqlite.SQLiteFunctionKindComboBox;
import cn.oyzh.easyshell.fx.sqlite.SQLiteTableSelectTextField;
import cn.oyzh.easyshell.query.sqlite.ShellSqliteQueryEditor;
import cn.oyzh.easyshell.sqlite.object.SQLiteFunction;
import cn.oyzh.easyshell.sqlite.generator.function.SQLiteFunctionCreateSqlGenerator;
import cn.oyzh.easyshell.sqlite.object.SQLiteTable;
import cn.oyzh.easyshell.sqlite.ShellSqliteClient;
import cn.oyzh.easyshell.trees.sqlite.root.ShellSqliteRootTreeItem;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.ui.DBFiledTypeComboBox;
import cn.oyzh.fx.plus.gui.tabs.RichTabController;
import cn.oyzh.fx.plus.gui.tabs.RichTabPane;
import cn.oyzh.fx.plus.controls.box.FXVBox;
import cn.oyzh.fx.plus.controls.combo.FXComboBox;
import cn.oyzh.fx.plus.controls.tab.FixedTab;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.node.NodeUtil;
import cn.oyzh.fx.plus.window.StageManager;
import cn.oyzh.i18n.I18nHelper;
import cn.oyzh.i18n.I18nResourceBundle;
import javafx.fxml.FXML;

import java.util.List;
import java.util.Objects;

/**
 * SQLite 函数设计器控制器。
 *
 * <p>SQLite 不支持持久化存储函数，设计动作分别生成 SQL 表达式、表函数视图或生成列。</p>
 *
 * @since 2026-11-03
 *
 * @author oyzh
 */
public class ShellSqliteFunctionDesignTabController extends RichTabController {

    @FXML
    private SQLiteFunctionKindComboBox kind;

    @FXML
    private FXVBox expressionBox;

    @FXML
    private FXVBox viewDefinitionBox;

    @FXML
    private FXVBox generatedColumnBox;

    @FXML
    private SQLiteTableSelectTextField targetTable;

    @FXML
    private DBFiledTypeComboBox returnType;

    @FXML
    private FXComboBox<String> generatedStorage;

    @FXML
    private ShellSqliteQueryEditor expression;

    @FXML
    private ShellSqliteQueryEditor generatedExpression;

    @FXML
    private ShellSqliteQueryEditor definition;

    @FXML
    private ShellDBEditor preview;

    @FXML
    private RichTabPane tabPane;

    @FXML
    private FixedTab previewTab;

    private ShellSqliteClient client;

    private ShellSqliteRootTreeItem dbItem;

    private SQLiteFunction function;

    private String originalName;

    private String functionName;

    private boolean unsaved;

    /** 监听与补全是否已绑定；重命名重载会再次进入 doInit，重复绑定会让一次编辑触发多次 markUnsaved */
    private boolean listenersBound;

    /**
     * 初始化
     *
     * @param function 函数对象
     * @param dbItem   数据库树节点
     */
    public void init(SQLiteFunction function, ShellSqliteRootTreeItem dbItem) {
        StageManager.showMask(this.getWindow(), () -> this.doInit(function, dbItem));
    }

    /**
     * 重命名后按新名称原地重载。SQLite 函数页的所有加载都在 doInit 中完成，
     * 这里直接复用同一逻辑（不走遮罩），先更新函数名再由 doInit 重置名称字段并重载内容。
     */
    public void reloadRenamed(String newName) {
        if (this.function == null) {
            return;
        }
        this.function.setName(newName);
        this.doInit(this.function, this.dbItem);
    }

    /**
     * 执行初始化
     *
     * @param function 函数对象
     * @param dbItem   数据库树节点
     */
    private void doInit(SQLiteFunction function, ShellSqliteRootTreeItem dbItem) {
        this.dbItem = dbItem;
        this.client = dbItem.client();
        this.function = function == null ? new SQLiteFunction() : function;
        this.originalName = function == null ? null : function.getName();
        this.functionName = this.originalName;
        String functionKind = StringUtil.blankToDefault(this.function.getKind(), SQLiteFunction.KIND_SQL_EXPRESSION);
        this.kind.select(this.kind.getItems().contains(functionKind)
                ? functionKind : SQLiteFunction.KIND_SQL_EXPRESSION);
        this.targetTable.setTables(this.client.<SQLiteTable>selectTables(null, null)
                .stream()
                .map(SQLiteTable::getName)
                .toList());
        this.returnType.setDialect(DBDialect.SQLITE);
        this.generatedStorage.setItem(List.of("VIRTUAL", "STORED"));
        this.generatedStorage.value(StringUtil.blankToDefault(this.function.getGeneratedStorage(), "VIRTUAL"));
        this.targetTable.text(StringUtil.blankToDefault(this.function.getTargetTable(), ""));
        String returnType = StringUtil.blankToDefault(this.function.getReturnType(), "TEXT");
        if (!this.returnType.getItems().contains(returnType)) {
            this.returnType.addItem(returnType);
        }
        this.returnType.select(returnType);
        String expressionValue = StringUtil.blankToDefault(this.function.getExpression(), "");
        if (SQLiteFunction.KIND_GENERATED_COLUMN.equals(functionKind)) {
            this.generatedExpression.text(expressionValue);
        } else {
            this.expression.text(expressionValue);
        }
        this.definition.text(StringUtil.blankToDefault(this.function.getDefinition(), ""));
        this.expression.forgetHistory();
        this.generatedExpression.forgetHistory();
        this.definition.forgetHistory();
        this.unsaved = function == null;
        this.updateKindLayout();
        // 补全与监听只绑定一次：重命名重载会再次进入 doInit，重复绑定会让一次编辑触发多次 markUnsaved。
        // 补全需要连接的库/模式上下文，否则候选里只有关键字、搜不到表；三个 SQL 编辑器
        // （expression / generatedExpression / definition）都必须绑定，漏掉的默认页会只提示关键字、搜不到表和视图。
        if (!this.listenersBound) {
            this.listenersBound = true;
            this.expression.bindCompletion(dbItem);
            this.generatedExpression.bindCompletion(dbItem);
            this.definition.bindCompletion(dbItem);
            this.kind.valueProperty().addListener((observable, oldValue, newValue) -> {
                this.updateKindLayout();
                this.markUnsaved();
            });
            this.targetTable.textProperty().addListener((observable, oldValue, newValue) -> this.markUnsaved());
            this.returnType.selectedItemProperty().addListener((observable, oldValue, newValue) -> this.markUnsaved());
            this.generatedStorage.valueProperty().addListener((observable, oldValue, newValue) -> this.markUnsaved());
            this.expression.textProperty().addListener((observable, oldValue, newValue) -> this.markUnsaved());
            this.generatedExpression.textProperty().addListener((observable, oldValue, newValue) -> this.markUnsaved());
            this.definition.textProperty().addListener((observable, oldValue, newValue) -> this.markUnsaved());
        }
    }

    /**
     * 执行markUnsaved处理
     */
    private void markUnsaved() {
        this.unsaved = true;
        this.flushTab();
    }

    /**
     * 更新KindLayout
     */
    private void updateKindLayout() {
        String kind = this.kind.getValue();
        boolean tableView = SQLiteFunction.KIND_TABLE_VIEW.equals(kind);
        boolean generatedColumn = SQLiteFunction.KIND_GENERATED_COLUMN.equals(kind);
        NodeUtil.disappear(this.expressionBox);
        NodeUtil.disappear(this.viewDefinitionBox);
        NodeUtil.disappear(this.generatedColumnBox);
        if (tableView) {
            NodeUtil.display(this.viewDefinitionBox);
        } else if (generatedColumn) {
            NodeUtil.display(this.generatedColumnBox);
        } else {
            NodeUtil.display(this.expressionBox);
        }
        String hintKey;
        if (tableView) {
            hintKey = "shell.sqlite.function.hint.tableView";
        } else if (generatedColumn) {
            hintKey = "shell.sqlite.function.hint.generatedColumn";
        } else {
            hintKey = "shell.sqlite.function.hint.expression";
        }
        this.kind.setTipText(I18nResourceBundle.i18nString(hintKey));
    }

    /**
     * 构建Function
     *
     * @param name 名称
     * @return 处理结果
     */
    private SQLiteFunction buildFunction(String name) {
        SQLiteFunction result = new SQLiteFunction();
        result.setKind(this.kind.getValue());
        result.setName(name);
        if (SQLiteFunction.KIND_GENERATED_COLUMN.equals(this.kind.getValue())) {
            result.setTargetTable(this.targetTable.getText());
            result.setExpression(this.generatedExpression.getText());
            result.setGeneratedStorage(this.generatedStorage.getValue());
            result.setReturnType(Objects.toString(this.returnType.getSelectedItem(), ""));
        } else if (SQLiteFunction.KIND_TABLE_VIEW.equals(this.kind.getValue())) {
            result.setDefinition(this.definition.getText());
        } else {
            result.setExpression(this.expression.getText());
        }
        return result;
    }

    /**
     * 初始化Preview
     */
    private void initPreview() {
        try {
            String name = StringUtil.blankToDefault(this.functionName, "Unnamed_Function");
            this.preview.text(SQLiteFunctionCreateSqlGenerator.createFunction(this.buildFunction(name)));
        } catch (Exception ex) {
            MessageBox.exception(ex, this.getWindow());
        }
    }

    /**
     * 保存
     */
    @FXML
    private void save() {
        try {
            String targetName = this.originalName;
            if (StringUtil.isBlank(targetName)) {
                targetName = MessageBox.prompt(I18nHelper.pleaseInputFunctionName(),
                        this.functionName, this.getWindow());
                if (targetName == null) {
                    return;
                }
                targetName = targetName.trim();
                if (StringUtil.isBlank(targetName)) {
                    MessageBox.warn(I18nHelper.pleaseInputFunctionName(), this.getWindow());
                    return;
                }
                // 与其它数据库一致：拿到名称后即便保存失败也保留，下次保存不用重新输入
                this.functionName = targetName;
                this.flushTab();
            }
            SQLiteFunction target = this.buildFunction(targetName);
            String previousName = this.originalName;
            this.client.saveFunction(null, null, previousName, target);
            this.function = target;
            this.originalName = targetName;
            this.functionName = targetName;
            this.unsaved = false;
            // 与其它数据库一致：新建发布新增事件、修改发布结构变更事件，树分组与缓存均由事件订阅方刷新
            if (StringUtil.isBlank(previousName)) {
                ShellDBFunctionEventUtil.functionAdded(target, this.dbItem);
            } else {
                ShellDBFunctionEventUtil.functionAlerted(target, this.dbItem);
            }
            this.initPreview();
            this.flushTab();
        } catch (Exception ex) {
            MessageBox.exception(ex, this.getWindow());
        }
    }

    /**
     * 获取函数名称
     *
     * @return 函数名称
     */
    public String functionName() {
        return this.functionName;
    }

    /**
     * 是否未保存
     *
     * @return 是否未保存
     */
    public boolean isUnsaved() {
        return this.unsaved;
    }

    /**
     * 获取数据库树节点
     *
     * @return 数据库树节点
     */
    public ShellSqliteRootTreeItem getDbItem() {
        return this.dbItem;
    }

    @Override
    protected void bindListeners() {
        super.bindListeners();
        NodeUtil.nodeOnCtrlS(this.getTab() == null ? null : this.getTab().getContent(), this::save);
        NodeUtil.nodeOnCtrlS(this.expression, this::save);
        NodeUtil.nodeOnCtrlS(this.generatedExpression, this::save);
        NodeUtil.nodeOnCtrlS(this.definition, this::save);
        NodeUtil.nodeOnCtrlS(this.targetTable, this::save);
        NodeUtil.nodeOnCtrlS(this.returnType, this::save);
        NodeUtil.nodeOnCtrlS(this.generatedStorage, this::save);
        NodeUtil.nodeOnCtrlS(this.preview, this::save);
        this.tabPane.selectedItemChanged((observable, oldTab, newTab) -> {
            if (newTab == this.previewTab) {
                this.initPreview();
            }
        });
    }
}
