package cn.oyzh.easyshell.mysql.generator.function;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.mysql.object.MysqlFunction;
import cn.oyzh.easyshell.mysql.object.MysqlRoutineParam;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.generator.DBFunctionCreateSqlGenerator;
import cn.oyzh.fx.db.param.DBFunctionCreateParam;
import cn.oyzh.fx.db.util.DBUtil;

import java.util.List;

/**
 * MySQL创建函数SQL生成器
 *
 * @author oyzh
 * @since 2026-08-28
 */
public class MysqlFunctionCreateSqlGenerator extends DBFunctionCreateSqlGenerator {

    public MysqlFunctionCreateSqlGenerator( ) {
        super(DBDialect.MYSQL);
    }

    /**
     * 生成SQL片段
     *
     * @param param 创建函数参数
     */
    @Override
    protected void generateInner(DBFunctionCreateParam<?> param) {
        String dbName = param.getDbName();
        MysqlFunction function = (MysqlFunction) param.getFunction();
        this.sqlBuilder.append("CREATE ");
        // 定义者
        if (StringUtil.isNotBlank(function.getDefiner())) {
            this.sqlBuilder.append(" DEFINER = ")
                    .append(function.getDefiner());
        }
        this.sqlBuilder.append(" FUNCTION ")
                .append(DBUtil.wrap(dbName, function.getName(), this.getDialect()));
        // 参数
        this.sqlBuilder.append(" (");
        List<MysqlRoutineParam> params = function.getParams();
        if (CollectionUtil.isNotEmpty(params)) {
            for (MysqlRoutineParam routineParam : params) {
                if (routineParam.isDeleted()) {
                    continue;
                }
                this.sqlBuilder.append("\n")
                        .append(routineParam.getDefinition(false))
                        .append(",");
            }
        }
        StringUtil.deleteLast(this.sqlBuilder, ",");
        this.sqlBuilder.append("\n) ");
        // 返回值
        MysqlRoutineParam returnParam = function.getReturnParam();
        if (returnParam != null) {
            this.sqlBuilder.append(" \nRETURNS ")
                    .append(returnParam.getDefinition(false));
        }
        // 注释
        if (StringUtil.isNotBlank(function.getComment())) {
            this.sqlBuilder.append(" \nCOMMENT ")
                    .append(DBUtil.wrapData(function.getComment(), this.getDialect()));
        }
        // 安全性
        if (StringUtil.isNotBlank(function.getSecurityType())) {
            this.sqlBuilder.append(" \nSQL SECURITY ")
                    .append(function.getSecurityType());
        }
        // 特征
        if (StringUtil.isNotBlank(function.getCharacteristic())) {
            this.sqlBuilder.append(" \n")
                    .append(function.getCharacteristic());
        }
        this.sqlBuilder.append(" \n")
                .append(function.getDefinition());
    }
}
