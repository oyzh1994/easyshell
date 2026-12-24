package cn.oyzh.easyshell.util.oceanbase;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.fx.db.ShellDBSetTextFiled;
import cn.oyzh.easyshell.oceanbase.object.OceanbaseColumn;
import cn.oyzh.easyshell.oceanbase.object.OceanbaseRecordProperty;
import cn.oyzh.fx.db.util.DBNodeUtil;
import cn.oyzh.fx.db.util.DBUtil;
import cn.oyzh.fx.editor.incubator.control.JsonTextFiled;
import cn.oyzh.fx.editor.incubator.control.LongTextFiled;
import cn.oyzh.fx.plus.gui.menu.MenuItemHelper;
import cn.oyzh.fx.plus.gui.text.field.BinaryTextFiled;
import cn.oyzh.fx.plus.gui.text.field.BitTextField;
import cn.oyzh.fx.plus.gui.text.field.BooleanTextFiled;
import cn.oyzh.fx.plus.gui.text.field.DateTextField;
import cn.oyzh.fx.plus.gui.text.field.DateTimeTextField;
import cn.oyzh.fx.plus.gui.text.field.DecimalTextField;
import cn.oyzh.fx.plus.gui.text.field.ExampleTextField;
import cn.oyzh.fx.plus.gui.text.field.NumberTextField;
import cn.oyzh.fx.plus.gui.text.field.SelectTextFiled;
import cn.oyzh.fx.plus.gui.text.field.TimeTextField;
import cn.oyzh.fx.plus.gui.text.field.YearTextField;
import cn.oyzh.fx.plus.controls.text.field.FXTextField;
import cn.oyzh.fx.plus.menu.ContextMenuManager;
import cn.oyzh.fx.plus.menu.FXContextMenu;
import cn.oyzh.fx.plus.menu.FXMenuItem;
import cn.oyzh.fx.plus.util.ControlUtil;
import javafx.scene.Node;
import javafx.scene.layout.Background;
import javafx.scene.paint.Color;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * @author oyzh
 * @since 2025-11-06
 */
public class ShellOceanbaseRecordUtil {
    /**
     * 私有构造，禁止实例化
     */
    private ShellOceanbaseRecordUtil() {
    }

    /**
     * 获取节点
     *
     * @param property 属性
     * @param object   对象
     * @param column   字段
     * @return 节点
     */
    public static Node getNode(OceanbaseRecordProperty property, Object object, OceanbaseColumn column) {
        object = ShellOceanbaseDataUtil.valueStandardization(column, object);
        Node node;
        if (column.isSetType()) {
            ShellDBSetTextFiled textField = new ShellDBSetTextFiled(column.getValueList());
            textField.setValue(object);
            textField.setBackground(ControlUtil.background(Color.valueOf("#E8E0F0")));
            node = textField;
        } else if (column.supportEnum()) {
            SelectTextFiled<String> textField = new SelectTextFiled<>();
            textField.setEditable(false);
            textField.setItemList(column.getValueList());
            textField.setValue(object);
            textField.setBackground(ControlUtil.background(Color.valueOf("#E8E0F0")));
            node = textField;
        } else {
            node = DBNodeUtil.getNode(object, column);
        }

        //        if (column.supportJson()) {
        //            JsonTextFiled textField = new JsonTextFiled();
        //            textField.setValue(object);
        ////            textField.setBackground(ControlUtil.background(Color.valueOf("#C9E4E8")));
        //            node = textField;
        //        } else if (column.supportText()) {
        //            LongTextFiled textField = new LongTextFiled();
        //            textField.setValue(object);
        ////            textField.setBackground(ControlUtil.background(Color.valueOf("#A1C9D1")));
        //            node = textField;
        //        } else if (column.supportBinary()) {
        //            BinaryTextFiled textField = new BinaryTextFiled();
        //            textField.setValue(object);
        ////            textField.setBackground(ControlUtil.background(Color.valueOf("#FBF0D0")));
        //            node = textField;
        //        } else if (column.supportEnum()) {
        //            SelectTextFiled<String> textField = new SelectTextFiled<>();
        //            textField.setEditable(false);
        //            textField.setItemList(column.getValueList());
        //            textField.setValue(object);
        ////            textField.setBackground(ControlUtil.background(Color.valueOf("#E8E0F0")));
        //            node = textField;
        //        } else if (column.supportInteger()) {
        //            NumberTextField textField = new NumberTextField();
        //            textField.setValue(object);
        ////            textField.setBackground(ControlUtil.background(Color.valueOf("#D7EED0")));
        //            node = textField;
        //        } else if (column.supportDigits()) {
        //            DecimalTextField textField = new DecimalTextField();
        //            textField.setValue(object);
        ////            textField.setBackground(ControlUtil.background(Color.valueOf("#CDECFA")));
        //            node = textField;
        //        } else if (column.supportBit()) {
        //            BitTextField textField = new BitTextField();
        //            textField.setValue(object);
        ////            textField.setBackground(ControlUtil.background(Color.valueOf("#FCE1E4")));
        //            node = textField;
        //        } else if (column.isDateType()) {
        //            DateTextField textField = new DateTextField();
        //            textField.setValue(object);
        ////            textField.setBackground(ControlUtil.background(Color.valueOf("#F1E1F5")));
        //            node = textField;
        //        } else if (column.isTimeType()) {
        //            TimeTextField textField = new TimeTextField();
        //            textField.setValue(object);
        //            textField.setBackground(ControlUtil.background(Color.valueOf("#E0F0E8")));
        //            node = textField;
        //        } else if (column.isYearType()) {
        //            YearTextField textField = new YearTextField();
        //            textField.setValue(object);
        //            textField.setBackground(ControlUtil.background(Color.valueOf("#F0E8E0")));
        //            node = textField;
        //        } else if (column.supportTimestamp() || column.isDateTimeType()) {
        //            DateTimeTextField textField = new DateTimeTextField();
        //            textField.setValue(object);
        //            textField.setBackground(ControlUtil.background(Color.valueOf("#F1E1F5")));
        //            node = textField;
        //        } else if (column.supportGeometry()) {
        //            ExampleTextField textField = new ExampleTextField();
        //            textField.setExample(column.exampleValue());
        //            textField.setValue(object);
        //            textField.setBackground(ControlUtil.background(Color.valueOf("#D4E8D0")));
        //            node = textField;
        //        } else {
        //            FXTextField textField = new FXTextField();
        //            textField.setValue(object);
        ////            textField.setBackground(ControlUtil.background(Color.valueOf("#FDD4D3")));
        //            node = textField;
        //        }
        if (node instanceof FXTextField textField) {
            if (object == null) {
                if (column.exampleValue() == null) {
                    textField.setPromptText(DBUtil.nullPromptText());
                } else {
                    textField.setPromptText(column.exampleValue().toString());
                }
            }
            if (textField.getBackground() == null) {
                Background bg = ControlUtil.background(DBNodeUtil.getNodeBackground(column));
                textField.setBackground(bg);
            }
            textField.setOnContextMenuRequested(event -> {
                if (textField.getContextMenu() == null) {
                    List<FXMenuItem> menuItems = getColumnMenuItem(property);
                    FXContextMenu contextMenu = ContextMenuManager.createContextMenu(textField, menuItems);
                    ContextMenuManager.setContextMenu(textField, contextMenu);
                    ContextMenuManager.showContextMenu(contextMenu, textField, event);
                }
            });
            textField.addTextChangeListener((observable, oldValue, newValue) -> property.setChanged(true));
        }
        return node;
    }

