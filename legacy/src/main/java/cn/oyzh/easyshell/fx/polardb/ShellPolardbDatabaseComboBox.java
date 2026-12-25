//package cn.oyzh.easyshell.fx.polardb;
//
//import cn.oyzh.common.util.CollectionUtil;
//import cn.oyzh.common.util.StringUtil;
//import cn.oyzh.easyshell.polardb.ShellPolardbClient;
//import cn.oyzh.easyshell.polardb.object.PolardbDatabase;
//import cn.oyzh.fx.plus.controls.combo.FXComboBox;
//
//import java.util.List;
//
///**
// * PolarDB数据库下拉框
// *
// * @author oyzh
// * @since 2026-10-09
// */
//public class ShellPolardbDatabaseComboBox extends FXComboBox<String> {
//
//    /**
//     * 初始化数据库列表
//     *
//     * @param client PolarDB客户端
//     */
//    public void init(ShellPolardbClient client) {
//        this.init(client, null);
//    }
//
//    /**
//     * 初始化数据库列表并选中指定数据库
//     *
//     * @param client PolarDB客户端
//     * @param dbName 数据库名称
//     */
//    public void init(ShellPolardbClient client, String dbName) {
//        this.clearItems();
//        List<PolardbDatabase> databases = client.selectDatabases();
//        if (CollectionUtil.isNotEmpty(databases)) {
//            this.setItem(databases.stream().map(PolardbDatabase::getName).toList());
//        }
//        if (StringUtil.isNotBlank(dbName)) {
//            this.select(dbName);
//        }
//    }
//}
//