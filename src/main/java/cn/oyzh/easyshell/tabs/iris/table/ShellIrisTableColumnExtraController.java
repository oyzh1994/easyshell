package cn.oyzh.easyshell.tabs.iris.table;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.iris.ShellIrisClient;
import cn.oyzh.easyshell.iris.object.IrisColumn;
import cn.oyzh.easyshell.fx.db.ShellDBEnumTextFiled;
import cn.oyzh.easyshell.tabs.db.table.ShellDBTableColumnExtraController;
import cn.oyzh.fx.plus.gui.text.field.NumberTextField;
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
 * @since 2026-12-30
 */
public class ShellIrisTableColumnExtraController extends ShellDBTableColumnExtraController<IrisColumn, ShellIrisClient> {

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
     * 应用
     */
    private void apply() {
        try {
            if (this.ignoreChanged) {
                return;
            }
            boolean generated = this.column.supportGenerated()
                    && IrisColumn.KIND_GENERATED.equals(this.columnKind.getValue());
            this.column.setGenerated(generated);
            if (generated) {
                this.column.setGeneratedExpression(this.generatedExpression.getTextTrim());
                this.column.setGeneratedStorage(StringUtil.blankToDefault(
                        this.generatedStorage.getValue(), "VIRTUAL"));
            } else if (this.column.getGeneratedExpression() != null) {
                this.column.setGeneratedExpression(null);
                this.column.setGeneratedStorage(null);
            }
            if (this.valueBox.isVisible()) {
                this.column.setValue(this.value.getTextTrim());
            }
            if (this.unsignedBox.isVisible()) {
                this.column.setUnsigned(this.unsigned.isSelected());
            }
            if (this.defaultValueBox.isVisible()) {
                this.column.setDefaultValue(this.defaultValue.getValue());
            }
            if (this.autoIncrementBox.isVisible()) {
                this.column.setAutoIncrement(this.autoIncrement.isSelected());
                this.column.setAutoIncrementType(
                        this.autoIncrement.isSelected() ? "AUTO_INCREMENT" : null);
            }
            if (this.primaryKeySizeBox.isVisible()) {
                this.column.setPrimaryKeySize(this.primaryKeySize.getIntValue());
            }
        } catch (Exception ex) {
            MessageBox.exception(ex, this.getWindow());
        }
    }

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
        this.unsigned.selectedChanged((observable, oldValue, newValue) -> this.apply());
        this.value.addTextChangeListener((observable, oldValue, newValue) -> this.apply());
        this.autoIncrement.selectedChanged((observable, oldValue, newValue) -> this.apply());
        this.currentTimestamp.selectedChanged((observable, oldValue, newValue) -> this.apply());
        this.defaultValue.addTextChangeListener((observable, oldValue, newValue) -> this.apply());
        this.primaryKeySize.addTextChangeListener((observable, oldValue, newValue) -> this.apply());
        this.columnKind.selectedItemChanged((observable, oldValue, newValue) -> this.onColumnKindChanged());
        this.generatedExpression.addTextChangeListener((observable, oldValue, newValue) -> this.apply());
        this.generatedStorage.valueProperty().addListener((observable, oldValue, newValue) -> this.apply());
    }

    @Override
    public void init(IrisColumn column, ShellIrisClient dbClient) {
        if (this.column != null) {
            this.column.typeProperty().removeListener(this.typeListener);
        }
        if (column == null) {
            return;
        }
        this.column = column;
        this.dbClient = dbClient;
        this.doInit();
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
        boolean generated = this.column.isGenerated();
        this.columnKind.select(generated ? IrisColumn.KIND_GENERATED : IrisColumn.KIND_NORMAL);
        if (this.column.supportGenerated()) {
            this.columnKindBox.display();
        } else {
            this.columnKind.clearSelection();
            this.columnKindBox.disappear();
        }
        this.generatedStorage.setItem(List.of("VIRTUAL", "PERSISTED"));
        this.generatedExpression.text(StringUtil.blankToDefault(
                this.column.getGeneratedExpression(), ""));
        this.generatedStorage.setValue(StringUtil.blankToDefault(
                this.column.getGeneratedStorage(), "VIRTUAL"));
        if (this.column.supportValue()) {
            this.valueBox.display();
            this.value.setValues(this.column.getValueList());
        } else {
            this.valueBox.disappear();
        }

        if (!generated && this.column.supportDefaultValue()) {
            this.defaultValueBox.display();
            this.defaultValue.init(this.column, this.column.getDefaultValueString());
        } else {
            this.defaultValueBox.disappear();
        }

        // IRIS 仅支持新增列声明 AUTO_INCREMENT，不支持为既有普通列追加自增
        if (!generated && this.column.supportAutoIncrement()
                && (this.column.isCreated() || this.column.isAutoIncrement())) {
            this.autoIncrementBox.display();
            this.autoIncrement.setSelected(this.column.isAutoIncrement());
            this.autoIncrement.setDisable(!this.column.isCreated());
        } else {
            this.autoIncrementBox.disappear();
        }

        if (this.column.supportUnsigned()) {
            this.unsignedBox.display();
            this.unsigned.setSelected(this.column.isUnsigned());
        } else {
            this.unsignedBox.disappear();
        }

        if (this.column.isPrimaryKey() && this.column.supportKeySize()) {
            this.primaryKeySizeBox.display();
            if (this.column.getPrimaryKeySize() != null) {
                this.primaryKeySize.setValue(this.column.getPrimaryKeySize());
            }
        } else {
            this.primaryKeySizeBox.disappear();
        }

        this.currentTimestampBox.disappear();
        this.updateKindLayout(generated);
        this.ignoreChanged = false;
    }

    /**
     * 字段种类变更。
     */
    private void onColumnKindChanged() {
        if (this.ignoreChanged || this.column == null) {
            return;
        }
        boolean generated = IrisColumn.KIND_GENERATED.equals(this.columnKind.getValue());
        this.ignoreChanged = true;
        try {
            if (generated) {
                this.generatedStorage.setValue("VIRTUAL");
                this.defaultValue.clear();
                this.autoIncrement.setSelected(false);
                this.currentTimestamp.setSelected(false);
            } else {
                this.generatedExpression.clear();
                this.generatedStorage.clearSelection();
            }
            this.updateKindLayout(generated);
        } finally {
            this.ignoreChanged = false;
        }
        this.apply();
    }

    /**
     * 更新字段种类对应布局。
     *
     * @param generated 参数
     */
    private void updateKindLayout(boolean generated) {
        if (generated) {
            this.defaultValueBox.disappear();
            this.autoIncrementBox.disappear();
            this.currentTimestampBox.disappear();
            this.generatedExpressionBox.display();
            this.generatedStorageBox.display();
        } else {
            if (this.column.supportDefaultValue()) {
                this.defaultValueBox.display();
            }
            if (this.column.supportAutoIncrement()
                    && (this.column.isCreated() || this.column.isAutoIncrement())) {
                this.autoIncrementBox.display();
            }
            this.currentTimestampBox.disappear();
            this.generatedExpressionBox.disappear();
            this.generatedStorageBox.disappear();
        }
    }

    @Override
    public void initialize(URL location, ResourceBundle resourceBundle) {
        this.valueBox.managedBindVisible();
        this.unsignedBox.managedBindVisible();
        this.defaultValueBox.managedBindVisible();
        this.autoIncrementBox.managedBindVisible();
        this.primaryKeySizeBox.managedBindVisible();
        this.currentTimestampBox.managedBindVisible();
        this.columnKindBox.managedBindVisible();
        this.generatedExpressionBox.managedBindVisible();
        this.generatedStorageBox.managedBindVisible();
    }
}
