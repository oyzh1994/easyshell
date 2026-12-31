package cn.oyzh.easyshell.cratedb.generator.view;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.cratedb.CrateDBSqlUtil;
import cn.oyzh.easyshell.cratedb.generator.CrateDBDdlUtil;
import cn.oyzh.easyshell.cratedb.object.CrateDBView;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.generator.DBViewCreateSqlGenerator;
import cn.oyzh.fx.db.param.DBViewCreateParam;

/**
 * CrateDB 创建视图 SQL 生成器。
 * <p>
 * 视图定义为 SELECT 查询，预览语句为 {@code CREATE VIEW "schema"."name" AS <select>}。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class CrateDBViewCreateSqlGenerator extends DBViewCreateSqlGenerator {

    /**
     * 构造 CrateDBViewCreateSqlGenerator 实例
     */
    public CrateDBViewCreateSqlGenerator() {
        super(DBDialect.CRATEDB);
    }

    @Override
    protected void generateInner(DBViewCreateParam<?> param) {
        String name = param.getViewName();
        String definition = param.getView() == null ? null : param.getView().getDefinition();
        String schema = param.getSchema();
        if (StringUtil.isBlank(name) || StringUtil.isBlank(definition)) {
            this.sqlBuilder.append(createViewPreview(schema, name, definition));
        } else {
            this.sqlBuilder.append(createView(schema, name, definition));
        }
    }

    /**
     * 生成创建视图 SQL
     *
     * @param schema     模式
     * @param name       视图名称
     * @param definition 视图定义
     * @return SQL
     */
    public static String createView(String schema, String name, String definition) {
        CrateDBDdlUtil.requireName(name);
        if (StringUtil.isBlank(definition)) {
            throw new IllegalArgumentException("CrateDB view definition is empty");
        }
        String normalized = CrateDBSqlUtil.qualifyRelations(CrateDBDdlUtil.stripSemicolon(definition), schema);
        return "CREATE OR REPLACE VIEW " + CrateDBDdlUtil.qualified(schema, name) + " AS\n"
                + normalized + ";";
    }

    /**
     * 生成创建视图预览 SQL，必要信息为空时使用默认值
     *
     * @param schema     模式
     * @param name       视图名称
     * @param definition 视图定义
     * @return SQL
     */
    public static String createViewPreview(String schema, String name, String definition) {
        String viewName = StringUtil.blankToDefault(name, "Unnamed_View");
        String viewDefinition = StringUtil.blankToDefault(CrateDBDdlUtil.stripSemicolon(definition), "SELECT 1");
        return createView(schema, viewName, viewDefinition);
    }

    /**
     * 生成创建视图 SQL
     *
     * @param view 视图对象
     * @return SQL
     */
    public static String createView(CrateDBView view) {
        return createView(view.getSchema(), view.getName(), view.getDefinition());
    }
}
