package cn.oyzh.easyshell.duckdb.generator.view;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.duckdb.generator.DuckdbDdlUtil;
import cn.oyzh.easyshell.duckdb.object.DuckdbView;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.generator.DBViewCreateSqlGenerator;
import cn.oyzh.fx.db.param.DBViewCreateParam;

/**
 * DuckDB 创建视图 SQL 生成器。
 * <p>
 * Duckdb 视图以保存的 SELECT 查询表达，预览语句为 {@code CREATE VIEW <name> AS <select>}；
 * 实际写入由客户端通过 Jackcess 直接操作 MSysObjects/MSysQueries 完成。
 *
 * @author oyzh
 * @since 2026-12-19
 */
public class DuckdbViewCreateSqlGenerator extends DBViewCreateSqlGenerator {

    /**
     * 构造 DuckdbViewCreateSqlGenerator 实例
     */
    public DuckdbViewCreateSqlGenerator() {
        super(DBDialect.DUCKDB);
    }

    @Override
    protected void generateInner(DBViewCreateParam<?> param) {
        String name = param.getViewName();
        String definition = param.getView() == null ? null : param.getView().getDefinition();
        if (StringUtil.isBlank(name) || StringUtil.isBlank(definition)) {
            this.sqlBuilder.append(createViewPreview(name, definition));
        } else {
            this.sqlBuilder.append(createView(name, definition));
        }
    }

    /**
     * 生成创建视图 SQL
     *
     * @param name       视图名称
     * @param definition 视图定义
     * @return SQL
     */
    public static String createView(String name, String definition) {
        DuckdbDdlUtil.requireName(name);
        if (StringUtil.isBlank(definition)) {
            throw new IllegalArgumentException("Duckdb view definition is empty");
        }
        return createViewSql(name, definition);
    }

    /**
     * 生成创建视图预览 SQL，必要信息为空时使用默认值
     *
     * @param name       视图名称
     * @param definition 视图定义
     * @return SQL
     */
    public static String createViewPreview(String name, String definition) {
        String viewName = StringUtil.blankToDefault(name, "Unnamed_View");
        String viewDefinition = StringUtil.blankToDefault(
                DuckdbDdlUtil.stripSemicolon(definition), "SELECT 1");
        return createViewSql(viewName, viewDefinition);
    }

    private static String createViewSql(String name, String definition) {
        return "CREATE VIEW " + DuckdbDdlUtil.quote(name) + " AS\n"
                + DuckdbDdlUtil.stripSemicolon(definition) + ";";
    }

    /**
     * 生成创建视图 SQL
     *
     * @param view 视图对象
     * @return SQL
     */
    public static String createView(DuckdbView view) {
        return createView(view.getName(), view.getDefinition());
    }
}
