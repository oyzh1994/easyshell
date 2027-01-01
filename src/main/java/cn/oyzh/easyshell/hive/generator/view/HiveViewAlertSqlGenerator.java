package cn.oyzh.easyshell.hive.generator.view;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.hive.generator.HiveDdlUtil;
import cn.oyzh.easyshell.hive.object.HiveView;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.generator.DBViewAlertSqlGenerator;
import cn.oyzh.fx.db.param.DBViewAlertParam;

/**
 * Hive 修改视图 SQL 生成器。
 * <p>
 * Hive 支持 {@code CREATE OR REPLACE VIEW} 直接替换视图定义，改名使用 {@code ALTER VIEW RENAME TO}。
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class HiveViewAlertSqlGenerator extends DBViewAlertSqlGenerator {

    /**
     * 构造 HiveViewAlertSqlGenerator 实例
     */
    public HiveViewAlertSqlGenerator() {
        super(DBDialect.HIVE);
    }

    @Override
    protected void generateInner(DBViewAlertParam<?> param) {
        HiveView view = param.getView() instanceof HiveView hiveView ? hiveView : null;
        String name = view == null ? null : view.getName();
        String definition = view == null ? null : view.getDefinition();
        String database = view == null ? null : view.getDbName();
        if (StringUtil.isBlank(name) || StringUtil.isBlank(definition)) {
            String viewName = StringUtil.blankToDefault(name, "Unnamed_View");
            String viewDefinition = StringUtil.blankToDefault(HiveDdlUtil.stripSemicolon(definition), "SELECT 1");
            this.sqlBuilder.append(HiveDdlUtil.replaceViewSql(database, viewName, viewDefinition)).append(';');
            return;
        }
        StringBuilder sql = new StringBuilder(HiveDdlUtil.replaceViewSql(database, name, definition)).append(';');
        String originalName = StringUtil.blankToDefault(view.originalName(), name);
        if (!StringUtil.equals(originalName, name)) {
            sql.append("\nALTER VIEW ").append(HiveDdlUtil.qualify(database, originalName))
                    .append(" RENAME TO ").append(HiveDdlUtil.qualify(database, name)).append(';');
        }
        this.sqlBuilder.append(sql);
    }
}
