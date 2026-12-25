//package cn.oyzh.easyshell.tabs.db2.terminal;
//
//import cn.oyzh.easyshell.db2.ShellDb2Client;
//import cn.oyzh.easyshell.domain.ShellConnect;
//import cn.oyzh.easyshell.terminal.db2.Db2TerminalPane;
//import cn.oyzh.easyshell.trees.db2.schema.ShellDb2SchemaTreeItem;
//import cn.oyzh.fx.plus.tabs.gui.RichTabController;
//import javafx.event.Event;
//import javafx.fxml.FXML;
//
///**
// * db2命令行tab内容组件
// *
// * @author oyzh
// * @since 2026-09-02
// */
//public class ShellDb2TerminalTabController extends RichTabController {
//
//    /**
//     * db2命令行文本域
//     */
//    @FXML
//    private Db2TerminalPane terminal;
//
//    /**
//     * 模式
//     */
//    private ShellDb2SchemaTreeItem dbItem;
//
//    /**
//     * 初始化
//     *
//     * @param dbItem db节点
//     */
//    public void init(ShellDb2SchemaTreeItem dbItem) {
//        this.dbItem = dbItem;
//        this.terminal.setDbItem(dbItem);
//        this.terminal.init(dbItem.client(), dbItem.schema());
//    }
//
//    /**
//     * 获取数据库树节点
//     *
//     * @return 数据库树节点
//     */
//    public ShellDb2SchemaTreeItem getDbItem() {
//        return dbItem;
//    }
//
//    /**
//     * db信息
//     *
//     * @return 当前db信息
//     */
//    protected ShellConnect shellConnect() {
//        return this.terminal.shellConnect();
//    }
//
//    /**
//     * 获取客户端
//     *
//     * @return 客户端
//     */
//    public ShellDb2Client client() {
//        return this.terminal.getClient();
//    }
//
//    @Override
//    public void onTabClosed(Event event) {
//        if (this.terminal.isTemporary()) {
//            this.client().close();
//        }
//        super.onTabClosed(event);
//    }
//}
//
