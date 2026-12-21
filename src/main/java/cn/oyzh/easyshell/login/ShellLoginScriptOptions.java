package cn.oyzh.easyshell.login;

import cn.oyzh.common.json.JSONUtil;
import cn.oyzh.common.log.JulLog;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.domain.ShellLoginScript;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * 登录脚本读写工具，负责在 {@link ShellConnect#getExtras()} 扩展字段中存取登录脚本列表。
 *
 * @author oyzh
 * @since 2026-12-21
 */
public final class ShellLoginScriptOptions {

    /**
     * 扩展字段键
     */
    public static final String EXTRA_KEY = "loginScripts";

    /**
     * 私有构造，禁止实例化
     */
    private ShellLoginScriptOptions() {
    }

    /**
     * 读取连接的登录脚本列表
     *
     * @param connect 连接
     * @return 登录脚本列表，永不为 null
     */
    public static List<ShellLoginScript> getScripts(ShellConnect connect) {
        if (connect == null) {
            return new ArrayList<>();
        }
        Object extra = connect.getExtra(EXTRA_KEY);
        if (extra == null) {
            return new ArrayList<>();
        }
        List<ShellLoginScript> scripts = new ArrayList<>();
        try {
            JSONArray array;
            if (extra instanceof JSONArray jsonArray) {
                array = jsonArray;
            } else if (extra instanceof Collection<?> collection) {
                array = JSONUtil.parseArray(JSONUtil.toJson(collection));
            } else {
                array = JSONUtil.parseArray(extra.toString());
            }
            for (int i = 0; i < array.size(); i++) {
                JSONObject json = array.getJSONObject(i);
                if (json != null) {
                    scripts.add(ShellLoginScript.fromJson(json));
                }
            }
        } catch (Exception ex) {
            JulLog.debug("parse login scripts failed", ex);
        }
        return scripts;
    }

    /**
     * 写入连接的登录脚本列表
     *
     * @param connect 连接
     * @param scripts 登录脚本列表
     */
    public static void setScripts(ShellConnect connect, List<ShellLoginScript> scripts) {
        if (connect == null) {
            return;
        }
        JSONArray array = new JSONArray();
        if (scripts != null) {
            for (ShellLoginScript script : scripts) {
                if (script != null) {
                    array.add(script.toJson());
                }
            }
        }
        connect.putExtra(EXTRA_KEY, array);
    }

    /**
     * 复制登录脚本列表
     *
     * @param scripts 登录脚本列表
     * @return 复制后的列表
     */
    public static List<ShellLoginScript> cloneScripts(List<ShellLoginScript> scripts) {
        if (scripts == null || scripts.isEmpty()) {
            return new ArrayList<>();
        }
        List<ShellLoginScript> list = new ArrayList<>(scripts.size());
        for (ShellLoginScript script : scripts) {
            if (script != null) {
                ShellLoginScript copy = new ShellLoginScript();
                copy.copy(script);
                list.add(copy);
            }
        }
        return list;
    }
}
