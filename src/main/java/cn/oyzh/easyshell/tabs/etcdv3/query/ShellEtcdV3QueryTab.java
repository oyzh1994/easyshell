package cn.oyzh.easyshell.tabs.etcdv3.query;

import cn.oyzh.easyshell.domain.ShellQuery;
import cn.oyzh.easyshell.trees.etcdv3.query.ShellEtcdV3QueriesTreeItem;
import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
import cn.oyzh.fx.plus.gui.svg.glyph.QuerySVGGlyph;
import cn.oyzh.fx.plus.gui.tabs.RichTab;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.i18n.I18nHelper;
import javafx.event.Event;
import javafx.scene.Cursor;

/**
 * etcdv3查询标签页
 *
 * @author oyzh
 * @since 2026-12-25
 */
public class ShellEtcdV3QueryTab extends RichTab {

    /**
     * 查询分类节点
     */
    private ShellEtcdV3QueriesTreeItem queriesItem;

    @Override
    protected String url() {
        return "/tabs/etcdv3/query/shellEtcdV3QueryTab.fxml";
    }

    @Override
    public void flushGraphic() {
        SVGGlyph graphic = (SVGGlyph) this.getGraphic();
        if (graphic == null) {
            graphic = new QuerySVGGlyph();
            graphic.setCursor(Cursor.DEFAULT);
            this.setGraphic(graphic);
        }
    }

    @Override
    public void flushTitle() {
        ShellQuery query = this.query();
        if (query == null) {
            return;
        }
        String name = query.getName();
        if (name == null) {
            name = I18nHelper.newQuery();
        }
        String connectName = this.queriesItem == null ? "" : this.queriesItem.connect().getName();
        if (this.isUnsaved()) {
            this.text("* " + name + "(" + connectName + ")");
        } else {
            this.text(name + "(" + connectName + ")");
        }
    }

    /**
     * 初始化
     *
     * @param query       查询对象
     * @param queriesItem 查询分类节点
     */
    public void init(ShellQuery query, ShellEtcdV3QueriesTreeItem queriesItem) {
        this.queriesItem = queriesItem;
        this.controller().init(query, queriesItem);
        this.flush();
    }

    @Override
    public ShellEtcdV3QueryTabController controller() {
        return (ShellEtcdV3QueryTabController) super.controller();
    }

    /**
     * 获取查询对象
     *
     * @return 查询对象
     */
    public ShellQuery query() {
        ShellEtcdV3QueryTabController controller = this.controller();
        return controller == null ? null : controller.getQuery();
    }

    /**
     * 获取查询id
     *
     * @return 查询id
     */
    public String queryId() {
        ShellQuery query = this.query();
        return query == null ? null : query.getUid();
    }

    /**
     * 重命名查询
     *
     * @param name 查询名称
     */
    public void rename(String name) {
        ShellEtcdV3QueryTabController controller = this.controller();
        if (controller != null) {
            controller.renameQuery(name);
        }
    }

    /**
     * 是否未保存
     *
     * @return 结果
     */
    public boolean isUnsaved() {
        ShellEtcdV3QueryTabController controller = this.controller();
        return controller != null && controller.isUnsaved();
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