//package cn.oyzh.easyshell.tabs.polardb.view;
//
//import cn.oyzh.easyshell.polardb.ShellPolardbClient;
//import cn.oyzh.easyshell.polardb.object.PolardbRecordFilter;
//import cn.oyzh.easyshell.tabs.polardb.ShellPolardbBaseTab;
//import cn.oyzh.easyshell.trees.polardb.database.ShellPolardbDatabaseTreeItem;
//import cn.oyzh.easyshell.trees.polardb.view.ShellPolardbViewTreeItem;
//import cn.oyzh.fx.plus.database.glyph.svg.gui.ViewSVGGlyph;
//import cn.oyzh.fx.plus.FXConst;
//import javafx.scene.Cursor;
//
//import java.util.List;
//
///**
// * PolarDB 视图记录标签页
// *
// * @author oyzh
// * @since 2026-10-09
// */
//public class ShellPolardbViewRecordTab extends ShellPolardbBaseTab {
//
//    /**
//     * 标签打开时间
//     */
//    private final long openedTime = System.currentTimeMillis();
//
//    @Override
//    protected String url() {
//        return FXConst.TAB_PATH + "polardb/view/shellPolardbViewRecordTab.fxml";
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
//    public boolean init(ShellPolardbViewTreeItem item) {
//        this.controller().init(item);
//        this.flush();
//        return true;
//    }
//
//    @Override
//    public ShellPolardbViewRecordTabController controller() {
//        return (ShellPolardbViewRecordTabController) super.controller();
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
//    public ShellPolardbViewTreeItem item() {
//        return this.controller().getItem();
//    }
//
//    /**
//     * 获取客户端
//     *
//     * @return 客户端
//     */
//    public ShellPolardbClient client() {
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
//    public ShellPolardbDatabaseTreeItem dbItem() {
//        return this.item().dbItem();
//    }
//
//    /**
//     * 设置过滤条件
//     *
//     * @param filters 过滤条件
//     */
//    public void setFilters(List<PolardbRecordFilter> filters) {
//        this.controller().setFilters(filters);
//    }
//}
//
