package cn.oyzh.easyshell.util.db;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.influxdb.ShellInfluxdbHelper;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.util.DBUtil;
import cn.oyzh.fx.plus.gui.menu.MenuItemHelper;
import cn.oyzh.fx.plus.gui.svg.glyph.CopySVGGlyph;
import cn.oyzh.fx.plus.util.ClipboardUtil;
import cn.oyzh.i18n.I18nHelper;
import javafx.scene.control.Menu;
import javafx.scene.control.MenuItem;
import javafx.scene.control.SeparatorMenuItem;

import java.util.List;

/**
 * 数据库树节点复制辅助类
 * <p>
 * 统一生成右键菜单中的「复制」子菜单（名称/限定名称）与限定名称文本。
 * 限定名称沿用 {@link DBUtil#wrap(String, DBDialect)} 的方言标识符包装规则，
 * 按「库.模式.表.对象」顺序拼接并自动跳过空层级。
 *
 * @author oyzh
 * @since 2026-12-16
 */
public class ShellDBCopyHelper {

    /**
     * 私有构造，禁止实例化
     */
    private ShellDBCopyHelper() {
    }

    /**
     * 拼接限定名称
     * <p>
     * 各名称片段按从外到内的顺序传入（如库、模式、表、字段），空白片段自动跳过；
     * 每段使用方言对应的标识符包装（如 MySQL 反引号、PostgreSQL 双引号、SQL Server 方括号）。
     *
     * @param dialect  数据库方言
     * @param segments 名称片段
     * @return 限定名称
     */
    public static String qualifiedName(DBDialect dialect, String... segments) {
        if (segments == null) {
            return "";
        }
        StringBuilder builder = new StringBuilder();
        for (String segment : segments) {
            if (StringUtil.isBlank(segment)) {
                continue;
            }
            if (!builder.isEmpty()) {
                builder.append('.');
            }
            if (dialect == DBDialect.INFLUXDB) {
                // InfluxQL 标识符使用双引号并以反斜杠转义，与通用 SQL 双写引号规则不同
                builder.append(ShellInfluxdbHelper.quote(segment));
            } else {
                builder.append(DBUtil.wrap(segment, dialect));
            }
        }
        return builder.toString();
    }

    /**
     * 构建复制菜单
     *
     * @param name          名称
     * @param qualifiedName 限定名称
     * @return 复制菜单
     */
    public static Menu copyMenu(String name, String qualifiedName) {
        Menu menu = MenuItemHelper.menu(I18nHelper.copy(), new CopySVGGlyph());
        menu.getItems().addAll(
                MenuItemHelper.menuItem(I18nHelper.name(), () -> ClipboardUtil.setStringAndTip(name == null ? "" : name)),
                MenuItemHelper.menuItem(ShellI18nHelper.qualifiedName(), () -> ClipboardUtil.setStringAndTip(qualifiedName == null ? "" : qualifiedName))
        );
        return menu;
    }

    /**
     * 在菜单末尾追加复制菜单
     *
     * @param items         菜单项列表
     * @param name          名称
     * @param qualifiedName 限定名称
     */
    public static void appendCopyMenu(List<MenuItem> items, String name, String qualifiedName) {
        if (items == null) {
            return;
        }
        if (!items.isEmpty() && !(items.getLast() instanceof SeparatorMenuItem)) {
            items.add(MenuItemHelper.separator());
        }
        items.add(copyMenu(name, qualifiedName));
    }

    /**
     * 为数据库对象节点追加复制菜单
     *
     * @param items     菜单项列表
     * @param scopeItem 所属作用域/对象节点
     * @param name      名称
     */
    public static void appendObjectMenu(List<MenuItem> items, ShellDBTreeItem<?, ?> scopeItem, String name) {
        String qualifiedName = qualifiedName(scopeItem.getDialect(), scopeItem.dbName(), scopeItem.schema(), name);
        appendCopyMenu(items, name, qualifiedName);
    }
}
