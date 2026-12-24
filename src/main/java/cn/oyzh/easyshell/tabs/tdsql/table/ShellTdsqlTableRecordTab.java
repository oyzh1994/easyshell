//package cn.oyzh.easyshell.tabs.tdsql.table;
//
//import cn.oyzh.easyshell.tdsql.ShellTdsqlClient;
//import cn.oyzh.easyshell.tdsql.object.TdsqlRecordFilter;
//import cn.oyzh.easyshell.tabs.tdsql.ShellTdsqlBaseTab;
//import cn.oyzh.easyshell.trees.tdsql.database.ShellTdsqlDatabaseTreeItem;
//import cn.oyzh.easyshell.trees.tdsql.table.ShellTdsqlTableTreeItem;
//import cn.oyzh.fx.plus.database.glyph.svg.gui.TableSVGGlyph;
//import cn.oyzh.fx.plus.FXConst;
//import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
//import javafx.scene.Cursor;
//
//import java.util.List;
//
///**
// * TDSQL 表记录标签页
// *
// * @author oyzh
// * @since 2025-11-06
// */
//public class ShellTdsqlTableRecordTab extends ShellTdsqlBaseTab {
//
//    @Override
//    protected String url() {
//        return FXConst.TAB_PATH + "tdsql/table/shellTdsqlTableRecordTab.fxml";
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
//    public boolean init(ShellTdsqlTableTreeItem item) {
//        this.controller().init(item);
//        // 刷新tab
//        this.flush();
//        // 加载耗时处理
//        return true;
//    }
//
//    @Override
//    public ShellTdsqlTableRecordTabController controller() {
//        return (ShellTdsqlTableRecordTabController) super.controller();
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
//    public ShellTdsqlClient client() {
//        return this.item().client();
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
//
//    /**
//     * 获取树节点
//     *
//     * @return 树节点
//     */
//    public ShellTdsqlTableTreeItem item(){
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
//    public ShellTdsqlDatabaseTreeItem dbItem() {
//        return this.item().dbItem();
//    }
//}
//
