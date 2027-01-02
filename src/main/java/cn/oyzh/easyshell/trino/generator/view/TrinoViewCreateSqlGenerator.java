package cn.oyzh.easyshell.trino.generator.view;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.trino.ShellTrinoHelper;
import cn.oyzh.easyshell.trino.generator.TrinoDdlUtil;
import cn.oyzh.easyshell.trino.object.TrinoView;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.generator.DBViewCreateSqlGenerator;
import cn.oyzh.fx.db.param.DBViewCreateParam;

/**
 * Trino 创建视图 SQL 生成器。
 * <p>
 * Trino 视图以保存的 SELECT 查询表达，语句为 {@code CREATE VIEW "catalog"."schema"."name" AS SELECT ...}。
 *
 * @author oyzh
 * @since 2027-01-02
 */
public class TrinoViewCreateSqlGenerator extends DBViewCreateSqlGenerator {

    /**
     * 构造 TrinoViewCreateSqlGenerator 实例
     */
    public TrinoViewCreateSqlGenerator() {
        super(DBDialect.TRINO);
    }

    @Override
    protected void generateInner(DBViewCreateParam<?> param) {
        String viewName = param.getViewName();
        TrinoView view = param.getView() instanceof TrinoView trinoView ? trinoView : null;
        String definition = view == null ? null : view.getDefinition();
        String inputDb = StringUtil.blankToDefault(param.getDbName(), view == null ? null : view.getDbName());
        String catalog = StringUtil.blankToDefault(ShellTrinoHelper.catalogOf(inputDb), inputDb);
        String schema = StringUtil.blankToDefault(param.getSchema(),
                StringUtil.blankToDefault(view == null ? null : view.getSchema(), ShellTrinoHelper.schemaOf(inputDb)));
        String name = StringUtil.blankToDefault(viewName, view == null ? null : view.getName());
        if (StringUtil.isBlank(name) || StringUtil.isBlank(definition)) {
            this.sqlBuilder.append(createViewPreview(catalog, schema, name, definition));
        } else {
            this.sqlBuilder.append(createView(catalog, schema, name, definition));
        }
    }

    /**
     * 生成创建视图 SQL（含结尾分号）
     *
     * @param catalog    catalog
     * @param schema     模式
     * @param name       视图名
     * @param definition SELECT 定义
     * @return SQL
     */
    public static String createView(String catalog, String schema, String name, String definition) {
        return TrinoDdlUtil.stripSemicolon(TrinoDdlUtil.createViewSql(catalog, schema, name, definition)) + ";";
    }

    /**
     * 生成创建视图 SQL（兼容 catalog 或 catalog/schema 写法）
     *
     * @param database   catalog 或 catalog/schema
     * @param name       视图名
     * @param definition SELECT 定义
     * @return SQL
     */
    public static String createView(String database, String name, String definition) {
        String catalog = StringUtil.blankToDefault(ShellTrinoHelper.catalogOf(database), database);
        String schema = ShellTrinoHelper.schemaOf(database);
        return createView(catalog, schema, name, definition);
    }

    /**
     * 生成创建视图预览 SQL，必要信息为空时使用默认值
     *
     * @param catalog    catalog
     * @param schema     模式
     * @param name       视图名
     * @param definition SELECT 定义
     * @return SQL
     */
    public static String createViewPreview(String catalog, String schema, String name, String definition) {
        String viewName = StringUtil.blankToDefault(name, "Unnamed_View");
        String viewDefinition = StringUtil.blankToDefault(TrinoDdlUtil.stripSemicolon(definition), "SELECT 1");
        return createView(catalog, schema, viewName, viewDefinition);
    }

    /**
     * 生成创建视图预览 SQL（兼容旧签名）
     *
     * @param database   catalog 或 catalog/schema
     * @param name       视图名
     * @param definition SELECT 定义
     * @return SQL
     */
    public static String createViewPreview(String database, String name, String definition) {
        String catalog = StringUtil.blankToDefault(ShellTrinoHelper.catalogOf(database), database);
        String schema = ShellTrinoHelper.schemaOf(database);
        return createViewPreview(catalog, schema, name, definition);
    }

    /**
     * 生成创建视图 SQL
     *
     * @param view 视图对象
     * @return SQL
     */
    public static String createView(TrinoView view) {
        return createView(view.getDbName(), view.getSchema(), view.getName(), view.getDefinition());
    }
}
