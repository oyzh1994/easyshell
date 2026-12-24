//package cn.oyzh.easyshell.fx.greatsql.table;
//
//import cn.oyzh.fx.db.DBDialect;
//import cn.oyzh.fx.db.column.DBColumnFieldManager;
//import cn.oyzh.easyshell.util.greatsql.ShellGreatsqlColumnUtil;
//import cn.oyzh.fx.plus.controls.combo.FXComboBox;
//
//import java.util.List;
//
///**
// * db字段类型选择框
// *
// * @author oyzh
// * @since 2024/07/03
// */
//public class ShellGreatsqlFiledTypeComboBox extends FXComboBox<String> {
//
//    /**
//     * 是否支持长度
//     *
//     * @return 结果
//     */
//    public boolean supportSize() {
//        return DBColumnFieldManager.supportSize(DBDialect.GREATSQL, this.getSelectedItem());
//    }
//
//    /**
//     * 是否支持字符集及排序
//     *
//     * @return 结果
//     */
//    public boolean supportCharset() {
//        return DBColumnFieldManager.supportCharset(DBDialect.GREATSQL, this.getSelectedItem());
//    }
//
//    /**
//     * 是否支持无符号
//     *
//     * @return 结果
//     */
//    public boolean supportUnsigned() {
//        return DBColumnFieldManager.supportUnsigned(DBDialect.GREATSQL, this.getSelectedItem());
//    }
//
//    /**
//     * 是否支持小数
//     *
//     * @return 结果
//     */
//    public boolean supportDigits() {
//        return DBColumnFieldManager.supportDigits(DBDialect.GREATSQL, this.getSelectedItem());
//    }
//
//    /**
//     * 是否支持自动递增
//     *
//     * @return 结果
//     */
//    public boolean supportAutoIncrement() {
//        return DBColumnFieldManager.supportAutoIncrement(DBDialect.GREATSQL, this.getSelectedItem());
//    }
//
//    /**
//     * 是否支持默认值
//     *
//     * @return 结果
//     */
//    public boolean supportDefaultValue() {
//        return DBColumnFieldManager.supportDefaultValue(DBDialect.GREATSQL, this.getSelectedItem());
//    }
//
//    /**
//     * 是否支持当前时间戳
//     *
//     * @return 结果
//     */
//    public boolean supportTimestamp() {
//        return DBColumnFieldManager.supportTimestamp(DBDialect.GREATSQL, this.getSelectedItem());
//    }
//
//    /**
//     * 是否支持集合
//     *
//     * @return 结果
//     */
//    public boolean supportGeometry() {
//        return DBColumnFieldManager.supportGeometry(DBDialect.GREATSQL, this.getSelectedItem());
//    }
//
//    /**
//     * 是否支持json
//     *
//     * @return 结果
//     */
//    public boolean supportJson() {
//        return DBColumnFieldManager.supportJson(DBDialect.GREATSQL, this.getSelectedItem());
//    }
//
//    /**
//     * 是否支持主键
//     *
//     * @return 结果
//     */
//    public boolean supportEnum() {
//        return DBColumnFieldManager.supportEnum(DBDialect.GREATSQL, this.getSelectedItem());
//    }
//
//    /**
//     * 是否支持值
//     *
//     * @return 结果
//     */
//    public boolean supportValue() {
//        return false;
//    }
//
//    /**
//     * 获取示例值
//     *
//     * @return 示例值
//     */
//    public Object exampleValue() {
//        return DBColumnFieldManager.exampleValue(DBDialect.GREATSQL, this.getSelectedItem());
//    }
//
//    /**
//     * 获取字段默认值
//     *
//     * @return 默认值
//     */
//    public Object defaultValue() {
//        return ShellGreatsqlColumnUtil.defaultValue(this.getSelectedItem());
//    }
//
//    @Override
//    public void select(String type) {
//        if (type != null) {
//            super.select(type.toUpperCase());
//        }
//    }
//
//    @Override
//    public void initNode() {
//        List<String> list = DBColumnFieldManager.fieldNames(DBDialect.GREATSQL);
//        this.setItem(list);
//        super.initNode();
//    }
//}
