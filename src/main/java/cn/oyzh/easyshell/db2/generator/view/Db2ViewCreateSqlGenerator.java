package cn.oyzh.easyshell.db2.generator.view;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db2.ShellDb2Helper;
import cn.oyzh.easyshell.db2.object.Db2View;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.generator.DBSqlGenerator;
import cn.oyzh.fx.db.param.DBViewCreateParam;
import cn.oyzh.fx.db.util.DBUtil;

import java.util.List;

/**
 * Db2创建视图SQL生成器
 *
 * @author oyzh
 * @since 2026-09-02
 */
public class Db2ViewCreateSqlGenerator extends DBSqlGenerator {
    public Db2ViewCreateSqlGenerator( ) {
        super(DBDialect.DB2);
    }


    /**
     * 生成SQL片段
     *
     * @param param 创建视图参数
     */
    private void _generate(DBViewCreateParam<?> param) {
        Db2View view = param.view();
        String schema = param.getSchema();
        String viewName = param.getViewName();
        String viewFullName = DBUtil.wrap(schema, viewName, this.getDialect());

        this.sqlBuilder.append("CREATE VIEW ");
        this.sqlBuilder.append(viewFullName);
        this.sqlBuilder.append(" AS \n")
                .append(ShellDb2Helper.stripViewReadOnlyClause(view.getDefinition()));
        // DB2 LUW 没有 WITH READ ONLY、BEQUEATH 视图子句。只读状态由 DB2 根据
        // 查询定义推导，不能作为可写属性持久化。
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
        this._generate(param);
        return this.buildSql();
    }

    /**
     * 生成单条SQL
     *
     * @param param 创建视图参数
     * @return SQL语句
     */
    public String generateSingle(DBViewCreateParam<?> param) {
        this._generate(param);
        return this.buildSqlSingle();
    }

    /**
     * 生成SQL列表
     *
     * @param param 创建视图参数
     * @return SQL列表
     */
    public static List<String> generateSql(DBViewCreateParam<?> param) {
        return new Db2ViewCreateSqlGenerator().generate(param);
    }

    /**
     * 生成单条SQL
     *
     * @param param 创建视图参数
     * @return SQL语句
     */
    public static String generateSqlSingle(DBViewCreateParam<?> param) {
        return new Db2ViewCreateSqlGenerator().generateSingle(param);
    }
}
