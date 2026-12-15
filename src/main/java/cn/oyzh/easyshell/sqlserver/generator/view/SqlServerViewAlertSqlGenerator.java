package cn.oyzh.easyshell.sqlserver.generator.view;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.sqlserver.ShellSqlServerHelper;
import cn.oyzh.easyshell.sqlserver.object.SqlServerView;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.generator.DBSqlGenerator;
import cn.oyzh.fx.db.param.DBViewAlertParam;
import cn.oyzh.fx.db.util.DBUtil;

import java.util.List;

/**
 * SqlServer修改视图SQL生成器
 *
 * @author oyzh
 * @since 2026-11-22
 */
public class SqlServerViewAlertSqlGenerator extends DBSqlGenerator {
    public SqlServerViewAlertSqlGenerator( ) {
        super(DBDialect.SQLSERVER);
    }


    /**
     * 生成SQL片段
     *
     * @param param 修改视图参数
     */
    private void _generate(DBViewAlertParam<?> param) {
        SqlServerView view = (SqlServerView) param.getView();
        String schema = param.getSchema();
        String viewName = param.getViewName();
        String viewFullName = DBUtil.wrap(schema, viewName, this.getDialect());

        this.sqlBuilder.append("CREATE OR ALTER VIEW ");
        this.sqlBuilder.append(viewFullName);
        this.sqlBuilder.append(" AS \n")
                .append(this.normalizeDefinition(view.getDefinition()));
        this.sqlBuilder.append(";");
        if (StringUtil.isNotBlank(view.getComment())) {
            this.sqlList.add(this.commentSql(schema, viewName, view.getComment()));
        }
    }

    /**
     * 获取commentSQL
     *
     * @param schema 参数
     * @param viewName 视图名称
     * @param comment 参数
     * @return 结果字符串
     */
    private String commentSql(String schema, String viewName, Object comment) {
        String fullName = DBUtil.wrap(schema, viewName, this.getDialect());
        String levels = ", @level0type=N'SCHEMA', @level0name=N"
                + DBUtil.wrapString(schema, this.getDialect())
                + ", @level1type=N'VIEW', @level1name=N"
                + DBUtil.wrapString(viewName, this.getDialect());
        return "IF EXISTS (SELECT 1 FROM SYS.EXTENDED_PROPERTIES"
                + " WHERE CLASS=1 AND MAJOR_ID=OBJECT_ID(N'"
                + fullName.replace("'", "''") + "') AND MINOR_ID=0"
                + " AND NAME=N'MS_Description')"
                + " EXEC sys.sp_updateextendedproperty @name=N'MS_Description', @value=N"
                + DBUtil.wrapString(String.valueOf(comment), this.getDialect())
                + levels
                + "; ELSE EXEC sys.sp_addextendedproperty @name=N'MS_Description', @value=N"
                + DBUtil.wrapString(String.valueOf(comment), this.getDialect())
                + levels + ";";
    }

    /**
     * 规范化视图定义，移除末尾分号，避免重复
     *
     * @param definition 视图定义
     * @return 视图定义
     */
    private String normalizeDefinition(String definition) {
        return ShellSqlServerHelper.normalizeViewDefinition(definition);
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
        return new SqlServerViewAlertSqlGenerator().generate(param);
    }

    /**
     * 生成单条SQL
     *
     * @param param 修改视图参数
     * @return SQL语句
     */
    public static String generateSqlSingle(DBViewAlertParam<?> param) {
        return new SqlServerViewAlertSqlGenerator().generateSingle(param);
    }
}
