//package cn.oyzh.easyshell.tabs.polardb.terminal;
//
//import cn.oyzh.easyshell.polardb.ShellPolardbClient;
//import cn.oyzh.easyshell.tabs.polardb.ShellPolardbBaseTab;
//import cn.oyzh.easyshell.trees.polardb.database.ShellPolardbDatabaseTreeItem;
//import cn.oyzh.fx.plus.glyph.svg.gui.TerminalSVGGlyph;
//import cn.oyzh.fx.plus.FXConst;
//import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
//import javafx.scene.Cursor;
//
///**
// * PolarDB 终端标签页
// *
// * @author oyzh
// * @since 2026-10-09
// */
//public class ShellPolardbTerminalTab extends ShellPolardbBaseTab {
//
//    @Override
//    protected String url() {
//        return FXConst.TAB_PATH + "polardb/terminal/shellPolardbTerminalTab.fxml";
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
//    public void init(ShellPolardbDatabaseTreeItem dbItem) {
//        try {
//            this.controller().init(dbItem);
//            this.flush();
//        } catch (Exception ex) {
//            ex.printStackTrace();
//        }
//    }
//
//    @Override
//    public ShellPolardbTerminalTabController controller() {
//        return (ShellPolardbTerminalTabController) super.controller();
//    }
//
//    /**
//     * 获取客户端
//     *
//     * @return 客户端
//     */
//    public ShellPolardbClient client() {
//        return this.controller().client();
//    }
//
//    @Override
//    public ShellPolardbDatabaseTreeItem dbItem() {
//        return this.controller().getDbItem();
//    }
//}
//
