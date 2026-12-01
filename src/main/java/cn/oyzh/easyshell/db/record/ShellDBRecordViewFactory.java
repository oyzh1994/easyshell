package cn.oyzh.easyshell.db.record;

import cn.oyzh.easyshell.tabs.ShellTabPane;
import cn.oyzh.easyshell.tabs.db.record.ShellDBRecordTab;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.window.StageManager;
import javafx.scene.control.Tab;

/**
 * 统一数据库记录页入口。
 * <p>
 * 旧数据库记录页本次保持原样，调用方可通过本工厂显式打开新页面：
 * {@code ShellDBRecordViewFactory.open(tabPane, tableOrViewTreeItem)}。
 * Mongo 树节点会被拒绝。
 *
 * @author oyzh
 * @since 2026-12-01
 */
public final class ShellDBRecordViewFactory {

    private ShellDBRecordViewFactory() {
    }

    /**
     * 打开统一记录页。
     *
     * @param tabPane     标签页面板
     * @param treeItem    表或视图树节点
     * @return 已打开的记录页，失败返回 null
     */
    public static ShellDBRecordTab open(ShellTabPane tabPane, Object treeItem) {
        if (tabPane == null || treeItem == null) {
            return null;
        }
        ShellDBRecordTarget target = ShellDBRecordTargets.of(treeItem);
        if (target == null) {
            MessageBox.warn("当前对象不支持统一记录页", StageManager.getFrontWindow());
            return null;
        }
        ShellDBRecordTab tab = findTab(tabPane, target);
        if (tab == null) {
            tab = new ShellDBRecordTab();
            tabPane.addTab(tab);
        }
        tabPane.select(tab);
        tab.init(target);
        return tab;
    }

    /**
     * 查找已打开的记录页。
     *
     * @param tabPane 标签页面板
     * @param target  记录页目标
     * @return 记录页
     */
    private static ShellDBRecordTab findTab(ShellTabPane tabPane, ShellDBRecordTarget target) {
        for (Tab tab : tabPane.getTabs()) {
            if (tab instanceof ShellDBRecordTab recordTab
                    && recordTab.source() == target.source()
                    && recordTab.view() == target.view()
                    && java.util.Objects.equals(recordTab.objectName(), target.objectName())) {
                return recordTab;
            }
        }
        return null;
    }
}
