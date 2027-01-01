package cn.oyzh.easyshell.tabs.dragonfly.terminal;

import cn.oyzh.easyshell.tabs.dragonfly.ShellDragonflyBaseTab;
import cn.oyzh.easyshell.trees.dragonfly.database.ShellDragonflyDatabaseTreeItem;
import cn.oyzh.fx.plus.gui.svg.glyph.TerminalSVGGlyph;
import cn.oyzh.fx.plus.FXConst;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import cn.oyzh.i18n.I18nHelper;
import javafx.scene.Cursor;

/**
 * dragonfly终端标签页
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellDragonflyTerminalTab extends ShellDragonflyBaseTab {

    /**
     * 数据库节点
     */
    private ShellDragonflyDatabaseTreeItem dbItem;

    @Override
    protected String url() {
        return FXConst.TAB_PATH + "dragonfly/terminal/shellDragonflyTerminalTab.fxml";
    }

    @Override
    public void flushGraphic() {
        SVGGlyph graphic = (SVGGlyph) this.getGraphic();
        if (graphic == null) {
            graphic = new TerminalSVGGlyph();
            graphic.cursor(Cursor.DEFAULT);
            this.graphic(graphic);
        }
    }

    @Override
    public void flushTitle() {
        this.text(I18nHelper.terminal() + "@" + this.dbName() + "(" + this.connectName() + ")");
    }

    /**
     * 初始化
     *
     * @param dbItem 数据库节点
     */
    public void init(ShellDragonflyDatabaseTreeItem dbItem) {
        this.dbItem = dbItem;
        this.controller().init(dbItem);
        this.flush();
    }

    @Override
    public ShellDragonflyTerminalTabController controller() {
        return (ShellDragonflyTerminalTabController) super.controller();
    }

    @Override
    public ShellDragonflyDatabaseTreeItem dbItem() {
        return dbItem;
    }
}
