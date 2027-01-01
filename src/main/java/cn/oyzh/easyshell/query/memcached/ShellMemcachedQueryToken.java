package cn.oyzh.easyshell.query.memcached;

import cn.oyzh.fx.db.query.DBQueryToken;

/**
 * memcached查询token
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellMemcachedQueryToken extends DBQueryToken {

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