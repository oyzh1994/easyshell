package cn.oyzh.easyshell.valkey.tabs.terminal;

import cn.oyzh.easyshell.valkey.tabs.ShellValkeyBaseTab;
import cn.oyzh.easyshell.valkey.trees.database.ShellValkeyDatabaseTreeItem;
import cn.oyzh.fx.gui.svg.glyph.TerminalSVGGlyph;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import cn.oyzh.i18n.I18nHelper;
import javafx.scene.Cursor;

/**
 * redis终端标签页
 *
 * @author oyzh
 * @since 2026-11-07
 */
public class ShellValkeyTerminalTab extends ShellValkeyBaseTab {

    /**
     * 数据库节点
     */
    private ShellValkeyDatabaseTreeItem dbItem;

    @Override
    protected String url() {
        return "/valkey/tabs/terminal/shellValkeyTerminalTab.fxml";
    }

    @Override
    public void flushGraphic() {
        SVGGlyph graphic = (SVGGlyph) this.getGraphic();
        if (graphic == null) {
            graphic = new TerminalSVGGlyph();
            graphic.setCursor(Cursor.DEFAULT);
            this.setGraphic(graphic);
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
    public void init(ShellValkeyDatabaseTreeItem dbItem) {
        this.dbItem = dbItem;
        this.controller().init(dbItem);
        this.flush();
    }

    @Override
    public ShellValkeyTerminalTabController controller() {
        return (ShellValkeyTerminalTabController) super.controller();
    }

    @Override
    public ShellValkeyDatabaseTreeItem dbItem() {
        return dbItem;
    }
}
