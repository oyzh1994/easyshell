package cn.oyzh.easyshell.postgresql.tabs.table;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.postgresql.ShellPostgresqlClient;
import cn.oyzh.easyshell.postgresql.object.PostgresqlColumn;
import cn.oyzh.easyshell.postgresql.util.ShellPostgresqlColumnUtil;
import cn.oyzh.easyshell.fx.db.record.ShellDBAoutoIncrementTypeComboBox;
import cn.oyzh.easyshell.fx.db.ShellDBColumnKindComboBox;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.easyshell.fx.db.table.ShellDBDefaultValueTextFiled;
import cn.oyzh.easyshell.fx.db.ShellDBEnumTextFiled;
import cn.oyzh.fx.gui.tabs.SubTabController;
import cn.oyzh.fx.gui.text.field.ClearableTextField;
import cn.oyzh.fx.gui.text.field.NumberTextField;
import cn.oyzh.fx.plus.controls.box.FXHBox;
import cn.oyzh.fx.plus.controls.button.FXCheckBox;
import cn.oyzh.fx.plus.controls.combo.FXComboBox;
import cn.oyzh.fx.plus.information.MessageBox;
import javafx.beans.value.ChangeListener;
import javafx.beans.value.ObservableValue;
import javafx.fxml.FXML;

import java.net.URL;
import java.util.List;
import java.util.ResourceBundle;

