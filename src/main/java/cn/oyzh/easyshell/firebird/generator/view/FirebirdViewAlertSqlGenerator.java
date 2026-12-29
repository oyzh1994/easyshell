package cn.oyzh.easyshell.firebird.generator.view;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.firebird.object.FirebirdView;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.generator.DBViewAlertSqlGenerator;
import cn.oyzh.fx.db.param.DBViewAlertParam;
import cn.oyzh.fx.db.util.DBUtil;

/**
 * Firebird修改视图SQL生成器
 *
 * @author oyzh
 * @since 2026-12-29
 */
public class FirebirdViewAlertSqlGenerator extends DBViewAlertSqlGenerator {

    public FirebirdViewAlertSqlGenerator() {
        super(DBDialect.FIREBIRD);
    }

    @Override
    protected void generateInner(DBViewAlertParam<?> param) {
        FirebirdView view = (FirebirdView) param.getView();
        String viewSql = DBUtil.wrap(param.getViewName(), this.getDialect());
        // Firebird 支持 CREATE OR ALTER VIEW 原子替换视图
        this.sqlBuilder.append("CREATE OR ALTER VIEW ").append(viewSql)
                .append(" AS \n")
                .append(view.getDefinition());
        if (StringUtil.isNotBlank(view.getComment())) {
            this.sqlList.add("COMMENT ON VIEW " + viewSql + " IS "
                    + DBUtil.wrapData(view.getComment(), this.getDialect()));
        } else if (view.isCommentChanged()) {
            this.sqlList.add("COMMENT ON VIEW " + viewSql + " IS NULL");
        }
    }
}