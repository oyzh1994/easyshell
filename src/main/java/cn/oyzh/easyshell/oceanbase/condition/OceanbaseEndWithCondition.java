//package cn.oyzh.easyshell.oceanbase.condition;
//
//import cn.oyzh.i18n.I18nHelper;
//
///**
// * 以指定值结尾条件
// *
// * @author oyzh
// * @since 2026-10-09
// */
//public class OceanbaseEndWithCondition extends OceanbaseCondition {
//
//    /**
//     * 单例实例
//     */
//    public final static OceanbaseEndWithCondition INSTANCE = new OceanbaseEndWithCondition();
//
//    /**
//     * 构造以指定值结尾条件
//     */
//    public OceanbaseEndWithCondition() {
//        super(I18nHelper.endWith(), "LIKE");
//    }
//
//    /**
//     * 构造以指定值结尾条件
//     *
//     * @param name  条件名称
//     * @param value 条件值
//     */
//    public OceanbaseEndWithCondition(String name, String value) {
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
