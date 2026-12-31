package cn.oyzh.easyshell.trees.tdengine.table;

import cn.oyzh.easyshell.tdengine.object.TdengineTable;
import cn.oyzh.easyshell.trees.db.value.ShellDBTableTreeItemValue;
import cn.oyzh.i18n.I18nResourceBundle;
import javafx.scene.paint.Color;

/**
 * TDengine 表节点值。
 * <p>
 * 节点名称为表名，额外信息标注超级表/子表类型，普通表不显示额外信息。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class ShellTdengineTableTreeItemValue extends ShellDBTableTreeItemValue {

    /**
     * 构造 TDengine 表节点值
     *
     * @param item 表节点
     */
    public ShellTdengineTableTreeItemValue(ShellTdengineTableTreeItem item) {
        super(item);
    }

    @Override
    public ShellTdengineTableTreeItem item() {
        return (ShellTdengineTableTreeItem) super.item();
    }

    @Override
    public String extra() {
        TdengineTable table = this.item().value();
        if (table != null && table.isStable()) {
            return "(" + I18nResourceBundle.i18nString("shell.tdengine.stable") + ")";
        }
        if (table != null && table.isChild()) {
            return "(" + I18nResourceBundle.i18nString("shell.tdengine.childTable") + ")";
        }
        return super.extra();
    }

    @Override
    public Color extraColor() {
        return Color.DARKGREY;
    }
}
