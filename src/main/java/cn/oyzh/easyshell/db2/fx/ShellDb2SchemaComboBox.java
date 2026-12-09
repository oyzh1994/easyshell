//package cn.oyzh.easyshell.db2.fx;
//
//import cn.oyzh.common.util.CollectionUtil;
//import cn.oyzh.easyshell.db2.ShellDb2Client;
//import cn.oyzh.easyshell.db2.object.Db2Schema;
//import cn.oyzh.fx.plus.controls.combo.FXComboBox;
//
//import java.util.List;
//
///**
// * Db2数据库模式选择框
// *
// * @author oyzh
// * @since 2026-09-02
// */
//public class ShellDBSchemaComboBox extends FXComboBox<String> {
//
//    /**
//     * 初始化模式列表
//     *
//     * @param client Db2客户端
//     */
//    public void init(ShellDb2Client client) {
//        this.init(client, null);
//    }
//
//    /**
//     * 初始化模式列表并选中指定模式
//     *
//     * @param client Db2客户端
//     * @param schema 模式名称
//     */
//    public void init(ShellDb2Client client, String schema) {
//        this.clearItems();
//        List<Db2Schema> schemas = client.selectSchemas();
//        if (CollectionUtil.isNotEmpty(schemas)) {
//            this.setItem(schemas.stream().map(Db2Schema::getName).toList());
//        }
//        if (schema != null) {
//            this.select(schema);
//        }
//    }
//}
//