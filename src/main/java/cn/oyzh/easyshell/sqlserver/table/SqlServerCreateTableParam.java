//package cn.oyzh.easyshell.sqlserver.table;
//
//import cn.oyzh.fx.db.param.ShellTableCreateParam;
//import cn.oyzh.easyshell.sqlserver.column.SqlServerColumn;
//import cn.oyzh.easyshell.sqlserver.check.SqlServerCheck;
//import cn.oyzh.easyshell.sqlserver.index.SqlServerIndex;
//import cn.oyzh.easyshell.sqlserver.trigger.SqlServerTrigger;
//import cn.oyzh.easyshell.sqlserver.foreignKey.SqlServerForeignKey;
//import cn.oyzh.fx.db.object.DBObjects;
//
///**
// * SqlServer创建表参数
// *
// * @author oyzh
// * @since 2026-09-02
// */
//public class ShellTableCreateParam<?, ?, ?, ?, ?, ?> extends ShellTableCreateParam<SqlServerTable, SqlServerColumn, SqlServerCheck, DBObjects<SqlServerCheck>, SqlServerIndex, DBObjects<SqlServerIndex>, SqlServerTrigger, DBObjects<SqlServerTrigger>, SqlServerForeignKey, DBObjects<SqlServerForeignKey>> {
//    /**
//     * 构造参数
//     *
//     * @param table 表
//     */
//    public ShellTableCreateParam<?, ?, ?, ?, ?, ?>(SqlServerTable table) {
//        super(table);
//    }
//
//}
//