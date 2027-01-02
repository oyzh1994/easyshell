package cn.oyzh.easyshell.trino.generator.view;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.trino.ShellTrinoHelper;
import cn.oyzh.easyshell.trino.generator.TrinoDdlUtil;
import cn.oyzh.easyshell.trino.object.TrinoView;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.generator.DBViewAlertSqlGenerator;
import cn.oyzh.fx.db.param.DBViewAlertParam;

/**
 * Trino 修改视图 SQL 生成器。
 * <p>
 * Trino 支持 {@code CREATE OR REPLACE VIEW} 直接替换视图定义，改名使用 {@code ALTER VIEW RENAME TO}。
 *
 * @author oyzh
 * @since 2027-01-02
 */
public class TrinoViewAlertSqlGenerator extends DBViewAlertSqlGenerator {

    /**
     * 构造 TrinoViewAlertSqlGenerator 实例
     */
    public TrinoViewAlertSqlGenerator() {
        super(DBDialect.TRINO);
    }

    @Override
    protected void generateInner(DBViewAlertParam<?> param) {
        TrinoView view = param.getView() instanceof TrinoView trinoView ? trinoView : null;
        String name = view == null ? param.getViewName() : view.getName();
        name = StringUtil.blankToDefault(name, param.getViewName());
        String definition = view == null ? null : view.getDefinition();
        String inputDb = StringUtil.blankToDefault(param.getDbName(), view == null ? null : view.getDbName());
        String catalog = StringUtil.blankToDefault(ShellTrinoHelper.catalogOf(inputDb), inputDb);
        String schema = StringUtil.blankToDefault(param.getSchema(),
                StringUtil.blankToDefault(view == null ? null : view.getSchema(), ShellTrinoHelper.schemaOf(inputDb)));
        if (StringUtil.isBlank(name) || StringUtil.isBlank(definition)) {
            String viewName = StringUtil.blankToDefault(name, "Unnamed_View");
            String viewDefinition = StringUtil.blankToDefault(TrinoDdlUtil.stripSemicolon(definition), "SELECT 1");
            this.sqlBuilder.append(TrinoDdlUtil.stripSemicolon(
                    TrinoDdlUtil.replaceViewSql(catalog, schema, viewName, viewDefinition))).append(';');
            return;
        }
        StringBuilder sql = new StringBuilder(TrinoDdlUtil.stripSemicolon(
                TrinoDdlUtil.replaceViewSql(catalog, schema, name, definition))).append(';');
        String originalName = view == null ? name : StringUtil.blankToDefault(view.originalName(), name);
        if (!StringUtil.equals(originalName, name)) {
            sql.append("\nALTER VIEW ").append(ShellTrinoHelper.qualify(catalog, schema, originalName))
                    .append(" RENAME TO ").append(ShellTrinoHelper.qualify(catalog, schema, name)).append(';');
        }
        this.sqlBuilder.append(sql);
    }
}
