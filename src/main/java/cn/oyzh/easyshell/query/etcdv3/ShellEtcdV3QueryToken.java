package cn.oyzh.easyshell.query.etcdv3;

import cn.oyzh.fx.db.query.DBQueryToken;

/**
 * etcdv3查询token
 *
 * @author oyzh
 * @since 2026-12-25
 */
public class ShellEtcdV3QueryToken extends DBQueryToken {

    /**
     * 是否可能是关键字
     *
     * @return 结果
     */
    public boolean isPossibilityKeyword() {
        return this.getToken() == null || this.getToken() == ' ';
    }

    /**
     * 是否可能是参数
     *
     * @return 结果
     */
    public boolean isPossibilityParam() {
        return this.getToken() != null && this.getToken() == '-';
    }
}