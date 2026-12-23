//package cn.oyzh.easyshell.tabs.oceanbase.terminal;
//
//import cn.oyzh.easyshell.oceanbase.ShellOceanbaseClient;
//import cn.oyzh.easyshell.tabs.oceanbase.ShellOceanbaseBaseTab;
//import cn.oyzh.easyshell.trees.oceanbase.database.ShellOceanbaseDatabaseTreeItem;
//import cn.oyzh.fx.plus.glyph.svg.gui.TerminalSVGGlyph;
//import cn.oyzh.fx.plus.FXConst;
//import cn.oyzh.fx.plus.controls.svg.SVGGlyph;
//import javafx.scene.Cursor;
//
///**
// * OceanBase 终端标签页
// *
// * @author oyzh
// * @since 2026-10-09
// */
//public class ShellOceanbaseTerminalTab extends ShellOceanbaseBaseTab {
//
//    @Override
//    protected String url() {
//        return FXConst.TAB_PATH + "oceanbase/terminal/shellOceanbaseTerminalTab.fxml";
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
//    public void init(ShellOceanbaseDatabaseTreeItem dbItem) {
//        try {
//            this.controller().init(dbItem);
//            this.flush();
//        } catch (Exception ex) {
//            ex.printStackTrace();
//        }
//    }
//
//    @Override
//    public ShellOceanbaseTerminalTabController controller() {
//        return (ShellOceanbaseTerminalTabController) super.controller();
//    }
//
//    /**
//     * 获取客户端
//     *
//     * @return 客户端
//     */
//    public ShellOceanbaseClient client() {
//        return this.controller().client();
//    }
//
//    @Override
//    public ShellOceanbaseDatabaseTreeItem dbItem() {
//        return this.controller().getDbItem();
//    }
//}
//
