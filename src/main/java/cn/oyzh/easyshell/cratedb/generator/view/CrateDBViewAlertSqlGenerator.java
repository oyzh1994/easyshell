package cn.oyzh.easyshell.cratedb.generator.view;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.cratedb.generator.CrateDBDdlUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.generator.DBViewAlertSqlGenerator;
import cn.oyzh.fx.db.param.DBViewAlertParam;

/**
 * CrateDB 修改视图 SQL 生成器。
 * <p>
 * CrateDB 支持 {@code CREATE OR REPLACE VIEW}，修改视图直接按新定义替换。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class CrateDBViewAlertSqlGenerator extends DBViewAlertSqlGenerator {

    /**
     * 构造 CrateDBViewAlertSqlGenerator 实例
     */
    public CrateDBViewAlertSqlGenerator() {
        super(DBDialect.CRATEDB);
    }

    @Override
    protected void generateInner(DBViewAlertParam<?> param) {
        String name = param.getView() == null ? null : param.getView().getName();
        String schema = param.getView() == null ? param.getSchema() : param.getView().getSchema();
        String definition = param.getView() == null ? null : param.getView().getDefinition();
        if (StringUtil.isBlank(name) || StringUtil.isBlank(definition)) {
            this.sqlBuilder.append(CrateDBViewCreateSqlGenerator.createViewPreview(schema, name, definition));
        } else {
            String sql = CrateDBViewCreateSqlGenerator.createView(schema, name, definition);
            this.sqlBuilder.append(CrateDBDdlUtil.stripSemicolon(sql)).append(';');
        }
    }
}
