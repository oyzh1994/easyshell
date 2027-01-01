package cn.oyzh.easyshell.tabs.dragonfly.key;

import cn.oyzh.easyshell.tabs.dragonfly.ShellDragonflyBaseTab;
import cn.oyzh.easyshell.trees.dragonfly.database.ShellDragonflyDatabaseTreeItem;
import cn.oyzh.easyshell.trees.dragonfly.key.ShellDragonflyKeyTreeItem;
import cn.oyzh.fx.plus.gui.svg.glyph.key.KeySVGGlyph;
import cn.oyzh.fx.plus.FXConst;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.i18n.I18nHelper;
import javafx.event.Event;
import javafx.scene.Cursor;

/**
 * dragonfly键标签页
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellDragonflyKeyTab extends ShellDragonflyBaseTab {

    @Override
    protected String url() {
        return FXConst.TAB_PATH + "dragonfly/key/shellDragonflyKeyTab.fxml";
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
        ShellDragonflyKeyTreeItem item = this.item();
        if (item != null) {
            this.text(item.key() + "@" + this.dbName() + "(" + this.connectName() + ")");
        }
    }

    /**
     * 初始化
     *
     * @param item 键节点
     */
    public void init(ShellDragonflyKeyTreeItem item) {
        this.controller().init(item);
        this.flush();
    }

    @Override
    public ShellDragonflyKeyTabController controller() {
        return (ShellDragonflyKeyTabController) super.controller();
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
    public ShellDragonflyKeyTreeItem item() {
        ShellDragonflyKeyTabController controller = this.controller();
        return controller == null ? null : controller.item();
    }

    /**
     * 获取键名称
     *
     * @return 键名称
     */
    public String key() {
        ShellDragonflyKeyTreeItem item = this.item();
        return item == null ? null : item.key();
    }

    @Override
    public ShellDragonflyDatabaseTreeItem dbItem() {
        ShellDragonflyKeyTreeItem item = this.item();
        return item == null ? null : item.dbItem();
    }

    /**
     * 是否有未保存数据
     *
     * @return 结果
     */
    public boolean hasUnsavedData() {
        ShellDragonflyKeyTreeItem item = this.item();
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
