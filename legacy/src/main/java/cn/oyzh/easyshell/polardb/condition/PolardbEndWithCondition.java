//package cn.oyzh.easyshell.polardb.condition;
//
//import cn.oyzh.i18n.I18nHelper;
//
///**
// * 以指定值结尾条件
// *
// * @author oyzh
// * @since 2026-10-09
// */
//public class PolardbEndWithCondition extends PolardbCondition {
//
//    /**
//     * 单例实例
//     */
//    public final static PolardbEndWithCondition INSTANCE = new PolardbEndWithCondition();
//
//    /**
//     * 构造以指定值结尾条件
//     */
//    public PolardbEndWithCondition() {
//        super(I18nHelper.endWith(), "LIKE");
//    }
//
//    /**
//     * 构造以指定值结尾条件
//     *
//     * @param name  条件名称
//     * @param value 条件值
//     */
//    public PolardbEndWithCondition(String name, String value) {
//        super(name, value);
//    }
//
//    @Override
//    public String wrapCondition(Object condition) {
//        if (condition != null) {
//            return  this.getValue() + " " + super.wrapValue("%" + condition);
//        }
//        return null;
//    }
//}
