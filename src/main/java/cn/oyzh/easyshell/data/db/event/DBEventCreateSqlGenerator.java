//package cn.oyzh.easyshell.data.db.event;
//
//import cn.oyzh.fx.db.DBDialect;
//import cn.oyzh.easyshell.mysql.object.MysqlEvent;
//import cn.oyzh.easyshell.mysql.generator.event.MysqlEventCreateSqlGenerator;
//
///**
// * @author oyzh
// * @since 2024/09/09
// */
//public abstract class DBEventCreateSqlGenerator {
//
//    private DBDialect dialect;
//
//    public DBEventCreateSqlGenerator(DBDialect dialect) {
//        this.dialect = dialect;
//    }
//
//    public abstract String generate(MysqlEvent event);
//
//    public static String generate(DBDialect dialect, MysqlEvent event) {
//        return switch (dialect) {
//            case MYSQL -> new MysqlEventCreateSqlGenerator().generate(event);
//            default -> null;
//        };
//    }
//
//    public DBDialect getDialect() {
//        return dialect;
//    }
//
//    public void setDialect(DBDialect dialect) {
//        this.dialect = dialect;
//    }
//}
