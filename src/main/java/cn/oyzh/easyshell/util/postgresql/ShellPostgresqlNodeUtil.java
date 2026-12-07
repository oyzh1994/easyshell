package cn.oyzh.easyshell.util.postgresql;

import cn.oyzh.easyshell.postgresql.object.PostgresqlColumn;
import cn.oyzh.fx.db.util.DBNodeUtil;
import cn.oyzh.fx.gui.text.field.BitTextField;
import cn.oyzh.fx.gui.text.field.ChooseFileTextField;
import cn.oyzh.fx.gui.text.field.DecimalTextField;
import cn.oyzh.fx.gui.text.field.DigitalTextField;
import cn.oyzh.fx.plus.controls.label.FXLabel;
import cn.oyzh.i18n.I18nHelper;
import javafx.scene.Node;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TextInputControl;

import java.util.ArrayList;
import java.util.List;

/**
 * db节点工具类
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class ShellPostgresqlNodeUtil {
    /**
     * 私有构造，禁止实例化
     */
    private ShellPostgresqlNodeUtil() {
    }

    /**
     * 获取节点值
     *
     * @param node 节点
     * @return 获取到的节点值
     * @throws Exception 异常
     */
    public static Object getNodeVal(Node node) throws Exception {
        if (node instanceof BitTextField textField) {
            return textField.getText();
        }
        return DBNodeUtil.getNodeVal(node);
//        Object val = null;
//        if (node instanceof TimeTextField node1) {
//            val = node1.getValue();
//        } else if (node instanceof DateTimeTextField node1) {
//            val = node1.getValue();
//        } else if (node instanceof DateTextField node1) {
//            val = node1.getValue();
//            // } else if (node instanceof YearPicker picker) {
//            //     val = picker.yearValue();
//            // } else if (node instanceof CalendarPicker<?> picker) {
//            //     val = picker.getValue();
//        } else if (node instanceof NumberTextField textField) {
//            val = textField.getValue();
//        } else if (node instanceof DecimalTextField textField) {
//            val = textField.getValue();
//        } else if (node instanceof BitTextField textField) {
//            val = textField.getValue();
//        } else if (node instanceof ChooseFileTextField textField) {
//            val = textField.getValue();
//            //        } else if (node instanceof DBGeometryTextField textField) {
//            //            val = textField.getGeometryText();
//        } else if (node instanceof TextField textField) {
//            val = textField.getText();
//        } else if (node instanceof TextArea textArea) {
//            val = textArea.getText();
//            // } else if (node instanceof RichJsonTextAreaPane textAreaPane) {
//            //     val = textAreaPane.getJsonStr();
//            // } else if (node instanceof RichTextAreaPane<?> textAreaPane) {
//            //     val = textAreaPane.getText();
//            //        } else if (node instanceof DBFieldValueComboBox comboBox) {
//            //            val = comboBox.getFieldValue();
//        } else if (node instanceof ComboBox<?> comboBox) {
//            val = comboBox.getSelectionModel().getSelectedItem();
//        }
//        return val;
    }

    /**
     * 设置节点值
     *
     * @param node 节点
     * @param val 值
     */
    public static void setNodeVal(Node node, Object val) {
        val = ShellPostgresqlDataUtil.valueStandardization(val);
        DBNodeUtil.setNodeVal(node, val);
        //        if (node == null || val == null) {
        //            return;
        //        }
        //        if (node instanceof NumberTextField textField) {
        //            textField.setValue(val);
        //        } else if (node instanceof DecimalTextField textField) {
        //            textField.setValue(val);
        //        } else if (node instanceof BitTextField textField) {
        //            textField.setValue(val);
        //        } else if (node instanceof BinaryTextFiled textField) {
        //            textField.setValue(val);
        //        } else if (node instanceof ChooseFileTextField textField) {
        //            textField.setValue(val);
        //        } else if (node instanceof LongTextFiled textField) {
        //            textField.setText(val.toString());
        //        } else if (node instanceof TextField textField) {
        //            textField.setText(val.toString());
        //        } else if (node instanceof TextArea textArea) {
        //            textArea.setText(val.toString());
        //        } else if (node instanceof ComboBox comboBox) {
        //            comboBox.getSelectionModel().select(val);
        //        }
    }

    /**
     * 获取generate节点
     *
     * @param column 列
     * @return 处理结果
     */
    public static Node generateNode(PostgresqlColumn column) {
        return generateNode(column, true);
    }

    /**
     * 获取generate节点
     *
     * @param column 列
     * @param handlerDefaultValue 处理器默认值值
     * @return 处理结果
     */
    public static Node generateNode(PostgresqlColumn column, boolean handlerDefaultValue) {
        Node node = DBNodeUtil.generateNode(column);
        //        if (column == null) {
        //            node = new FXTextField();
        //        } else if (column.supportJson()) {
        //            node = new JsonTextFiled();
        //        } else if (column.supportJsonArray()) {
        //            JsonTextFiled textFiled = new JsonTextFiled();
        //            textFiled.setArray(true);
        //            node = textFiled;
        //        } else if (column.supportString()) {
        //            if (column.supportSize() && column.getSize() != null) {
        //                node = new ClearableTextField((long) column.getSize());
        //            } else {
        //                node = new ClearableTextField();
        //            }
        //        } else if (column.supportBit()) {
        //            if (column.getSize() != null) {
        //                node = new BitTextField((long) column.getSize() * 8L);
        //            } else {
        //                node = new BitTextField();
        //            }
        //        } else if (column.supportBoolean()) {
        //            node = new BooleanTextFiled();
        //        } else if (column.supportInteger()) {
        //            Integer size = column.getSize();
        //            node = new NumberTextField(size == null ? null : size.longValue(), column.minValue(), column.maxValue());
        //        } else if (column.supportDigits()) {
        //            Integer size = column.getSize();
        //            node = new DecimalTextField(size == null ? null : size.longValue(), column.minValue(), column.maxValue(), column.getDigits());
        //        } else if (column.isYearType()) {
        //            node = new YearTextField();
        //        } else if (column.isTimeType()) {
        //            node = new TimeTextField();
        //        } else if (column.isDateType()) {
        //            node = new DateTextField();
        //        } else if (column.supportTimestamp()) {
        //            node = new DateTimeTextField();
        //        } else if (column.supportBinary()) {
        //            node = new ChooseFileTextField();
        //            //        } else if (column.supportEnum()) {
        //            //            node = new DBFieldValueComboBox(column.getValueList());
        //        } else {
        //            node = new ClearableTextField();
        //        }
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

//    public static List<FXLabel> generateTags(PostgresqlColumn column) {
//        List<FXLabel> labels = new ArrayList<>();
//        if (column.isNullable()) {
//            FXLabel label = new FXLabel(I18nHelper.nullable());
//            label.addClass("tag_nullable");
//            labels.add(label);
//        }
//        if (column.isAutoIncrement()) {
//            FXLabel label = new FXLabel(I18nHelper.autoIncrement());
//            label.addClass("tag_autoIncrement");
//            labels.add(label);
//        }
//        if (column.isUpdateOnCurrentTimestamp()) {
//            FXLabel label = new FXLabel(I18nHelper.updateByCurrentTimestamp());
//            label.addClass("tag_updateOnCurrentTimestamp");
//            labels.add(label);
//        }
//        if (column.isPrimaryKey()) {
//            FXLabel label = new FXLabel(I18nHelper.primaryKey());
//            label.addClass("tag_primaryKey");
//            labels.add(label);
//        }
//        if (column.isUnsigned()) {
//            FXLabel label = new FXLabel(I18nHelper.unsigned());
//            label.addClass("tag_unsigned");
//            labels.add(label);
//        }
//        if (column.isZeroFill()) {
//            FXLabel label = new FXLabel(I18nHelper.zeroFill());
//            label.addClass("tag_zeroFill");
//            labels.add(label);
//        }
//        return labels;
//    }

    /**
     * 处理小数位
     *
     * @param node          节点
     * @param decimalDigits 小数位
     */
    public static void handlerDigits(Node node, Integer decimalDigits) {
        // 设置小数位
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
            // } else if (node instanceof CalendarPicker<?> control) {
            //     control.setPromptText(comment);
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
            // } else if (node instanceof CalendarPicker<?> picker) {
            //     if (defaultValue instanceof CharSequence sequence) {
            //         if (StrUtil.equalsAnyIgnoreCase(sequence, "CURRENT_TIMESTAMP")) {
            //             picker.setNow();
            //         }
            //     }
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