/**
 * 字段配置弹窗
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class ShellPostgresqlTableColumnExtraController extends SubTabController {

    /**
     * 默认值组件
     */
    @FXML
    private FXHBox defaultValueBox;

    /**
     * 默认值
     */
    @FXML
    private ShellDBDefaultValueTextFiled defaultValue;

    /**
     * 字段值组件
     */
    @FXML
    private FXHBox valueBox;

    /**
     * 字段值
     */
    @FXML
    private ShellDBEnumTextFiled value;

    /**
     * 主键长度组件
     */
    @FXML
    private FXHBox primaryKeySizeBox;

    /**
     * 主键长度
     */
    @FXML
    private NumberTextField primaryKeySize;

    /**
     * 自动递增组件
     */
    @FXML
    private FXHBox autoIncrementBox;

    /**
     * 自动递增
     */
    @FXML
    private FXCheckBox autoIncrement;

    /**
     * 自动递增类型
     */
    @FXML
    private ShellDBAoutoIncrementTypeComboBox autoIncrementType;

    /**
     * 无符号组件
     */
    @FXML
    private FXHBox unsignedBox;

    /**
     * 无符号
     */
    @FXML
    private FXCheckBox unsigned;

    /**
     * 根据当前时间戳更新组件
     */
    @FXML
    private FXHBox currentTimestampBox;

    /**
     * 根据当前时间戳更新
     */
    @FXML
    private FXCheckBox currentTimestamp;

    /**
     * 字段类型组件
     */
    @FXML
    private FXHBox columnKindBox;

    /**
     * 字段类型（普通列/生成列）
     */
    @FXML
    private ShellDBColumnKindComboBox columnKind;

    /**
     * 生成列表达式组件
     */
    @FXML
    private FXHBox generatedExpressionBox;

    /**
     * 生成列表达式
     */
    @FXML
    private ClearableTextField generatedExpression;

    /**
     * 生成列存储方式组件
     */
    @FXML
    private FXHBox generatedStorageBox;

    /**
     * 生成列存储方式
     */
    @FXML
    private FXComboBox<String> generatedStorage;

    /**
     * db字段
     */
    private PostgresqlColumn column;

    /**
     * db客户端
     */
    private ShellPostgresqlClient dbClient;

    /**
     * 应用
     */
    private void apply() {
        try {
            if (this.ignoreChanged) {
                return;
            }
            // 值处理
            if (this.valueBox.isVisible()) {
                this.column.setValue(this.value.getTextTrim());
            }
            // 无符号处理
            if (this.unsignedBox.isVisible()) {
                this.column.setUnsigned(this.unsigned.isSelected());
            }
            // 生成列处理
            if (this.columnKindBox.isVisible()) {
                boolean generated = this.generatedKindSelected();
                this.column.setGenerated(generated);
                if (generated) {
                    this.column.setGeneratedExpression(this.generatedExpression.getTextTrim());
                    this.column.setGeneratedStorage(this.generatedStorage.getValue());
                }
                this.column.normalizeGeneratedAttributes();
            }
            // 默认值处理
            if (this.defaultValueBox.isVisible()) {
                this.column.setDefaultValue(this.defaultValue.getValue());
            }
            // 自动递增处理
            if (this.autoIncrementBox.isVisible()) {
                this.column.setAutoIncrement(this.autoIncrement.isSelected());
                this.column.setAutoIncrementType(this.autoIncrementType.getSelectedItem());
            }
            // 主键长度处理
            if (this.primaryKeySizeBox.isVisible()) {
                this.column.setPrimaryKeySize(this.primaryKeySize.getIntValue());
            }
            // 根据时间戳更新处理
            if (this.currentTimestampBox.isVisible()) {
                this.column.setUpdateOnCurrentTimestamp(this.currentTimestamp.isSelected());
            }
        } catch (Exception ex) {
            MessageBox.exception(ex, this.getWindow());
        }
    }

    /**
     * 忽略变更标志
     */
    private boolean ignoreChanged = false;

    /**
     * 字段类型监听器
     * <p>
     * 必须持有同一个监听器实例：方法引用每次求值都是新对象，取不到旧监听器也就移除不掉，
     * 会在切换字段时不断累积。
     */
    private final ChangeListener<String> typeListener = this::listenColumnTypeChanged;

    @Override
    protected void bindListeners() {
        super.bindListeners();
        // 无符号变化事件
        this.unsigned.selectedChanged((observable, oldValue, newValue) -> this.apply());
        // 值变化事件
        this.value.addTextChangeListener((observable, oldValue, newValue) -> this.apply());
        // 自动递增变化事件
        this.autoIncrement.selectedChanged((observable, oldValue, newValue) -> this.apply());
        // 自动递增类型变化事件
        this.autoIncrementType.selectedItemChanged((observable, oldValue, newValue) -> this.apply());
        // 当前时间戳变化事件
        this.currentTimestamp.selectedChanged((observable, oldValue, newValue) -> this.apply());
        // 默认值变化事件
        this.defaultValue.addTextChangeListener((observable, oldValue, newValue) -> this.apply());
        // 字段类型变化事件
        this.columnKind.selectedItemChanged((observable, oldValue, newValue) -> this.onColumnKindChanged());
        // 生成列表达式变化事件
        this.generatedExpression.addTextChangeListener((observable, oldValue, newValue) -> this.apply());
        // 生成列存储方式变化事件
        this.generatedStorage.valueProperty().addListener((observable, oldValue, newValue) -> this.apply());
        // 键长度变化事件
        this.primaryKeySize.addTextChangeListener((observable, oldValue, newValue) -> this.apply());
    }

    /**
     * 执行初始化
     *
     * @param column   字段
     * @param dbClient 客户端
     */
    public void init(PostgresqlColumn column, ShellPostgresqlClient dbClient) {
        // 移除旧的监听器
        if (this.column != null) {
            this.column.typeProperty().removeListener(this.typeListener);
        }
        if (column == null) {
            return;
        }
        this.column = column;
        this.dbClient = dbClient;
        // 重置下拉选项会触发值变化事件，此处必须屏蔽变更回调，
        // 否则会拿上一个字段的控件状态（默认值、自增、键长度等）回写进新字段：
        // 表现为「点一下该行就变成已变更」，同时字段属性被悄悄改掉
        this.ignoreChanged = true;
        try {
            // 初始化自动递增类型下拉选项
            this.autoIncrementType.init(DBDialect.POSTGRESQL);
            this.doInit();
        } finally {
            this.ignoreChanged = false;
        }
        column.typeProperty().addListener(this.typeListener);
    }

    /**
     * 监听列类型变更
     *
     * @param observableValue 可观察值
     * @param s               参数
     * @param s1              参数
     */
    private void listenColumnTypeChanged(ObservableValue<? extends String> observableValue, String s, String s1) {
        this.doInit();
    }

    /**
     * 执行初始化
     */
    public void doInit() {
        this.ignoreChanged = true;
        // 值
        if (this.column.supportValue()) {
            this.valueBox.display();
            this.value.setValues(this.column.getValueList());
        } else {
            this.valueBox.disappear();
        }

        // 默认值
        if (this.column.supportDefaultValue()) {
            this.defaultValueBox.display();
            this.defaultValue.init(this.column, this.column.getDefaultValueString());
        } else {
            this.defaultValueBox.disappear();
        }

        // 自动递增
        if (this.column.supportAutoIncrement()) {
            this.autoIncrementBox.display();
            this.autoIncrement.setSelected(this.column.isAutoIncrement());
            String autoIncrementType = this.column.getAutoIncrementType();
            if (StringUtil.isNotBlank(autoIncrementType)) {
                if (ShellPostgresqlColumnUtil.isSerialType(autoIncrementType)) {
                    this.autoIncrementType.select(ShellPostgresqlColumnUtil.serialTypeFor(autoIncrementType));
                } else if (StringUtil.containsIgnoreCase(autoIncrementType, "ALWAYS")) {
                    this.autoIncrementType.select("GENERATED ALWAYS");
                } else {
                    this.autoIncrementType.select("GENERATED BY DEFAULT");
                }
            } else {
                this.autoIncrementType.selectFirst();
            }
        } else {
            this.autoIncrementBox.disappear();
        }

        // 无符号
        if (this.column.supportUnsigned()) {
            this.unsignedBox.display();
            this.unsigned.setSelected(this.column.isUnsigned());
        } else {
            this.unsignedBox.disappear();
        }

        // 主键长度
        if (this.column.isPrimaryKey() && this.column.supportKeySize()) {
            this.primaryKeySizeBox.display();
            if (this.column.getPrimaryKeySize() != null) {
                this.primaryKeySize.setValue(this.column.getPrimaryKeySize());
            }
        } else {
            this.primaryKeySizeBox.disappear();
        }

        // 根据时间戳更新
        if (this.column.supportTimestamp()) {
            this.currentTimestampBox.display();
            this.currentTimestamp.setSelected(this.column.isUpdateOnCurrentTimestamp());
        } else {
            this.currentTimestampBox.disappear();
        }

        // 生成列（放在最后，保证与生成列互斥的普通列属性被正确隐藏）
        if (this.column.supportGenerated()) {
            this.columnKind.select(this.column.isGenerated()
                    ? PostgresqlColumn.KIND_GENERATED : PostgresqlColumn.KIND_NORMAL);
            this.columnKindBox.display();
            this.generatedExpression.text(StringUtil.blankToDefault(this.column.getGeneratedExpression(), ""));
            this.generatedStorage.setItem(List.of(
                    PostgresqlColumn.STORAGE_STORED, PostgresqlColumn.STORAGE_VIRTUAL));
            this.generatedStorage.setValue(StringUtil.blankToDefault(
                    this.column.getGeneratedStorage(), PostgresqlColumn.STORAGE_STORED));
            this.updateKindLayout(this.column.isGenerated());
        } else {
            this.columnKind.clearSelection();
            this.columnKindBox.disappear();
            this.generatedExpressionBox.disappear();
            this.generatedStorageBox.disappear();
        }
        this.ignoreChanged = false;
    }

    /**
     * 是否选择了生成列
     *
     * @return 结果
     */
    private boolean generatedKindSelected() {
        return PostgresqlColumn.KIND_GENERATED.equals(this.columnKind.getValue());
    }

    /**
     * 处理生成列状态变化，隐藏与生成列互斥的普通列属性
     */
    private void onColumnKindChanged() {
        if (this.ignoreChanged || this.column == null) {
            return;
        }
        boolean generated = this.generatedKindSelected();
        this.ignoreChanged = true;
        try {
            if (generated) {
                this.defaultValue.clear();
                this.autoIncrement.setSelected(false);
                this.currentTimestamp.setSelected(false);
            } else {
                this.generatedExpression.clear();
                this.generatedStorage.setValue(PostgresqlColumn.STORAGE_STORED);
            }
            this.updateKindLayout(generated);
        } finally {
            this.ignoreChanged = false;
        }
        this.apply();
    }

    /**
     * 更新字段类型对应布局
     *
     * @param generated 是否生成列
     */
    private void updateKindLayout(boolean generated) {
        if (generated) {
            this.generatedExpressionBox.display();
            this.generatedStorageBox.display();
            this.defaultValueBox.disappear();
            this.autoIncrementBox.disappear();
            this.currentTimestampBox.disappear();
        } else {
            this.generatedExpressionBox.disappear();
            this.generatedStorageBox.disappear();
            if (this.column != null && this.column.supportDefaultValue()) {
                this.defaultValueBox.display();
            }
            if (this.column != null && this.column.supportAutoIncrement()) {
                this.autoIncrementBox.display();
            }
            if (this.column != null && this.column.supportTimestamp()) {
                this.currentTimestampBox.display();
            }
        }
    }

    @Override
    public void initialize(URL location, ResourceBundle resourceBundle) {
        this.valueBox.managedBindVisible();
        this.unsignedBox.managedBindVisible();
        this.defaultValueBox.managedBindVisible();
        this.columnKindBox.managedBindVisible();
        this.generatedExpressionBox.managedBindVisible();
        this.generatedStorageBox.managedBindVisible();
        this.autoIncrementBox.managedBindVisible();
        this.primaryKeySizeBox.managedBindVisible();
        this.currentTimestampBox.managedBindVisible();
    }
}
