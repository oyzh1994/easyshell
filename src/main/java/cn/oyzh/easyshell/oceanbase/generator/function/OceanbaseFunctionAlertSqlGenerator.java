package cn.oyzh.easyshell.oceanbase.generator.function;

import cn.oyzh.fx.db.param.DBFunctionAlertParam;
import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.oceanbase.object.OceanbaseFunction;
import cn.oyzh.easyshell.oceanbase.object.OceanbaseRoutineParam;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.generator.DBFunctionAlertSqlGenerator;
import cn.oyzh.fx.db.util.DBUtil;

import java.util.List;

/**
 * OceanBase修改函数SQL生成器
 *
 * @author oyzh
 * @since 2026-08-28
 */
public class OceanbaseFunctionAlertSqlGenerator extends DBFunctionAlertSqlGenerator {
    public OceanbaseFunctionAlertSqlGenerator( ) {
        super(DBDialect.OCEANBASE);
    }

    /**
     * 生成SQL片段
     *
     * @param param 修改函数参数
     */
    @Override
    protected void generateInner(DBFunctionAlertParam<?> param) {
        OceanbaseFunction function = (OceanbaseFunction) param.getFunction();
        String dbName = StringUtil.blankToDefault(param.getDbName(), function.getDbName());
        String fullName = DBUtil.wrap(dbName, param.getFunctionName(), this.getDialect());

        // 删除
        StringBuilder builder = new StringBuilder("DROP FUNCTION IF EXISTS ");
        builder.append(fullName);
        builder.append(";");
        this.sqlList.add(builder.toString());
        StringUtil.clear(builder);

        builder.append("CREATE ");
        // 定义者
        if (StringUtil.isNotBlank(function.getDefiner())) {
            builder.append(" DEFINER = ")
                    .append(function.getDefiner());
        }
        builder.append(" FUNCTION ")
                .append(fullName);
        // 参数
        builder.append(" (");
        List<OceanbaseRoutineParam> params = function.getParams();
        if (CollectionUtil.isNotEmpty(params)) {
            for (OceanbaseRoutineParam routineParam : params) {
                if (routineParam.isDeleted()) {
                    continue;
                }
                builder.append("\n")
                        // OceanBase MySQL 模式函数参数不支持 OUT/INOUT，统一省略 IN 关键字。
                        .append(routineParam.getDefinition(false))
                        .append(",");
            }
        }
        StringUtil.deleteLast(builder, ",");
        builder.append("\n) ");
        // 返回值
        OceanbaseRoutineParam returnParam = function.getReturnParam();
        if (returnParam != null) {
            builder.append(" \nRETURNS ")
                    .append(returnParam.getDefinition(false));
        }
        // 注释
        if (StringUtil.isNotBlank(function.getComment())) {
            builder.append(" \nCOMMENT ")
                    .append(DBUtil.wrapData(function.getComment(), this.getDialect()));
        }
        // 安全性
        if (StringUtil.isNotBlank(function.getSecurityType())) {
            builder.append(" \nSQL SECURITY ")
                    .append(function.getSecurityType());
        }
        // 特征
        if (StringUtil.isNotBlank(function.getCharacteristic())) {
            builder.append(" \n")
                    .append(function.getCharacteristic());
        }
        // 定义
        builder.append(" \n")
                .append(function.getDefinition());
        this.sqlList.add(builder.toString());
    }
}
