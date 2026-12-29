package cn.oyzh.easyshell.tabs.clickhouse.table;

import cn.oyzh.easyshell.clickhouse.ShellClickhouseClient;
import cn.oyzh.easyshell.clickhouse.object.ClickhouseColumn;
import cn.oyzh.easyshell.tabs.db.table.ShellDBTableColumnExtraController;
import cn.oyzh.fx.plus.controls.box.FXHBox;
import cn.oyzh.fx.plus.information.MessageBox;
import javafx.beans.value.ChangeListener;
import javafx.fxml.FXML;

/**
 * Clickhouse 字段扩展属性控制器。
 * <p>
 * Clickhouse/Jet 字段只开放「自增(COUNTER)」与「默认值」两项额外属性；
 * 字段级 CHECK 通过表设计页的 CHECK 约束页签维护，generated/collation 不受支持，控件均隐藏。
 *
 * @author oyzh
 * @since 2026-12-28
 */
public class ShellClickhouseTableColumnExtraController extends ShellDBTableColumnExtraController<ClickhouseColumn, ShellClickhouseClient> {

    private final ChangeListener<String> typeListener =
            (observable, oldValue, newValue) -> this.doInit();

    private final ChangeListener<Boolean> primaryKeyListener =
            (observable, oldValue, newValue) -> this.doInit();

    @Override
    public void init(ClickhouseColumn column, ShellClickhouseClient dbClient) {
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
            this.autoIncrement.setSelected(false);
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
            if (supportAutoIncrement) {
                this.autoIncrement.setSelected(this.column.isAutoIncrement());
            } else {
                // ClickHouse 不支持 autoIncrement，仅重置控件，不写回字段模型，避免把原始空值改成 false 误标为已变更
                this.autoIncrement.setSelected(false);
            }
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
        box.setVisible(visible);
        box.setManaged(visible);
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
