package cn.oyzh.easyshell.clickhouse.generator.view;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.clickhouse.generator.ClickhouseDdlUtil;
import cn.oyzh.easyshell.clickhouse.object.ClickhouseView;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.generator.DBViewCreateSqlGenerator;
import cn.oyzh.fx.db.param.DBViewCreateParam;

/**
 * ClickHouse 创建视图语句生成器。
 *
 * @author oyzh
 * @since 2026-12-28
 */
public class ClickhouseViewCreateSqlGenerator extends DBViewCreateSqlGenerator {

    public ClickhouseViewCreateSqlGenerator() {
        super(DBDialect.CLICKHOUSE);
    }

    @Override
    protected void generateInner(DBViewCreateParam<?> param) {
        String name = param.getViewName();
        String definition = param.getView() == null ? null : param.getView().getDefinition();
        if (StringUtil.isBlank(name) || StringUtil.isBlank(definition)) {
            this.sqlBuilder.append(createViewPreview(param.getView() == null ? null : param.getView().getDbName(), name, definition));
        } else {
            this.sqlBuilder.append(createView(param.getView() == null ? null : param.getView().getDbName(), name, definition));
        }
    }

    public static String createView(String database, String name, String definition) {
        return ClickhouseDdlUtil.viewDefinition(database, name, definition) + ";";
    }

    public static String createViewPreview(String database, String name, String definition) {
        String viewName = StringUtil.blankToDefault(name, "Unnamed_View");
        String viewDefinition = StringUtil.blankToDefault(ClickhouseDdlUtil.stripSemicolon(definition), "SELECT 1");
        return createView(database, viewName, viewDefinition);
    }

    public static String createView(ClickhouseView view) {
        return createView(view.getDbName(), view.getName(), view.getDefinition());
    }
}