//package cn.oyzh.easyshell.tdsql.condition;
//
//import cn.oyzh.i18n.I18nHelper;
//
///**
// * 介于条件
// *
// * @author oyzh
// * @since 2025-11-06
// */
//public class TdsqlBetweenCondition extends TdsqlCondition {
//
//    /**
//     * 单例实例
//     */
//    public final static TdsqlBetweenCondition INSTANCE = new TdsqlBetweenCondition();
//
//    /**
//     * 构造介于条件
//     */
//    public TdsqlBetweenCondition() {
//        super(I18nHelper.between(), "BETWEEN");
//    }
//
//    /**
//     * 构造介于条件
//     *
//     * @param name  条件名称
//     * @param value 条件值
//     */
//    public TdsqlBetweenCondition(String name, String value) {
//        super(name, value);
//    }
//
//    @Override
//    public String wrapCondition(Object condition) {
//        return this.getValue() + " " + super.wrapBetweenCondition(condition);
//    }
//}
