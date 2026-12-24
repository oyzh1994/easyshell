package cn.oyzh.easyshell.tdsql.generator.view;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.tdsql.object.TdsqlView;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.generator.DBViewAlertSqlGenerator;
import cn.oyzh.fx.db.param.DBViewAlertParam;
import cn.oyzh.fx.db.util.DBUtil;

/**
 * TDSQL修改视图SQL生成器
 *
 * @author oyzh
 * @since 2026-08-28
 */
public class TdsqlViewAlertSqlGenerator extends DBViewAlertSqlGenerator {

    public TdsqlViewAlertSqlGenerator( ) {
        super(DBDialect.TDSQL);
    }

    /**
     * 生成SQL片段
     *
     * @param param 修改视图参数
     */
    @Override
    protected void generateInner(DBViewAlertParam<?> param) {
        TdsqlView view = (TdsqlView) param.getView();
        String dbName = param.getDbName();
        this.sqlBuilder.append("CREATE OR REPLACE ");
        if (StringUtil.isNotBlank(view.getAlgorithm())) {
            this.sqlBuilder.append(" ALGORITHM = ")
                    .append(view.getAlgorithm());
        }
        if (StringUtil.isNotBlank(view.getDefiner())) {
            this.sqlBuilder.append(" DEFINER = ")
                    .append(view.getDefiner());
        }
        if (StringUtil.isNotBlank(view.getSecurityType())) {
            this.sqlBuilder.append(" SQL SECURITY ")
                    .append(view.getSecurityType());
        }
        this.sqlBuilder.append(" VIEW ")
                .append(DBUtil.wrap(dbName, view.getName(), this.getDialect()))
                .append(" AS \n")
                .append(view.getDefinition())
                .append("\n");
        if (view.hasCheckOption()) {
            this.sqlBuilder.append(" WITH ").append(view.getCheckOption()).append(" CHECK OPTION");
        }
    }
}
