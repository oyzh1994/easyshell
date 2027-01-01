package cn.oyzh.easyshell.phoenix.generator.view;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.phoenix.PhoenixSqlUtil;
import cn.oyzh.easyshell.phoenix.generator.PhoenixDdlUtil;
import cn.oyzh.easyshell.phoenix.object.PhoenixView;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.generator.DBViewCreateSqlGenerator;
import cn.oyzh.fx.db.param.DBViewCreateParam;

/**
 * Phoenix 创建视图 SQL 生成器。
 * <p>
 * Phoenix 5.x 仅支持 {@code CREATE VIEW name AS SELECT * FROM ... [WHERE ...]}，
 * 不支持 OR REPLACE VIEW；视图定义为 SELECT 查询，创建语句为
 * {@code CREATE VIEW "schema"."name" AS <select>}。
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class PhoenixViewCreateSqlGenerator extends DBViewCreateSqlGenerator {

    /**
     * 构造 PhoenixViewCreateSqlGenerator 实例
     */
    public PhoenixViewCreateSqlGenerator() {
        super(DBDialect.PHOENIX);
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
        return createView(schema, name, definition, schema);
    }

    /**
     * 生成创建视图 SQL
     *
     * @param schema           视图所属模式
     * @param name             视图名称
     * @param definition       视图定义
     * @param definitionSchema 视图定义中未限定表引用的解析模式（基表位于默认模式时为默认模式）
     * @return SQL
     */
    public static String createView(String schema, String name, String definition, String definitionSchema) {
        PhoenixDdlUtil.requireName(name);
        if (StringUtil.isBlank(definition)) {
            throw new IllegalArgumentException("Phoenix view definition is empty");
        }
        String normalized = PhoenixSqlUtil.qualifyRelations(PhoenixDdlUtil.stripSemicolon(definition), definitionSchema);
        return "CREATE VIEW " + PhoenixDdlUtil.qualified(schema, name) + " AS\n"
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
        return createViewPreview(schema, name, definition, schema);
    }

    /**
     * 生成创建视图预览 SQL，必要信息为空时使用默认值
     *
     * @param schema           视图所属模式
     * @param name             视图名称
     * @param definition       视图定义
     * @param definitionSchema 视图定义中未限定表引用的解析模式
     * @return SQL
     */
    public static String createViewPreview(String schema, String name, String definition, String definitionSchema) {
        String viewName = StringUtil.blankToDefault(name, "Unnamed_View");
        String viewDefinition = StringUtil.blankToDefault(PhoenixDdlUtil.stripSemicolon(definition), "SELECT * FROM \"t\"");
        return createView(schema, viewName, viewDefinition, definitionSchema);
    }

    /**
     * 生成创建视图 SQL
     *
     * @param view 视图对象
     * @return SQL
     */
    public static String createView(PhoenixView view) {
        return createView(view.getSchema(), view.getName(), view.getDefinition());
    }
}
