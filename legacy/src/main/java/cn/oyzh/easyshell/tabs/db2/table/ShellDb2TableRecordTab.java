//package cn.oyzh.easyshell.tabs.db2.table;
//
//import cn.oyzh.easyshell.db2.ShellDb2Client;
//import cn.oyzh.easyshell.db2.object.Db2RecordFilter;
//import cn.oyzh.easyshell.tabs.db2.ShellDb2BaseTab;
//import cn.oyzh.easyshell.trees.db2.schema.ShellDb2SchemaTreeItem;
//import cn.oyzh.easyshell.trees.db2.table.ShellDb2TableTreeItem;
//import cn.oyzh.fx.plus.database.glyph.svg.gui.TableSVGGlyph;
//import cn.oyzh.fx.plus.FXConst;
//import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
//import javafx.scene.Cursor;
//
//import java.util.List;
//
///**
// * db表tab
// *
// * @author oyzh
// * @since 2025-11-06
// */
//public class ShellDb2TableRecordTab extends ShellDb2BaseTab {
//
//    // /**
//    //  * 标签打开时间
//    //  */
//    // private final long openedTime = System.currentTimeMillis();
//
//    // private Db2TableTreeItem item;
//
//    @Override
//    protected String url() {
//        return FXConst.TAB_PATH + "db2/table/shellDb2TableRecordTab.fxml";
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
//        this.text(this.item().tableName() + "@" + this.item().schema() + "(" + this.item().infoName() + ")");
//    }
//
//    /**
//     * 初始化
//     *
//     * @param item 树键
//     * @return 是否初始化成功
//     */
//    public boolean init(ShellDb2TableTreeItem item) {
//        // this.item = item;
//        this.controller().init(item);
//        // 刷新tab
//        this.flush();
//        // 加载耗时处理
//        return true;
//    }
//
//    @Override
//    public ShellDb2TableRecordTabController controller() {
//        return (ShellDb2TableRecordTabController) super.controller();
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
//    public ShellDb2Client client() {
//        return this.item().client();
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
//
//    /**
//     * 获取树节点
//     *
//     * @return 树节点
//     */
//    public ShellDb2TableTreeItem item(){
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
//    public ShellDb2SchemaTreeItem dbItem() {
//        return this.item().dbItem();
//    }
//}
//
