package cn.oyzh.easyshell.mariadb.query;

import cn.oyzh.common.thread.ThreadUtil;
import cn.oyzh.fx.db.util.DBUtil;
import cn.oyzh.fx.db.query.DBSqlQueryPromptCategory;
import cn.oyzh.easyshell.query.ShellDBSqlQueryTokenAnalyzer;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * MariaDB查询token解析器
 *
 * @author oyzh
 * @since 2025-11-06
 */
public class ShellMariadbQueryTokenAnalyzer extends ShellDBSqlQueryTokenAnalyzer<ShellMariadbQueryPromptItem, ShellMariadbQueryToken> {

    @Override
    protected ShellMariadbQueryToken createToken() {
        return new ShellMariadbQueryToken();
    }

    @Override
    protected ShellMariadbQueryPromptItem createPromptItem() {
        return new ShellMariadbQueryPromptItem();
    }

    @Override
    public List<ShellMariadbQueryPromptItem> initPrompts(ShellMariadbQueryToken token, float minCorr) {
        if (token == null) {
            return Collections.emptyList();
        }
        String text = token.getContent() == null ? "" : token.getContent();
        List<ShellMariadbQueryPromptItem> items = new CopyOnWriteArrayList<>();
        List<Runnable> tasks = new ArrayList<>();
        if (token.isPossibilityKeyword()) {
            tasks.add(() -> DBUtil.SQL_KEYWORDS.forEach(keyword ->
                    this.addPrompt(items, token, text, minCorr, TYPE_KEYWORD, keyword,
                            null, null, DBSqlQueryPromptCategory.KEYWORD)));
        }
        if (token.isPossibilityDatabase()) {
            tasks.add(() -> ShellMariadbQueryUtil.getDatabases(this.connectId()).forEach(database ->
                    this.addPrompt(items, token, text, minCorr, TYPE_DATABASE, database.getName(),
                            null, null, DBSqlQueryPromptCategory.DATABASE)));
        }
        if (token.isPossibilityTable()) {
            tasks.add(() -> ShellMariadbQueryUtil.getTables(this.connectId(), this.scope()).forEach(table ->
                    this.addPrompt(items, token, text, minCorr, TYPE_TABLE, table.getName(),
                            table.getDbName(), table.getDbName(), DBSqlQueryPromptCategory.TABLE)));
        }
        if (token.isPossibilityView()) {
            tasks.add(() -> ShellMariadbQueryUtil.getViews(this.connectId(), this.scope()).forEach(view ->
                    this.addPrompt(items, token, text, minCorr, TYPE_VIEW, view.getName(),
                            view.getDbName(), view.getDbName(), DBSqlQueryPromptCategory.VIEW)));
        }
        if (token.isPossibilityFunction()) {
            tasks.add(() -> ShellMariadbQueryUtil.getFunctions(this.connectId(), this.scope()).forEach(function ->
                    this.addPrompt(items, token, text, minCorr, TYPE_FUNCTION, function.getName(),
                            function.getDbName(), function.getDbName(), DBSqlQueryPromptCategory.FUNCTION)));
        }
        if (token.isPossibilityProcedure()) {
            tasks.add(() -> ShellMariadbQueryUtil.getProcedures(this.connectId(), this.scope()).forEach(procedure ->
                    this.addPrompt(items, token, text, minCorr, TYPE_PROCEDURE, procedure.getName(),
                            procedure.getDbName(), procedure.getDbName(), DBSqlQueryPromptCategory.PROCEDURE)));
        }
        if (token.isPossibilityEvent()) {
            tasks.add(() -> ShellMariadbQueryUtil.getEvents(this.connectId(), this.scope()).forEach(event ->
                    this.addPrompt(items, token, text, minCorr, TYPE_EVENT, event.getName(),
                            event.getDbName(), event.getDbName(), DBSqlQueryPromptCategory.EVENT)));
        }
        ThreadUtil.submit(tasks);
        return this.sortPrompts(items);
    }
}
