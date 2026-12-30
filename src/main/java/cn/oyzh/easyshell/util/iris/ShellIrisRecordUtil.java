package cn.oyzh.easyshell.util.iris;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.iris.object.IrisColumn;
import cn.oyzh.easyshell.iris.object.IrisRecordProperty;
import cn.oyzh.fx.db.util.DBNodeUtil;
import cn.oyzh.fx.db.util.DBUtil;
import cn.oyzh.fx.editor.incubator.control.JsonTextFiled;
import cn.oyzh.fx.editor.incubator.control.LongTextFiled;
import cn.oyzh.fx.plus.gui.menu.MenuItemHelper;
import cn.oyzh.fx.plus.gui.text.field.BinaryTextFiled;
import cn.oyzh.fx.plus.gui.text.field.BitTextField;
import cn.oyzh.fx.plus.gui.text.field.BooleanTextFiled;
import cn.oyzh.fx.plus.gui.text.field.DateTextField;
import cn.oyzh.fx.plus.gui.text.field.DecimalTextField;
import cn.oyzh.fx.plus.gui.text.field.NumberTextField;
import cn.oyzh.fx.plus.gui.text.field.TimeTextField;
import cn.oyzh.fx.plus.gui.text.field.YearTextField;
import cn.oyzh.fx.plus.controls.text.field.FXTextField;
import cn.oyzh.fx.plus.menu.ContextMenuManager;
import cn.oyzh.fx.plus.menu.FXContextMenu;
import cn.oyzh.fx.plus.menu.FXMenuItem;
import cn.oyzh.fx.plus.util.ControlUtil;
import javafx.scene.Node;
import javafx.scene.layout.Background;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * @author oyzh
 * @since 2026-12-30
 */
public class ShellIrisRecordUtil {
    /**
     * 私有构造，禁止实例化
     */
    private ShellIrisRecordUtil() {
    }

    /**
     * 获取节点
     *
     * @param property 属性
     * @param object 对象
     * @param column 列
     * @return 获取到的节点
     */
    public static Node getNode(IrisRecordProperty property, Object object, IrisColumn column) {
        object = ShellIrisDataUtil.valueStandardization(column, object);
        Node node;
        node = DBNodeUtil.getNode(object, column);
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
     * 格式化值
     *
     * @param object 对象
     * @param column 列
     * @return 结果字符串
     */
    public static String formatValue(Object object, IrisColumn column) {
        object = ShellIrisDataUtil.valueStandardization(column, object);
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
        } else if (column.supportInteger()) {
            val = NumberTextField.format(object);
        } else if (column.supportDigits()) {
            val = DecimalTextField.format(object);
        } else if (column.supportBit()) {
            val = BitTextField.format(object);
        } else if (column.supportBoolean()) {
            val = BooleanTextFiled.format(object);
        } else if (column.isDateType()) {
            val = DateTextField.format(object);
        } else if (column.isTimeType()) {
            val = TimeTextField.format(object);
        } else if (column.isYearType()) {
            val = YearTextField.format(object);
        } else if (column.supportText()) {
            val = LongTextFiled.format(object);
        } else {
            val = FXTextField.format(object);
        }
        return val;
    }

    /**
     * 获取列MenuItem
     *
     * @param property 属性
     * @return 获取到的列MenuItem
     */
    public static List<FXMenuItem> getColumnMenuItem(IrisRecordProperty property) {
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
