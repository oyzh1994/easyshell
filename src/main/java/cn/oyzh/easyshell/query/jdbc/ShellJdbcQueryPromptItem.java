package cn.oyzh.easyshell.query.jdbc;

import cn.oyzh.fx.db.query.DBQueryPromptItem;

/**
 * 通用 JDBC 查询提示项。
 *
 * @author oyzh
 * @since 2026-12-15
 */
public class ShellJdbcQueryPromptItem extends DBQueryPromptItem {

    /**
     * 是否关键字类型
     *
     * @return 结果
     */
    public boolean isKeywordType() {
        return 4 == this.getType();
    }

    /**
     * 获取补全内容
     *
     * @return 内容
     */
    public String wrapContent() {
        return this.getContent();
    }
}
