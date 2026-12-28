package cn.oyzh.easyshell.query.clickhouse;

import cn.oyzh.fx.db.query.DBQueryPromptItem;

/**
 * Clickhouse 查询提示项。
 *
 * @author oyzh
 * @since 2026-12-28
 */
public class ShellClickhouseQueryPromptItem extends DBQueryPromptItem {

    /**
     * 是否关键字类型。
     *
     * @return 结果
     */
    public boolean isKeywordType() {
        return 4 == this.getType();
    }

    /**
     * 是否表类型。
     *
     * @return 结果
     */
    public boolean isTableType() {
        return 2 == this.getType();
    }

    /**
     * 是否视图类型。
     *
     * @return 结果
     */
    public boolean isViewType() {
        return 5 == this.getType();
    }

    /**
     * 获取补全内容。
     *
     * @return 内容
     */
    public String wrapContent() {
        return this.getContent();
    }
}
