package cn.oyzh.easyshell.tabs.garnet.terminal;

import cn.oyzh.easyshell.tabs.garnet.ShellGarnetBaseTab;
import cn.oyzh.easyshell.trees.garnet.database.ShellGarnetDatabaseTreeItem;
import cn.oyzh.fx.plus.gui.svg.glyph.TerminalSVGGlyph;
import cn.oyzh.fx.plus.FXConst;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import cn.oyzh.i18n.I18nHelper;
import javafx.scene.Cursor;

/**
 * redis终端标签页
 *
 * @author oyzh
 * @since 2027-01-02
 */
public class ShellGarnetTerminalTab extends ShellGarnetBaseTab {

    /**
     * 数据库节点
     */
    private ShellGarnetDatabaseTreeItem dbItem;

    @Override
    protected String url() {
        return FXConst.TAB_PATH + "garnet/terminal/shellGarnetTerminalTab.fxml";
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
    public void init(ShellGarnetDatabaseTreeItem dbItem) {
        this.dbItem = dbItem;
        this.controller().init(dbItem);
        this.flush();
    }

    @Override
    public ShellGarnetTerminalTabController controller() {
        return (ShellGarnetTerminalTabController) super.controller();
    }

    @Override
    public ShellGarnetDatabaseTreeItem dbItem() {
        return dbItem;
    }
}
