package cn.oyzh.easyshell.dto.etcd;

import com.alibaba.fastjson2.JSONObject;

/**
 * etcd告警
 *
 * @author oyzh
 * @since 2026-12-24
 */
public class ShellEtcdAlarm {

    /**
     * 成员id
     */
    private String memberId;

    /**
     * 告警类型（NOSPACE / CORRUPT等）
     */
    private String alarm;

    /**
     * 解析告警
     *
     * @param json 响应json
     * @return 告警
     */
    public static ShellEtcdAlarm parse(JSONObject json) {
        if (json == null) {
            return null;
        }
        ShellEtcdAlarm alarm = new ShellEtcdAlarm();
        alarm.memberId = json.getString("memberID");
        alarm.alarm = json.getString("alarm");
        return alarm;
    }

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