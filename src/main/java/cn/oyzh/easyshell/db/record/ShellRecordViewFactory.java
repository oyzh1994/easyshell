package cn.oyzh.easyshell.db.record;

import cn.oyzh.easyshell.tabs.ShellTabPane;
import cn.oyzh.easyshell.tabs.db.record.ShellDBRecordTab;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import cn.oyzh.fx.plus.gui.tabs.RichTab;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.window.StageManager;
import javafx.scene.control.Tab;

/**
 * 统一数据库记录页入口。
 * <p>
 * 表记录与视图记录共用 {@link ShellDBRecordTab}，差异全部由
 * {@link ShellRecordTarget} 承载。Mongo 文档模型不支持本入口。
 *
 * @author oyzh
 * @since 2026-12-01
 */
public final class ShellRecordViewFactory {

    /**
     * 构造ShellRecordViewFactory实例
     */
    private ShellRecordViewFactory() {
    }

    /**
     * 打开统一记录页。
     *
     * @param tabPane  标签页面板
     * @param treeItem 表或视图树节点
     * @return 已打开的记录页，失败返回 null
     */
    public static RichTab open(ShellTabPane tabPane, Object treeItem) {
        if (tabPane == null || treeItem == null) {
            return null;
        }
        ShellRecordTarget target = ShellRecordTargets.of(treeItem);
        if (target == null) {
            MessageBox.warn(ShellI18nHelper.recordUnsupported(), StageManager.getFrontWindow());
            return null;
        }
        ShellDBRecordTab recordTab = findTab(tabPane, target);
        if (recordTab == null) {
            recordTab = new ShellDBRecordTab();
            tabPane.addTab(recordTab);
        }
        tabPane.select(recordTab);
        recordTab.init(target);
        return recordTab;
    }

    /**
     * 查找已打开的记录页。
     *
     * @param tabPane 标签页面板
     * @param target  记录页目标
     * @return 记录页
     */
    private static ShellDBRecordTab findTab(ShellTabPane tabPane, ShellRecordTarget target) {
        for (Tab tab : tabPane.getTabs()) {
            if (tab instanceof ShellDBRecordTab recordTab
                    && recordTab.target() != null
                    && recordTab.target().source() == target.source()
                    && java.util.Objects.equals(recordTab.target().objectName(), target.objectName())) {
                return recordTab;
            }
        }
        return null;
    }
}
