//package cn.oyzh.easyshell.db2.condition;
//
//import cn.oyzh.i18n.I18nHelper;
//
///**
// * 在列表条件
// *
// * @author oyzh
// * @since 2026-09-02
// */
//public class Db2InListCondition extends Db2Condition {
//
//    /**
//     * 单例实例
//     */
//    public final static Db2InListCondition INSTANCE = new Db2InListCondition();
//
//    /**
//     * 构造在列表条件
//     */
//    public Db2InListCondition() {
//        super(I18nHelper.inList(), "IN");
//    }
//
//    public Db2InListCondition(String name, String value) {
//        super(name, value);
//    }
//
//    @Override
//    public String wrapCondition(Object condition) {
//        return this.getValue() + " " +super.wrapListCondition(condition);
//    }
//}
