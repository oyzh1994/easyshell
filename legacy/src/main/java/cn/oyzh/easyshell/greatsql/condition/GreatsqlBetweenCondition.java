//package cn.oyzh.easyshell.greatsql.condition;
//
//import cn.oyzh.i18n.I18nHelper;
//
///**
// * 介于条件
// *
// * @author oyzh
// * @since 2025-11-06
// */
//public class GreatsqlBetweenCondition extends GreatsqlCondition {
//
//    /**
//     * 单例实例
//     */
//    public final static GreatsqlBetweenCondition INSTANCE = new GreatsqlBetweenCondition();
//
//    /**
//     * 构造介于条件
//     */
//    public GreatsqlBetweenCondition() {
//        super(I18nHelper.between(), "BETWEEN");
//    }
//
//    /**
//     * 构造介于条件
//     *
//     * @param name  条件名称
//     * @param value 条件值
//     */
//    public GreatsqlBetweenCondition(String name, String value) {
//        super(name, value);
//    }
//
//    @Override
//    public String wrapCondition(Object condition) {
//        return this.getValue() + " " + super.wrapBetweenCondition(condition);
//    }
//}
