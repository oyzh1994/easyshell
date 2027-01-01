package cn.oyzh.easyshell.cockroachdb.generator.view;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.cockroachdb.object.CockroachDBView;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.generator.DBViewAlertSqlGenerator;
import cn.oyzh.fx.db.param.DBViewAlertParam;
import cn.oyzh.fx.db.util.DBUtil;

import java.util.List;

/**
 * CockroachDB修改视图SQL生成器
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class CockroachDBViewAlertSqlGenerator extends DBViewAlertSqlGenerator {
    public CockroachDBViewAlertSqlGenerator( ) {
        super(DBDialect.COCKROACHDB);
    }

    @Override
    protected void generateInner(DBViewAlertParam<?> param) {
        CockroachDBView view = (CockroachDBView) param.getView();
        String schema = param.getSchema();
        String viewName = param.getViewName();
        String viewFullName = DBUtil.wrap(schema, viewName, this.getDialect());

        // CockroachDB修改视图使用 CREATE OR REPLACE VIEW
        this.sqlBuilder.append("CREATE OR REPLACE VIEW ");
        this.sqlBuilder.append(viewFullName);
        // CockroachDB 15+ 通过 security_invoker 控制视图权限继承，选项位于AS之前；
        // 空值不写入选项，CREATE OR REPLACE VIEW 会清除原有 security_invoker 设置
        if (StringUtil.containsIgnoreCase(view.getSecurityType(), "INVOKER")) {
            this.sqlBuilder.append("\nWITH (security_invoker = true)");
        } else if (StringUtil.containsIgnoreCase(view.getSecurityType(), "DEFINER")) {
            this.sqlBuilder.append("\nWITH (security_invoker = false)");
        }
        this.sqlBuilder.append(" AS \n")
                .append(this.normalizeDefinition(view.getDefinition()));
        // CockroachDB不支持 WITH READ ONLY，视图是否可更新由视图定义决定
        this.sqlBuilder.append(";");

        // 注释
        if (StringUtil.isNotBlank(view.getComment())) {
            StringBuilder builder = new StringBuilder();
            builder.append("COMMENT ON VIEW ")
                    .append(viewFullName)
                    .append(" IS ")
                    .append(DBUtil.wrapData(view.getComment(), this.getDialect())).append(";");
            this.sqlList.add(builder.toString());
        }
    }

    /**
     * 规范化视图定义，移除末尾分号，避免重复
     *
     * @param definition 视图定义
     * @return 视图定义
     */
    private String normalizeDefinition(String definition) {
        String sql = definition == null ? "" : definition.trim();
        while (sql.endsWith(";")) {
            sql = sql.substring(0, sql.length() - 1).trim();
        }
        return sql;
    }
}
