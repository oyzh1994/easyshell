//package cn.oyzh.easyshell.tidb.condition;
//
//import cn.oyzh.i18n.I18nHelper;
//
///**
// * 以指定值结尾条件
// *
// * @author oyzh
// * @since 2025-11-06
// */
//public class TidbEndWithCondition extends TidbCondition {
//
//    /**
//     * 单例实例
//     */
//    public final static TidbEndWithCondition INSTANCE = new TidbEndWithCondition();
//
//    /**
//     * 构造以指定值结尾条件
//     */
//    public TidbEndWithCondition() {
//        super(I18nHelper.endWith(), "LIKE");
//    }
//
//    /**
//     * 构造以指定值结尾条件
//     *
//     * @param name  条件名称
//     * @param value 条件值
//     */
//    public TidbEndWithCondition(String name, String value) {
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
