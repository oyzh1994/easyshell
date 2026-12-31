package cn.oyzh.easyshell.derby.generator.view;

import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.derby.generator.DerbyGeneratorUtil;
import cn.oyzh.easyshell.derby.object.DerbyView;
import cn.oyzh.fx.db.generator.DBViewAlertSqlGenerator;

import cn.oyzh.fx.db.param.DBViewAlertParam;
import java.util.List;

/**
 * Derby修改视图SQL生成器
 *
 * <p>Derby 使用 DROP + CREATE 表达视图修改，保持与其它数据库生成器一致的分层。</p>
 *
 * @author oyzh
 * @since 2026-11-29
 */
public class DerbyViewAlertSqlGenerator extends DBViewAlertSqlGenerator {
    public DerbyViewAlertSqlGenerator( ) {
        super(DBDialect.DERBY);
    }

    @Override
    protected void generateInner(DBViewAlertParam<?> param) {
        // 修改视图按原名称卸载，再按新名称重建
        String originalName = StringUtil.blankToDefault(
                param.getView().originalName(), param.getView().getName());
        this.sqlBuilder.append("DROP VIEW ")
                .append(DerbyGeneratorUtil.qualified(
                        StringUtil.blankToDefault(param.getView().getSchema(), param.getView().getDbName()), originalName))
                .append(";");
        this.sqlList.add(DerbyViewCreateSqlGenerator.createView((DerbyView) param.getView()));
    }

    /**
     * 从修改参数生成预览SQL。
     * <p>预览允许定义暂为空：创建段走占位定义，不打断设计页；实际保存仍走严格校验入口。</p>
     *
     * @param param 修改视图参数
     * @return SQL语句
     */
    public static String alertViewPreview(DBViewAlertParam<?> param) {
        String schema = StringUtil.blankToDefault(
                param.getView().getSchema(), param.getView().getDbName());
        String originalName = StringUtil.blankToDefault(
                param.getView().originalName(), param.getView().getName());
        return "DROP VIEW " + DerbyGeneratorUtil.qualified(schema, originalName) + ";\n"
                + DerbyViewCreateSqlGenerator.createViewPreview(
                        schema, param.getView().getName(), param.getView().getDefinition());
    }
}
