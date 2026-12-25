//package cn.oyzh.easyshell.tabs.db2.view;
//
//import cn.oyzh.easyshell.db2.ShellDb2Client;
//import cn.oyzh.easyshell.db2.object.Db2RecordFilter;
//import cn.oyzh.easyshell.tabs.db2.ShellDb2BaseTab;
//import cn.oyzh.easyshell.trees.db2.schema.ShellDb2SchemaTreeItem;
//import cn.oyzh.easyshell.trees.db2.view.ShellDb2ViewTreeItem;
//import cn.oyzh.fx.plus.database.glyph.svg.gui.ViewSVGGlyph;
//import cn.oyzh.fx.plus.FXConst;
//import javafx.scene.Cursor;
//
//import java.util.List;
//
///**
// * Db2视图记录标签页，用于查看与维护视图数据
// *
// * @author oyzh
// * @since 2025-11-06
// */
//public class ShellDb2ViewRecordTab extends ShellDb2BaseTab {
//
//    /**
//     * 标签打开时间
//     */
//    private final long openedTime = System.currentTimeMillis();
//
//    @Override
//    protected String url() {
//        return FXConst.TAB_PATH + "db2/view/shellDb2ViewRecordTab.fxml";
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
//        this.text(this.item().viewName() + "@" + this.item().schema() + "(" + this.item().infoName() + ")");
//    }
//
//    /**
//     * 初始化
//     *
//     * @param item 树键
//     * @return 是否初始化成功
//     */
//    public boolean init(ShellDb2ViewTreeItem item) {
//        this.controller().init(item);
//        this.flush();
//        return true;
//    }
//
//    @Override
//    public ShellDb2ViewRecordTabController controller() {
//        return (ShellDb2ViewRecordTabController) super.controller();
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
//    public ShellDb2ViewTreeItem item() {
//        return this.controller().getItem();
//    }
//
//    /**
//     * 获取客户端
//     *
//     * @return 客户端
//     */
//    public ShellDb2Client client() {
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
//    public ShellDb2SchemaTreeItem dbItem() {
//        return this.item().dbItem();
//    }
//
//    /**
//     * 设置过滤条件
//     *
//     * @param filters 过滤条件
//     */
//    public void setFilters(List<Db2RecordFilter> filters) {
//        this.controller().setFilters(filters);
//    }
//}
//
