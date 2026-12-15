package cn.oyzh.easyshell.sqlite.generator.view;

import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.easyshell.sqlite.generator.SQLiteGeneratorUtil;
import cn.oyzh.easyshell.sqlite.object.SQLiteView;
import cn.oyzh.fx.db.generator.DBSqlGenerator;
import cn.oyzh.fx.db.param.DBViewAlertParam;

import java.util.List;

/**
 * SQLite修改视图SQL生成器
 *
 * <p>SQLite 使用 DROP + CREATE 表达视图修改，保持与其它数据库生成器一致的分层。</p>
 *
 * @author oyzh
 * @since 2026-11-03
 */
public class SQLiteViewAlertSqlGenerator extends DBSqlGenerator {
    public SQLiteViewAlertSqlGenerator( ) {
        super(DBDialect.SQLITE);
    }


    /**
     * 生成SQL片段
     *
     * @param param 修改视图参数
     */
    private void _generate(DBViewAlertParam<?> param) {
        this.sqlBuilder.append("DROP VIEW IF EXISTS ")
                .append(SQLiteGeneratorUtil.quote(param.getView().getName()))
                .append(";");
        this.sqlList.add(SQLiteViewCreateSqlGenerator.createView((SQLiteView) param.getView()));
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
        return new SQLiteViewAlertSqlGenerator().generate(param);
    }

    /**
     * 生成单条SQL
     *
     * @param param 修改视图参数
     * @return SQL语句
     */
    public static String generateSqlSingle(DBViewAlertParam<?> param) {
        return new SQLiteViewAlertSqlGenerator().generateSingle(param);
    }
}
