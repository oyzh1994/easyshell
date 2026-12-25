//package cn.oyzh.easyshell.greatsql.generator.routine;
//
//import cn.oyzh.common.util.CollectionUtil;
//import cn.oyzh.common.util.StringUtil;
//import cn.oyzh.fx.db.DBDialect;
//import cn.oyzh.easyshell.greatsql.object.GreatsqlFunction;
//import cn.oyzh.easyshell.greatsql.object.GreatsqlRoutineParam;
//import cn.oyzh.easyshell.util.greatsql.ShellGreatsqlUtil;
//
//import java.util.List;
//
///**
// * 函数sql生成器
// *
// * @author oyzh
// * @since 2024/08/09
// */
//public class GreatsqlFunctionSqlGenerator {
//
//    public static final GreatsqlFunctionSqlGenerator INSTANCE = new GreatsqlFunctionSqlGenerator();
//
//    public String generate(GreatsqlFunction function) {
//        String sql = "CREATE ";
//        // 定义者
//        if (StringUtil.isNotBlank(function.getDefiner())) {
//            sql += " DEFINER = " + function.getDefiner();
//        }
//        sql += " FUNCTION " + DBUtil.wrap(function.getName(), this.getDialect());
//        // 参数
//        sql += " (";
//        List<GreatsqlRoutineParam> params = function.getParams();
//        if (CollectionUtil.isNotEmpty(params)) {
//            for (GreatsqlRoutineParam param : params) {
//                sql = sql + "\n" + param.getDefinition() + ",";
//            }
//        }
//        sql = StringUtil.replaceLast(sql, ",", "");
//        sql += ") ";
//        // 返回值
//        GreatsqlRoutineParam returnParam = function.getReturnParam();
//        if (returnParam != null) {
//            sql += " \nRETURNS " + returnParam.getDefinition();
//        }
//        // 注释
//        if (StringUtil.isNotBlank(function.getComment())) {
//            sql += " \nCOMMENT " + DBUtil.wrapData(function.getComment());
//        }
//        // 安全性
//        if (StringUtil.isNotBlank(function.getSecurityType())) {
//            sql += " \nSQL SECURITY " + function.getSecurityType();
//        }
//        // 特征
//        if (StringUtil.isNotBlank(function.getCharacteristic())) {
//            sql += " \n" + function.getCharacteristic();
//        }
//        sql += " \n" + function.getDefinition();
//        return sql;
//    }
//}
