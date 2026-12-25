//package cn.oyzh.easyshell.polardb.condition;
//
//import cn.oyzh.i18n.I18nHelper;
//
///**
// * 介于条件
// *
// * @author oyzh
// * @since 2026-10-09
// */
//public class PolardbBetweenCondition extends PolardbCondition {
//
//    /**
//     * 单例实例
//     */
//    public final static PolardbBetweenCondition INSTANCE = new PolardbBetweenCondition();
//
//    /**
//     * 构造介于条件
//     */
//    public PolardbBetweenCondition() {
//        super(I18nHelper.between(), "BETWEEN");
//    }
//
//    /**
//     * 构造介于条件
//     *
//     * @param name  条件名称
//     * @param value 条件值
//     */
//    public PolardbBetweenCondition(String name, String value) {
//        super(name, value);
//    }
//
//    @Override
//    public String wrapCondition(Object condition) {
//        return this.getValue() + " " + super.wrapBetweenCondition(condition);
//    }
//}
