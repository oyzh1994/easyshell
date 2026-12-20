package cn.oyzh.easyshell.query.access;

import cn.oyzh.common.thread.ThreadUtil;
import cn.oyzh.easyshell.query.ShellDBSqlQueryTokenAnalyzer;
import cn.oyzh.fx.db.query.DBSqlQueryPromptCategory;
import cn.oyzh.fx.db.util.DBUtil;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Access 查询提示分析器。
 *
 * @author oyzh
 * @since 2026-12-19
 */
public class ShellAccessQueryTokenAnalyzer extends ShellDBSqlQueryTokenAnalyzer<ShellAccessQueryPromptItem, ShellAccessQueryToken> {

    @Override
    protected ShellAccessQueryToken createToken() {
        return new ShellAccessQueryToken();
    }

    @Override
    protected ShellAccessQueryPromptItem createPromptItem() {
        return new ShellAccessQueryPromptItem();
    }

    @Override
    public List<ShellAccessQueryPromptItem> initPrompts(ShellAccessQueryToken token, float minCorr) {
        if (token == null) {
            return Collections.emptyList();
        }
        String text = token.getContent() == null ? "" : token.getContent();
        List<ShellAccessQueryPromptItem> items = new CopyOnWriteArrayList<>();
        List<Runnable> tasks = new ArrayList<>();
        if (token.isPossibilityKeyword()) {
            tasks.add(() -> DBUtil.SQL_KEYWORDS.forEach(keyword ->
                    this.addPrompt(items, token, text, minCorr, TYPE_KEYWORD, keyword,
                            null, null, DBSqlQueryPromptCategory.KEYWORD)));
        }
        if (token.isPossibilityTable()) {
            tasks.add(() -> ShellAccessQueryUtil.getTables(this.connectId()).forEach(table ->
                    this.addPrompt(items, token, text, minCorr, TYPE_TABLE, table,
                            null, null, DBSqlQueryPromptCategory.TABLE)));
        }
        if (token.isPossibilityView()) {
            tasks.add(() -> ShellAccessQueryUtil.getViews(this.connectId()).forEach(view ->
                    this.addPrompt(items, token, text, minCorr, TYPE_VIEW, view,
                            null, null, DBSqlQueryPromptCategory.VIEW)));
        }
        ThreadUtil.submit(tasks);
        return this.sortPrompts(items);
    }
}
