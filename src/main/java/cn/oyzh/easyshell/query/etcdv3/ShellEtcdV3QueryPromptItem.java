package cn.oyzh.easyshell.query.etcdv3;

import cn.oyzh.fx.db.query.DBQueryPromptItem;

/**
 * etcdv3查询提示内容
 *
 * @author oyzh
 * @since 2026-12-25
 */
public class ShellEtcdV3QueryPromptItem extends DBQueryPromptItem {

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