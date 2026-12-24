//package cn.oyzh.easyshell.tdsql.condition;
//
//import cn.oyzh.fx.db.DBDialect;
//import cn.oyzh.fx.db.condition.DBCondition;
//import cn.oyzh.fx.db.util.DBUtil;
//
///**
// * TDSQL数据库查询条件基类
// *
// * @author oyzh
// * @since 2025-11-06
// */
//public abstract class TdsqlCondition extends DBCondition {
//
//    /**
//     * 构造条件
//     */
//    public TdsqlCondition() {
//        super();
//    }
//
//    /**
//     * 构造条件
//     *
//     * @param name  条件名称
//     * @param value 条件值
//     */
//    public TdsqlCondition(String name, String value) {
//        super(name, value);
//    }
//
//    /**
//     * 构造条件
//     *
//     * @param name             条件名称
//     * @param value            条件值
//     * @param requireCondition 是否需要输入条件值
//     */
//    public TdsqlCondition(String name, String value, boolean requireCondition) {
//        super(name, value, requireCondition);
//    }
//
//    @Override
//    public DBDialect getDialect() {
//        return DBDialect.TDSQL;
//    }
//}
