package cn.oyzh.easyshell.query.cockroachdb;

import cn.oyzh.common.thread.ThreadUtil;
import cn.oyzh.fx.db.util.DBUtil;
import cn.oyzh.fx.db.query.DBSqlQueryPromptCategory;
import cn.oyzh.easyshell.query.ShellDBSqlQueryTokenAnalyzer;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * CockroachDB查询token解析器
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellCockroachDBQueryTokenAnalyzer extends ShellDBSqlQueryTokenAnalyzer<ShellCockroachDBQueryPromptItem, ShellCockroachDBQueryToken> {

    @Override
    protected ShellCockroachDBQueryToken createToken() {
        return new ShellCockroachDBQueryToken();
    }

    @Override
    protected ShellCockroachDBQueryPromptItem createPromptItem() {
        return new ShellCockroachDBQueryPromptItem();
    }

    @Override
    public List<ShellCockroachDBQueryPromptItem> initPrompts(ShellCockroachDBQueryToken token, float minCorr) {
        if (token == null) {
            return Collections.emptyList();
        }
        String text = token.getContent() == null ? "" : token.getContent();
        List<ShellCockroachDBQueryPromptItem> items = new CopyOnWriteArrayList<>();
        List<Runnable> tasks = new ArrayList<>();
        if (token.isPossibilityKeyword()) {
            tasks.add(() -> DBUtil.SQL_KEYWORDS.forEach(keyword ->
                    this.addPrompt(items, token, text, minCorr, TYPE_KEYWORD, keyword,
                            null, null, DBSqlQueryPromptCategory.KEYWORD)));
        }
        if (token.isPossibilityDatabase()) {
            tasks.add(() -> ShellCockroachDBQueryUtil.getSchemas(this.connectId()).forEach(schema ->
                    this.addPrompt(items, token, text, minCorr, TYPE_DATABASE, schema.getName(),
                            null, null, DBSqlQueryPromptCategory.DATABASE)));
        }
        if (token.isPossibilityTable()) {
            tasks.add(() -> ShellCockroachDBQueryUtil.getTables(this.connectId(), this.scope()).forEach(table ->
                    this.addPrompt(items, token, text, minCorr, TYPE_TABLE, table.getName(),
                            table.getSchema(), table.getSchema(), DBSqlQueryPromptCategory.TABLE)));
        }
        if (token.isPossibilityView()) {
            tasks.add(() -> ShellCockroachDBQueryUtil.getViews(this.connectId(), this.scope()).forEach(view ->
                    this.addPrompt(items, token, text, minCorr, TYPE_VIEW, view.getName(),
                            view.getSchema(), view.getSchema(), DBSqlQueryPromptCategory.VIEW)));
        }
        if (token.isPossibilityFunction()) {
            tasks.add(() -> ShellCockroachDBQueryUtil.getFunctions(this.connectId(), this.scope()).forEach(function ->
                    this.addPrompt(items, token, text, minCorr, TYPE_FUNCTION, function.getName(),
                            function.getSchema(), function.getSchema(), DBSqlQueryPromptCategory.FUNCTION)));
        }
        if (token.isPossibilityProcedure()) {
            tasks.add(() -> ShellCockroachDBQueryUtil.getProcedures(this.connectId(), this.scope()).forEach(procedure ->
                    this.addPrompt(items, token, text, minCorr, TYPE_PROCEDURE, procedure.getName(),
                            procedure.getSchema(), procedure.getSchema(), DBSqlQueryPromptCategory.PROCEDURE)));
        }
        if (token.isPossibilitySequence()) {
            tasks.add(() -> ShellCockroachDBQueryUtil.getSequences(this.connectId(), this.scope()).forEach(sequence ->
                    this.addPrompt(items, token, text, minCorr, TYPE_SEQUENCE, sequence.getName(),
                            sequence.getSchema(), sequence.getSchema(), DBSqlQueryPromptCategory.SEQUENCE)));
        }
        ThreadUtil.submit(tasks);
        return this.sortPrompts(items);
    }
}
