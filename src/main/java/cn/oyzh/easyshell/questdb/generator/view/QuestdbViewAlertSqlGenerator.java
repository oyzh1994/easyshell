package cn.oyzh.easyshell.questdb.generator.view;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.questdb.generator.QuestdbDdlUtil;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.generator.DBViewAlertSqlGenerator;
import cn.oyzh.fx.db.param.DBViewAlertParam;

/**
 * QuestDB 修改视图 SQL 生成器。
 * <p>
 * QuestDB 支持 {@code CREATE OR REPLACE VIEW}，修改定义直接替换，不会出现视图短暂缺失。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class QuestdbViewAlertSqlGenerator extends DBViewAlertSqlGenerator {

    /**
     * 构造 QuestdbViewAlertSqlGenerator 实例
     */
    public QuestdbViewAlertSqlGenerator() {
        super(DBDialect.QUESTDB);
    }

    @Override
    protected void generateInner(DBViewAlertParam<?> param) {
        String name = param.getView() == null ? null : param.getView().getName();
        String definition = param.getView() == null ? null : param.getView().getDefinition();
        if (StringUtil.isBlank(name) || StringUtil.isBlank(definition)) {
            this.sqlBuilder.append(QuestdbViewCreateSqlGenerator.createViewPreview(name, definition));
        } else {
            this.sqlBuilder.append(QuestdbDdlUtil.replaceViewSql(name, definition)).append(';');
        }
    }
}
