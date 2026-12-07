// 该类已停用：控件入口已上提到模型基类 ShellDBIndexBase，方言差异由模型类覆写钩子实现，
// 按项目约定「旧代码先整段注释、测试稳定后统一清理」保留原文，勿再实现或引用。
//package cn.oyzh.easyshell.oracle.index;
//
//import cn.oyzh.easyshell.fx.db.table.ShellDBIndexTypeComboBox;
//import cn.oyzh.easyshell.db.ShellDBIndexControlHelper;
//import cn.oyzh.easyshell.oracle.column.OracleColumn;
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
// * Oracle索引组件
// *
// * @author oyzh
// * @since 2025-11-06
// */
//public class OracleIndexControl extends OracleIndex {
//
//    /**
//     * 字段列表
//     */
//    private List<OracleColumn> columnList;
//
//    /**
//     * 设置字段列表
//     *
//     * @param columnList 字段列表
//     */
//    public void setColumnList(List<OracleColumn> columnList) {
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
//        //List<OracleColumn> columnList = CacheHelper.get("oracle:columnList");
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
//    // 索引类型仅剩 NORMAL，索引方式由 methodControl 提供。
//    // /**
//    //  * 获取类型组件
//    //  *
//    //  * @return 类型组件
//    //  */
//    // public ShellDBIndexTypeComboBox getTypeControl() {
//    //     ShellDBIndexTypeComboBox comboBox = new ShellDBIndexTypeComboBox(DBDialect.ORACLE);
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
//        return ShellDBIndexControlHelper.methodControl(new ShellDBIndexMethodComboBox(DBDialect.ORACLE), this);
//    }
//
//    /**
//     * 将索引转换为索引编辑控件
//     *
//     * @param index 索引
//     * @return 索引编辑控件
//     */
//    public static OracleIndexControl of(OracleIndex index) {
//        return ShellDBIndexControlHelper.of(index, OracleIndexControl::new);
//    }
//
//    /**
//     * 将索引列表转换为索引编辑控件列表
//     *
//     * @param indices 索引列表
//     * @return 索引编辑控件列表
//     */
//    public static List<OracleIndexControl> of(List<OracleIndex> indices) {
//        return ShellDBIndexControlHelper.of(indices, OracleIndexControl::new);
//    }
//}
//