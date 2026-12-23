//package cn.oyzh.easyshell.oceanbase.condition;
//
//import cn.oyzh.i18n.I18nHelper;
//
///**
// * 介于条件
// *
// * @author oyzh
// * @since 2026-10-09
// */
//public class OceanbaseBetweenCondition extends OceanbaseCondition {
//
//    /**
//     * 单例实例
//     */
//    public final static OceanbaseBetweenCondition INSTANCE = new OceanbaseBetweenCondition();
//
//    /**
//     * 构造介于条件
//     */
//    public OceanbaseBetweenCondition() {
//        super(I18nHelper.between(), "BETWEEN");
//    }
//
//    /**
//     * 构造介于条件
//     *
//     * @param name  条件名称
//     * @param value 条件值
//     */
//    public OceanbaseBetweenCondition(String name, String value) {
//        super(name, value);
//    }
//
//    @Override
//    public String wrapCondition(Object condition) {
//        return this.getValue() + " " + super.wrapBetweenCondition(condition);
//    }
//}
