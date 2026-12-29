package cn.oyzh.easyshell.firebird.generator.view;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.firebird.object.FirebirdView;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.generator.DBViewCreateSqlGenerator;
import cn.oyzh.fx.db.param.DBViewCreateParam;
import cn.oyzh.fx.db.util.DBUtil;

/**
 * Firebird创建视图SQL生成器
 *
 * @author oyzh
 * @since 2026-12-29
 */
public class FirebirdViewCreateSqlGenerator extends DBViewCreateSqlGenerator {

    public FirebirdViewCreateSqlGenerator() {
        super(DBDialect.FIREBIRD);
    }

    @Override
    protected void generateInner(DBViewCreateParam<?> param) {
        FirebirdView view = param.view();
        String viewSql = DBUtil.wrap(param.getViewName(), this.getDialect());
        this.sqlBuilder.append("CREATE VIEW ").append(viewSql)
                .append(" AS \n")
                .append(view.getDefinition());
        if (StringUtil.isNotBlank(view.getComment())) {
            this.sqlList.add("COMMENT ON VIEW " + viewSql + " IS "
                    + DBUtil.wrapData(view.getComment(), this.getDialect()));
        }
    }
}