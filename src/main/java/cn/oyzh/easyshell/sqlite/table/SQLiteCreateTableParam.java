//package cn.oyzh.easyshell.sqlite.table;
//
//import cn.oyzh.fx.db.column.DBColumns;
//import cn.oyzh.fx.db.param.ShellTableCreateParam;
//import cn.oyzh.easyshell.sqlite.column.SQLiteColumn;
//import cn.oyzh.easyshell.sqlite.check.SQLiteCheck;
//import cn.oyzh.easyshell.sqlite.index.SQLiteIndex;
//import cn.oyzh.easyshell.sqlite.trigger.SQLiteTrigger;
//import cn.oyzh.easyshell.sqlite.foreignKey.SQLiteForeignKey;
//import cn.oyzh.easyshell.sqlite.check.SQLiteChecks;
//import cn.oyzh.easyshell.sqlite.index.SQLiteIndexes;
//import cn.oyzh.easyshell.sqlite.trigger.SQLiteTriggers;
//import cn.oyzh.easyshell.sqlite.foreignKey.SQLiteForeignKeys;
//
///**
// * SQLite 创建表参数。
// *
// * @author oyzh
// * @since 2026-11-02
// */
//public class ShellTableCreateParam<?, ?, ?, ?, ?, ?> extends ShellTableCreateParam<SQLiteTable, SQLiteColumn, SQLiteCheck, SQLiteChecks, SQLiteIndex, SQLiteIndexes, SQLiteTrigger, SQLiteTriggers, SQLiteForeignKey, SQLiteForeignKeys> {
//    /**
//     * 构造参数
//     *
//     * @param table 表
//     */
//    public ShellTableCreateParam<?, ?, ?, ?, ?, ?>(SQLiteTable table) {
//        super(table);
//    }
//
//}
//