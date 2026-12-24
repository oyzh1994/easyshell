// 该类已停用：控件入口已上提到模型基类 ShellDBIndexBase，方言差异由模型类覆写钩子实现，
// 按项目约定「旧代码先整段注释、测试稳定后统一清理」保留原文，勿再实现或引用。
//package cn.oyzh.easyshell.greatsql.index;
//
//import cn.oyzh.fx.db.index.DBIndexTypeComboBox;
//import cn.oyzh.easyshell.db.ShellDBIndexControlHelper;
//import cn.oyzh.easyshell.fx.db.table.ShellDBIndexFieldTextFiled;
//import cn.oyzh.fx.db.index.DBIndexMethodComboBox;
//import cn.oyzh.fx.db.DBDialect;
//
//import cn.oyzh.easyshell.greatsql.object.GreatsqlColumn;
//import cn.oyzh.fx.plus.field.text.gui.ClearableTextField;
//import cn.oyzh.fx.plus.controls.button.FXCheckBox;
//import cn.oyzh.fx.plus.tableview.TableViewUtil;
//
//import java.util.ArrayList;
//import java.util.List;
//
///**
// * GreatSQL索引组件
// *
// * @author oyzh
// * @since 2025-11-06
// */
//public class GreatsqlIndexControl extends GreatsqlIndex {
//
//    /**
//     * 字段列表
//     */
//    private List<GreatsqlColumn> columnList;
//
//    /**
//     * 设置字段列表
//     *
//     * @param columnList 字段列表
//     */
//    public void setColumnList(List<GreatsqlColumn> columnList) {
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
//        //List<GreatsqlColumn> columnList = CacheHelper.get("greatsql:columnList");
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
//    /**
//     * 创建类型选择控件
//     *
//     * @return 类型选择控件
//     */
//    public DBIndexTypeComboBox getTypeControl() {
//        return ShellDBIndexControlHelper.typeControl(new DBIndexTypeComboBox(DBDialect.GREATSQL), this);
//    }
//
//    /**
//     * 创建方式选择控件
//     *
//     * @return 方式选择控件
//     */
//    public DBIndexMethodComboBox getMethodControl() {
//        return ShellDBIndexControlHelper.methodControl(new DBIndexMethodComboBox(DBDialect.GREATSQL), this);
//    }
//
//    /**
//     * 创建注释编辑控件
//     *
//     * @return 注释编辑控件
//     */
//    public ClearableTextField getCommentControl() {
//        return ShellDBIndexControlHelper.commentControl(this.getComment(), this::setComment);
//    }
//
//    /**
//     * 将索引转换为索引编辑控件
//     *
//     * @param index 索引
//     * @return 索引编辑控件
//     */
//    public static GreatsqlIndexControl of(GreatsqlIndex index) {
//        return ShellDBIndexControlHelper.of(index, GreatsqlIndexControl::new);
//    }
//
//    /**
//     * 将索引列表转换为索引编辑控件列表
//     *
//     * @param indices 索引列表
//     * @return 索引编辑控件列表
//     */
//    public static List<GreatsqlIndexControl> of(List<GreatsqlIndex> indices) {
//        return ShellDBIndexControlHelper.of(indices, GreatsqlIndexControl::new);
//    }
//}
//
