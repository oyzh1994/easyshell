package cn.oyzh.easyshell.query.jdbc;

import cn.oyzh.easyshell.query.ShellDBSqlQueryTokenAnalyzer;
import cn.oyzh.fx.db.query.DBSqlQueryPromptCategory;
import cn.oyzh.fx.db.util.DBUtil;

import java.util.Collections;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * 通用 JDBC 查询提示分析器。
 * <p>
 * 通用 JDBC 兼容模式不维护补全索引，先只提供标准 SQL 关键字补全。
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
        if (token.isPossibilityKeyword()) {
            DBUtil.SQL_KEYWORDS.forEach(keyword ->
                    this.addPrompt(items, token, text, minCorr, TYPE_KEYWORD, keyword,
                            null, null, DBSqlQueryPromptCategory.KEYWORD));
        }
        return this.sortPrompts(items);
    }
}
