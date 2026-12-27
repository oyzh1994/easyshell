package cn.oyzh.easyshell.ipmi;

import java.nio.charset.StandardCharsets;

/**
 * IPMI 用户账号信息（Get User Access 0x06/0x44 与 Get User Name 0x06/0x46）。
 *
 * @author oyzh
 * @since 2026-12-18
 */
public class IpmiUserAccount {

    /**
     * 权限：回调（Callback）
     */
    public static final int PRIVILEGE_CALLBACK = 1;

    /**
     * 权限：用户（User）
     */
    public static final int PRIVILEGE_USER = 2;

    /**
     * 权限：操作员（Operator）
     */
    public static final int PRIVILEGE_OPERATOR = 3;

    /**
     * 权限：管理员（Administrator）
     */
    public static final int PRIVILEGE_ADMINISTRATOR = 4;

    /**
     * 权限：OEM
     */
    public static final int PRIVILEGE_OEM = 5;

    /**
     * 用户 ID（从 1 开始）
     */
    private final int userId;

    /**
     * 用户名
     */
    private final String name;

    /**
     * 权限级别代码（1-5，0 表示未配置）
     */
    private final int privilege;

    /**
     * 是否允许 IPMI 消息（bit4）
     */
    private final boolean ipmiMessaging;

    /**
     * 是否启用链路认证（bit5）
     */
    private final boolean linkAuth;

    /**
     * 是否允许回调（bit6 取反：0 表示允许）
     */
    private final boolean callIn;

    /**
     * 构造用户账号
     *
     * @param userId        用户 ID
     * @param name          用户名
     * @param privilege     权限级别代码
     * @param ipmiMessaging 是否允许 IPMI 消息
     * @param linkAuth      是否启用链路认证
     * @param callIn        是否允许回调
     */
    public IpmiUserAccount(int userId, String name, int privilege,
                           boolean ipmiMessaging, boolean linkAuth, boolean callIn) {
        this.userId = userId;
        this.name = name;
        this.privilege = privilege;
        this.ipmiMessaging = ipmiMessaging;
        this.linkAuth = linkAuth;
        this.callIn = callIn;
    }

    /**
     * 解析用户账号。
     *
     * <p>Get User Access 标准响应为 2 字节（最大用户数/状态 + 访问字节）；
     * 部分实现（如 OpenIPMI ipmi_sim）返回 4 字节（最大用户数、状态、通道、访问字节），
     * 取最后一字节作为访问字节。</p>
     *
     * @param userId     用户 ID
     * @param accessData Get User Access 响应数据（不含完成码）
     * @param nameData   Get User Name 响应数据（不含完成码）
     * @return 用户账号
     */
    public static IpmiUserAccount parse(int userId, byte[] accessData, byte[] nameData) {
        int access = 0;
        if (accessData != null && accessData.length > 0) {
            access = accessData.length == 2
                    ? accessData[1] & 0xFF
                    : accessData[accessData.length - 1] & 0xFF;
        }
        int privilege = access & 0x0F;
        boolean ipmiMessaging = (access & 0x10) != 0;
        boolean linkAuth = (access & 0x20) != 0;
        boolean callIn = (access & 0x40) == 0;
        return new IpmiUserAccount(userId, decodeName(nameData), privilege, ipmiMessaging, linkAuth, callIn);
    }

    /**
     * 解析最大用户数（Get User Access 响应首字节低 6 位）。
     *
     * @param accessData Get User Access 响应数据
     * @return 最大用户数，不可用返回 0
     */
    public static int maxUserIds(byte[] accessData) {
        if (accessData == null || accessData.length == 0) {
            return 0;
        }
        return accessData[0] & 0x3F;
    }

    /**
     * 解码用户名（跳过首字节组扩展/保留位，遇 0 截断）。
     *
     * @param nameData Get User Name 响应数据
     * @return 用户名，空名返回空字符串
     */
    private static String decodeName(byte[] nameData) {
        if (nameData == null || nameData.length == 0) {
            return "";
        }
        // 部分实现返回首字节为长度/保留字节，从首个有效字符开始（用户名 2 字节起或 1 字节起）
        int start = 0;
        if (nameData.length > 16) {
            start = 1;
        }
        int end = start;
        while (end < nameData.length && nameData[end] != 0) {
            end++;
        }
        if (end <= start) {
            return "";
        }
        return new String(nameData, start, end - start, StandardCharsets.ISO_8859_1).trim();
    }

    /**
     * 是否已配置有效访问（存在用户名、IPMI 消息权限或非 0 权限）
     *
     * @return 有效返回 true
     */
    public boolean hasAccess() {
        return !this.name.isEmpty() || this.ipmiMessaging || this.privilege > 0;
    }

    /**
     * 权限级别代码转名称
     *
     * @param privilege 权限代码
     * @return 名称
     */
    public static String privilegeName(int privilege) {
        return switch (privilege) {
            case PRIVILEGE_CALLBACK -> "Callback";
            case PRIVILEGE_USER -> "User";
            case PRIVILEGE_OPERATOR -> "Operator";
            case PRIVILEGE_ADMINISTRATOR -> "Administrator";
            case PRIVILEGE_OEM -> "OEM";
            default -> "";
        };
    }

    /**
     * 获取用户标识。
     *
     * @return 处理结果。
     */
    public int getUserId() {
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
    public int getPrivilege() {
        return this.privilege;
    }

    /**
     * 判断是否IpmiMessaging。
     *
     * @return 判断结果。
     */
    public boolean isIpmiMessaging() {
        return this.ipmiMessaging;
    }

    /**
     * 判断是否链接Auth。
     *
     * @return 判断结果。
     */
    public boolean isLinkAuth() {
        return this.linkAuth;
    }

    /**
     * 判断是否CallIn。
     *
     * @return 判断结果。
     */
    public boolean isCallIn() {
        return this.callIn;
    }
}
