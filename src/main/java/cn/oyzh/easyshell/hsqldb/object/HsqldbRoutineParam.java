package cn.oyzh.easyshell.hsqldb.object;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db.base.ShellDBRoutineParamBase;
import cn.oyzh.easyshell.hsqldb.ShellHsqldbClient;
import cn.oyzh.easyshell.hsqldb.ShellHsqldbHelper;
import cn.oyzh.easyshell.hsqldb.generator.HsqldbGeneratorUtil;
import cn.oyzh.fx.db.DBDialect;

/**
 * Hsqldb 例程参数。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class HsqldbRoutineParam extends ShellDBRoutineParamBase {

    /**
     * 是否为函数返回值参数
     */
    private boolean returnParam;

    /**
     * 构造参数
     */
    public HsqldbRoutineParam() {
        super(DBDialect.HSQLDB);
    }

    @Override
    public boolean isReturnParam() {
        return this.returnParam;
    }

    /**
     * 设置是否为函数返回值参数
     *
     * @param returnParam 是否为函数返回值
     */
    public void setReturnParam(boolean returnParam) {
        this.returnParam = returnParam;
    }

    @Override
    public String getDefinition(boolean mode) {
        String type = this.typeDefinition();
        if (this.returnParam) {
            return type;
        }
        StringBuilder definition = new StringBuilder();
        if (mode) {
            String paramMode = this.normalizedMode();
            if (StringUtil.isNotBlank(paramMode)) {
                definition.append(paramMode).append(' ');
            }
        }
        if (StringUtil.isNotBlank(this.getName())) {
            definition.append(HsqldbGeneratorUtil.parameterIdentifier(this.getName())).append(' ');
        }
        return definition.append(type).toString();
    }

    /**
     * 生成类型定义，包含长度与小数位。
     *
     * @return 类型定义
     */
    public String typeDefinition() {
        return ShellHsqldbHelper.routineType(this);
    }

    /**
     * 规范化参数模式：HSQLDB 过程使用 IN/OUT/INOUT。
     *
     * @return 模式
     */
    public String normalizedMode() {
        String mode = StringUtil.blankToDefault(this.getMode(), "IN").trim().toUpperCase();
        if (mode.contains("IN") && mode.contains("OUT")) {
            return "INOUT";
        }
        if ("OUT".equals(mode)) {
            return "OUT";
        }
        if ("IN".equals(mode)) {
            return "IN";
        }
        return "IN";
    }

    /**
     * 设置数据库客户端
     *
     * @param dbClient 数据库客户端
     */
    public void setDbClient(ShellHsqldbClient dbClient) {
        this.bindDbClient(dbClient);
    }
}
