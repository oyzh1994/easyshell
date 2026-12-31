package cn.oyzh.easyshell.tabs.tdengine.table;

import cn.oyzh.easyshell.tdengine.ShellTdengineClient;
import cn.oyzh.easyshell.tdengine.object.TdengineColumn;
import cn.oyzh.easyshell.tabs.db.table.ShellDBTableColumnExtraController;
import cn.oyzh.fx.plus.controls.box.FXHBox;
import cn.oyzh.fx.plus.controls.button.FXCheckBox;
import cn.oyzh.fx.plus.information.MessageBox;
import javafx.beans.value.ChangeListener;
import javafx.fxml.FXML;

import java.net.URL;
import java.util.ResourceBundle;

/**
 * Tdengine 字段扩展属性控制器。
 * <p>
 * TDengine 字段扩展属性仅提供「标签(TAG)」开关；自增、默认值等其他属性不受支持，控件均隐藏。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class ShellTdengineTableColumnExtraController extends ShellDBTableColumnExtraController<TdengineColumn, ShellTdengineClient> {

    /**
     * 标签组件
     */
    @FXML
    private FXHBox tagBox;

    /**
     * 标签
     */
    @FXML
    private FXCheckBox tag;

    private final ChangeListener<String> typeListener =
            (observable, oldValue, newValue) -> this.doInit();

    private final ChangeListener<Boolean> primaryKeyListener =
            (observable, oldValue, newValue) -> this.doInit();

    /**
     * 监听器是否已绑定
     */
    private boolean listenersBound;

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        this.bindListeners();
    }

    @Override
    public void init(TdengineColumn column, ShellTdengineClient dbClient) {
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
            this.tag.setSelected(false);
            this.setBoxVisible(this.autoIncrementBox, false);
            this.setBoxVisible(this.defaultValueBox, false);
            this.setBoxVisible(this.tagBox, false);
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
                // TDengine 不支持 autoIncrement，仅重置控件，不写回字段模型，避免把原始空值改成 false 误标为已变更
                this.autoIncrement.setSelected(false);
            }
            this.tag.setSelected(this.column.isTag());
            this.setBoxVisible(this.tagBox, true);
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
        if (this.listenersBound) {
            return;
        }
        this.listenersBound = true;
        super.bindListeners();
        this.defaultValue.addTextChangeListener((observable, oldValue, newValue) -> this.apply());
        this.autoIncrement.selectedChanged((observable, oldValue, newValue) -> this.apply());
        this.tag.selectedChanged((observable, oldValue, newValue) -> this.apply());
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
            if (this.tagBox.isVisible()) {
                boolean tag = this.tag.isSelected();
                if (tag != this.column.isTag()) {
                    this.column.setTag(tag);
                }
            }
            this.column.setChanged(true);
        } catch (Exception ex) {
            MessageBox.exception(ex, this.getWindow());
        }
    }
}
