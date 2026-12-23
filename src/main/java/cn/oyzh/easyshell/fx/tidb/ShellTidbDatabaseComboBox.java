//package cn.oyzh.easyshell.fx.tidb;
//
//import cn.oyzh.common.util.CollectionUtil;
//import cn.oyzh.common.util.StringUtil;
//import cn.oyzh.easyshell.tidb.ShellTidbClient;
//import cn.oyzh.easyshell.tidb.object.TidbDatabase;
//import cn.oyzh.fx.plus.controls.combo.FXComboBox;
//
//import java.util.List;
//
///**
// * TiDB数据库下拉框
// *
// * @author oyzh
// * @since 2025-11-06
// */
//public class ShellTidbDatabaseComboBox extends FXComboBox<String> {
//
//    /**
//     * 初始化数据库列表
//     *
//     * @param client TiDB客户端
//     */
//    public void init(ShellTidbClient client) {
//        this.init(client, null);
//    }
//
//    /**
//     * 初始化数据库列表并选中指定数据库
//     *
//     * @param client TiDB客户端
//     * @param dbName 数据库名称
//     */
//    public void init(ShellTidbClient client, String dbName) {
//        this.clearItems();
//        List<TidbDatabase> databases = client.selectDatabases();
//        if (CollectionUtil.isNotEmpty(databases)) {
//            this.setItem(databases.stream().map(TidbDatabase::getName).toList());
//        }
//        if (StringUtil.isNotBlank(dbName)) {
//            this.select(dbName);
//        }
//    }
//}
//