//package cn.oyzh.easyshell.tabs.oceanbase.terminal;
//
//import cn.oyzh.easyshell.domain.ShellConnect;
//import cn.oyzh.easyshell.oceanbase.ShellOceanbaseClient;
//import cn.oyzh.easyshell.terminal.oceanbase.OceanbaseTerminalPane;
//import cn.oyzh.easyshell.trees.oceanbase.database.ShellOceanbaseDatabaseTreeItem;
//import cn.oyzh.fx.plus.tabs.gui.RichTabController;
//import javafx.fxml.FXML;
//
///**
// * OceanBase 命令行标签页控制器
// *
// * @author oyzh
// * @since 2026-10-09
// */
//public class ShellOceanbaseTerminalTabController extends RichTabController {
//
//    /**
//     * OceanBase命令行文本域
//     */
//    @FXML
//    private OceanbaseTerminalPane terminal;
//
//    /**
//     * 数据库
//     */
//    private ShellOceanbaseDatabaseTreeItem dbItem;
//
//    /**
//     * 初始化
//     *
//     * @param dbItem db节点
//     */
//    public void init(ShellOceanbaseDatabaseTreeItem dbItem) {
//        this.dbItem = dbItem;
//        this.terminal.init(dbItem.client(), dbItem.dbName());
//    }
//
//    /**
//     * 获取数据库树节点
//     *
//     * @return 数据库树节点
//     */
//    public ShellOceanbaseDatabaseTreeItem getDbItem() {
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
//    public ShellOceanbaseClient client() {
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
