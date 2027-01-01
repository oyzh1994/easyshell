package cn.oyzh.easyshell.cockroachdb.object;

import cn.oyzh.easyshell.cockroachdb.condition.CockroachDBConditionUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.condition.DBCondition;
import cn.oyzh.fx.db.record.DBRecordFilter;
import cn.oyzh.fx.db.ui.DBConditionComboBox;
import cn.oyzh.fx.db.column.DBColumnComboBox;
import cn.oyzh.fx.plus.controls.box.FXHBox;
import cn.oyzh.fx.plus.flex.FlexUtil;
import cn.oyzh.fx.plus.node.NodeUtil;
import cn.oyzh.fx.plus.tableview.TableViewUtil;
import cn.oyzh.i18n.I18nHelper;
import javafx.scene.Node;
import javafx.scene.control.TextField;

import java.util.List;

/**
 * 记录过滤条件
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class CockroachDBRecordFilter extends DBRecordFilter {

    /**
     * 条件
     */
    private DBCondition condition;

    @Override
    public Object value() throws Exception {
        // 未构造 UI 值控件时直接返回 setValue() 注入的值。
        // condition.getValue() 是运算符文本（如 "="），不能当过滤值，否则会生成 NAME = '='。
        if (this.valueBox == null) {
            return this.value;
        }
        if (this.valueBox.isChildEmpty() || this.valueBox.isDisable()) {
            return this.condition == null ? this.value : this.condition.getValue();
        }
        return this.value = CockroachDBConditionUtil.getNodeVal(this.valueBox.getChildren());
    }

    /**
     * 获取值组件
     *
     * @return 值组件
     */
    public Node getValueControl() {
        this.updateValueControl();
        return this.valueBox;
    }

    @Override
    protected void updateValueControl() {
        if (this.condition != null && !this.condition.isRequireCondition()) {
            NodeUtil.disable(this.valueBox);
            return;
        }
        if (this.valueBox == null) {
            this.valueBox = new FXHBox();
            FlexUtil.flexWidth(this.valueBox, "100%");
        }
        NodeUtil.enable(this.valueBox);
        List<Node> nodes = CockroachDBConditionUtil.generateNode((CockroachDBColumn) this.column, this.condition);
        CockroachDBConditionUtil.setNodeVal(nodes, this.value);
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
     * 获取字段组件
     *
     * @return 字段组件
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
     * 获取条件组件
     *
     * @return 条件组件
     */
    public DBConditionComboBox getConditionControl() {
        CockroachDBConditionUtil.ensureRegistered();
        DBConditionComboBox comboBox = new DBConditionComboBox(DBDialect.COCKROACHDB);
        comboBox.selectedItemChanged((observable, oldValue, newValue) -> {
            this.condition = newValue;
            this.updateValueControl();
        });
        comboBox.selectFirstIfNull(this.condition);
        TableViewUtil.selectRowOnMouseClicked(comboBox);
        return comboBox;
    }

    /**
     * 获取字段名
     *
     * @return 字段名
     */
    public String column() {
        return this.column.getName();
    }

    /**
     * 是否需要条件
     *
     * @return 结果
     */
    public boolean isRequireCondition() {
        return this.condition.isRequireCondition();
    }

    /**
     * 获取查询条件
     *
     * @return 查询条件
     */
    public DBCondition getCondition() {
        return condition;
    }

    /**
     * 设置查询条件
     *
     * @param condition 查询条件
     */
    public void setCondition(DBCondition condition) {
        this.condition = condition;
    }
}
