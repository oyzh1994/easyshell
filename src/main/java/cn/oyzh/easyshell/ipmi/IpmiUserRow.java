package cn.oyzh.easyshell.ipmi;

import java.util.ArrayList;
import java.util.List;

/**
 * 用户列表表格行。
 *
 * @author oyzh
 * @since 2026-12-18
 */
public class IpmiUserRow {

    /**
     * 用户 ID
     */
    private final String userId;

    /**
     * 用户名
     */
    private final String name;

    /**
     * 权限级别
     */
    private final String privilege;

    /**
     * IPMI 消息权限
     */
    private final String ipmiMessaging;

    /**
     * 链路认证
     */
    private final String linkAuth;

    /**
     * 回调权限
     */
    private final String callIn;

    /**
     * 构造用户行
     *
     * @param userId        用户 ID
     * @param name          用户名
     * @param privilege     权限级别
     * @param ipmiMessaging IPMI 消息权限
     * @param linkAuth      链路认证
     * @param callIn        回调权限
     */
    public IpmiUserRow(String userId, String name, String privilege,
                       String ipmiMessaging, String linkAuth, String callIn) {
        this.userId = userId;
        this.name = name;
        this.privilege = privilege;
        this.ipmiMessaging = ipmiMessaging;
        this.linkAuth = linkAuth;
        this.callIn = callIn;
    }

    /**
     * 转换用户列表
     *
     * @param accounts 用户账号
     * @return 表格行
     */
    public static List<IpmiUserRow> from(List<IpmiUserAccount> accounts) {
        List<IpmiUserRow> rows = new ArrayList<>();
        if (accounts == null) {
            return rows;
        }
        for (IpmiUserAccount account : accounts) {
            String privilege = IpmiUserAccount.privilegeName(account.getPrivilege());
            rows.add(new IpmiUserRow(
                    String.valueOf(account.getUserId()),
                    account.getName().isEmpty() ? "-" : account.getName(),
                    privilege.isEmpty() ? "-" : privilege,
                    account.isIpmiMessaging() ? "✓" : "—",
                    account.isLinkAuth() ? "✓" : "—",
                    account.isCallIn() ? "✓" : "—"));
        }
        return rows;
    }

    /**
     * 获取用户标识。
     *
     * @return 处理结果。
     */
    public String getUserId() {
        return this.userId;
    }

    /**
     * 获取名称。
     *
     * @return 处理结果。
     */
    public String getName() {
        return this.name;
    }

    /**
     * 获取Privilege。
     *
     * @return 处理结果。
     */
    public String getPrivilege() {
        return this.privilege;
    }

    /**
     * 获取IpmiMessaging。
     *
     * @return 处理结果。
     */
    public String getIpmiMessaging() {
        return this.ipmiMessaging;
    }

    /**
     * 获取链接Auth。
     *
     * @return 处理结果。
     */
    public String getLinkAuth() {
        return this.linkAuth;
    }

    /**
     * 获取CallIn。
     *
     * @return 处理结果。
     */
    public String getCallIn() {
        return this.callIn;
    }
}
