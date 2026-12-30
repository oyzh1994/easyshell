package cn.oyzh.easyshell.iris.generator.view;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.iris.ShellIrisHelper;
import cn.oyzh.easyshell.iris.object.IrisView;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.generator.DBViewAlertSqlGenerator;
import cn.oyzh.fx.db.param.DBViewAlertParam;

/**
 * InterSystems IRIS视图修改SQL生成器
 *
 * @author oyzh
 * @since 2026-12-30
 */
public class IrisViewAlertSqlGenerator extends DBViewAlertSqlGenerator {

    public IrisViewAlertSqlGenerator() {
        super(DBDialect.IRIS);
    }

    @Override
    protected void generateInner(DBViewAlertParam<?> param) {
        IrisView view = (IrisView) param.getView();
        String viewName = StringUtil.blankToDefault(view.getName(), param.getViewName());
        String schema = StringUtil.isNotBlank(param.getSchema()) ? param.getSchema() : view.getSchema();
        String viewSql = ShellIrisHelper.qualify(schema, viewName);
        String createSql = "CREATE OR REPLACE VIEW " + viewSql + " AS\n" + ShellIrisHelper.cleanViewDefinition(view.getDefinition());
        if (view.isNameChanged() && StringUtil.isNotBlank(view.originalName())
                && !StringUtil.equalsIgnoreCase(view.originalName(), viewName)) {
            String oldFull = ShellIrisHelper.qualify(schema, view.originalName());
            this.sqlList.add(createSql);
            this.sqlList.add("DROP VIEW IF EXISTS " + oldFull);
            return;
        }
        this.sqlList.add(createSql);
    }
}