    /**
     * 格式值
     *
     * @param object 对象
     * @param column 字段
     * @return 值
     */
    public static String formatValue(Object object, OceanbaseColumn column) {
        object = ShellOceanbaseDataUtil.valueStandardization(column, object);
        String val = null;
        String columnType = column.getType();
        if (StringUtil.isBlank(columnType)) {
            if (object instanceof CharSequence sequence) {
                val = sequence.toString();
            } else if (object instanceof byte[] bytes) {
                val = new String(bytes);
            } else if (object instanceof Date date) {
                val = date.toString();
            } else if (object != null) {
                val = object.toString();
            }
        } else if (column.supportJson()) {
            val = JsonTextFiled.format(object);
        } else if (column.supportBinary()) {
            val = BinaryTextFiled.format(object);
        } else if (column.isSetType()) {
            val = object == null ? null : object.toString();
        } else if (column.supportEnum()) {
            val = SelectTextFiled.format(object);
        } else if (column.supportBoolean()) {
            val = BooleanTextFiled.format(object);
        } else if (column.supportInteger()) {
            val = NumberTextField.format(object);
        } else if (column.supportDigits()) {
            val = DecimalTextField.format(object);
        } else if (column.supportBit()) {
            val = BitTextField.format(object);
        } else if (column.isDateType()) {
            val = DateTextField.format(object);
        } else if (column.isTimeType()) {
            val = TimeTextField.format(object);
        } else if (column.isYearType()) {
            val = YearTextField.format(object);
        } else if (column.supportTimestamp() || column.isDateTimeType()) {
            val = DateTimeTextField.format(object);
            //        } else if (column.supportString()) {
            //            val = ClearableTextField.format(object);
        } else if (column.supportText()) {
            val = LongTextFiled.format(object);
        } else if (column.supportGeometry()) {
            val = ExampleTextField.format(object);
        } else {
            val = FXTextField.format(object);
        }
        return val;
    }

    //    public static ContextMenu getColumnContextMenu(OceanbaseRecordProperty property) {
    //        ContextMenu contextMenu = new ContextMenu();
    //        contextMenu.getItems().setAll(getColumnMenuItem(property));
    //        return contextMenu;
    //    }

    /**
     * 获取字段菜单列表
     *
     * @param property 属性
     * @return 菜单列表
     */
    public static List<FXMenuItem> getColumnMenuItem(OceanbaseRecordProperty property) {
        List<FXMenuItem> menuItems = new ArrayList<>();
        FXMenuItem copy = MenuItemHelper.copy_no_graphic(property::vCopy);
        menuItems.add(copy);
        FXMenuItem paste = MenuItemHelper.paste_no_graphic(property::vPaste);
        menuItems.add(paste);
        FXMenuItem setToNull = MenuItemHelper.setToNull_no_graphic(property::vSetToNull);
        menuItems.add(setToNull);
        FXMenuItem setToEmptyString = MenuItemHelper.setToEmptyString_no_graphic(property::vSetToEmptyString);
        menuItems.add(setToEmptyString);
        FXMenuItem copyAsInsertStatement = MenuItemHelper.copyAsInsertStatement_no_graphic(property::vCopyAsInsertSql);
        menuItems.add(copyAsInsertStatement);
        FXMenuItem copyAsUpdateStatement = MenuItemHelper.copyAsUpdateStatement_no_graphic(property::vCopyAsUpdateSql);
        menuItems.add(copyAsUpdateStatement);
        return menuItems;
    }
}
