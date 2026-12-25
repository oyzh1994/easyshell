// 已停用：事件 SQL 生成已拆分为 OceanbaseEventCreateSqlGenerator 与 OceanbaseEventAlertSqlGenerator。
// 本文件在原路径全文注释保留，仅作历史参考。
// package cn.oyzh.easyshell.oceanbase.generator.event;
//
// import java.util.Locale;
//
// import cn.oyzh.common.util.StringUtil;
// import cn.oyzh.fx.db.DBDialect;
// import cn.oyzh.fx.db.generator.DBSqlGenerator;
// import cn.oyzh.fx.db.event.DBEvent;
// import cn.oyzh.fx.db.param.DBEventAlertParam;
// import cn.oyzh.fx.db.param.DBEventCreateParam;
// import cn.oyzh.fx.db.util.DBUtil;
//
// /**
//  * OceanBase 事件 SQL 生成器
//  *
//  * @author oyzh
//  * @since 2026-12-07
//  */
// public class OceanbaseEventSqlGenerator extends DBSqlGenerator {
//     public OceanbaseEventSqlGenerator( ) {
//         super(DBDialect.OCEANBASE);
//     }
//
//
//     /**
//      * 追加事件定义语句
//      *
//      * @param action 动作，CREATE 或 ALTER
//      * @param param  事件参数
//      */
//     private void appendDefinition(String action, DBEventCreateParam<?> param) {
//         DBDialect dialect = this.getDialect();
//         DBEvent event = param.event();
//         String dbName = param.getDbName() == null ? event.getDbName() : param.getDbName();
//         StringBuilder sql = this.sqlBuilder;
//         sql.append(action);
//         if (StringUtil.isNotBlank(event.getDefiner())) {
//             sql.append(" DEFINER = ").append(event.getDefiner());
//         }
//         sql.append(" EVENT ").append(DBUtil.wrap(dbName, event.getName(), dialect));
//         sql.append("\nON SCHEDULE ");
//         if (event.isOnTimeType()) {
//             sql.append("AT ").append(event.executeAt(dialect));
//             sql.append(intervalClause(event.getIntervalValue(), event.getIntervalField()));
//         } else {
//             sql.append("\nEVERY '").append(event.getIntervalValue()).append("' ").append(event.getIntervalField());
//             if (event.getStarts() != null) {
//                 sql.append(" STARTS ").append(event.starts(dialect));
//                 sql.append(intervalClause(event.getStartIntervalValue(), event.getStartIntervalField()));
//             }
//             if (event.getEnds() != null) {
//                 sql.append(" ENDS ").append(event.ends(dialect));
//                 sql.append(intervalClause(event.getEndIntervalValue(), event.getEndIntervalField()));
//             }
//         }
//         if (event.getOnCompletion() != null) {
//             sql.append(" \nON COMPLETION ").append(event.getOnCompletion());
//         }
//         String status = statusClause(event);
//         if (status != null) {
//             sql.append(" \n").append(status);
//         }
//         if (event.getComment() != null) {
//             sql.append(" \nCOMMENT ").append(DBUtil.wrapData(event.getComment(), dialect));
//         }
//         if (event.getDefinition() != null) {
//             sql.append(" \nDO ").append(event.getDefinition());
//         }
//     }
//
//     /**
//      * 生成事件间隔子句
//      *
//      * @param value 间隔值
//      * @param field 间隔单位
//      * @return 间隔子句，无有效间隔时返回空串
//      */
//     private static String intervalClause(Integer value, String field) {
//         if (value == null || value <= 0 || StringUtil.isBlank(field)) {
//             return "";
//         }
//         return " + INTERVAL '" + value + "' " + field;
//     }
//
//     /**
//      * 生成事件状态子句
//      *
//      * @param event 事件
//      * @return 状态子句，无状态时返回 {@code null}
//      */
//     private static String statusClause(DBEvent event) {
//         String status = event.getEventStatus();
//         if (StringUtil.isBlank(status)) {
//             return null;
//         }
//         if (StringUtil.equalsIgnoreCase(status, "ENABLED")) {
//             return "ENABLE";
//         }
//         if (StringUtil.equalsIgnoreCase(status, "DISABLED")) {
//             return "DISABLE";
//         }
//         if (StringUtil.containsIgnoreCase(status, "SLAVE")) {
//             return "DISABLE ON SLAVE";
//         }
//         return status.toUpperCase(Locale.ROOT);
//     }
//
//     /**
//      * 生成建事件语句
//      *
//      * @param param 创建参数
//      * @return SQL 语句
//      */
//     public String generateCreate(DBEventCreateParam<?> param) {
//         this.appendDefinition("CREATE", param);
//         return this.buildSqlSingle();
//     }
//
//     /**
//      * 生成改事件语句
//      *
//      * @param param 修改参数
//      * @return SQL 语句
//      */
//     public String generateAlert(DBEventAlertParam<?> param) {
//         this.appendDefinition("ALTER", param);
//         return this.buildSqlSingle();
//     }
//
//     /**
//      * 生成建事件语句
//      *
//      * @param param 创建参数
//      * @return SQL 语句
//      */
//     public static String generateCreateSql(DBEventCreateParam<?> param) {
//         return new OceanbaseEventSqlGenerator().generateCreate(param);
//     }
//
//     /**
//      * 生成改事件语句
//      *
//      * @param param 修改参数
//      * @return SQL 语句
//      */
//     public static String generateAlertSql(DBEventAlertParam<?> param) {
//         return new OceanbaseEventSqlGenerator().generateAlert(param);
//     }
//
//     /**
//      * 生成重命名事件语句
//      *
//      * @param dbName  库名称
//      * @param oldName 原事件名称
//      * @param newName 新事件名称
//      * @return SQL 语句
//      */
//     public static String generateRenameSql(String dbName, String oldName, String newName) {
//         return "ALTER EVENT " + DBUtil.wrap(dbName, oldName, DBDialect.OCEANBASE)
//                 + " RENAME TO " + DBUtil.wrap(dbName, newName, DBDialect.OCEANBASE);
//     }
//
//     /**
//      * 生成克隆事件语句
//      *
//      * @param createSql 原建事件语句
//      * @param dbName    库名称
//      * @param eventName 原事件名称
//      * @param newName   新事件名称
//      * @return SQL 语句
//      */
//     public static String generateCloneSql(String createSql, String dbName, String eventName, String newName) {
//         String sql = createSql;
//         sql = sql.replace("EVENT " + DBUtil.wrap(eventName, DBDialect.OCEANBASE),
//                 "EVENT " + DBUtil.wrap(newName, DBDialect.OCEANBASE));
//         sql = sql.replace("EVENT " + DBUtil.wrap(dbName, eventName, DBDialect.OCEANBASE),
//                 "EVENT " + DBUtil.wrap(dbName, newName, DBDialect.OCEANBASE));
//         return sql;
//     }
//
//     /**
//      * 生成删除事件语句
//      *
//      * @param event 事件
//      * @return SQL 语句
//      */
//     public static String generateDropSql(DBEvent event) {
//         return "DROP EVENT " + DBUtil.wrap(event.getDbName(), event.getName(), DBDialect.OCEANBASE);
//     }
// }
