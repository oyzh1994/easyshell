//package cn.oyzh.easyshell.db2.generator.routine;//package cn.oyzh.easyshell.db2.generator.routine;
//
//import cn.oyzh.common.util.CollectionUtil;
//import cn.oyzh.common.util.StringUtil;
//import cn.oyzh.easyshell.db2.object.Db2Function;
//import cn.oyzh.easyshell.db2.object.Db2RoutineParam;
//import cn.oyzh.fx.db.DBDialect;
//import cn.oyzh.fx.db.generator.DBSqlGenerator;
//import cn.oyzh.easyshell.util.db2.DBUtil;
//
//import java.util.List;
//
///**
// * 函数sql生成器
// *
// * @author oyzh
// * @since 2024/08/09
// */
//public class Db2FunctionSqlGenerator extends DBSqlGenerator {
//
//    private void _generate(Db2Function function) {
//        this.sqlBuilder.append("CREATE OR REPLACE FUNCTION ");
//        this.sqlBuilder.append(DBUtil.wrap(function.getDbName(), function.getName(), this.getDialect()));
//        // 参数
//        this.sqlBuilder.append(" (");
//        List<Db2RoutineParam> params = function.getParams();
//        if (CollectionUtil.isNotEmpty(params)) {
//            for (Db2RoutineParam param : params) {
//                this.sqlBuilder.append("\n")
//                        .append(param.getDefinition())
//                        .append(",");
//            }
//        }
//        StringUtil.deleteLast(this.sqlBuilder, ",");
//        this.sqlBuilder.append("\n) ");
//        // 返回值
//        Db2RoutineParam returnParam = function.getReturnParam();
//        if (returnParam != null) {
//            this.sqlBuilder.append(" \nRETURN ")
//                    .append(returnParam.getDefinition());
//        }
//        String characteristic = function.getCharacteristic();
//        if (StringUtil.isNotBlank(characteristic)) {
//            if (characteristic.contains("PIPELINED")) {
//                this.sqlBuilder.append(" \nPIPELINED");
//            }
//            if (characteristic.contains("PARALLEL_ENABLE")) {
//                this.sqlBuilder.append(" \nPARALLEL_ENABLE");
//            }
//            if (characteristic.contains("DETERMINISTIC")) {
//                this.sqlBuilder.append(" \nDETERMINISTIC");
//            }
//        }
//        if (StringUtil.isNotBlank(function.getSecurityType())) {
//            this.sqlBuilder.append(" \nAUTHID ")
//                    .append(function.getSecurityType());
//        }
//        if (StringUtil.isNotBlank(characteristic)) {
//            if (characteristic.contains("RESULT_CACHE")) {
//                this.sqlBuilder.append(" \nRESULT_CACHE");
//            }
//            if (characteristic.contains("AGGREGATE")) {
//                this.sqlBuilder.append(" \nAGGREGATE");
//            }
//        }
//        // 函数体
//        this.sqlBuilder.append(" \nAS\n")
//                .append(function.getDefinition());
//    }
//
//    public String generateSingle(Db2Function param) {
//        this._generate(param);
//        return this.buildSqlSingle();
//    }
//
//    public static String generateSqlSingle(Db2Function param) {
//        return new Db2FunctionSqlGenerator().generateSingle(param);
//    }
//}
