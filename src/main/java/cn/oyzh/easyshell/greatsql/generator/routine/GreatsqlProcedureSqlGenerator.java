//package cn.oyzh.easyshell.greatsql.generator.routine;
//
//import cn.oyzh.common.util.CollectionUtil;
//import cn.oyzh.common.util.StringUtil;
//import cn.oyzh.fx.db.DBDialect;
//import cn.oyzh.easyshell.greatsql.object.GreatsqlProcedure;
//import cn.oyzh.easyshell.greatsql.object.GreatsqlRoutineParam;
//import cn.oyzh.easyshell.util.greatsql.ShellGreatsqlUtil;
//
//import java.util.List;
//
///**
// * 国策sql生成器
// *
// * @author oyzh
// * @since 2024/08/09
// */
//public class GreatsqlProcedureSqlGenerator {
//
//    public static final GreatsqlProcedureSqlGenerator INSTANCE = new GreatsqlProcedureSqlGenerator();
//
//    public String generate(GreatsqlProcedure procedure) {
//        String sql = "CREATE ";
//        // 定义者
//        if (StringUtil.isNotBlank(procedure.getDefiner())) {
//            sql += " DEFINER = " + procedure.getDefiner();
//        }
//        sql += " PROCEDURE " + DBUtil.wrap(procedure.getName(), this.getDialect());
//        // 参数
//        sql += " (";
//        List<GreatsqlRoutineParam> params = procedure.getParams();
//        if (CollectionUtil.isNotEmpty(params)) {
//            for (GreatsqlRoutineParam param : params) {
//                sql = sql + "\n" + param.getDefinition() + ",";
//            }
//        }
//        sql = StringUtil.replaceLast(sql, ",", "");
//        sql += ") ";
//        // 注释
//        if (StringUtil.isNotBlank(procedure.getComment())) {
//            sql += " \nCOMMENT " + DBUtil.wrapData(procedure.getComment());
//        }
//        // 安全性
//        if (StringUtil.isNotBlank(procedure.getSecurityType())) {
//            sql += " \nSQL SECURITY " + procedure.getSecurityType();
//        }
//        // 特征
//        if (StringUtil.isNotBlank(procedure.getCharacteristic())) {
//            sql += " \n" + procedure.getCharacteristic();
//        }
//        sql += " \n" + procedure.getDefinition();
//        return sql;
//    }
//}
