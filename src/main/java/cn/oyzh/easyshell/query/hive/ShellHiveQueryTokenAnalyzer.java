package cn.oyzh.easyshell.query.hive;

import cn.oyzh.common.thread.ThreadUtil;
import cn.oyzh.easyshell.query.ShellDBSqlQueryTokenAnalyzer;
import cn.oyzh.fx.db.query.DBSqlQueryPromptCategory;
import cn.oyzh.fx.db.util.DBUtil;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Hive 查询提示分析器。
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellHiveQueryTokenAnalyzer extends ShellDBSqlQueryTokenAnalyzer<ShellHiveQueryPromptItem, ShellHiveQueryToken> {

    @Override
    protected ShellHiveQueryToken createToken() {
        return new ShellHiveQueryToken();
    }

    @Override
    protected ShellHiveQueryPromptItem createPromptItem() {
        return new ShellHiveQueryPromptItem();
    }

    @Override
    public List<ShellHiveQueryPromptItem> initPrompts(ShellHiveQueryToken token, float minCorr) {
        if (token == null) {
            return Collections.emptyList();
        }
        String text = token.getContent() == null ? "" : token.getContent();
        List<ShellHiveQueryPromptItem> items = new CopyOnWriteArrayList<>();
        List<Runnable> tasks = new ArrayList<>();
        if (token.isPossibilityKeyword()) {
            tasks.add(() -> DBUtil.SQL_KEYWORDS.forEach(keyword ->
                    this.addPrompt(items, token, text, minCorr, TYPE_KEYWORD, keyword,
                            null, null, DBSqlQueryPromptCategory.KEYWORD)));
        }
        if (token.isPossibilityTable()) {
            tasks.add(() -> ShellHiveQueryUtil.getTables(this.connectId()).forEach(table ->
                    this.addPrompt(items, token, text, minCorr, TYPE_TABLE, table,
                            null, null, DBSqlQueryPromptCategory.TABLE)));
        }
        if (token.isPossibilityView()) {
            tasks.add(() -> ShellHiveQueryUtil.getViews(this.connectId()).forEach(view ->
                    this.addPrompt(items, token, text, minCorr, TYPE_VIEW, view,
                            null, null, DBSqlQueryPromptCategory.VIEW)));
        }
        ThreadUtil.submit(tasks);
        return this.sortPrompts(items);
    }
}
