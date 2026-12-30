package cn.oyzh.easyshell.hsqldb.generator.view;

import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.hsqldb.generator.HsqldbGeneratorUtil;
import cn.oyzh.easyshell.hsqldb.object.HsqldbView;
import cn.oyzh.fx.db.generator.DBViewCreateSqlGenerator;
import cn.oyzh.fx.db.param.DBViewCreateParam;

import java.util.List;

/**
 * Hsqldb创建视图SQL生成器
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class HsqldbViewCreateSqlGenerator extends DBViewCreateSqlGenerator {
    public HsqldbViewCreateSqlGenerator( ) {
        super(DBDialect.HSQLDB);
    }

    @Override
    protected void generateInner(DBViewCreateParam<?> param) {
        this.sqlBuilder.append(createView(
                StringUtil.blankToDefault(param.getView().getSchema(), param.getView().getDbName()),
                param.getViewName(), param.getView().getDefinition()));
    }

    /**
     * 创建视图SQL
     *
     * @param name       视图名称
     * @param definition 视图定义
     * @return SQL语句
     */
    public static String createView(String name, String definition) {
        return createView(null, name, definition);
    }

    /**
     * 在指定模式中创建视图。
     *
     * @param schema     模式名称
     * @param name       视图名称
     * @param definition 视图定义
     * @return SQL 语句
     */
    public static String createView(String schema, String name, String definition) {
        HsqldbGeneratorUtil.requireName(name);
        if (StringUtil.isBlank(definition)) {
            throw new IllegalArgumentException("Hsqldb view definition is empty");
        }
        return createViewSql(schema, name, definition);
    }

    /**
     * 创建视图预览SQL，必要信息为空时使用默认值。
     *
     * @param name       视图名称
     * @param definition 视图定义
     * @return SQL语句
     */
    // 旧实现：两参数预览丢弃模式且只兜底空定义，新增带 schema 与 param 入口，原文注释保留待清理
//    public static String createViewPreview(String name, String definition) {
//        String viewName = StringUtil.blankToDefault(name, "Unnamed_View");
//        String viewDefinition = StringUtil.blankToDefault(definition, "SELECT 1");
//        viewDefinition = StringUtil.blankToDefault(
//                HsqldbGeneratorUtil.stripSemicolon(viewDefinition), "SELECT 1");
//        return createViewSql(null, viewName, viewDefinition);
//    }

    /**
     * 创建视图预览SQL（兼容旧调用，不带模式）。
     *
     * @param name       视图名称
     * @param definition 视图定义
     * @return SQL语句
     */
    public static String createViewPreview(String name, String definition) {
        return createViewPreview(null, name, definition);
    }

    /**
     * 创建视图预览SQL，保留视图所属模式。
     *
     * @param schema     模式名称
     * @param name       视图名称
     * @param definition 视图定义
     * @return SQL语句
     */
    public static String createViewPreview(String schema, String name, String definition) {
        String viewName = StringUtil.blankToDefault(name, "Unnamed_View");
        String viewDefinition = StringUtil.blankToDefault(definition, "SELECT 1");
        viewDefinition = StringUtil.blankToDefault(
                HsqldbGeneratorUtil.stripSemicolon(viewDefinition), "SELECT 1");
        return createViewSql(schema, viewName, viewDefinition);
    }

    /**
     * 从创建参数生成预览SQL，名称和定义为空时使用占位值，避免预览打断设计页。
     *
     * @param param 创建视图参数
     * @return SQL语句
     */
    public static String createViewPreview(DBViewCreateParam<?> param) {
        String schema = StringUtil.blankToDefault(
                param.getView().getSchema(), param.getView().getDbName());
        return createViewPreview(schema, param.getViewName(), param.getView().getDefinition());
    }

    /**
     * 创建视图SQL
     *
     * @param schema 参数
     * @param name 名称
     * @param definition 参数
     * @return 结果字符串
     */
    private static String createViewSql(String schema, String name, String definition) {
        return "CREATE VIEW " + HsqldbGeneratorUtil.qualified(schema, name) + " AS\n"
                + HsqldbGeneratorUtil.stripSemicolon(definition) + ";";
    }

    /**
     * 创建视图SQL
     *
     * @param view 视图对象
     * @return SQL语句
     */
    public static String createView(HsqldbView view) {
        return createView(StringUtil.blankToDefault(view.getSchema(), view.getDbName()),
                view.getName(), view.getDefinition());
    }

    /**
     * 获取视图定义
     *
     * @param createSql 创建视图SQL
     * @return 视图定义
     */
    public static String viewDefinition(String createSql) {
        if (StringUtil.isBlank(createSql)) {
            return null;
        }
        String sql = HsqldbGeneratorUtil.stripSemicolon(createSql);
        int index = HsqldbGeneratorUtil.keywordIndex(sql, "AS", 0);
        return index < 0 ? sql : sql.substring(index + 2).trim();
    }
}
