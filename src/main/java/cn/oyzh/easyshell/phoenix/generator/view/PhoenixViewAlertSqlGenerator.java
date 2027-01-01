package cn.oyzh.easyshell.phoenix.generator.view;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.phoenix.generator.PhoenixDdlUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.generator.DBViewAlertSqlGenerator;
import cn.oyzh.fx.db.param.DBViewAlertParam;

/**
 * Phoenix 修改视图 SQL 生成器。
 * <p>
 * Phoenix 不支持 OR REPLACE VIEW 与 ALTER VIEW 修改现有列集合，修改视图采用
 * {@code DROP VIEW} 后 {@code CREATE VIEW} 的替换脚本。
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class PhoenixViewAlertSqlGenerator extends DBViewAlertSqlGenerator {

    /**
     * 构造 PhoenixViewAlertSqlGenerator 实例
     */
    public PhoenixViewAlertSqlGenerator() {
        super(DBDialect.PHOENIX);
    }

    @Override
    protected void generateInner(DBViewAlertParam<?> param) {
        String name = param.getView() == null ? null : param.getView().getName();
        String schema = param.getView() == null ? param.getSchema() : param.getView().getSchema();
        String definition = param.getView() == null ? null : param.getView().getDefinition();
        String originalName = param.getView() == null ? name : param.getView().originalName();
        String originalSchema = param.getView() == null ? schema : param.getView().originalSchema();
        if (StringUtil.isBlank(originalName)) {
            originalName = name;
        }
        if (StringUtil.isBlank(originalSchema)) {
            originalSchema = schema;
        }
        if (StringUtil.isBlank(name) || StringUtil.isBlank(definition)) {
            this.sqlBuilder.append(PhoenixViewCreateSqlGenerator.createViewPreview(schema, name, definition));
            return;
        }
        if (StringUtil.isBlank(originalName)) {
            originalName = name;
            originalSchema = schema;
        }
        String drop = "DROP VIEW " + PhoenixDdlUtil.qualified(originalSchema, originalName) + ";";
        String create = PhoenixViewCreateSqlGenerator.createView(schema, name, definition);
        this.sqlBuilder.append(drop).append('\n').append(create);
    }
}
