package cn.oyzh.easyshell.clickhouse.generator.view;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.clickhouse.generator.ClickhouseDdlUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.generator.DBViewAlertSqlGenerator;
import cn.oyzh.fx.db.param.DBViewAlertParam;

/**
 * ClickHouse 修改视图语句生成器。
 * <p>
 * ClickHouse 支持 CREATE OR REPLACE VIEW，保留视图名称时直接替换定义。
 *
 * @author oyzh
 * @since 2026-12-28
 */
public class ClickhouseViewAlertSqlGenerator extends DBViewAlertSqlGenerator {

    public ClickhouseViewAlertSqlGenerator() {
        super(DBDialect.CLICKHOUSE);
    }

    @Override
    protected void generateInner(DBViewAlertParam<?> param) {
        String name = param.getView() == null ? null : param.getView().getName();
        String definition = param.getView() == null ? null : param.getView().getDefinition();
        String database = param.getView() == null ? null : param.getView().getDbName();
        if (StringUtil.isBlank(name) || StringUtil.isBlank(definition)) {
            String viewName = StringUtil.blankToDefault(name, "Unnamed_View");
            String viewDefinition = StringUtil.blankToDefault(ClickhouseDdlUtil.stripSemicolon(definition), "SELECT 1");
            this.sqlBuilder.append(ClickhouseDdlUtil.viewReplaceDefinition(database, viewName, viewDefinition)).append(';');
        } else {
            this.sqlBuilder.append(ClickhouseDdlUtil.viewReplaceDefinition(database, name, definition)).append(';');
        }
    }
}