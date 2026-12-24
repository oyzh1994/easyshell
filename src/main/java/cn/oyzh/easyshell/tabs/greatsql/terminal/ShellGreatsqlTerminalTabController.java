//package cn.oyzh.easyshell.tabs.greatsql.terminal;
//
//import cn.oyzh.easyshell.domain.ShellConnect;
//import cn.oyzh.easyshell.greatsql.ShellGreatsqlClient;
//import cn.oyzh.easyshell.terminal.greatsql.GreatsqlTerminalPane;
//import cn.oyzh.easyshell.trees.greatsql.database.ShellGreatsqlDatabaseTreeItem;
//import cn.oyzh.fx.plus.tabs.gui.RichTabController;
//import javafx.fxml.FXML;
//
///**
// * GreatSQL 命令行标签页控制器
// *
// * @author oyzh
// * @since 2026-06-16
// */
//public class ShellGreatsqlTerminalTabController extends RichTabController {
//
//    /**
//     * greatsql命令行文本域
//     */
//    @FXML
//    private GreatsqlTerminalPane terminal;
//
//    /**
//     * 数据库
//     */
//    private ShellGreatsqlDatabaseTreeItem dbItem;
//
//    /**
//     * 初始化
//     *
//     * @param dbItem db节点
//     */
//    public void init(ShellGreatsqlDatabaseTreeItem dbItem) {
//        this.dbItem = dbItem;
//        this.terminal.init(dbItem.client(), dbItem.dbName());
//    }
//
//    /**
//     * 获取数据库树节点
//     *
//     * @return 数据库树节点
//     */
//    public ShellGreatsqlDatabaseTreeItem getDbItem() {
//        return dbItem;
//    }
//
//    /**
//     * 获取数据库名称
//     *
//     * @return 数据库名称
//     */
//    public String getDbName() {
//        return this.dbItem.dbName();
//    }
//
//    /**
//     * 获取shell连接
//     *
//     * @return shell连接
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
//    public ShellGreatsqlClient client() {
//        return this.terminal.getClient();
//    }
//
//    @Override
//    public void destroy() {
//        if (this.terminal.isTemporary()) {
//            this.client().close();
//        }
//        super.destroy();
//    }
//}
//
