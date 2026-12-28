package cn.oyzh.easyshell.clickhouse.object;

import cn.oyzh.easyshell.util.clickhouse.ShellClickhouseConditionUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.column.DBColumnComboBox;
import cn.oyzh.fx.db.condition.DBCondition;
import cn.oyzh.fx.db.record.DBRecordFilter;
import cn.oyzh.fx.db.ui.DBConditionComboBox;
import cn.oyzh.fx.plus.controls.box.FXHBox;
import cn.oyzh.fx.plus.flex.FlexUtil;
import cn.oyzh.fx.plus.node.NodeUtil;
import cn.oyzh.fx.plus.tableview.TableViewUtil;
import cn.oyzh.i18n.I18nHelper;
import javafx.scene.Node;
import javafx.scene.control.TextField;

import java.util.List;

/**
 * ClickHouse 记录过滤条件。
 *
 * @author oyzh
 * @since 2026-12-28
 */
public class ClickhouseRecordFilter extends DBRecordFilter {

    /**
     * 条件
     */
    private DBCondition condition;

    @Override
    public Object value() throws Exception {
        if (this.valueBox == null) {
            return this.value;
        }
        if (this.valueBox.isChildEmpty() || this.valueBox.isDisable()) {
            return this.condition == null ? this.value : this.condition.getValue();
        }
        return this.value = ShellClickhouseConditionUtil.getNodeVal(this.valueBox.getChildren());
    }

    /**
     * 获取值控件
     *
     * @return 值控件
     */
    public Node getValueControl() {
        this.updateValueControl();
        return this.valueBox;
    }

    @Override
    protected void updateValueControl() {
        if (this.condition != null && !this.condition.isRequireCondition()) {
            if (this.valueBox == null) {
                this.valueBox = new FXHBox();
                FlexUtil.flexWidth(this.valueBox, "100%");
            }
            NodeUtil.disable(this.valueBox);
            return;
        }
        if (this.valueBox == null) {
            this.valueBox = new FXHBox();
            FlexUtil.flexWidth(this.valueBox, "100%");
        }
        NodeUtil.enable(this.valueBox);
        List<Node> nodes = ShellClickhouseConditionUtil.generateNode((DBColumn) this.column, this.condition);
        ShellClickhouseConditionUtil.setNodeVal(nodes, this.value);
        if (nodes.size() == 1) {
            FlexUtil.flexWidth(nodes.getFirst(), "100% - 10");
            FlexUtil.flexHeight(nodes.getFirst(), "100%");
        } else if (nodes.size() == 2) {
            FlexUtil.flexWidth(nodes.get(0), "50% - 10");
            FlexUtil.flexHeight(nodes.get(0), "100%");
            FlexUtil.flexWidth(nodes.get(1), "50% - 10");
            FlexUtil.flexHeight(nodes.get(1), "100%");
        }
        for (Node node : nodes) {
            if (node instanceof TextField textField) {
                textField.setPromptText(I18nHelper.pleaseInputContent());
            }
            TableViewUtil.selectRowOnMouseClicked(node);
        }
        this.valueBox.setChild(nodes);
    }

    /**
     * 获取列控件
     *
     * @return 列控件
     */
    public DBColumnComboBox getColumnControl() {
        DBColumnComboBox comboBox = new DBColumnComboBox(this.columns);
        comboBox.selectedItemChanged((observable, oldValue, newValue) -> {
            this.column = newValue;
            this.updateValueControl();
        });
        comboBox.selectFirstIfNull(this.column);
        TableViewUtil.selectRowOnMouseClicked(comboBox);
        return comboBox;
    }

    /**
     * 获取条件控件
     *
     * @return 条件控件
     */
    public DBConditionComboBox getConditionControl() {
        ShellClickhouseConditionUtil.ensureRegistered();
        DBConditionComboBox comboBox = new DBConditionComboBox(DBDialect.CLICKHOUSE);
        comboBox.selectedItemChanged((observable, oldValue, newValue) -> {
            this.condition = newValue;
            this.updateValueControl();
        });
        comboBox.selectFirstIfNull(this.condition);
        TableViewUtil.selectRowOnMouseClicked(comboBox);
        return comboBox;
    }

    /**
     * 获取列名
     *
     * @return 列名
     */
    public String column() {
        return this.column.getName();
    }

    /**
     * 是否必需条件
     *
     * @return 是否必需
     */
    public boolean isRequireCondition() {
        return this.condition.isRequireCondition();
    }

    @Override
    public DBCondition getCondition() {
        return this.condition;
    }

    /**
     * 设置条件
     *
     * @param condition 条件
     */
    public void setCondition(DBCondition condition) {
        this.condition = condition;
    }
}
