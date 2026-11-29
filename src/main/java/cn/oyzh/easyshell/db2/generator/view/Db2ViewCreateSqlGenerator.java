package cn.oyzh.easyshell.db2.generator.view;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db2.ShellDb2Helper;
import cn.oyzh.easyshell.db2.view.Db2CreateViewParam;
import cn.oyzh.easyshell.db2.view.Db2View;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.DBSqlGenerator;
import cn.oyzh.fx.db.util.DBUtil;

import java.util.List;

/**
 * Db2创建视图SQL生成器
 *
 * @author oyzh
 * @since 2026-09-02
 */
public class Db2ViewCreateSqlGenerator extends DBSqlGenerator {

    /**
     * 生成SQL片段
     *
     * @param param 创建视图参数
     */
    private void _generate(Db2CreateViewParam param, boolean includeSecurityType) {
        Db2View view = param.getView();
        String schema = param.getSchema();
        String viewName = param.getViewName();
        String viewFullName = DBUtil.wrap(schema, viewName, DBDialect.DB2);

        this.sqlBuilder.append("CREATE VIEW ");
        this.sqlBuilder.append(viewFullName);
        if (includeSecurityType && StringUtil.isNotBlank(view.getSecurityType())) {
            this.sqlBuilder.append("\n")
                    .append("BEQUEATH ")
                    .append(view.getSecurityType());
        }
        this.sqlBuilder.append(" AS \n")
                .append(ShellDb2Helper.stripViewReadOnlyClause(view.getDefinition()));
        // DB2 LUW 没有 WITH READ ONLY 子句：视图是否只读由定义本身（是否可唯一确定行）决定，
        // 因此这里不再追加该子句。
        this.sqlBuilder.append(";");

        // 注释
        if (StringUtil.isNotBlank(view.getComment())) {
            StringBuilder builder = new StringBuilder();
            builder.append("COMMENT ON TABLE ")
                    .append(viewFullName)
                    .append(" IS ")
                    .append(DBUtil.wrapData(view.getComment(), DBDialect.DB2))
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
    public List<String> generate(Db2CreateViewParam param) {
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
    public List<String> generate(Db2CreateViewParam param, boolean includeSecurityType) {
        this._generate(param, includeSecurityType);
        return this.buildSql();
    }

    /**
     * 生成单条SQL
     *
     * @param param 创建视图参数
     * @return SQL语句
     */
    public String generateSingle(Db2CreateViewParam param) {
        this._generate(param, true);
        return this.buildSqlSingle();
    }

    /**
     * 生成SQL列表
     *
     * @param param 创建视图参数
     * @return SQL列表
     */
    public static List<String> generateSql(Db2CreateViewParam param) {
        return new Db2ViewCreateSqlGenerator().generate(param);
    }

    /**
     * 生成SQL列表
     *
     * @param param             创建视图参数
     * @param includeSecurityType 是否包含BEQUEATH子句
     * @return SQL列表
     */
    public static List<String> generateSql(Db2CreateViewParam param, boolean includeSecurityType) {
        return new Db2ViewCreateSqlGenerator().generate(param, includeSecurityType);
    }

    /**
     * 生成单条SQL
     *
     * @param param 创建视图参数
     * @return SQL语句
     */
    public static String generateSqlSingle(Db2CreateViewParam param) {
        return new Db2ViewCreateSqlGenerator().generateSingle(param);
    }
}
