//package cn.oyzh.easyshell.tdsql.condition;
//
//import cn.oyzh.i18n.I18nHelper;
//
///**
// * 以指定值结尾条件
// *
// * @author oyzh
// * @since 2025-11-06
// */
//public class TdsqlEndWithCondition extends TdsqlCondition {
//
//    /**
//     * 单例实例
//     */
//    public final static TdsqlEndWithCondition INSTANCE = new TdsqlEndWithCondition();
//
//    /**
//     * 构造以指定值结尾条件
//     */
//    public TdsqlEndWithCondition() {
//        super(I18nHelper.endWith(), "LIKE");
//    }
//
//    /**
//     * 构造以指定值结尾条件
//     *
//     * @param name  条件名称
//     * @param value 条件值
//     */
//    public TdsqlEndWithCondition(String name, String value) {
//        super(name, value);
//    }
//
//    @Override
//    public String wrapCondition(Object condition) {
//        if (condition != null) {
//            return this.getValue() + " " + super.wrapValue("%" + condition);
//        }
//        return null;
//    }
//}
