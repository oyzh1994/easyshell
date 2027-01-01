package cn.oyzh.easyshell.cockroachdb.generator.function;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.cockroachdb.object.CockroachDBFunction;
import cn.oyzh.easyshell.cockroachdb.object.CockroachDBRoutineParam;
import cn.oyzh.fx.db.column.DBColumnFieldManager;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.generator.DBFunctionCreateSqlGenerator;
import cn.oyzh.fx.db.param.DBFunctionCreateParam;
import cn.oyzh.fx.db.util.DBUtil;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * CockroachDB创建函数SQL生成器
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class CockroachDBFunctionCreateSqlGenerator extends DBFunctionCreateSqlGenerator {
    public CockroachDBFunctionCreateSqlGenerator( ) {
        super(DBDialect.COCKROACHDB);
    }

    @Override
    protected void generateInner(DBFunctionCreateParam<?> param) {
        CockroachDBFunction function = (CockroachDBFunction) param.getFunction();
        String definition = function.getDefinition();
        // 函数体已是完整的CREATE语句，原样返回
        if (StringUtil.isNotBlank(definition) && StringUtil.startWithIgnoreCase(definition.trim(), "CREATE ")) {
            this.sqlBuilder.append(definition.trim());
            return;
        }
        String schema = StringUtil.isNotBlank(function.getSchema()) ? function.getSchema() : param.getSchema();
        this.sqlBuilder.append("CREATE OR REPLACE FUNCTION ");
        this.sqlBuilder.append(DBUtil.wrap(schema, function.getName(), this.getDialect()));
        // 参数
        this.sqlBuilder.append(" (");
        List<CockroachDBRoutineParam> params = function.getParams();
        if (CollectionUtil.isNotEmpty(params)) {
            for (CockroachDBRoutineParam routineParam : params) {
                if (routineParam.isDeleted()) {
                    continue;
                }
                this.sqlBuilder.append("\n")
                        .append(this.parameterDefinition(routineParam))
                        .append(",");
            }
        }
        StringUtil.deleteLast(this.sqlBuilder, ",");
        this.sqlBuilder.append("\n) ");
        // 返回值：存在 OUT/INOUT 参数时由输出参数决定
        this.sqlBuilder.append("\nRETURNS ").append(this.returnType(function));
        // 语言
        this.sqlBuilder.append("\nLANGUAGE plpgsql");
        // 函数特性
        String characteristic = function.getCharacteristic();
        if (StringUtil.isNotBlank(characteristic)) {
            String upper = characteristic.toUpperCase(Locale.ROOT);
            if (upper.contains("DETERMINISTIC") || upper.contains("IMMUTABLE")) {
                this.sqlBuilder.append("\nIMMUTABLE");
            } else if (upper.contains("STABLE")) {
                this.sqlBuilder.append("\nSTABLE");
            } else if (upper.contains("VOLATILE")) {
                this.sqlBuilder.append("\nVOLATILE");
            }
            if (upper.contains("STRICT")) {
                this.sqlBuilder.append("\nSTRICT");
            }
        }
        // 安全类型
        if (StringUtil.isNotBlank(function.getSecurityType())) {
            String securityType = function.getSecurityType().trim().toUpperCase(Locale.ROOT);
            if (securityType.contains("DEFINER")) {
                this.sqlBuilder.append("\nSECURITY DEFINER");
            } else if (securityType.contains("INVOKER") || securityType.contains("CURRENT_USER")) {
                this.sqlBuilder.append("\nSECURITY INVOKER");
            }
        }
        // 【已取代】CockroachDB 不支持 PARALLEL SAFE/COST/ROWS 子句（真库实测报语法未实现），不再输出。
        // // 并行安全
        // if (StringUtil.isNotBlank(characteristic) && StringUtil.containsIgnoreCase(characteristic, "PARALLEL_ENABLE")) {
        //     this.sqlBuilder.append("\nPARALLEL SAFE");
        // }
        // // COST/ROWS 原样保留
        // if (StringUtil.isNotBlank(characteristic)) {
        //     for (String item : characteristic.split(",")) {
        //         String token = item.trim().toUpperCase(Locale.ROOT);
        //         if (token.startsWith("COST ") || token.startsWith("ROWS ")) {
        //             this.sqlBuilder.append("\n").append(token);
        //         }
        //     }
        // }
        // 函数体
        this.sqlBuilder.append("\nAS $$\n")
                .append(definition == null ? "" : definition.trim())
                .append("\n$$;");
    }

    /**
     * 解析函数返回类型。存在 OUT/INOUT 参数时，CockroachDB 要求：
     * 单个输出参数使用该参数类型，多个输出参数使用 record。
     *
     * @param function 函数
     * @return 返回类型
     */
    private String returnType(CockroachDBFunction function) {
        List<CockroachDBRoutineParam> outputs = new ArrayList<>();
        List<CockroachDBRoutineParam> params = function.getParams();
        if (params != null) {
            for (CockroachDBRoutineParam param : params) {
                if (!param.isDeleted() && this.isOutputParam(param.getMode())) {
                    outputs.add(param);
                }
            }
        }
        if (outputs.size() == 1) {
            String type = this.typeDefinition(outputs.get(0));
            return StringUtil.isBlank(type) ? "record" : type;
        }
        if (outputs.size() > 1) {
            return "record";
        }
        CockroachDBRoutineParam returnParam = function.getReturnParam();
        String type = returnParam == null ? null : this.typeDefinition(returnParam);
        return StringUtil.isBlank(type) ? "void" : type;
    }

    /**
     * 是否为输出参数
     *
     * @param mode 模式
     * @return 结果
     */
    private boolean isOutputParam(String mode) {
        return StringUtil.containsIgnoreCase(mode, "OUT");
    }

    /**
     * 获取参数定义，CockroachDB要求参数模式位于参数名之前
     *
     * @param param 参数
     * @return 参数定义
     */
    private String parameterDefinition(CockroachDBRoutineParam param) {
        StringBuilder builder = new StringBuilder();
        String mode = param.getMode();
        if (StringUtil.isNotBlank(mode)) {
            String upper = mode.trim().toUpperCase(Locale.ROOT);
            if (upper.contains("IN") && upper.contains("OUT")) {
                builder.append("INOUT ");
            } else if (upper.contains("OUT")) {
                builder.append("OUT ");
            } else if (upper.contains("IN")) {
                builder.append("IN ");
            }
        }
        if (StringUtil.isNotBlank(param.getName())) {
            builder.append(DBUtil.wrap(param.getName(), this.getDialect())).append(" ");
        }
        builder.append(this.typeDefinition(param));
        return builder.toString().trim();
    }

    /**
     * 获取类型定义（类型、长度、小数位、值）
     *
     * @param param 参数
     * @return 类型定义
     */
    private String typeDefinition(CockroachDBRoutineParam param) {
        String type = param.getType();
        if (StringUtil.isBlank(type)) {
            return "";
        }
        StringBuilder builder = new StringBuilder(type);
        if (DBColumnFieldManager.supportSize(this.getDialect(), type) && param.getSize() != null) {
            builder.append("(").append(param.getSize());
            if (DBColumnFieldManager.supportDigits(this.getDialect(), type) && param.getDigits() != null) {
                builder.append(",").append(param.getDigits());
            }
            builder.append(")");
        } else if (DBColumnFieldManager.supportValue(this.getDialect(), type) && param.getValue() != null) {
            builder.append("(").append(param.getValue()).append(")");
        }
        return builder.toString();
    }
}
