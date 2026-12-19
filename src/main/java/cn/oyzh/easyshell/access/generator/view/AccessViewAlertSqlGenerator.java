package cn.oyzh.easyshell.access.generator.view;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.access.generator.AccessDdlUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.generator.DBViewAlertSqlGenerator;
import cn.oyzh.fx.db.param.DBViewAlertParam;

/**
 * Microsoft Access 修改视图 SQL 生成器。
 *
 * @author oyzh
 * @since 2026-12-19
 */
public class AccessViewAlertSqlGenerator extends DBViewAlertSqlGenerator {

    /**
     * 构造 AccessViewAlertSqlGenerator 实例
     */
    public AccessViewAlertSqlGenerator() {
        super(DBDialect.ACCESS);
    }

    @Override
    protected void generateInner(DBViewAlertParam<?> param) {
        String name = param.getView() == null ? null : param.getView().getName();
        String definition = param.getView() == null ? null : param.getView().getDefinition();
        String viewName = StringUtil.blankToDefault(name, "Unnamed_View");
        this.sqlBuilder.append("DROP VIEW IF EXISTS ").append(AccessDdlUtil.quote(viewName)).append(";");
        this.sqlList.add(StringUtil.isBlank(name) || StringUtil.isBlank(definition)
                ? AccessViewCreateSqlGenerator.createViewPreview(name, definition)
                : AccessViewCreateSqlGenerator.createView(name, definition));
    }
}
