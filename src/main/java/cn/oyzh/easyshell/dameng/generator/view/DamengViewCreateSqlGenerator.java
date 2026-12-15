package cn.oyzh.easyshell.dameng.generator.view;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.dameng.object.DamengView;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.generator.DBSqlGenerator;
import cn.oyzh.fx.db.param.DBViewCreateParam;
import cn.oyzh.fx.db.util.DBUtil;

import java.util.List;

/**
 * 达梦创建视图SQL生成器
 *
 * @author oyzh
 * @since 2026-09-02
 */
public class DamengViewCreateSqlGenerator extends DBSqlGenerator {
    public DamengViewCreateSqlGenerator( ) {
        super(DBDialect.DAMENG);
    }


    /**
     * 生成SQL片段
     *
     * @param param 创建视图参数
     */
    private void _generate(DBViewCreateParam<?> param) {
        DamengView view = param.view();
        String schema = param.getSchema();
        String viewName = param.getViewName();
        String viewFullName = DBUtil.wrap(schema, viewName, this.getDialect());

        this.sqlBuilder.append("CREATE VIEW ");
        this.sqlBuilder.append(viewFullName)
                .append(" AS \n")
                .append(view.getDefinition());
        // 达梦不支持 Oracle 的 BEQUEATH 视图子句（实测 CURRENT_USER/DEFINER 均报语法错误），
        // 安全性下拉框的值对视图无效，直接忽略；函数/过程的 AUTHID 不受影响。
//        if (StringUtil.isNotBlank(view.getSecurityType())) {
//            this.sqlBuilder.append("\n")
//                    .append("BEQUEATH ")
//                    .append(view.getSecurityType());
//        }
        if (!view.isUpdatable()) {
            this.sqlBuilder.append("\n")
                    .append("WITH READ ONLY");
        }
        this.sqlBuilder.append(";");

        // 注释
        if (StringUtil.isNotBlank(view.getComment())) {
            StringBuilder builder = new StringBuilder();
            builder.append("COMMENT ON VIEW ")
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
        return new DamengViewCreateSqlGenerator().generate(param);
    }

    /**
     * 生成单条SQL
     *
     * @param param 创建视图参数
     * @return SQL语句
     */
    public static String generateSqlSingle(DBViewCreateParam<?> param) {
        return new DamengViewCreateSqlGenerator().generateSingle(param);
    }
}
