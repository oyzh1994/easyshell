package cn.oyzh.easyshell.tabs.db.table;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db.table.ShellTableTarget;
import cn.oyzh.fx.db.table.DBTable;
import cn.oyzh.fx.plus.gui.svg.glyph.database.TableSVGGlyph;
import cn.oyzh.fx.plus.gui.tabs.RichTab;
import cn.oyzh.fx.plus.FXConst;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.i18n.I18nHelper;
import javafx.event.Event;
import javafx.scene.Cursor;

/**
 * 统一表设计标签页。
 *
 * @author oyzh
 * @since 2026-12-11
 */
public class ShellDBTableDesignTab extends RichTab {

    @Override
    protected String url() {
        return FXConst.TAB_PATH + "db/table/shellDBTableDesignTab.fxml";
    }

    @Override
    public void flushGraphic() {
        TableSVGGlyph graphic = (TableSVGGlyph) this.getGraphic();
        if (graphic == null) {
            graphic = new TableSVGGlyph();
            graphic.setCursor(Cursor.DEFAULT);
            this.setGraphic(graphic);
        }
    }

    @Override
    public void flushTitle() {
        String name = this.tableName();
        if (StringUtil.isBlank(name)) {
            name = I18nHelper.unnamedTable();
        }
        if (this.isUnsaved()) {
            this.text("* " + name + "@" + this.scope() + "(" + this.connectName() + ")");
        } else {
            this.text(name + "@" + this.scope() + "(" + this.connectName() + ")");
        }
    }

    /**
     * 执行 tableName 操作。
     *
     * @return 处理结果。
     */
    public String tableName() {
        return this.controller().tableName();
    }

    /**
     * 执行 scope 操作。
     *
     * @return 处理结果。
     */
    public String scope() {
        return this.controller().scope();
    }

    /**
     * 执行 connectName 操作。
     *
     * @return 处理结果。
     */
    public String connectName() {
        ShellTableTarget<?> target = this.target();
        return target == null ? null : target.connectName();
    }

    /**
     * 执行 target 操作。
     *
     * @return 处理结果。
     */
    public ShellTableTarget<?> target() {
        return this.controller().getTarget();
    }

    /**
     * 执行 init 操作。
     *
     * @param table 表。
     * @param target 目标。
     */
    public void init(DBTable table, ShellTableTarget<?> target) {
        this.controller().init(table, target);
        this.flush();
    }

    /** 重命名后原地刷新（不关闭 tab），保持位置与选中态。 */
    public void reloadRenamed(String newName) {
        this.controller().reloadRenamed(newName);
        this.flush();
    }

    /**
     * 选中指定页签与子对象
     *
     * @param tabId    页签标识
     * @param itemName 子对象名称
     */
    public void selectSubItem(String tabId, String itemName) {
        this.controller().selectSubItem(tabId, itemName);
    }

    @Override
    public ShellDBTableDesignTabController controller() {
        return (ShellDBTableDesignTabController) super.controller();
    }

    /**
     * 判断是否Unsaved。
     *
     * @return 判断结果。
     */
    public boolean isUnsaved() {
        return this.controller().isUnsaved();
    }

    @Override
    protected void onTabCloseRequest(Event event) {
        if (this.isUnsaved() && !MessageBox.confirm(I18nHelper.unsavedAndContinue(), this.getWindow())) {
            event.consume();
        } else {
            this.closeTab();
        }
    }
}
