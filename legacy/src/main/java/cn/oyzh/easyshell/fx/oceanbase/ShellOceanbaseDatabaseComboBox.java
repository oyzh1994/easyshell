//package cn.oyzh.easyshell.fx.oceanbase;
//
//import cn.oyzh.common.util.CollectionUtil;
//import cn.oyzh.common.util.StringUtil;
//import cn.oyzh.easyshell.oceanbase.ShellOceanbaseClient;
//import cn.oyzh.easyshell.oceanbase.object.OceanbaseDatabase;
//import cn.oyzh.fx.plus.controls.combo.FXComboBox;
//
//import java.util.List;
//
///**
// * OceanBase数据库下拉框
// *
// * @author oyzh
// * @since 2026-10-09
// */
//public class ShellOceanbaseDatabaseComboBox extends FXComboBox<String> {
//
//    /**
//     * 初始化数据库列表
//     *
//     * @param client OceanBase客户端
//     */
//    public void init(ShellOceanbaseClient client) {
//        this.init(client, null);
//    }
//
//    /**
//     * 初始化数据库列表并选中指定数据库
//     *
//     * @param client OceanBase客户端
//     * @param dbName 数据库名称
//     */
//    public void init(ShellOceanbaseClient client, String dbName) {
//        this.clearItems();
//        List<OceanbaseDatabase> databases = client.selectDatabases();
//        if (CollectionUtil.isNotEmpty(databases)) {
//            this.setItem(databases.stream().map(OceanbaseDatabase::getName).toList());
//        }
//        if (StringUtil.isNotBlank(dbName)) {
//            this.select(dbName);
//        }
//    }
//}
//