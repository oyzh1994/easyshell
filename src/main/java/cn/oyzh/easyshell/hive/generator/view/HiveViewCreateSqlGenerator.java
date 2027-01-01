package cn.oyzh.easyshell.hive.generator.view;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.hive.generator.HiveDdlUtil;
import cn.oyzh.easyshell.hive.object.HiveView;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.generator.DBViewCreateSqlGenerator;
import cn.oyzh.fx.db.param.DBViewCreateParam;

/**
 * Hive 创建视图 SQL 生成器。
 * <p>
 * Hive 视图以保存的 SELECT 查询表达，语句为 {@code CREATE VIEW `db`.`name` AS SELECT ...}。
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class HiveViewCreateSqlGenerator extends DBViewCreateSqlGenerator {

    /**
     * 构造 HiveViewCreateSqlGenerator 实例
     */
    public HiveViewCreateSqlGenerator() {
        super(DBDialect.HIVE);
    }

    @Override
    protected void generateInner(DBViewCreateParam<?> param) {
        String name = param.getViewName();
        HiveView view = param.getView() instanceof HiveView hiveView ? hiveView : null;
        String definition = view == null ? null : view.getDefinition();
        if (StringUtil.isBlank(name) || StringUtil.isBlank(definition)) {
            this.sqlBuilder.append(createViewPreview(view == null ? null : view.getDbName(), name, definition));
        } else {
            this.sqlBuilder.append(createView(view.getDbName(), name, definition));
        }
    }

    /**
     * 生成创建视图 SQL（含结尾分号）
     *
     * @param database   数据库
     * @param name       视图名
     * @param definition SELECT 定义
     * @return SQL
     */
    public static String createView(String database, String name, String definition) {
        return HiveDdlUtil.createViewSql(database, name, definition) + ";";
    }

    /**
     * 生成创建视图预览 SQL，必要信息为空时使用默认值
     *
     * @param database   数据库
     * @param name       视图名
     * @param definition SELECT 定义
     * @return SQL
     */
    public static String createViewPreview(String database, String name, String definition) {
        String viewName = StringUtil.blankToDefault(name, "Unnamed_View");
        String viewDefinition = StringUtil.blankToDefault(HiveDdlUtil.stripSemicolon(definition), "SELECT 1");
        return createView(database, viewName, viewDefinition);
    }

    /**
     * 生成创建视图 SQL
     *
     * @param view 视图对象
     * @return SQL
     */
    public static String createView(HiveView view) {
        return createView(view.getDbName(), view.getName(), view.getDefinition());
    }
}
