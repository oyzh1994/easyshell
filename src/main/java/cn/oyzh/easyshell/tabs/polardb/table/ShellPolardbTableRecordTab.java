//package cn.oyzh.easyshell.tabs.polardb.table;
//
//import cn.oyzh.easyshell.polardb.ShellPolardbClient;
//import cn.oyzh.easyshell.polardb.object.PolardbRecordFilter;
//import cn.oyzh.easyshell.tabs.polardb.ShellPolardbBaseTab;
//import cn.oyzh.easyshell.trees.polardb.database.ShellPolardbDatabaseTreeItem;
//import cn.oyzh.easyshell.trees.polardb.table.ShellPolardbTableTreeItem;
//import cn.oyzh.fx.plus.database.glyph.svg.gui.TableSVGGlyph;
//import cn.oyzh.fx.plus.FXConst;
//import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
//import javafx.scene.Cursor;
//
//import java.util.List;
//
///**
// * PolarDB 表记录标签页
// *
// * @author oyzh
// * @since 2026-10-09
// */
//public class ShellPolardbTableRecordTab extends ShellPolardbBaseTab {
//
//    @Override
//    protected String url() {
//        return FXConst.TAB_PATH + "polardb/table/shellPolardbTableRecordTab.fxml";
//    }
//
//    @Override
//    public void flushGraphic() {
//        SVGGlyph graphic = (SVGGlyph) this.getGraphic();
//        if (graphic == null) {
//            graphic = new TableSVGGlyph();
//            graphic.setCursor(Cursor.DEFAULT);
//            this.setGraphic(graphic);
//        }
//    }
//
//    @Override
//    public void flushTitle() {
//        // 设置提示文本
//        this.text(this.item().tableName() + "@" + this.item().dbName() + "(" + this.item().infoName() + ")");
//    }
//
//    /**
//     * 初始化
//     *
//     * @param item 树键
//     * @return 结果
//     */
//    public boolean init(ShellPolardbTableTreeItem item) {
//        this.controller().init(item);
//        // 刷新tab
//        this.flush();
//        // 加载耗时处理
//        return true;
//    }
//
//    @Override
//    public ShellPolardbTableRecordTabController controller() {
//        return (ShellPolardbTableRecordTabController) super.controller();
//    }
//
//    @Override
//    public void reload() {
//        this.controller().reload();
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
//     * 设置过滤条件
//     *
//     * @param filters 过滤条件
//     */
//    public void setFilters(List<PolardbRecordFilter> filters) {
//        this.controller().setFilters(filters);
//    }
//
//    /**
//     * 获取树节点
//     *
//     * @return 树节点
//     */
//    public ShellPolardbTableTreeItem item(){
//        return this.controller().getItem();
//    }
//
//    /**
//     * 获取表名称
//     *
//     * @return 表名称
//     */
//    public String tableName() {
//        return this.item().tableName();
//    }
//
//    @Override
//    public ShellPolardbDatabaseTreeItem dbItem() {
//        return this.item().dbItem();
//    }
//}
//
