//package cn.oyzh.easyshell.tabs.tdsql.terminal;
//
//import cn.oyzh.easyshell.tdsql.ShellTdsqlClient;
//import cn.oyzh.easyshell.tabs.tdsql.ShellTdsqlBaseTab;
//import cn.oyzh.easyshell.trees.tdsql.database.ShellTdsqlDatabaseTreeItem;
//import cn.oyzh.fx.plus.glyph.svg.gui.TerminalSVGGlyph;
//import cn.oyzh.fx.plus.FXConst;
//import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
//import javafx.scene.Cursor;
//
///**
// * TDSQL 终端标签页
// *
// * @author oyzh
// * @since 2026-06-16
// */
//public class ShellTdsqlTerminalTab extends ShellTdsqlBaseTab {
//
//    @Override
//    protected String url() {
//        return FXConst.TAB_PATH + "tdsql/terminal/shellTdsqlTerminalTab.fxml";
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
//    public void init(ShellTdsqlDatabaseTreeItem dbItem) {
//        try {
//            this.controller().init(dbItem);
//            this.flush();
//        } catch (Exception ex) {
//            ex.printStackTrace();
//        }
//    }
//
//    @Override
//    public ShellTdsqlTerminalTabController controller() {
//        return (ShellTdsqlTerminalTabController) super.controller();
//    }
//
//    /**
//     * 获取客户端
//     *
//     * @return 客户端
//     */
//    public ShellTdsqlClient client() {
//        return this.controller().client();
//    }
//
//    @Override
//    public ShellTdsqlDatabaseTreeItem dbItem() {
//        return this.controller().getDbItem();
//    }
//}
//
