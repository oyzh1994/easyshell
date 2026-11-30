//package cn.oyzh.easyshell.db2.condition;
//
//import cn.oyzh.i18n.I18nHelper;
//
///**
// * 以指定值开头条件
// *
// * @author oyzh
// * @since 2026-09-02
// */
//public class Db2StartWithCondition extends Db2Condition {
//
//    /**
//     * 单例实例
//     */
//    public final static Db2StartWithCondition INSTANCE = new Db2StartWithCondition();
//
//    /**
//     * 构造以指定值开头条件
//     */
//    public Db2StartWithCondition() {
//        super(I18nHelper.startWith(), "LIKE");
//    }
//
//    public Db2StartWithCondition(String name, String value) {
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
