package cn.oyzh.easyshell.questdb.generator.view;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.questdb.generator.QuestdbDdlUtil;
import cn.oyzh.easyshell.questdb.object.QuestdbView;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.generator.DBViewCreateSqlGenerator;
import cn.oyzh.fx.db.param.DBViewCreateParam;

/**
 * QuestDB 创建视图 SQL 生成器。
 * <p>
 * QuestDB 视图以保存的 SELECT 查询表达，语句为 {@code CREATE VIEW "name" AS (SELECT ...)}。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class QuestdbViewCreateSqlGenerator extends DBViewCreateSqlGenerator {

    /**
     * 构造 QuestdbViewCreateSqlGenerator 实例
     */
    public QuestdbViewCreateSqlGenerator() {
        super(DBDialect.QUESTDB);
    }

    @Override
    protected void generateInner(DBViewCreateParam<?> param) {
        String name = param.getViewName();
        String definition = param.getView() == null ? null : param.getView().getDefinition();
        if (StringUtil.isBlank(name) || StringUtil.isBlank(definition)) {
            this.sqlBuilder.append(createViewPreview(name, definition));
        } else {
            this.sqlBuilder.append(createView(name, definition));
        }
    }

    /**
     * 生成创建视图 SQL
     *
     * @param name       视图名称
     * @param definition 视图定义
     * @return SQL
     */
    public static String createView(String name, String definition) {
        QuestdbDdlUtil.requireName(name);
        if (StringUtil.isBlank(definition)) {
            throw new IllegalArgumentException("QuestDB view definition is empty");
        }
        return QuestdbDdlUtil.createViewSql(name, definition) + ";";
    }

    /**
     * 生成创建视图预览 SQL，必要信息为空时使用默认值
     *
     * @param name       视图名称
     * @param definition 视图定义
     * @return SQL
     */
    public static String createViewPreview(String name, String definition) {
        String viewName = StringUtil.blankToDefault(name, "Unnamed_View");
        String viewDefinition = StringUtil.blankToDefault(
                QuestdbDdlUtil.stripSemicolon(definition), "SELECT 1");
        return QuestdbDdlUtil.createViewSql(viewName, viewDefinition) + ";";
    }

    /**
     * 生成创建视图 SQL
     *
     * @param view 视图对象
     * @return SQL
     */
    public static String createView(QuestdbView view) {
        return createView(view.getName(), view.getDefinition());
    }
}
