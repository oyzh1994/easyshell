package cn.oyzh.easyshell.util.iris;

import cn.oyzh.easyshell.iris.object.IrisColumn;
import cn.oyzh.fx.db.util.DBNodeUtil;
import cn.oyzh.fx.plus.gui.text.field.ChooseFileTextField;
import cn.oyzh.fx.plus.gui.text.field.DecimalTextField;
import cn.oyzh.fx.plus.gui.text.field.DigitalTextField;
import javafx.scene.Node;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TextInputControl;

/**
 * db节点工具类
 *
 * @author oyzh
 * @since 2026-12-30
 */
public class ShellIrisNodeUtil {
    /**
     * 私有构造，禁止实例化
     */
    private ShellIrisNodeUtil() {
    }

    /**
     * 获取节点值
     *
     * @param node 节点
     * @return 获取到的节点值
     * @throws Exception 异常
     */
    public static Object getNodeVal(Node node) throws Exception {
        return DBNodeUtil.getNodeVal(node);
    }

    /**
     * 设置节点值
     *
     * @param node 节点
     * @param val 值
     */
    public static void setNodeVal(Node node, Object val) {
        val = ShellIrisDataUtil.valueStandardization(val);
        DBNodeUtil.setNodeVal(node, val);
    }

    /**
     * 获取generate节点
     *
     * @param column 列
     * @return 处理结果
     */
    public static Node generateNode(IrisColumn column) {
        return generateNode(column, true);
    }

    /**
     * 获取generate节点
     *
     * @param column 列
     * @param handlerDefaultValue 处理器默认值值
     * @return 处理结果
     */
    public static Node generateNode(IrisColumn column, boolean handlerDefaultValue) {
        Node node = DBNodeUtil.generateNode(column);
        node.setId("value");
        if (column != null) {
            handlerDigits(node, column.getDigits());
            handlerComment(node, column.getComment());
            if (handlerDefaultValue && column.getDefaultValue() != null) {
                handlerDefaultValue(node, column.getDefaultValue());
            }
        }
        return node;
    }

    /**
     * 处理小数位
     *
     * @param node          节点
     * @param decimalDigits 小数位
     */
    public static void handlerDigits(Node node, Integer decimalDigits) {
        if (decimalDigits != null && decimalDigits > 0 && node instanceof DecimalTextField textField) {
            textField.setScaleLen(decimalDigits);
        }
    }

    /**
     * 处理注释
     *
     * @param node    节点
     * @param comment 注释
     */
    public static void handlerComment(Node node, String comment) {
        if (comment == null) {
            return;
        }
        if (node instanceof TextInputControl control) {
            control.setPromptText(comment);
        }
    }

    /**
     * 处理注释
     *
     * @param node         节点
     * @param defaultValue 默认值
     */
    public static void handlerDefaultValue(Node node, Object defaultValue) {
        if (defaultValue == null) {
            return;
        }
        if (node instanceof DigitalTextField field) {
            field.setValue(defaultValue);
        } else if (node instanceof ComboBox comboBox) {
            comboBox.getSelectionModel().select(defaultValue);
        } else if (node instanceof TextInputControl control) {
            control.setText(defaultValue.toString());
        }
    }

    /**
     * 处理注释
     *
     * @param node         节点
     * @param defaultValue 默认值
     */
    public static void handlerExampleValue(Node node, Object defaultValue) {
        if (defaultValue == null) {
            return;
        }
        if (node instanceof DigitalTextField field) {
            field.setValue(defaultValue);
        } else if (node instanceof ChooseFileTextField textField) {
            textField.setValue(defaultValue);
        } else if (node instanceof TextInputControl control) {
            control.setText(defaultValue.toString());
        }
    }
}
