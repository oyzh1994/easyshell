package cn.oyzh.easyshell.query.hsqldb;

import cn.oyzh.common.thread.ThreadUtil;
import cn.oyzh.fx.db.util.DBUtil;
import cn.oyzh.fx.db.query.DBSqlQueryPromptCategory;
import cn.oyzh.easyshell.query.ShellDBSqlQueryTokenAnalyzer;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Hsqldb 查询提示分析器。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class ShellHsqldbQueryTokenAnalyzer extends ShellDBSqlQueryTokenAnalyzer<ShellHsqldbQueryPromptItem, ShellHsqldbQueryToken> {

    @Override
    protected ShellHsqldbQueryToken createToken() {
        return new ShellHsqldbQueryToken();
    }

    @Override
    protected ShellHsqldbQueryPromptItem createPromptItem() {
        return new ShellHsqldbQueryPromptItem();
    }

    @Override
    public List<ShellHsqldbQueryPromptItem> initPrompts(ShellHsqldbQueryToken token, float minCorr) {
        if (token == null) {
            return Collections.emptyList();
        }
        String text = token.getContent() == null ? "" : token.getContent();
        List<ShellHsqldbQueryPromptItem> items = new CopyOnWriteArrayList<>();
        List<Runnable> tasks = new ArrayList<>();
        if (token.isPossibilityKeyword()) {
            tasks.add(() -> DBUtil.SQL_KEYWORDS.forEach(keyword ->
                    this.addPrompt(items, token, text, minCorr, TYPE_KEYWORD, keyword,
                            null, null, DBSqlQueryPromptCategory.KEYWORD)));
        }
        if (token.isPossibilityDatabase()) {
            tasks.add(() -> ShellHsqldbQueryUtil.getDatabases(this.connectId()).forEach(database ->
                    this.addPrompt(items, token, text, minCorr, TYPE_DATABASE, database,
                            null, null, DBSqlQueryPromptCategory.DATABASE)));
        }
        if (token.isPossibilityTable()) {
            // 旧实现：限定符写死 "main"（SQLite 残留，Hsqldb 无 main 模式，导致 PUBLIC./DEMO. 前缀候选全空）。
            // Hsqldb 索引按连接单作用域只存表名、无模式信息，无法按真实模式过滤，传 null 不虚构限定符。原文注释保留待清理。
//            tasks.add(() -> ShellHsqldbQueryUtil.getTables(this.connectId()).forEach(table ->
//                    this.addPrompt(items, token, text, minCorr, TYPE_TABLE, table,
//                            "main", "main", DBSqlQueryPromptCategory.TABLE)));
            tasks.add(() -> ShellHsqldbQueryUtil.getTables(this.connectId()).forEach(table ->
                    this.addPrompt(items, token, text, minCorr, TYPE_TABLE, table,
                            null, null, DBSqlQueryPromptCategory.TABLE)));
        }
        if (token.isPossibilityView()) {
            // 旧实现：限定符写死 "main"，同表候选问题，原文注释保留待清理。
//            tasks.add(() -> ShellHsqldbQueryUtil.getViews(this.connectId()).forEach(view ->
//                    this.addPrompt(items, token, text, minCorr, TYPE_VIEW, view,
//                            "main", "main", DBSqlQueryPromptCategory.VIEW)));
            tasks.add(() -> ShellHsqldbQueryUtil.getViews(this.connectId()).forEach(view ->
                    this.addPrompt(items, token, text, minCorr, TYPE_VIEW, view,
                            null, null, DBSqlQueryPromptCategory.VIEW)));
        }
        ThreadUtil.submit(tasks);
        return this.sortPrompts(items);
    }
}
