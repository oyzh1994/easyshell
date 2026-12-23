//package cn.oyzh.easyshell.tabs.tidb.table;
//
//import cn.oyzh.easyshell.tidb.ShellTidbClient;
//import cn.oyzh.easyshell.tidb.object.TidbRecordFilter;
//import cn.oyzh.easyshell.tabs.tidb.ShellTidbBaseTab;
//import cn.oyzh.easyshell.trees.tidb.database.ShellTidbDatabaseTreeItem;
//import cn.oyzh.easyshell.trees.tidb.table.ShellTidbTableTreeItem;
//import cn.oyzh.fx.plus.database.glyph.svg.gui.TableSVGGlyph;
//import cn.oyzh.fx.plus.FXConst;
//import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
//import javafx.scene.Cursor;
//
//import java.util.List;
//
///**
// * TiDB 表记录标签页
// *
// * @author oyzh
// * @since 2025-11-06
// */
//public class ShellTidbTableRecordTab extends ShellTidbBaseTab {
//
//    @Override
//    protected String url() {
//        return FXConst.TAB_PATH + "tidb/table/shellTidbTableRecordTab.fxml";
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
//    public boolean init(ShellTidbTableTreeItem item) {
//        this.controller().init(item);
//        // 刷新tab
//        this.flush();
//        // 加载耗时处理
//        return true;
//    }
//
//    @Override
//    public ShellTidbTableRecordTabController controller() {
//        return (ShellTidbTableRecordTabController) super.controller();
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
//    public ShellTidbClient client() {
//        return this.item().client();
//    }
//
//    /**
//     * 设置过滤条件
//     *
//     * @param filters 过滤条件
//     */
//    public void setFilters(List<TidbRecordFilter> filters) {
//        this.controller().setFilters(filters);
//    }
//
//    /**
//     * 获取树节点
//     *
//     * @return 树节点
//     */
//    public ShellTidbTableTreeItem item(){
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
//    public ShellTidbDatabaseTreeItem dbItem() {
//        return this.item().dbItem();
//    }
//}
//
