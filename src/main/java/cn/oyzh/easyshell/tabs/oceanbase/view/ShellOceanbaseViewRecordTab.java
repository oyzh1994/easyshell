//package cn.oyzh.easyshell.tabs.oceanbase.view;
//
//import cn.oyzh.easyshell.oceanbase.ShellOceanbaseClient;
//import cn.oyzh.easyshell.oceanbase.object.OceanbaseRecordFilter;
//import cn.oyzh.easyshell.tabs.oceanbase.ShellOceanbaseBaseTab;
//import cn.oyzh.easyshell.trees.oceanbase.database.ShellOceanbaseDatabaseTreeItem;
//import cn.oyzh.easyshell.trees.oceanbase.view.ShellOceanbaseViewTreeItem;
//import cn.oyzh.fx.plus.database.glyph.svg.gui.ViewSVGGlyph;
//import cn.oyzh.fx.plus.FXConst;
//import javafx.scene.Cursor;
//
//import java.util.List;
//
///**
// * OceanBase 视图记录标签页
// *
// * @author oyzh
// * @since 2026-10-09
// */
//public class ShellOceanbaseViewRecordTab extends ShellOceanbaseBaseTab {
//
//    /**
//     * 标签打开时间
//     */
//    private final long openedTime = System.currentTimeMillis();
//
//    @Override
//    protected String url() {
//        return FXConst.TAB_PATH + "oceanbase/view/shellOceanbaseViewRecordTab.fxml";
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
//    public boolean init(ShellOceanbaseViewTreeItem item) {
//        this.controller().init(item);
//        this.flush();
//        return true;
//    }
//
//    @Override
//    public ShellOceanbaseViewRecordTabController controller() {
//        return (ShellOceanbaseViewRecordTabController) super.controller();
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
//    public ShellOceanbaseViewTreeItem item() {
//        return this.controller().getItem();
//    }
//
//    /**
//     * 获取客户端
//     *
//     * @return 客户端
//     */
//    public ShellOceanbaseClient client() {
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
//    public ShellOceanbaseDatabaseTreeItem dbItem() {
//        return this.item().dbItem();
//    }
//
//    /**
//     * 设置过滤条件
//     *
//     * @param filters 过滤条件
//     */
//    public void setFilters(List<OceanbaseRecordFilter> filters) {
//        this.controller().setFilters(filters);
//    }
//}
//
