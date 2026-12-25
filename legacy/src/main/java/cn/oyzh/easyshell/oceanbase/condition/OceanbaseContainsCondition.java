//package cn.oyzh.easyshell.oceanbase.condition;
//
//import cn.oyzh.i18n.I18nHelper;
//
///**
// * 包含条件
// *
// * @author oyzh
// * @since 2026-10-09
// */
//public class OceanbaseContainsCondition extends OceanbaseCondition {
//
//    /**
//     * 单例实例
//     */
//    public final static OceanbaseContainsCondition INSTANCE = new OceanbaseContainsCondition();
//
//    /**
//     * 构造包含条件
//     */
//    public OceanbaseContainsCondition() {
//        super(I18nHelper.contains(), "LIKE");
//    }
//
//    /**
//     * 构造包含条件
//     *
//     * @param name  条件名称
//     * @param value 条件值
//     */
//    public OceanbaseContainsCondition(String name, String value) {
//        super(name, value);
//    }
//
//    @Override
//    public String wrapCondition(Object condition) {
//        if (condition != null) {
//            return  this.getValue() + " " + super.wrapValue("%" + condition + "%");
//        }
//        return null;
//    }
//}
