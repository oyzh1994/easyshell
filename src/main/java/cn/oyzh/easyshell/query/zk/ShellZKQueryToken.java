package cn.oyzh.easyshell.query.zk;

import cn.oyzh.easyshell.util.zk.ShellZKNodeUtil;
import cn.oyzh.fx.db.query.DBQueryToken;

/**
 * zk查询token
 *
 * @author oyzh
 * @since 2025-09-01
 */
public class ShellZKQueryToken extends DBQueryToken {

    /**
     * 判断是否为PossibilityKeyword
     *
     * @return 是否满足条件
     */
    public boolean isPossibilityKeyword() {
        return this.getToken() == null;
    }

    /**
     * 判断是否为Possibility节点
     *
     * @return 是否满足条件
     */
    public boolean isPossibilityNode() {
        return this.getToken() != null && this.isNotEmpty() && this.getToken() == ' ';
    }

    /**
     * 判断是否为Possibility参数
     *
     * @return 是否满足条件
     */
    public boolean isPossibilityParam() {
        return this.getToken() != null && this.getToken() == '-';
    }

    /**
     * 获取路径
     *
     * @return 获取到的路径
     */
    public String getPath() {
        if (this.getContent().startsWith("/")) {
            return ShellZKNodeUtil.getParentPath(this.getContent());
        }
        return null;
    }
}
