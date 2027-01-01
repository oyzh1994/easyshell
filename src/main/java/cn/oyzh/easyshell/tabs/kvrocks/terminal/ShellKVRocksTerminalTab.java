package cn.oyzh.easyshell.tabs.kvrocks.terminal;

import cn.oyzh.easyshell.tabs.kvrocks.ShellKVRocksBaseTab;
import cn.oyzh.easyshell.trees.kvrocks.database.ShellKVRocksDatabaseTreeItem;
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
public class ShellKVRocksTerminalTab extends ShellKVRocksBaseTab {

    /**
     * 数据库节点
     */
    private ShellKVRocksDatabaseTreeItem dbItem;

    @Override
    protected String url() {
        return FXConst.TAB_PATH + "kvrocks/terminal/shellKVRocksTerminalTab.fxml";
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
    public void init(ShellKVRocksDatabaseTreeItem dbItem) {
        this.dbItem = dbItem;
        this.controller().init(dbItem);
        this.flush();
    }

    @Override
    public ShellKVRocksTerminalTabController controller() {
        return (ShellKVRocksTerminalTabController) super.controller();
    }

    @Override
    public ShellKVRocksDatabaseTreeItem dbItem() {
        return dbItem;
    }
}
