// 该类已停用：控件入口已上提到模型基类 ShellDBIndexBase，方言差异由模型类覆写钩子实现，
// 按项目约定「旧代码先整段注释、测试稳定后统一清理」保留原文，勿再实现或引用。
//package cn.oyzh.easyshell.postgresql.index;
//
//import cn.oyzh.easyshell.fx.db.table.ShellDBIndexTypeComboBox;
//import cn.oyzh.easyshell.db.ShellDBIndexControlHelper;
//import cn.oyzh.easyshell.postgresql.object.PostgresqlColumn;
//import cn.oyzh.easyshell.fx.db.table.ShellDBIndexFieldTextFiled;
//import cn.oyzh.easyshell.fx.db.table.ShellDBIndexMethodComboBox;
//import cn.oyzh.fx.db.DBDialect;
////
//import cn.oyzh.fx.gui.text.field.ClearableTextField;
//import cn.oyzh.fx.plus.controls.button.FXCheckBox;
//import cn.oyzh.fx.plus.tableview.TableViewUtil;
//
//import java.util.ArrayList;
//import java.util.List;
//
///**
// * PostgreSQL索引组件
// *
// * @author oyzh
// * @since 2025-11-06
// */
//public class PostgresqlIndexControl extends PostgresqlIndex {
//
//    /**
//     * 字段列表
//     */
//    private List<PostgresqlColumn> columnList;
//
//    /**
//     * 设置字段列表
//     *
//     * @param columnList 字段列表
//     */
//    public void setColumnList(List<PostgresqlColumn> columnList) {
//        this.columnList = columnList;
//    }
//
//    /**
//     * 创建名称编辑控件
//     *
//     * @return 名称编辑控件
//     */
//    public ClearableTextField getNameControl() {
//        return ShellDBIndexControlHelper.nameControl(this);
//    }
//
//    /**
//     * 获取字段组件
//     *
//     * @return 字段组件
//     */
//    public ShellDBIndexFieldTextFiled getColumnControl() {
//        //List<PostgresqlColumn> columnList = CacheHelper.get("postgresql:columnList");
//        if (this.columnList == null) {
//            this.columnList = new ArrayList<>();
//        }
//        ShellDBIndexFieldTextFiled textField = new ShellDBIndexFieldTextFiled(this, this.columnList, this.getColumns());
//        textField.setFlexWidth("100% - 12");
//        textField.addTextChangeListener((observable, oldValue, newValue) -> this.setColumns(textField.getColumns()));
//        TableViewUtil.rowOnCtrlS(textField);
//        TableViewUtil.selectRowOnMouseClicked(textField);
//        return textField;
//    }
//
//    /**
//     * 创建唯一选择控件
//     *
//     * @return 唯一选择控件
//     */
//    public FXCheckBox getUniqueControl() {
//        return ShellDBIndexControlHelper.uniqueControl(this);
//    }
//
//    // 索引类型仅剩 NORMAL，BTREE/HASH/GIN/GIST/BRIN/SPGIST 由 methodControl 提供。
//    // /**
//    //  * 获取类型组件
//    //  *
//    //  * @return 类型组件
//    //  */
//    // public ShellDBIndexTypeComboBox getTypeControl() {
//    //     ShellDBIndexTypeComboBox comboBox = new ShellDBIndexTypeComboBox(DBDialect.POSTGRESQL);
//    //     comboBox.selectFirstIfNull(this.typeName());
//    //     comboBox.selectedItemChanged((observable, oldValue, newValue) -> this.setType(newValue));
//    //     TableViewUtil.rowOnCtrlS(comboBox);
//    //     TableViewUtil.selectRowOnMouseClicked(comboBox);
//    //     // 初始化数据
//    //     this.setType(comboBox.getValue());
//    //     return comboBox;
//    // }
//
//    /**
//     * 创建方式选择控件
//     *
//     * @return 方式选择控件
//     */
//    public ShellDBIndexMethodComboBox getMethodControl() {
//        return ShellDBIndexControlHelper.methodControl(new ShellDBIndexMethodComboBox(DBDialect.POSTGRESQL), this);
//    }
//
//    /**
//     * 将索引转换为索引编辑控件
//     *
//     * @param index 索引
//     * @return 索引编辑控件
//     */
//    public static PostgresqlIndexControl of(PostgresqlIndex index) {
//        return ShellDBIndexControlHelper.of(index, PostgresqlIndexControl::new);
//    }
//
//    /**
//     * 将索引列表转换为索引编辑控件列表
//     *
//     * @param indices 索引列表
//     * @return 索引编辑控件列表
//     */
//    public static List<PostgresqlIndexControl> of(List<PostgresqlIndex> indices) {
//        return ShellDBIndexControlHelper.of(indices, PostgresqlIndexControl::new);
//    }
//}
//