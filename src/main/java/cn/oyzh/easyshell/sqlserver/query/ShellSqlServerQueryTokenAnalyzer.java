package cn.oyzh.easyshell.sqlserver.query;

import cn.oyzh.common.thread.ThreadUtil;
import cn.oyzh.fx.db.util.DBUtil;
import cn.oyzh.fx.db.query.DBSqlQueryPromptCategory;
import cn.oyzh.easyshell.query.ShellDBSqlQueryTokenAnalyzer;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * SqlServer查询token解析器
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class ShellSqlServerQueryTokenAnalyzer extends ShellDBSqlQueryTokenAnalyzer<ShellSqlServerQueryPromptItem, ShellSqlServerQueryToken> {

    @Override
    protected ShellSqlServerQueryToken createToken() {
        return new ShellSqlServerQueryToken();
    }

    @Override
    protected ShellSqlServerQueryPromptItem createPromptItem() {
        return new ShellSqlServerQueryPromptItem();
    }

    @Override
    public List<ShellSqlServerQueryPromptItem> initPrompts(ShellSqlServerQueryToken token, float minCorr) {
        if (token == null) {
            return Collections.emptyList();
        }
        String text = token.getContent() == null ? "" : token.getContent();
        List<ShellSqlServerQueryPromptItem> items = new CopyOnWriteArrayList<>();
        List<Runnable> tasks = new ArrayList<>();
        if (token.isPossibilityKeyword()) {
            tasks.add(() -> DBUtil.SQL_KEYWORDS.forEach(keyword ->
                    this.addPrompt(items, token, text, minCorr, TYPE_KEYWORD, keyword,
                            null, null, DBSqlQueryPromptCategory.KEYWORD)));
        }
        if (token.isPossibilityDatabase()) {
            tasks.add(() -> ShellSqlServerQueryUtil.getSchemas(this.connectId()).forEach(schema ->
                    this.addPrompt(items, token, text, minCorr, TYPE_DATABASE, schema.getName(),
                            null, null, DBSqlQueryPromptCategory.DATABASE)));
        }
        if (token.isPossibilityTable()) {
            tasks.add(() -> ShellSqlServerQueryUtil.getTables(this.connectId(), this.scope()).forEach(table ->
                    this.addPrompt(items, token, text, minCorr, TYPE_TABLE, table.getName(),
                            table.getSchema(), table.getSchema(), DBSqlQueryPromptCategory.TABLE)));
        }
        if (token.isPossibilityView()) {
            tasks.add(() -> ShellSqlServerQueryUtil.getViews(this.connectId(), this.scope()).forEach(view ->
                    this.addPrompt(items, token, text, minCorr, TYPE_VIEW, view.getName(),
                            view.getSchema(), view.getSchema(), DBSqlQueryPromptCategory.VIEW)));
        }
        if (token.isPossibilityFunction()) {
            tasks.add(() -> ShellSqlServerQueryUtil.getFunctions(this.connectId(), this.scope()).forEach(function ->
                    this.addPrompt(items, token, text, minCorr, TYPE_FUNCTION, function.getName(),
                            function.getSchema(), function.getSchema(), DBSqlQueryPromptCategory.FUNCTION)));
        }
        if (token.isPossibilityProcedure()) {
            tasks.add(() -> ShellSqlServerQueryUtil.getProcedures(this.connectId(), this.scope()).forEach(procedure ->
                    this.addPrompt(items, token, text, minCorr, TYPE_PROCEDURE, procedure.getName(),
                            procedure.getSchema(), procedure.getSchema(), DBSqlQueryPromptCategory.PROCEDURE)));
        }
        if (token.isPossibilitySequence()) {
            tasks.add(() -> ShellSqlServerQueryUtil.getSequences(this.connectId(), this.scope()).forEach(sequence ->
                    this.addPrompt(items, token, text, minCorr, TYPE_SEQUENCE, sequence.getName(),
                            sequence.getSchema(), sequence.getSchema(), DBSqlQueryPromptCategory.SEQUENCE)));
        }
        ThreadUtil.submit(tasks);
        return this.sortPrompts(items);
    }
}
