package cn.oyzh.easyshell.query.memcached;

import cn.oyzh.fx.db.query.DBQueryPromptItem;

/**
 * memcached查询提示内容
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellMemcachedQueryPromptItem extends DBQueryPromptItem {

    /**
     * 是否关键字类型
     *
     * @return 结果
     */
    public boolean isKeywordType() {
        return 1 == this.getType();
    }

    /**
     * 是否参数类型
     *
     * @return 结果
     */
    public boolean isParamType() {
        return 2 == this.getType();
    }
}