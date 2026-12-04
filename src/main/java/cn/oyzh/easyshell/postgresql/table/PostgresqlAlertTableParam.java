//package cn.oyzh.easyshell.postgresql.table;
//
//import cn.oyzh.fx.db.column.DBColumns;
//import cn.oyzh.fx.db.param.ShellTableAlertParam;
//import cn.oyzh.easyshell.postgresql.column.PostgresqlColumn;
//import cn.oyzh.easyshell.postgresql.check.PostgresqlCheck;
//import cn.oyzh.easyshell.postgresql.index.PostgresqlIndex;
//import cn.oyzh.easyshell.postgresql.trigger.PostgresqlTrigger;
//import cn.oyzh.easyshell.postgresql.foreignKey.PostgresqlForeignKey;
//import cn.oyzh.fx.db.object.DBObjects;
//
///**
// * PostgreSQL修改表参数
// *
// * @author oyzh
// * @since 2025-11-06
// */
//public class ShellTableAlertParam<?, ?, ?, ?, ?, ?> extends ShellTableAlertParam<PostgresqlTable, PostgresqlColumn, PostgresqlCheck, DBObjects<PostgresqlCheck>, PostgresqlIndex, DBObjects<PostgresqlIndex>, PostgresqlTrigger, DBObjects<PostgresqlTrigger>, PostgresqlForeignKey, DBObjects<PostgresqlForeignKey>> {
//    /**
//     * 构造参数
//     *
//     * @param table 表
//     */
//    public ShellTableAlertParam<?, ?, ?, ?, ?, ?>(PostgresqlTable table) {
//        super(table);
//    }
//
//}
//