//package cn.oyzh.easyshell.tabs.greatsql.terminal;
//
//import cn.oyzh.easyshell.greatsql.ShellGreatsqlClient;
//import cn.oyzh.easyshell.tabs.greatsql.ShellGreatsqlBaseTab;
//import cn.oyzh.easyshell.trees.greatsql.database.ShellGreatsqlDatabaseTreeItem;
//import cn.oyzh.fx.plus.glyph.svg.gui.TerminalSVGGlyph;
//import cn.oyzh.fx.plus.FXConst;
//import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
//import javafx.scene.Cursor;
//
///**
// * GreatSQL 终端标签页
// *
// * @author oyzh
// * @since 2026-06-16
// */
//public class ShellGreatsqlTerminalTab extends ShellGreatsqlBaseTab {
//
//    @Override
//    protected String url() {
//        return FXConst.TAB_PATH + "greatsql/terminal/shellGreatsqlTerminalTab.fxml";
//    }
//
//    @Override
//    public void flushGraphic() {
//        SVGGlyph graphic = (SVGGlyph) this.getGraphic();
//        if (graphic == null) {
//            graphic = new TerminalSVGGlyph();
//            graphic.setCursor(Cursor.DEFAULT);
//            this.setGraphic(graphic);
//        }
//    }
//
//    @Override
//    public void flushTitle() {
//        String title = this.dbName();
//        if (this.client() != null) {
//            title = title + "(" + this.client().connectName() + ")";
//        }
//        this.text(title);
//    }
//
//    /**
//     * 初始化
//     *
//     * @param dbItem 数据库树节点
//     */
//    public void init(ShellGreatsqlDatabaseTreeItem dbItem) {
//        try {
//            this.controller().init(dbItem);
//            this.flush();
//        } catch (Exception ex) {
//            ex.printStackTrace();
//        }
//    }
//
//    @Override
//    public ShellGreatsqlTerminalTabController controller() {
//        return (ShellGreatsqlTerminalTabController) super.controller();
//    }
//
//    /**
//     * 获取客户端
//     *
//     * @return 客户端
//     */
//    public ShellGreatsqlClient client() {
//        return this.controller().client();
//    }
//
//    @Override
//    public ShellGreatsqlDatabaseTreeItem dbItem() {
//        return this.controller().getDbItem();
//    }
//}
//
