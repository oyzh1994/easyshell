//package cn.oyzh.easyshell.tabs.greatsql.view;
//
//import cn.oyzh.easyshell.greatsql.ShellGreatsqlClient;
//import cn.oyzh.easyshell.greatsql.object.GreatsqlRecordFilter;
//import cn.oyzh.easyshell.tabs.greatsql.ShellGreatsqlBaseTab;
//import cn.oyzh.easyshell.trees.greatsql.database.ShellGreatsqlDatabaseTreeItem;
//import cn.oyzh.easyshell.trees.greatsql.view.ShellGreatsqlViewTreeItem;
//import cn.oyzh.fx.plus.database.glyph.svg.gui.ViewSVGGlyph;
//import cn.oyzh.fx.plus.FXConst;
//import javafx.scene.Cursor;
//
//import java.util.List;
//
///**
// * GreatSQL 视图记录标签页
// *
// * @author oyzh
// * @since 2025-11-06
// */
//public class ShellGreatsqlViewRecordTab extends ShellGreatsqlBaseTab {
//
//    @Override
//    protected String url() {
//        return FXConst.TAB_PATH + "greatsql/view/shellGreatsqlViewRecordTab.fxml";
//    }
//
//    @Override
//    public void flushGraphic() {
//        ViewSVGGlyph graphic = (ViewSVGGlyph) this.getGraphic();
//        if (graphic == null) {
//            graphic = new ViewSVGGlyph();
//            graphic.setCursor(Cursor.DEFAULT);
//            this.setGraphic(graphic);
//        }
//    }
//
//    @Override
//    public void flushTitle() {
//        this.text(this.item().viewName() + "@" + this.item().dbName() + "(" + this.item().infoName() + ")");
//    }
//
//    /**
//     * 初始化
//     *
//     * @param item 视图树节点
//     * @return 结果
//     */
//    public boolean init(ShellGreatsqlViewTreeItem item) {
//        this.controller().init(item);
//        this.flush();
//        return true;
//    }
//
//    @Override
//    public ShellGreatsqlViewRecordTabController controller() {
//        return (ShellGreatsqlViewRecordTabController) super.controller();
//    }
//
//    @Override
//    public void reload() {
//        this.controller().reload();
//    }
//
//    /**
//     * 获取树节点
//     *
//     * @return 树节点
//     */
//    public ShellGreatsqlViewTreeItem item() {
//        return this.controller().getItem();
//    }
//
//    /**
//     * 获取客户端
//     *
//     * @return 客户端
//     */
//    public ShellGreatsqlClient client() {
//        return this.item().client();
//    }
//
//    /**
//     * 获取视图名称
//     *
//     * @return 视图名称
//     */
//    public String viewName() {
//        return this.item().viewName();
//    }
//
//    @Override
//    public ShellGreatsqlDatabaseTreeItem dbItem() {
//        return this.item().dbItem();
//    }
//
//    /**
//     * 设置过滤条件
//     *
//     * @param filters 过滤条件
//     */
//    public void setFilters(List<GreatsqlRecordFilter> filters) {
//        this.controller().setFilters(filters);
//    }
//}
//
