//package cn.oyzh.easyshell.db2.condition;
//
//import cn.oyzh.i18n.I18nHelper;
//
///**
// * 介于条件
// *
// * @author oyzh
// * @since 2026-09-02
// */
//public class Db2BetweenCondition extends Db2Condition {
//
//    /**
//     * 单例实例
//     */
//    public final static Db2BetweenCondition INSTANCE = new Db2BetweenCondition();
//
//    /**
//     * 构造介于条件
//     */
//    public Db2BetweenCondition() {
//        super(I18nHelper.between(), "BETWEEN");
//    }
//
//    public Db2BetweenCondition(String name, String value) {
//        super(name, value);
//    }
//
//    @Override
//    public String wrapCondition(Object condition) {
//        return this.getValue() + " " + super.wrapBetweenCondition(condition);
//    }
//}
