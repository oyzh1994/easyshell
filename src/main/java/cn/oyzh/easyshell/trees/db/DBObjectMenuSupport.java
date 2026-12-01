package cn.oyzh.easyshell.trees.db;

import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.gui.menu.MenuItemHelper;
import cn.oyzh.fx.gui.svg.glyph.CopySVGGlyph;
import cn.oyzh.fx.plus.menu.FXMenuItem;
import cn.oyzh.i18n.I18nHelper;
import javafx.scene.control.Menu;
import javafx.scene.control.MenuItem;

import java.util.ArrayList;
import java.util.List;

/**
 * 数据库对象菜单支持
 * <p>
 * 按对象类型集中生成菜单，消除各数据库叶子节点重复的菜单拼装代码。
 *
 * @author oyzh
 * @since 2026-12-02
 */
public final class DBObjectMenuSupport {

    private DBObjectMenuSupport() {
    }

    /**
     * 生成对象菜单
     *
     * @param kind    对象类型
     * @param actions 操作回调
     * @return 菜单列表
     */
    public static List<MenuItem> create(DBObjectKind kind, DBObjectActions actions) {
        List<MenuItem> items = new ArrayList<>();
        for (DBObjectCapability capability : kind.capabilities()) {
            if (!actions.supports(capability)) {
                continue;
            }
            MenuItem item = createItem(kind, capability, actions);
            if (item != null) {
                items.add(item);
            }
        }
        return items;
    }

    private static MenuItem createItem(DBObjectKind kind, DBObjectCapability capability, DBObjectActions actions) {
        return switch (capability) {
            case OPEN -> openItem(kind, actions::open);
            case DESIGN -> designItem(kind, actions::design);
            case RENAME -> renameItem(kind, actions::rename);
            case CLEAR -> MenuItemHelper.clearTable(actions::clear);
            case TRUNCATE -> MenuItemHelper.truncateTable(actions::truncate);
            case DELETE -> deleteItem(kind, actions::delete);
            case SEPARATOR -> MenuItemHelper.separator();
            case DUMP -> MenuItemHelper.dumpData(actions::dump);
            case EXPORT -> MenuItemHelper.exportData(actions::export);
            case CLONE -> cloneItem(kind, actions);
            case INFO -> infoItem(kind, actions::showInfo);
        };
    }

    private static MenuItem openItem(DBObjectKind kind, Runnable action) {
        return switch (kind) {
            case TABLE -> MenuItemHelper.openTable(action);
            case VIEW -> MenuItemHelper.openView(action);
            case QUERY -> MenuItemHelper.openQuery(action);
            default -> MenuItemHelper.openData(action);
        };
    }

    private static MenuItem designItem(DBObjectKind kind, Runnable action) {
        return switch (kind) {
            case TABLE -> MenuItemHelper.designTable(action);
            case VIEW -> MenuItemHelper.designView(action);
            case FUNCTION -> MenuItemHelper.designFunction(action);
            case PROCEDURE -> MenuItemHelper.designProcedure(action);
            case EVENT -> MenuItemHelper.designEvent(action);
            case SEQUENCE -> MenuItemHelper.designSequence(action);
            default -> null;
        };
    }

    private static MenuItem renameItem(DBObjectKind kind, Runnable action) {
        return switch (kind) {
            case TABLE -> MenuItemHelper.renameTable(action);
            case VIEW -> MenuItemHelper.renameView(action);
            case FUNCTION -> MenuItemHelper.renameFunction(action);
            case PROCEDURE -> MenuItemHelper.renameProcedure(action);
            case EVENT -> MenuItemHelper.renameEvent(action);
            case SEQUENCE -> MenuItemHelper.renameSequence(action);
            case QUERY -> MenuItemHelper.renameQuery(action);
        };
    }

    private static MenuItem deleteItem(DBObjectKind kind, Runnable action) {
        return switch (kind) {
            case TABLE -> MenuItemHelper.deleteTable(action);
            case VIEW -> MenuItemHelper.deleteView(action);
            case FUNCTION -> MenuItemHelper.deleteFunction(action);
            case PROCEDURE -> MenuItemHelper.deleteProcedure(action);
            case EVENT -> MenuItemHelper.deleteEvent(action);
            case SEQUENCE -> MenuItemHelper.deleteSequence(action);
            case QUERY -> MenuItemHelper.deleteQuery(action);
        };
    }

    private static MenuItem cloneItem(DBObjectKind kind, DBObjectActions actions) {
        return switch (kind) {
            // 表支持携带数据克隆，保持原有二级菜单
            case TABLE -> {
                Menu menu = MenuItemHelper.menu(I18nHelper.cloneTable(), new CopySVGGlyph());
                MenuItem withRecord = MenuItemHelper.menuItem(actions.cloneWithDataText(), () -> actions.cloneObject(true));
                MenuItem withoutRecord = MenuItemHelper.menuItem(actions.cloneStructureText(), () -> actions.cloneObject(false));
                menu.getItems().addAll(withRecord, withoutRecord);
                yield menu;
            }
            case VIEW -> MenuItemHelper.cloneView(() -> actions.cloneObject(false));
            case FUNCTION -> MenuItemHelper.cloneFunction(() -> actions.cloneObject(false));
            case PROCEDURE -> MenuItemHelper.cloneProcedure(() -> actions.cloneObject(false));
            case EVENT -> MenuItemHelper.cloneEvent(() -> actions.cloneObject(false));
            case SEQUENCE -> MenuItemHelper.cloneSequence(() -> actions.cloneObject(false));
            case QUERY -> new FXMenuItem(new CopySVGGlyph(), ShellI18nHelper.cloneQuery(), () -> actions.cloneObject(false));
        };
    }

    private static MenuItem infoItem(DBObjectKind kind, Runnable action) {
        return switch (kind) {
            case TABLE -> MenuItemHelper.tableInfo(action);
            case VIEW -> MenuItemHelper.viewInfo(action);
            case FUNCTION -> MenuItemHelper.functionInfo(action);
            case PROCEDURE -> MenuItemHelper.procedureInfo(action);
            case EVENT -> MenuItemHelper.eventInfo(action);
            case SEQUENCE -> MenuItemHelper.sequenceInfo(action);
            default -> null;
        };
    }
}
