package cn.oyzh.easyshell.dto.etcdv3;

import io.etcd.jetcd.maintenance.AlarmMember;

/**
 * etcdv3告警
 *
 * @author oyzh
 * @since 2026-12-24
 */
public class ShellEtcdV3Alarm {

    /**
     * 成员id
     */
    private String memberId;

    /**
     * 告警类型（NOSPACE / CORRUPT等）
     */
    private String alarm;

    /**
     * 由gRPC告警成员转换
     *
     * @param member 告警成员
     * @return 告警
     */
    public static ShellEtcdV3Alarm from(AlarmMember member) {
        if (member == null) {
            return null;
        }
        ShellEtcdV3Alarm alarm = new ShellEtcdV3Alarm();
        alarm.memberId = Long.toUnsignedString(member.getMemberId());
        alarm.alarm = member.getAlarmType() == null ? null : member.getAlarmType().name();
        return alarm;
    }

    // 已由 from(AlarmMember) 取代（HTTP/JSON 网关改为 jetcd gRPC 响应映射）
    // /**
    //  * 解析告警
    //  *
    //  * @param json 响应json
    //  * @return 告警
    //  */
    // public static ShellEtcdV3Alarm parse(JSONObject json) {
    //     if (json == null) {
    //         return null;
    //     }
    //     ShellEtcdV3Alarm alarm = new ShellEtcdV3Alarm();
    //     alarm.memberId = json.getString("memberID");
    //     alarm.alarm = json.getString("alarm");
    //     return alarm;
    // }
    //
    /**
     * 获取成员id
     *
     * @return 成员id
     */
    public String getMemberId() {
        return memberId;
    }

    /**
     * 获取告警类型
     *
     * @return 告警类型
     */
    public String getAlarm() {
        return alarm;
    }
}