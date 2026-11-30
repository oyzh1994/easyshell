//package cn.oyzh.easyshell.db2.condition;
//
//import cn.oyzh.i18n.I18nHelper;
//
///**
// * 包含条件
// *
// * @author oyzh
// * @since 2026-09-02
// */
//public class Db2ContainsCondition extends Db2Condition {
//
//    /**
//     * 单例实例
//     */
//    public final static Db2ContainsCondition INSTANCE = new Db2ContainsCondition();
//
//    /**
//     * 构造包含条件
//     */
//    public Db2ContainsCondition() {
//        super(I18nHelper.contains(), "LIKE");
//    }
//
//    public Db2ContainsCondition(String name, String value) {
//        super(name, value);
//    }
//
//    @Override
//    public String wrapCondition(Object condition) {
//        if (condition != null) {
//            return this.getValue() + " " + super.wrapValue("%" + condition + "%");
//        }
//        return null;
//    }
//}
