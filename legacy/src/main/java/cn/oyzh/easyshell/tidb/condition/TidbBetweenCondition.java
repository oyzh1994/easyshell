//package cn.oyzh.easyshell.tidb.condition;
//
//import cn.oyzh.i18n.I18nHelper;
//
///**
// * 介于条件
// *
// * @author oyzh
// * @since 2025-11-06
// */
//public class TidbBetweenCondition extends TidbCondition {
//
//    /**
//     * 单例实例
//     */
//    public final static TidbBetweenCondition INSTANCE = new TidbBetweenCondition();
//
//    /**
//     * 构造介于条件
//     */
//    public TidbBetweenCondition() {
//        super(I18nHelper.between(), "BETWEEN");
//    }
//
//    /**
//     * 构造介于条件
//     *
//     * @param name  条件名称
//     * @param value 条件值
//     */
//    public TidbBetweenCondition(String name, String value) {
//        super(name, value);
//    }
//
//    @Override
//    public String wrapCondition(Object condition) {
//        return this.getValue() + " " + super.wrapBetweenCondition(condition);
//    }
//}
