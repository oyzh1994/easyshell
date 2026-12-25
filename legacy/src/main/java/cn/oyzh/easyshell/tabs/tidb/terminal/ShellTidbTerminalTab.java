//package cn.oyzh.easyshell.tabs.tidb.terminal;
//
//import cn.oyzh.easyshell.tidb.ShellTidbClient;
//import cn.oyzh.easyshell.tabs.tidb.ShellTidbBaseTab;
//import cn.oyzh.easyshell.trees.tidb.database.ShellTidbDatabaseTreeItem;
//import cn.oyzh.fx.plus.glyph.svg.gui.TerminalSVGGlyph;
//import cn.oyzh.fx.plus.FXConst;
//import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
//import javafx.scene.Cursor;
//
///**
// * TiDB 终端标签页
// *
// * @author oyzh
// * @since 2026-06-16
// */
//public class ShellTidbTerminalTab extends ShellTidbBaseTab {
//
//    @Override
//    protected String url() {
//        return FXConst.TAB_PATH + "tidb/terminal/shellTidbTerminalTab.fxml";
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
//    public void init(ShellTidbDatabaseTreeItem dbItem) {
//        try {
//            this.controller().init(dbItem);
//            this.flush();
//        } catch (Exception ex) {
//            ex.printStackTrace();
//        }
//    }
//
//    @Override
//    public ShellTidbTerminalTabController controller() {
//        return (ShellTidbTerminalTabController) super.controller();
//    }
//
//    /**
//     * 获取客户端
//     *
//     * @return 客户端
//     */
//    public ShellTidbClient client() {
//        return this.controller().client();
//    }
//
//    @Override
//    public ShellTidbDatabaseTreeItem dbItem() {
//        return this.controller().getDbItem();
//    }
//}
//
