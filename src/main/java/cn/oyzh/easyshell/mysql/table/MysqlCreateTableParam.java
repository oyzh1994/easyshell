//package cn.oyzh.easyshell.mysql.table;
//
//import cn.oyzh.fx.db.column.DBColumns;
//import cn.oyzh.fx.db.param.ShellTableCreateParam;
//import cn.oyzh.easyshell.mysql.column.MysqlColumn;
//import cn.oyzh.easyshell.mysql.check.MysqlCheck;
//import cn.oyzh.easyshell.mysql.index.MysqlIndex;
//import cn.oyzh.easyshell.mysql.trigger.MysqlTrigger;
//import cn.oyzh.easyshell.mysql.foreignKey.MysqlForeignKey;
//import cn.oyzh.fx.db.object.DBObjects;
//
///**
// * MySQL创建表参数
// *
// * @author oyzh
// * @since 2025-11-06
// */
//public class ShellTableCreateParam<?, ?, ?, ?, ?, ?> extends ShellTableCreateParam<MysqlTable, MysqlColumn, MysqlCheck, DBObjects<MysqlCheck>, MysqlIndex, DBObjects<MysqlIndex>, MysqlTrigger, DBObjects<MysqlTrigger>, MysqlForeignKey, DBObjects<MysqlForeignKey>> {
//    /**
//     * 构造参数
//     *
//     * @param table 表
//     */
//    public ShellTableCreateParam<?, ?, ?, ?, ?, ?>(MysqlTable table) {
//        super(table);
//    }
//
//}
//