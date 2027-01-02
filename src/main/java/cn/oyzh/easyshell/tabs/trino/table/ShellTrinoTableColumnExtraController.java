package cn.oyzh.easyshell.tabs.trino.table;

import cn.oyzh.easyshell.trino.ShellTrinoClient;
import cn.oyzh.easyshell.trino.object.TrinoColumn;
import cn.oyzh.easyshell.tabs.db.table.ShellDBTableColumnExtraController;
import cn.oyzh.fx.plus.controls.box.FXHBox;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.controls.button.FXCheckBox;
import javafx.beans.value.ChangeListener;
import javafx.fxml.FXML;

/**
 * Trino 字段扩展属性控制器。
 * <p>
 * Trino 435 建表语法不支持列 DEFAULT，也不支持自增、分区列、生成列或排序规则，因此扩展控件全部隐藏。
 *
 * @author oyzh
 * @since 2027-01-02
 */
public class ShellTrinoTableColumnExtraController extends ShellDBTableColumnExtraController<TrinoColumn, ShellTrinoClient> {

    @FXML
    private FXCheckBox autoIncrement;

    private final ChangeListener<String> typeListener =
            (observable, oldValue, newValue) -> this.doInit();

    private final ChangeListener<Boolean> primaryKeyListener =
            (observable, oldValue, newValue) -> this.doInit();

    @Override
    public void init(TrinoColumn column, ShellTrinoClient dbClient) {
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
            this.autoIncrement.selected(false);
            this.setBoxVisible(this.autoIncrementBox, false);
            this.setBoxVisible(this.defaultValueBox, false);
            return;
        }
        this.ignoreChanged = true;
        try {
            boolean supportDefault = this.column.supportDefaultValue();
            if (supportDefault) {
                this.defaultValue.init(this.column, this.column.getDefaultValueString());
            } else {
                this.column.setDefaultValue(null);
                this.defaultValue.clear();
            }
            boolean supportAutoIncrement = this.column.supportAutoIncrement();
            this.autoIncrement.selected(false);
            this.setBoxVisible(this.autoIncrementBox, supportAutoIncrement);
            this.setBoxVisible(this.defaultValueBox, supportDefault);
        } finally {
            this.ignoreChanged = false;
        }
    }

    /**
     * 设置控件可见性
     */
    private void setBoxVisible(FXHBox box, boolean visible) {
        box.visible(visible);
        box.managed(visible);
    }

    @Override
    protected void bindListeners() {
        super.bindListeners();
        this.defaultValue.addTextChangeListener((observable, oldValue, newValue) -> this.apply());
        this.autoIncrement.selectedChanged((observable, oldValue, newValue) -> this.apply());
    }

    /**
     * 写回字段扩展属性
     */
    private void apply() {
        if (this.ignoreChanged || this.column == null) {
            return;
        }
        try {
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
