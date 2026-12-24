//package cn.oyzh.easyshell.fx.greatsql;
//
//import cn.oyzh.common.util.CollectionUtil;
//import cn.oyzh.common.util.StringUtil;
//import cn.oyzh.easyshell.greatsql.ShellGreatsqlClient;
//import cn.oyzh.easyshell.greatsql.object.GreatsqlDatabase;
//import cn.oyzh.fx.plus.controls.combo.FXComboBox;
//
//import java.util.List;
//
///**
// * GreatSQL数据库下拉框
// *
// * @author oyzh
// * @since 2025-11-06
// */
//public class ShellGreatsqlDatabaseComboBox extends FXComboBox<String> {
//
//    /**
//     * 初始化数据库列表
//     *
//     * @param client GreatSQL客户端
//     */
//    public void init(ShellGreatsqlClient client) {
//        this.init(client, null);
//    }
//
//    /**
//     * 初始化数据库列表并选中指定数据库
//     *
//     * @param client GreatSQL客户端
//     * @param dbName 数据库名称
//     */
//    public void init(ShellGreatsqlClient client, String dbName) {
//        this.clearItems();
//        List<GreatsqlDatabase> databases = client.selectDatabases();
//        if (CollectionUtil.isNotEmpty(databases)) {
//            this.setItem(databases.stream().map(GreatsqlDatabase::getName).toList());
//        }
//        if (StringUtil.isNotBlank(dbName)) {
//            this.select(dbName);
//        }
//    }
//}
//