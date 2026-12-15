package cn.oyzh.easyshell.oracle.generator.view;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.oracle.ShellOracleHelper;
import cn.oyzh.easyshell.oracle.object.OracleView;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.generator.DBViewAlertSqlGenerator;
import cn.oyzh.fx.db.param.DBViewAlertParam;
import cn.oyzh.fx.db.util.DBUtil;

import java.util.List;

/**
 * Oracle修改视图SQL生成器
 *
 * @author oyzh
 * @since 2026-09-02
 */
public class OracleViewAlertSqlGenerator extends DBViewAlertSqlGenerator {
    public OracleViewAlertSqlGenerator( ) {
        super(DBDialect.ORACLE);
    }

    /**
     * 生成SQL片段
     *
     * @param param 修改视图参数
     * @param includeSecurityType includeSecurity类型
     */
    @Override
    protected void generateInner(DBViewAlertParam<?> param) {
        boolean includeSecurityType = param.isIncludeSecurityType();
        OracleView view = (OracleView) param.getView();
        String schema = param.getSchema();
        String viewName = param.getViewName();
        String viewFullName = DBUtil.wrap(schema, viewName, this.getDialect());

        this.sqlBuilder.append("CREATE OR REPLACE ");
        this.sqlBuilder.append(" VIEW ")
                .append(viewFullName);
        if (includeSecurityType && StringUtil.isNotBlank(view.getSecurityType())) {
            this.sqlBuilder.append("\n")
                    .append("BEQUEATH ")
                    .append(view.getSecurityType());
        }
        this.sqlBuilder.append(" AS \n")
                .append(ShellOracleHelper.stripViewReadOnlyClause(view.getDefinition()));
        if (!view.isUpdatable()) {
            this.sqlBuilder.append("\n")
                    .append("WITH READ ONLY");
        }
        this.sqlBuilder.append(";");

        // 注释
        if (StringUtil.isNotBlank(view.getComment())) {
            StringBuilder builder = new StringBuilder();
            builder.append("COMMENT ON TABLE ")
                    .append(viewFullName)
                    .append(" IS ")
                    .append(DBUtil.wrapData(view.getComment(), this.getDialect())).append(";");
            this.sqlList.add(builder.toString());
        }
    }
}
