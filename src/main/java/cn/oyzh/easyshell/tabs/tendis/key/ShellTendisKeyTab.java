package cn.oyzh.easyshell.tabs.tendis.key;

import cn.oyzh.easyshell.tabs.tendis.ShellTendisBaseTab;
import cn.oyzh.easyshell.trees.tendis.database.ShellTendisDatabaseTreeItem;
import cn.oyzh.easyshell.trees.tendis.key.ShellTendisKeyTreeItem;
import cn.oyzh.fx.plus.gui.svg.glyph.key.KeySVGGlyph;
import cn.oyzh.fx.plus.FXConst;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.i18n.I18nHelper;
import javafx.event.Event;
import javafx.scene.Cursor;

/**
 * redis键标签页
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellTendisKeyTab extends ShellTendisBaseTab {

    @Override
    protected String url() {
        return FXConst.TAB_PATH + "tendis/key/shellTendisKeyTab.fxml";
    }

    @Override
    public void flushGraphic() {
        SVGGlyph graphic = (SVGGlyph) this.getGraphic();
        if (graphic == null) {
            graphic = new KeySVGGlyph();
            graphic.cursor(Cursor.DEFAULT);
            this.graphic(graphic);
        }
    }

    @Override
    public void flushTitle() {
        ShellTendisKeyTreeItem item = this.item();
        if (item != null) {
            this.text(item.key() + "@" + this.dbName() + "(" + this.connectName() + ")");
        }
    }

    /**
     * 初始化
     *
     * @param item 键节点
     */
    public void init(ShellTendisKeyTreeItem item) {
        this.controller().init(item);
        this.flush();
    }

    @Override
    public ShellTendisKeyTabController controller() {
        return (ShellTendisKeyTabController) super.controller();
    }

    @Override
    public void reload() {
        this.controller().reloadKey();
    }

    /**
     * 获取键节点
     *
     * @return 键节点
     */
    public ShellTendisKeyTreeItem item() {
        ShellTendisKeyTabController controller = this.controller();
        return controller == null ? null : controller.item();
    }

    /**
     * 获取键名称
     *
     * @return 键名称
     */
    public String key() {
        ShellTendisKeyTreeItem item = this.item();
        return item == null ? null : item.key();
    }

    @Override
    public ShellTendisDatabaseTreeItem dbItem() {
        ShellTendisKeyTreeItem item = this.item();
        return item == null ? null : item.dbItem();
    }

    /**
     * 是否有未保存数据
     *
     * @return 结果
     */
    public boolean hasUnsavedData() {
        ShellTendisKeyTreeItem item = this.item();
        return item != null && item.isDataUnsaved();
    }

    @Override
    protected void onTabCloseRequest(Event event) {
        if (this.hasUnsavedData() && !MessageBox.confirm(I18nHelper.unsavedAndContinue(), this.getWindow())) {
            event.consume();
        } else {
            this.closeTab();
        }
    }
}
