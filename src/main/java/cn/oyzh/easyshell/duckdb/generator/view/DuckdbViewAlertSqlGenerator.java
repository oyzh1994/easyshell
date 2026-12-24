package cn.oyzh.easyshell.duckdb.generator.view;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.duckdb.generator.DuckdbDdlUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.generator.DBViewAlertSqlGenerator;
import cn.oyzh.fx.db.param.DBViewAlertParam;

/**
 * DuckDB 修改视图 SQL 生成器。
 *
 * @author oyzh
 * @since 2026-12-19
 */
public class DuckdbViewAlertSqlGenerator extends DBViewAlertSqlGenerator {

    /**
     * 构造 DuckdbViewAlertSqlGenerator 实例
     */
    public DuckdbViewAlertSqlGenerator() {
        super(DBDialect.DUCKDB);
    }

    @Override
    protected void generateInner(DBViewAlertParam<?> param) {
        String name = param.getView() == null ? null : param.getView().getName();
        String definition = param.getView() == null ? null : param.getView().getDefinition();
        String viewName = StringUtil.blankToDefault(name, "Unnamed_View");
        this.sqlBuilder.append("DROP VIEW IF EXISTS ").append(DuckdbDdlUtil.quote(viewName)).append(";");
        this.sqlList.add(StringUtil.isBlank(name) || StringUtil.isBlank(definition)
                ? DuckdbViewCreateSqlGenerator.createViewPreview(name, definition)
                : DuckdbViewCreateSqlGenerator.createView(name, definition));
    }
}
