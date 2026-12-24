//package cn.oyzh.easyshell.oceanbase.condition;
//
//import cn.oyzh.i18n.I18nHelper;
//
///**
// * 在列表条件
// *
// * @author oyzh
// * @since 2026-10-09
// */
//public class OceanbaseInListCondition extends OceanbaseCondition {
//
//    /**
//     * 单例实例
//     */
//    public final static OceanbaseInListCondition INSTANCE = new OceanbaseInListCondition();
//
//    /**
//     * 构造在列表条件
//     */
//    public OceanbaseInListCondition() {
//        super(I18nHelper.inList(), "IN");
//    }
//
//    /**
//     * 构造在列表条件
//     *
//     * @param name  条件名称
//     * @param value 条件值
//     */
//    public OceanbaseInListCondition(String name, String value) {
//        super(name, value);
//    }
//
//    @Override
//    public String wrapCondition(Object condition) {
//        return this.getValue() + " " + super.wrapListCondition(condition);
//    }
//}
