package cn.oyzh.easyshell.oracle.generator.view;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.oracle.ShellOracleHelper;
import cn.oyzh.easyshell.oracle.object.OracleView;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.generator.DBSqlGenerator;
import cn.oyzh.fx.db.param.DBViewCreateParam;
import cn.oyzh.fx.db.util.DBUtil;

import java.util.List;

/**
 * Oracle创建视图SQL生成器
 *
 * @author oyzh
 * @since 2026-09-02
 */
public class OracleViewCreateSqlGenerator extends DBSqlGenerator {
    public OracleViewCreateSqlGenerator( ) {
        super(DBDialect.ORACLE);
    }


    /**
     * 生成SQL片段
     *
     * @param param 创建视图参数
     * @param includeSecurityType includeSecurity类型
     */
    private void _generate(DBViewCreateParam<?> param, boolean includeSecurityType) {
        OracleView view = (OracleView) param.getView();
        String schema = param.getSchema();
        String viewName = param.getViewName();
        String viewFullName = DBUtil.wrap(schema, viewName, this.getDialect());

        this.sqlBuilder.append("CREATE VIEW ");
        this.sqlBuilder.append(viewFullName);
        if (includeSecurityType && StringUtil.isNotBlank(view.getSecurityType())) {
            this.sqlBuilder.append("\n")
                    .append("BEQUEATH ")
                    .append(view.getSecurityType());
        }
        this.sqlBuilder.append(" AS \n")
                .append(ShellOracleHelper.stripViewReadOnlyClause(view.getDefinition()));
        if (!view.isUpdatable()) {
            this.sqlBuilder.append("\n")
                    .append("WITH READ ONLY");
        }
        this.sqlBuilder.append(";");

        // 注释
        if (StringUtil.isNotBlank(view.getComment())) {
            StringBuilder builder = new StringBuilder();
            builder.append("COMMENT ON TABLE ")
                    .append(viewFullName)
                    .append(" IS ")
                    .append(DBUtil.wrapData(view.getComment(), this.getDialect()))
                    .append(";");
            this.sqlList.add(builder.toString());
        }
    }

    /**
     * 生成SQL列表
     *
     * @param param 创建视图参数
     * @return SQL列表
     */
    public List<String> generate(DBViewCreateParam<?> param) {
        this._generate(param, true);
        return this.buildSql();
    }

    /**
     * 生成SQL列表
     *
     * @param param             创建视图参数
     * @param includeSecurityType 是否包含BEQUEATH子句
     * @return SQL列表
     */
    public List<String> generate(DBViewCreateParam<?> param, boolean includeSecurityType) {
        this._generate(param, includeSecurityType);
        return this.buildSql();
    }

    /**
     * 生成单条SQL
     *
     * @param param 创建视图参数
     * @return SQL语句
     */
    public String generateSingle(DBViewCreateParam<?> param) {
        this._generate(param, true);
        return this.buildSqlSingle();
    }

    /**
     * 生成SQL列表
     *
     * @param param 创建视图参数
     * @return SQL列表
     */
    public static List<String> generateSql(DBViewCreateParam<?> param) {
        return new OracleViewCreateSqlGenerator().generate(param);
    }

    /**
     * 生成SQL列表
     *
     * @param param             创建视图参数
     * @param includeSecurityType 是否包含BEQUEATH子句
     * @return SQL列表
     */
    public static List<String> generateSql(DBViewCreateParam<?> param, boolean includeSecurityType) {
        return new OracleViewCreateSqlGenerator().generate(param, includeSecurityType);
    }

    /**
     * 生成单条SQL
     *
     * @param param 创建视图参数
     * @return SQL语句
     */
    public static String generateSqlSingle(DBViewCreateParam<?> param) {
        return new OracleViewCreateSqlGenerator().generateSingle(param);
    }
}
