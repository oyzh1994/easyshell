package cn.oyzh.easyshell.query.tdengine;

import cn.oyzh.common.thread.ThreadUtil;
import cn.oyzh.easyshell.query.ShellDBSqlQueryTokenAnalyzer;
import cn.oyzh.fx.db.query.DBSqlQueryPromptCategory;
import cn.oyzh.fx.db.util.DBUtil;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Tdengine 查询提示分析器。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class ShellTdengineQueryTokenAnalyzer extends ShellDBSqlQueryTokenAnalyzer<ShellTdengineQueryPromptItem, ShellTdengineQueryToken> {

    @Override
    protected ShellTdengineQueryToken createToken() {
        return new ShellTdengineQueryToken();
    }

    @Override
    protected ShellTdengineQueryPromptItem createPromptItem() {
        return new ShellTdengineQueryPromptItem();
    }

    @Override
    public List<ShellTdengineQueryPromptItem> initPrompts(ShellTdengineQueryToken token, float minCorr) {
        if (token == null) {
            return Collections.emptyList();
        }
        String text = token.getContent() == null ? "" : token.getContent();
        List<ShellTdengineQueryPromptItem> items = new CopyOnWriteArrayList<>();
        List<Runnable> tasks = new ArrayList<>();
        if (token.isPossibilityKeyword()) {
            tasks.add(() -> DBUtil.SQL_KEYWORDS.forEach(keyword ->
                    this.addPrompt(items, token, text, minCorr, TYPE_KEYWORD, keyword,
                            null, null, DBSqlQueryPromptCategory.KEYWORD)));
        }
        if (token.isPossibilityTable()) {
            tasks.add(() -> ShellTdengineQueryUtil.getTables(this.connectId()).forEach(table ->
                    this.addPrompt(items, token, text, minCorr, TYPE_TABLE, table,
                            null, null, DBSqlQueryPromptCategory.TABLE)));
        }
        ThreadUtil.submit(tasks);
        return this.sortPrompts(items);
    }
}
