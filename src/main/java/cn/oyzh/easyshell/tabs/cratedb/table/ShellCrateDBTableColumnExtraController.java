package cn.oyzh.easyshell.tabs.cratedb.table;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.cratedb.ShellCrateDBClient;
import cn.oyzh.easyshell.cratedb.object.CrateDBColumn;
import cn.oyzh.easyshell.tabs.db.table.ShellDBTableColumnExtraController;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.plus.controls.box.FXHBox;
import cn.oyzh.fx.plus.information.MessageBox;
import javafx.beans.value.ChangeListener;
import javafx.fxml.FXML;

/**
 * CrateDB 字段扩展属性控制器。
 * <p>
 * CrateDB 字段开放「字段种类（普通/生成列）」「生成表达式」与「默认值」；
 * 字段级 CHECK 通过表设计页的 CHECK 约束页签维护，不支持自增列。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class ShellCrateDBTableColumnExtraController extends ShellDBTableColumnExtraController<CrateDBColumn, ShellCrateDBClient> {

    private final ChangeListener<String> typeListener =
            (observable, oldValue, newValue) -> this.doInit();

    private final ChangeListener<Boolean> primaryKeyListener =
            (observable, oldValue, newValue) -> this.doInit();

    @Override
    public void init(CrateDBColumn column, ShellCrateDBClient dbClient) {
        this.ignoreChanged = true;
        try {
            if (this.column != null) {
                this.column.typeProperty().removeListener(this.typeListener);
                this.column.primaryKeyProperty().removeListener(this.primaryKeyListener);
            }
            this.column = column;
            this.dbClient = dbClient;
            if (this.column != null) {
                this.column.typeProperty().addListener(this.typeListener);
                this.column.primaryKeyProperty().addListener(this.primaryKeyListener);
            }
        } finally {
            this.ignoreChanged = false;
        }
        this.doInit();
    }

    /**
     * 按字段能力刷新扩展控件可见性与取值
     */
    private void doInit() {
        if (this.column == null) {
            this.defaultValue.clear();
            this.generatedExpression.clear();
            this.autoIncrement.setSelected(false);
            this.columnKind.clearSelection();
            this.setBoxVisible(this.autoIncrementBox, false);
            this.setBoxVisible(this.defaultValueBox, false);
            this.setBoxVisible(this.columnKindBox, false);
            this.setBoxVisible(this.generatedExpressionBox, false);
            return;
        }
        this.ignoreChanged = true;
        try {
            boolean supportGenerated = this.column.supportGenerated();
            if (supportGenerated) {
                this.columnKind.select(this.column.isGenerated() ? DBColumn.KIND_GENERATED : DBColumn.KIND_NORMAL);
                this.generatedExpression.text(StringUtil.blankToDefault(this.column.getGeneratedExpression(), ""));
            }
            this.setBoxVisible(this.columnKindBox, supportGenerated);
            this.setBoxVisible(this.generatedExpressionBox, supportGenerated && this.generatedKindSelected());
            boolean supportDefault = this.column.supportDefaultValue();
            if (supportDefault) {
                this.defaultValue.init(this.column, this.column.getDefaultValueString());
            } else {
                this.column.setDefaultValue(null);
                this.defaultValue.clear();
            }
            boolean supportAutoIncrement = this.column.supportAutoIncrement();
            if (supportAutoIncrement) {
                this.autoIncrement.setSelected(this.column.isAutoIncrement());
            } else {
                this.column.setAutoIncrement(false);
                this.autoIncrement.setSelected(false);
            }
            this.setBoxVisible(this.autoIncrementBox, supportAutoIncrement);
            this.setBoxVisible(this.defaultValueBox, supportDefault);
        } finally {
            this.ignoreChanged = false;
        }
    }

    /**
     * 当前是否选择生成列种类
     *
     * @return 是否生成列
     */
    private boolean generatedKindSelected() {
        return DBColumn.KIND_GENERATED.equals(this.columnKind.getValue());
    }

    /**
     * 设置控件可见性
     */
    private void setBoxVisible(FXHBox box, boolean visible) {
        box.setVisible(visible);
        box.setManaged(visible);
    }

    @Override
    protected void bindListeners() {
        super.bindListeners();
        this.defaultValue.addTextChangeListener((observable, oldValue, newValue) -> this.apply());
        this.autoIncrement.selectedChanged((observable, oldValue, newValue) -> this.apply());
        this.columnKind.selectedItemChanged((observable, oldValue, newValue) -> {
            this.apply();
            this.doInit();
        });
        this.generatedExpression.addTextChangeListener((observable, oldValue, newValue) -> this.apply());
    }

    /**
     * 写回字段扩展属性
     */
    private void apply() {
        if (this.ignoreChanged || this.column == null) {
            return;
        }
        try {
            if (this.columnKindBox.isVisible() && this.column.supportGenerated()) {
                boolean generated = this.generatedKindSelected();
                this.column.setGenerated(generated);
                if (generated) {
                    this.column.setGeneratedExpression(this.generatedExpression.getTextTrim());
                }
            }
            if (this.defaultValueBox.isVisible() && this.column.supportDefaultValue()) {
                this.column.setDefaultValue(this.defaultValue.getValue());
            }
            if (this.autoIncrementBox.isVisible() && this.column.supportAutoIncrement()) {
                this.column.setAutoIncrement(this.autoIncrement.isSelected());
            }
            this.column.setChanged(true);
        } catch (Exception ex) {
            MessageBox.exception(ex, this.getWindow());
        }
    }
}
