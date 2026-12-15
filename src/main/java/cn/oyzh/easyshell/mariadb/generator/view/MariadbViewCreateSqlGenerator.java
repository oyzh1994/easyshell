package cn.oyzh.easyshell.mariadb.generator.view;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.mariadb.object.MariadbView;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.generator.DBViewCreateSqlGenerator;
import cn.oyzh.fx.db.param.DBViewCreateParam;
import cn.oyzh.fx.db.util.DBUtil;

/**
 * MariaDB创建视图SQL生成器
 *
 * @author oyzh
 * @since 2026-08-28
 */
public class MariadbViewCreateSqlGenerator extends DBViewCreateSqlGenerator {

    public MariadbViewCreateSqlGenerator( ) {
        super(DBDialect.MARIADB);
    }

    /**
     * 生成SQL片段
     *
     * @param param 创建视图参数
     */
    @Override
    protected void generateInner(DBViewCreateParam<?> param) {
        MariadbView view = (MariadbView) param.getView();
        String dbName = param.getDbName();
        this.sqlBuilder.append("CREATE ");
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
