//package cn.oyzh.easyshell.fx.tdsql;
//
//import cn.oyzh.common.util.CollectionUtil;
//import cn.oyzh.common.util.StringUtil;
//import cn.oyzh.easyshell.tdsql.ShellTdsqlClient;
//import cn.oyzh.easyshell.tdsql.object.TdsqlDatabase;
//import cn.oyzh.fx.plus.controls.combo.FXComboBox;
//
//import java.util.List;
//
///**
// * TDSQL数据库下拉框
// *
// * @author oyzh
// * @since 2025-11-06
// */
//public class ShellTdsqlDatabaseComboBox extends FXComboBox<String> {
//
//    /**
//     * 初始化数据库列表
//     *
//     * @param client TDSQL客户端
//     */
//    public void init(ShellTdsqlClient client) {
//        this.init(client, null);
//    }
//
//    /**
//     * 初始化数据库列表并选中指定数据库
//     *
//     * @param client TDSQL客户端
//     * @param dbName 数据库名称
//     */
//    public void init(ShellTdsqlClient client, String dbName) {
//        this.clearItems();
//        List<TdsqlDatabase> databases = client.selectDatabases();
//        if (CollectionUtil.isNotEmpty(databases)) {
//            this.setItem(databases.stream().map(TdsqlDatabase::getName).toList());
//        }
//        if (StringUtil.isNotBlank(dbName)) {
//            this.select(dbName);
//        }
//    }
//}
//