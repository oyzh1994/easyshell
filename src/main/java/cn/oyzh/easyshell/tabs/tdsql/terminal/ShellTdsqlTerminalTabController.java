//package cn.oyzh.easyshell.tabs.tdsql.terminal;
//
//import cn.oyzh.easyshell.domain.ShellConnect;
//import cn.oyzh.easyshell.tdsql.ShellTdsqlClient;
//import cn.oyzh.easyshell.terminal.tdsql.TdsqlTerminalPane;
//import cn.oyzh.easyshell.trees.tdsql.database.ShellTdsqlDatabaseTreeItem;
//import cn.oyzh.fx.plus.tabs.gui.RichTabController;
//import javafx.fxml.FXML;
//
///**
// * TDSQL 命令行标签页控制器
// *
// * @author oyzh
// * @since 2026-06-16
// */
//public class ShellTdsqlTerminalTabController extends RichTabController {
//
//    /**
//     * tdsql命令行文本域
//     */
//    @FXML
//    private TdsqlTerminalPane terminal;
//
//    /**
//     * 数据库
//     */
//    private ShellTdsqlDatabaseTreeItem dbItem;
//
//    /**
//     * 初始化
//     *
//     * @param dbItem db节点
//     */
//    public void init(ShellTdsqlDatabaseTreeItem dbItem) {
//        this.dbItem = dbItem;
//        this.terminal.init(dbItem.client(), dbItem.dbName());
//    }
//
//    /**
//     * 获取数据库树节点
//     *
//     * @return 数据库树节点
//     */
//    public ShellTdsqlDatabaseTreeItem getDbItem() {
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
//    public ShellTdsqlClient client() {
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
