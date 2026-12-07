package cn.oyzh.easyshell.h2.generator.view;

import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.h2.generator.H2GeneratorUtil;
import cn.oyzh.easyshell.h2.object.H2View;
import cn.oyzh.fx.db.DBSqlGenerator;

import cn.oyzh.fx.db.param.DBViewAlertParam;
import java.util.List;

/**
 * H2修改视图SQL生成器
 *
 * <p>H2 使用 DROP + CREATE 表达视图修改，保持与其它数据库生成器一致的分层。</p>
 *
 * @author oyzh
 * @since 2026-11-29
 */
public class H2ViewAlertSqlGenerator extends DBSqlGenerator {
    public H2ViewAlertSqlGenerator( ) {
        super(DBDialect.H2);
    }


    /**
     * 生成SQL片段
     *
     * @param param 修改视图参数
     */
    private void _generate(DBViewAlertParam<?> param) {
        // 修改视图按原名称卸载，再按新名称重建
        String originalName = StringUtil.blankToDefault(
                param.getView().originalName(), param.getView().getName());
        this.sqlBuilder.append("DROP VIEW IF EXISTS ")
                .append(H2GeneratorUtil.qualified(
                        StringUtil.blankToDefault(param.getView().getSchema(), param.getView().getDbName()), originalName))
                .append(";");
        this.sqlList.add(H2ViewCreateSqlGenerator.createView((H2View) param.getView()));
    }

    /**
     * 生成SQL列表
     *
     * @param param 修改视图参数
     * @return SQL列表
     */
    public List<String> generate(DBViewAlertParam<?> param) {
        this._generate(param);
        return this.buildSql();
    }

    /**
     * 生成单条SQL
     *
     * @param param 修改视图参数
     * @return SQL语句
     */
    public String generateSingle(DBViewAlertParam<?> param) {
        this._generate(param);
        return this.buildSqlSingle();
    }

    /**
     * 生成SQL列表
     *
     * @param param 修改视图参数
     * @return SQL列表
     */
    public static List<String> generateSql(DBViewAlertParam<?> param) {
        return new H2ViewAlertSqlGenerator().generate(param);
    }

    /**
     * 生成单条SQL
     *
     * @param param 修改视图参数
     * @return SQL语句
     */
    public static String generateSqlSingle(DBViewAlertParam<?> param) {
        return new H2ViewAlertSqlGenerator().generateSingle(param);
    }
}
