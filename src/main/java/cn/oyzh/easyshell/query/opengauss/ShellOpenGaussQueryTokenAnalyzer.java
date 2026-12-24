package cn.oyzh.easyshell.query.opengauss;

import cn.oyzh.common.thread.ThreadUtil;
import cn.oyzh.fx.db.util.DBUtil;
import cn.oyzh.fx.db.query.DBSqlQueryPromptCategory;
import cn.oyzh.easyshell.query.ShellDBSqlQueryTokenAnalyzer;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * OpenGauss查询token解析器
 *
 * @author oyzh
 * @since 2026-12-24
 */
public class ShellOpenGaussQueryTokenAnalyzer extends ShellDBSqlQueryTokenAnalyzer<ShellOpenGaussQueryPromptItem, ShellOpenGaussQueryToken> {

    @Override
    protected ShellOpenGaussQueryToken createToken() {
        return new ShellOpenGaussQueryToken();
    }

    @Override
    protected ShellOpenGaussQueryPromptItem createPromptItem() {
        return new ShellOpenGaussQueryPromptItem();
    }

    @Override
    public List<ShellOpenGaussQueryPromptItem> initPrompts(ShellOpenGaussQueryToken token, float minCorr) {
        if (token == null) {
            return Collections.emptyList();
        }
        String text = token.getContent() == null ? "" : token.getContent();
        List<ShellOpenGaussQueryPromptItem> items = new CopyOnWriteArrayList<>();
        List<Runnable> tasks = new ArrayList<>();
        if (token.isPossibilityKeyword()) {
            tasks.add(() -> DBUtil.SQL_KEYWORDS.forEach(keyword ->
                    this.addPrompt(items, token, text, minCorr, TYPE_KEYWORD, keyword,
                            null, null, DBSqlQueryPromptCategory.KEYWORD)));
        }
        if (token.isPossibilityDatabase()) {
            tasks.add(() -> ShellOpenGaussQueryUtil.getSchemas(this.connectId()).forEach(schema ->
                    this.addPrompt(items, token, text, minCorr, TYPE_DATABASE, schema.getName(),
                            null, null, DBSqlQueryPromptCategory.DATABASE)));
        }
        if (token.isPossibilityTable()) {
            tasks.add(() -> ShellOpenGaussQueryUtil.getTables(this.connectId(), this.scope()).forEach(table ->
                    this.addPrompt(items, token, text, minCorr, TYPE_TABLE, table.getName(),
                            table.getSchema(), table.getSchema(), DBSqlQueryPromptCategory.TABLE)));
        }
        if (token.isPossibilityView()) {
            tasks.add(() -> ShellOpenGaussQueryUtil.getViews(this.connectId(), this.scope()).forEach(view ->
                    this.addPrompt(items, token, text, minCorr, TYPE_VIEW, view.getName(),
                            view.getSchema(), view.getSchema(), DBSqlQueryPromptCategory.VIEW)));
        }
        if (token.isPossibilityFunction()) {
            tasks.add(() -> ShellOpenGaussQueryUtil.getFunctions(this.connectId(), this.scope()).forEach(function ->
                    this.addPrompt(items, token, text, minCorr, TYPE_FUNCTION, function.getName(),
                            function.getSchema(), function.getSchema(), DBSqlQueryPromptCategory.FUNCTION)));
        }
        if (token.isPossibilityProcedure()) {
            tasks.add(() -> ShellOpenGaussQueryUtil.getProcedures(this.connectId(), this.scope()).forEach(procedure ->
                    this.addPrompt(items, token, text, minCorr, TYPE_PROCEDURE, procedure.getName(),
                            procedure.getSchema(), procedure.getSchema(), DBSqlQueryPromptCategory.PROCEDURE)));
        }
        if (token.isPossibilitySequence()) {
            tasks.add(() -> ShellOpenGaussQueryUtil.getSequences(this.connectId(), this.scope()).forEach(sequence ->
                    this.addPrompt(items, token, text, minCorr, TYPE_SEQUENCE, sequence.getName(),
                            sequence.getSchema(), sequence.getSchema(), DBSqlQueryPromptCategory.SEQUENCE)));
        }
        ThreadUtil.submit(tasks);
        return this.sortPrompts(items);
    }
}
