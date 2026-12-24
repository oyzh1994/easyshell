//package cn.oyzh.easyshell.tabs.tdsql.view;
//
//import cn.oyzh.easyshell.tdsql.ShellTdsqlClient;
//import cn.oyzh.easyshell.tdsql.object.TdsqlRecordFilter;
//import cn.oyzh.easyshell.tabs.tdsql.ShellTdsqlBaseTab;
//import cn.oyzh.easyshell.trees.tdsql.database.ShellTdsqlDatabaseTreeItem;
//import cn.oyzh.easyshell.trees.tdsql.view.ShellTdsqlViewTreeItem;
//import cn.oyzh.fx.plus.database.glyph.svg.gui.ViewSVGGlyph;
//import cn.oyzh.fx.plus.FXConst;
//import javafx.scene.Cursor;
//
//import java.util.List;
//
///**
// * TDSQL 视图记录标签页
// *
// * @author oyzh
// * @since 2025-11-06
// */
//public class ShellTdsqlViewRecordTab extends ShellTdsqlBaseTab {
//
//    @Override
//    protected String url() {
//        return FXConst.TAB_PATH + "tdsql/view/shellTdsqlViewRecordTab.fxml";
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
//    public boolean init(ShellTdsqlViewTreeItem item) {
//        this.controller().init(item);
//        this.flush();
//        return true;
//    }
//
//    @Override
//    public ShellTdsqlViewRecordTabController controller() {
//        return (ShellTdsqlViewRecordTabController) super.controller();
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
//    public ShellTdsqlViewTreeItem item() {
//        return this.controller().getItem();
//    }
//
//    /**
//     * 获取客户端
//     *
//     * @return 客户端
//     */
//    public ShellTdsqlClient client() {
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
//    public ShellTdsqlDatabaseTreeItem dbItem() {
//        return this.item().dbItem();
//    }
//
//    /**
//     * 设置过滤条件
//     *
//     * @param filters 过滤条件
//     */
//    public void setFilters(List<TdsqlRecordFilter> filters) {
//        this.controller().setFilters(filters);
//    }
//}
//
