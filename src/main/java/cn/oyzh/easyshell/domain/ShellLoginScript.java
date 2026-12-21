package cn.oyzh.easyshell.domain;

import cn.oyzh.common.object.ObjectCopier;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.fx.plus.controls.toggle.FXToggleSwitch;
import cn.oyzh.i18n.I18nResourceBundle;
import com.alibaba.fastjson2.JSONObject;
import com.alibaba.fastjson2.annotation.JSONField;

import java.io.Serializable;

/**
 * shell登录脚本。
 *
 * <p>登录脚本保存在 {@link ShellConnect#getExtras()} 扩展字段中，不新增数据库表字段；
 * 终端打开后按顺序匹配输出，命中特征后向终端发送内容，每条规则在一次会话中只执行一次。</p>
 *
 * @author oyzh
 * @since 2026-12-21
 */
public class ShellLoginScript implements Serializable, ObjectCopier<ShellLoginScript> {

    /**
     * 匹配特征，为空表示无需匹配、立即发送
     */
    private String pattern = "";

    /**
     * 发送内容
     */
    private String content = "";

    /**
     * 是否按正则表达式匹配特征
     */
    private boolean regex;

    /**
     * 是否区分大小写
     */
    private boolean matchCase;

    /**
     * 是否全词匹配
     */
    private boolean wholeWord;

    /**
     * 是否启用
     */
    private boolean enabled = true;

    /**
     * 发送内容后是否追加回车
     */
    private boolean sendEnter = true;

    /**
     * 获取匹配特征
     *
     * @return 匹配特征
     */
    public String getPattern() {
        return pattern;
    }

    /**
     * 设置匹配特征
     *
     * @param pattern 匹配特征
     */
    public void setPattern(String pattern) {
        this.pattern = pattern == null ? "" : pattern;
    }

    /**
     * 获取发送内容
     *
     * @return 发送内容
     */
    public String getContent() {
        return content;
    }

    /**
     * 设置发送内容
     *
     * @param content 发送内容
     */
    public void setContent(String content) {
        this.content = content == null ? "" : content;
    }

    /**
     * 是否正则匹配
     *
     * @return 是否正则匹配
     */
    public boolean isRegex() {
        return regex;
    }

    /**
     * 设置是否正则匹配
     *
     * @param regex 是否正则匹配
     */
    public void setRegex(boolean regex) {
        this.regex = regex;
    }

    /**
     * 是否区分大小写
     *
     * @return 是否区分大小写
     */
    public boolean isMatchCase() {
        return matchCase;
    }

    /**
     * 设置是否区分大小写
     *
     * @param matchCase 是否区分大小写
     */
    public void setMatchCase(boolean matchCase) {
        this.matchCase = matchCase;
    }

    /**
     * 是否全词匹配
     *
     * @return 是否全词匹配
     */
    public boolean isWholeWord() {
        return wholeWord;
    }

    /**
     * 设置是否全词匹配
     *
     * @param wholeWord 是否全词匹配
     */
    public void setWholeWord(boolean wholeWord) {
        this.wholeWord = wholeWord;
    }

    /**
     * 是否启用
     *
     * @return 是否启用
     */
    public boolean isEnabled() {
        return enabled;
    }

    /**
     * 设置是否启用
     *
     * @param enabled 是否启用
     */
    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    /**
     * 发送内容后是否追加回车
     *
     * @return 是否追加回车
     */
    public boolean isSendEnter() {
        return sendEnter;
    }

    /**
     * 设置发送内容后是否追加回车
     *
     * @param sendEnter 是否追加回车
     */
    public void setSendEnter(boolean sendEnter) {
        this.sendEnter = sendEnter;
    }

    /**
     * 获取用于表格展示的特征文本
     *
     * @return 特征文本，空特征显示占位文案
     */
    @JSONField(serialize = false, deserialize = false)
    public String getPatternDisplay() {
        return StringUtil.isEmpty(this.pattern)
                ? I18nResourceBundle.i18nString("shell.loginScript.anyPattern")
                : this.pattern;
    }

    /**
     * 获取用于表格展示的发送内容，换行符以可见形式展示
     *
     * @return 发送内容显示文本
     */
    @JSONField(serialize = false, deserialize = false)
    public String getContentDisplay() {
        return this.content.replace("\r\n", "\\n")
                .replace("\r", "\\n")
                .replace("\n", "\\n");
    }

    /**
     * 获取启用状态开关
     *
     * @return 启用状态开关
     */
    @JSONField(serialize = false, deserialize = false)
    public FXToggleSwitch getEnabledStatus() {
        FXToggleSwitch toggleSwitch = new FXToggleSwitch();
        toggleSwitch.setSelected(this.isEnabled());
        toggleSwitch.selectedChanged((observable, oldValue, newValue) -> this.setEnabled(newValue));
        return toggleSwitch;
    }

    /**
     * 获取发送回车状态开关
     *
     * @return 发送回车状态开关
     */
    @JSONField(serialize = false, deserialize = false)
    public FXToggleSwitch getSendEnterStatus() {
        FXToggleSwitch toggleSwitch = new FXToggleSwitch();
        toggleSwitch.setSelected(this.isSendEnter());
        toggleSwitch.selectedChanged((observable, oldValue, newValue) -> this.setSendEnter(newValue));
        return toggleSwitch;
    }

    @Override
    public void copy(ShellLoginScript script) {
        if (script == null) {
            return;
        }
        this.pattern = script.pattern;
        this.content = script.content;
        this.regex = script.regex;
        this.matchCase = script.matchCase;
        this.wholeWord = script.wholeWord;
        this.enabled = script.enabled;
        this.sendEnter = script.sendEnter;
    }

    /**
     * 转换为JSON对象
     *
     * @return JSON对象
     */
    public JSONObject toJson() {
        JSONObject json = new JSONObject();
        json.put("pattern", this.pattern);
        json.put("content", this.content);
        json.put("regex", this.regex);
        json.put("matchCase", this.matchCase);
        json.put("wholeWord", this.wholeWord);
        json.put("enabled", this.enabled);
        json.put("sendEnter", this.sendEnter);
        return json;
    }

    /**
     * 从JSON对象解析
     *
     * @param json JSON对象
     * @return 登录脚本
     */
    public static ShellLoginScript fromJson(JSONObject json) {
        ShellLoginScript script = new ShellLoginScript();
        if (json == null) {
            return script;
        }
        script.setPattern(json.getString("pattern"));
        script.setContent(json.getString("content"));
        Boolean regex = json.getBoolean("regex");
        script.setRegex(regex != null && regex);
        Boolean matchCase = json.getBoolean("matchCase");
        script.setMatchCase(matchCase != null && matchCase);
        Boolean wholeWord = json.getBoolean("wholeWord");
        script.setWholeWord(wholeWord != null && wholeWord);
        Boolean enabled = json.getBoolean("enabled");
        script.setEnabled(enabled == null || enabled);
        Boolean sendEnter = json.getBoolean("sendEnter");
        script.setSendEnter(sendEnter == null || sendEnter);
        return script;
    }
}
