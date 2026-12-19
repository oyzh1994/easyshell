package cn.oyzh.easyshell.query.jdbc;

import cn.oyzh.common.thread.ThreadUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.query.ShellDBSqlQueryTokenAnalyzer;
import cn.oyzh.fx.db.query.DBSqlQueryPromptCategory;
import cn.oyzh.fx.db.util.DBUtil;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * 通用 JDBC 查询提示分析器。
 * <p>
 * 标准 SQL 关键字之外，从补全索引读取当前连接、当前作用域下的模式（库）、表、视图、函数与过程。
 *
 * @author oyzh
 * @since 2026-12-15
 */
public class ShellJdbcQueryTokenAnalyzer extends ShellDBSqlQueryTokenAnalyzer<ShellJdbcQueryPromptItem, ShellJdbcQueryToken> {

    @Override
    protected ShellJdbcQueryToken createToken() {
        return new ShellJdbcQueryToken();
    }

    @Override
    protected ShellJdbcQueryPromptItem createPromptItem() {
        return new ShellJdbcQueryPromptItem();
    }

    @Override
    public List<ShellJdbcQueryPromptItem> initPrompts(ShellJdbcQueryToken token, float minCorr) {
        if (token == null) {
            return Collections.emptyList();
        }
        String text = token.getContent() == null ? "" : token.getContent();
        List<ShellJdbcQueryPromptItem> items = new CopyOnWriteArrayList<>();
        List<Runnable> tasks = new ArrayList<>();
        if (token.isPossibilityKeyword()) {
            tasks.add(() -> DBUtil.SQL_KEYWORDS.forEach(keyword ->
                    this.addPrompt(items, token, text, minCorr, TYPE_KEYWORD, keyword,
                            null, null, DBSqlQueryPromptCategory.KEYWORD)));
        }
        if (token.isPossibilityDatabase()) {
            tasks.add(() -> ShellJdbcQueryUtil.getSchemas(this.connectId()).forEach(schema ->
                    this.addPrompt(items, token, text, minCorr, TYPE_DATABASE, schema.getName(),
                            null, null, DBSqlQueryPromptCategory.DATABASE)));
        }
        if (token.isPossibilityTable()) {
            tasks.add(() -> ShellJdbcQueryUtil.getTables(this.connectId(), this.scope()).forEach(table -> {
                String qualifier = this.qualifier(table.getSchema(), table.getDbName());
                this.addPrompt(items, token, text, minCorr, TYPE_TABLE, table.getName(),
                        qualifier, qualifier, DBSqlQueryPromptCategory.TABLE);
            }));
        }
        if (token.isPossibilityView()) {
            tasks.add(() -> ShellJdbcQueryUtil.getViews(this.connectId(), this.scope()).forEach(view -> {
                String qualifier = this.qualifier(view.getSchema(), view.getDbName());
                this.addPrompt(items, token, text, minCorr, TYPE_VIEW, view.getName(),
                        qualifier, qualifier, DBSqlQueryPromptCategory.VIEW);
            }));
        }
        if (token.isPossibilityFunction()) {
            tasks.add(() -> ShellJdbcQueryUtil.getFunctions(this.connectId(), this.scope()).forEach(function -> {
                String qualifier = this.qualifier(function.getSchema(), function.getDbName());
                this.addPrompt(items, token, text, minCorr, TYPE_FUNCTION, function.getName(),
                        qualifier, qualifier, DBSqlQueryPromptCategory.FUNCTION);
            }));
        }
        if (token.isPossibilityProcedure()) {
            tasks.add(() -> ShellJdbcQueryUtil.getProcedures(this.connectId(), this.scope()).forEach(procedure -> {
                String qualifier = this.qualifier(procedure.getSchema(), procedure.getDbName());
                this.addPrompt(items, token, text, minCorr, TYPE_PROCEDURE, procedure.getName(),
                        qualifier, qualifier, DBSqlQueryPromptCategory.PROCEDURE);
            }));
        }
        ThreadUtil.submit(tasks);
        return this.sortPrompts(items);
    }

    /**
     * 解析对象的限定符
     * <p>
     * 驱动提供模式层级时按模式限定，否则按库限定。
     *
     * @param schema   模式名称
     * @param database 库名称
     * @return 限定符
     */
    private String qualifier(String schema, String database) {
        return StringUtil.isNotBlank(schema) ? schema : database;
    }
}
