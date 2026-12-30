package cn.oyzh.easyshell.iris.generator.view;

import cn.oyzh.easyshell.iris.ShellIrisHelper;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.generator.DBViewCreateSqlGenerator;
import cn.oyzh.fx.db.param.DBViewCreateParam;

/**
 * InterSystems IRIS视图创建SQL生成器
 *
 * @author oyzh
 * @since 2026-12-30
 */
public class IrisViewCreateSqlGenerator extends DBViewCreateSqlGenerator {

    public IrisViewCreateSqlGenerator() {
        super(DBDialect.IRIS);
    }

    @Override
    protected void generateInner(DBViewCreateParam<?> param) {
        String schema = param.getSchema();
        this.sqlBuilder.append("CREATE VIEW ").append(ShellIrisHelper.qualify(schema, param.getViewName()))
                .append(" AS\n").append(ShellIrisHelper.cleanViewDefinition(param.getView().getDefinition()));
    }
}
