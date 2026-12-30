package cn.oyzh.easyshell.util.tdengine;

import cn.oyzh.easyshell.tdengine.object.TdengineRecordProperty;
import cn.oyzh.fx.db.column.DBColumn;
import cn.oyzh.fx.db.util.DBNodeUtil;
import cn.oyzh.fx.db.util.DBUtil;
import cn.oyzh.fx.plus.gui.menu.MenuItemHelper;
import cn.oyzh.fx.plus.controls.text.field.FXTextField;
import cn.oyzh.fx.plus.menu.ContextMenuManager;
import cn.oyzh.fx.plus.menu.FXContextMenu;
import cn.oyzh.fx.plus.menu.FXMenuItem;
import javafx.scene.Node;

import java.util.ArrayList;
import java.util.List;

/**
 * TDengine 记录显示工具。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public final class ShellTdengineRecordUtil {

    /**
     * 构造ShellTdengineRecordUtil实例
     */
    private ShellTdengineRecordUtil() {
    }

    /**
     * 格式化值
     *
     * @param value  值
     * @param column 列
     * @return 结果字符串
     */
    public static String formatValue(Object value, DBColumn column) {
        return ShellTdengineDataUtil.formatValue(value, column);
    }

    /**
     * 获取记录编辑节点
     *
     * @param property 记录属性
     * @param value    当前值
     * @param column   字段
     * @return 编辑节点
     */
    public static Node getNode(TdengineRecordProperty property, Object value, DBColumn column) {
        value = ShellTdengineDataUtil.valueStandardization(value);
        Node node = DBNodeUtil.getNode(value, column);
        if (node instanceof FXTextField textField) {
            if (value == null) {
                if (column.exampleValue() == null) {
                    textField.setPromptText(DBUtil.nullPromptText());
                } else {
                    textField.setPromptText(column.exampleValue().toString());
                }
            }
            textField.setOnContextMenuRequested(event -> {
                if (textField.getContextMenu() == null) {
                    FXContextMenu contextMenu = ContextMenuManager.createContextMenu(
                            textField, getColumnMenuItem(property));
                    ContextMenuManager.setContextMenu(textField, contextMenu);
                    ContextMenuManager.showContextMenu(contextMenu, textField, event);
                }
            });
            textField.addTextChangeListener((observable, oldValue, newValue) -> property.setChanged(true));
        }
        return node;
    }

    /**
     * 获取字段菜单列表
     *
     * @param property 属性
     * @return 菜单列表
     */
    private static List<FXMenuItem> getColumnMenuItem(TdengineRecordProperty property) {
        List<FXMenuItem> menuItems = new ArrayList<>();
        menuItems.add(MenuItemHelper.copy_no_graphic(property::vCopy));
        menuItems.add(MenuItemHelper.paste_no_graphic(property::vPaste));
        menuItems.add(MenuItemHelper.setToNull_no_graphic(property::vSetToNull));
        menuItems.add(MenuItemHelper.setToEmptyString_no_graphic(property::vSetToEmptyString));
        menuItems.add(MenuItemHelper.copyAsInsertStatement_no_graphic(property::vCopyAsInsertSql));
        menuItems.add(MenuItemHelper.copyAsUpdateStatement_no_graphic(property::vCopyAsUpdateSql));
        return menuItems;
    }
}
