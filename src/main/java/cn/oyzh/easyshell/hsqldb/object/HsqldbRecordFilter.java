package cn.oyzh.easyshell.hsqldb.object;

import cn.oyzh.easyshell.hsqldb.condition.HsqldbConditionUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.condition.DBCondition;
import cn.oyzh.fx.db.condition.DBInListCondition;
import cn.oyzh.fx.db.condition.DBNotInListCondition;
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
import java.util.Locale;

/**
 * Hsqldb 记录过滤条件。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class HsqldbRecordFilter extends DBRecordFilter {

    private DBCondition condition;

    @Override
    public Object value() throws Exception {
        if (this.valueBox == null) {
            return this.value;
        }
        if (this.valueBox.isChildEmpty() || this.valueBox.isDisable()) {
            return this.condition == null ? this.value : this.condition.getValue();
        }
        return this.value = HsqldbConditionUtil.getNodeVal(this.valueBox.getChildren());
    }

    /**
     * 获取值控件
     *
     * @return 获取到的值控件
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
        List<Node> nodes = HsqldbConditionUtil.generateNode((HsqldbColumn) this.column, this.condition);
        HsqldbConditionUtil.setNodeVal(nodes, this.value);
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
     * @return 获取到的列控件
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
     * @return 获取到的条件控件
     */
    public DBConditionComboBox getConditionControl() {
        HsqldbConditionUtil.ensureRegistered();
        DBConditionComboBox comboBox = new DBConditionComboBox(DBDialect.HSQLDB);
        comboBox.selectedItemChanged((observable, oldValue, newValue) -> {
            this.condition = newValue;
            this.updateValueControl();
        });
        comboBox.selectFirstIfNull(this.condition);
        TableViewUtil.selectRowOnMouseClicked(comboBox);
        return comboBox;
    }

    /**
     * 获取列
     *
     * @return 结果字符串
     */
    @Override
    public Object condition() throws Exception {
        DBCondition condition = this.getCondition();
        Object value = this.value();
        if (condition instanceof DBInListCondition || condition instanceof DBNotInListCondition) {
            if (value instanceof String text && this.column != null && isNumericColumn(this.column.getType())) {
                String literal = numericList(text);
                if (literal != null) {
                    return condition.getValue() + " " + literal;
                }
            }
        }
        return super.condition();
    }

    private static boolean isNumericColumn(String type) {
        if (type == null) {
            return false;
        }
        String upper = type.toUpperCase(Locale.ROOT);
        return upper.contains("INT") || upper.contains("DECIMAL") || upper.contains("NUMERIC")
                || upper.contains("DOUBLE") || upper.contains("FLOAT") || upper.contains("REAL");
    }

    private static String numericList(String text) {
        if (text == null || text.isBlank()) {
            return null;
        }
        String[] items = text.split(",");
        StringBuilder builder = new StringBuilder("(");
        for (int index = 0; index < items.length; index++) {
            String item = items[index].trim();
            if (!item.matches("[-+]?\\d+(\\.\\d+)?([eE][-+]?\\d+)?")) {
                return null;
            }
            if (index > 0) {
                builder.append(", ");
            }
            builder.append(item);
        }
        return builder.append(')').toString();
    }

    public String column() {
        return this.column.getName();
    }

    /**
     * 判断是否为Require条件
     *
     * @return 是否满足条件
     */
    public boolean isRequireCondition() {
        return this.condition.isRequireCondition();
    }

    /**
     * 获取条件
     *
     * @return 获取到的条件
     */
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
