//package cn.oyzh.easyshell.tabs.db2.terminal;
//
//import cn.oyzh.easyshell.db2.ShellDb2Client;
//import cn.oyzh.easyshell.domain.ShellConnect;
//import cn.oyzh.easyshell.tabs.db2.ShellDb2BaseTab;
//import cn.oyzh.easyshell.trees.db2.schema.ShellDb2SchemaTreeItem;
//import cn.oyzh.fx.plus.glyph.svg.gui.TerminalSVGGlyph;
//import cn.oyzh.fx.plus.FXConst;
//import javafx.scene.Cursor;
//
///**
// * db2终端tab
// *
// * @author oyzh
// * @since 2026-06-29
// */
//public class ShellDb2TerminalTab extends ShellDb2BaseTab {
//
//    @Override
//    public ShellDb2TerminalTabController controller() {
//        return (ShellDb2TerminalTabController) super.controller();
//    }
//
//    @Override
//    protected String url() {
//        return FXConst.TAB_PATH + "db2/terminal/shellDb2TerminalTab.fxml";
//    }
//
//    @Override
//    public void flushGraphic() {
//        TerminalSVGGlyph graphic = (TerminalSVGGlyph) this.getGraphic();
//        if (graphic == null) {
//            graphic = new TerminalSVGGlyph();
//            graphic.setCursor(Cursor.DEFAULT);
//            this.setGraphic(graphic);
//        }
//    }
//
//    @Override
//    public void flushTitle() {
//        String title = this.schema();
//        if (this.client() != null) {
//            title = title + "(" + this.client().connectName() + ")";
//        }
//        this.text(title);
//    }
//
//    /**
//     * 初始化
//     *
//     * @param dbItem db节点
//     */
//    public void init(ShellDb2SchemaTreeItem dbItem) {
//        this.controller().init(dbItem);
//        this.flush();
//    }
//
//    /**
//     * db信息
//     *
//     * @return 当前db信息
//     */
//    public ShellConnect shellConnect() {
//        return this.controller().shellConnect();
//    }
//
//    /**
//     * 获取客户端
//     *
//     * @return 客户端
//     */
//    public ShellDb2Client client() {
//        return this.controller().client();
//    }
//
//    @Override
//    public ShellDb2SchemaTreeItem dbItem() {
//        return this.controller().getDbItem();
//    }
//}
//
