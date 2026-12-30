package cn.oyzh.easyshell.domain;

import cn.oyzh.common.file.FileUtil;
import cn.oyzh.common.system.OSUtil;
import cn.oyzh.common.util.BooleanUtil;
import cn.oyzh.common.util.ResourceUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.background.ShellBackgroundFillMode;
import cn.oyzh.easyshell.background.ShellBackgroundImageUtil;
import cn.oyzh.easyshell.llm.LLMExecutionMode;
import cn.oyzh.easyshell.llm.LLMParameterUtil;
import cn.oyzh.easyshell.llm.LLMRequestTimeout;
import cn.oyzh.easyshell.llm.LLMThinkingLevel;
import cn.oyzh.easyshell.llm.agent.LLMAgentConcurrency;
import cn.oyzh.easyshell.llm.agent.LLMAgentFailurePolicy;
import cn.oyzh.easyshell.llm.agent.LLMAgentMode;
import cn.oyzh.easyshell.llm.agent.LLMAgentOrchestrationMode;
import cn.oyzh.easyshell.llm.agent.LLMAgentStepLimit;
import cn.oyzh.easyshell.llm.skill.LLMSkillScriptMode;
import cn.oyzh.easyshell.llm.tool.LLMToolAccessMode;
import cn.oyzh.fx.plus.domain.AppSetting;
import cn.oyzh.fx.tty.TtyTerminalEngine;
import cn.oyzh.store.jdbc.Column;
import cn.oyzh.store.jdbc.Table;
import com.alibaba.fastjson2.annotation.JSONField;

import java.io.File;

/**
 * shell设置
 *
 * @author oyzh
 * @since 2023-08-16
 */
@Table("t_setting")
public class ShellSetting extends AppSetting {

    /**
     * x11目录
     */
    @Deprecated
    @Column
    private String x11Path;

    //    /**
    //     * ssh效率模式
    //     */
    //    @Column
    //    private Boolean efficiencyMode;

    // /**
    //  * 是否显示隐藏文件
    //  */
    // @Column
    // private Boolean showHiddenFile;

    /**
     * 连接后收起左侧
     */
    @Column
    private Boolean hiddenLeftAfterConnected;

    /**
     * 主页布局
     */
    @Column
    private Integer layout;

    /**
     * 显示标签序号
     */
    @Column
    private Boolean showTabIndex;

    /**
     * 显示字段类型
     */
    @Column
    private Boolean showColumnType;

    /**
     * 显示字段注释
     */
    @Column
    private Boolean showColumnComment;

    /**
     * LLM思考强度
     */
    @Column
    private Integer llmThinkingLevel = LLMThinkingLevel.MEDIUM.ordinal();

    /**
     * 是否在界面显示模型思考过程
     */
    @Column
    private Boolean llmShowThinking = true;

    /**
     * LLM Agent模式：单Agent或多Agent
     */
    @Column
    private Integer llmAgentMode = LLMAgentMode.MULTI.ordinal();

    /**
     * LLM Agent编排策略
     */
    @Column
    private Integer llmAgentOrchestrationMode = LLMAgentOrchestrationMode.SEQUENTIAL.ordinal();

    /**
     * LLM Agent最大并发数，0表示物理核心，-1表示无上限
     */
    @Column
    private Integer llmAgentMaxConcurrency = LLMAgentConcurrency.PHYSICAL_CORES;

    /**
     * LLM Agent最大计划步骤数
     */
    @Column
    private Integer llmAgentMaxSteps = LLMAgentStepLimit.DEFAULT;

    /**
     * LLM Agent失败策略
     */
    @Column
    private Integer llmAgentFailurePolicy = LLMAgentFailurePolicy.CONTINUE.ordinal();

    /**
     * LLM Skill脚本模式
     */
    @Column
    private Integer llmSkillScriptMode = LLMSkillScriptMode.NONE.ordinal();

    /**
     * LLM当前使用的供应商id
     */
    @Column
    private String llmProviderUid;

    /**
     * LLM当前选择的模型
     */
    @Column
    private String llmModel;

    /**
     * LLM当前选择的用户提示词id
     */
    @Column
    private String llmPromptUid;

    /**
     * LLM是否启用流式传输
     */
    @Column
    private Boolean llmStreaming = true;

    /**
     * LLM消息上限
     */
    @Column
    private Integer llmMaxMessages = LLMParameterUtil.DEFAULT_MAX_MESSAGES;

    /**
     * LLM单次响应最大输出Token数
     */
    @Column
    private Integer llmMaxOutputTokens = LLMParameterUtil.DEFAULT_MAX_OUTPUT_TOKENS;

    /**
     * LLM执行模式
     */
    @Column
    private Integer llmExecutionMode = LLMExecutionMode.APPROVE.ordinal();

    /**
     * LLM工具访问模式
     */
    @Column
    private Integer llmToolAccessMode = LLMToolAccessMode.SESSION_WITH_LOCAL.ordinal();

    /**
     * LLM请求超时时间（分钟），0表示无限制
     */
    @Column
    private Integer llmTimeoutMinutes = LLMRequestTimeout.DEFAULT_MINUTES;

    /**
     * 终端类型
     */
    @Column
    private String termType;

    /**
     * 终端引擎（jediterm / ghostty）
     */
    @Column
    private String terminalEngine;

    /**
     * 蜂鸣声-终端
     */
    @Column
    private Boolean termBeep;

    /**
     * 刷新率-终端
     */
    @Column
    private Integer termRefreshRate;

    /**
     * 光标样式-终端
     */
    @Column
    private int termCursorStyle;

    /**
     * 光标闪烁-终端
     */
    @Column
    private Integer termCursorBlinks;

    /**
     * 最大行数-终端
     */
    @Column
    private Integer termMaxLineCount;

    /**
     * 选中时复制-终端
     */
    @Column
    private Boolean termCopyOnSelected;

    /**
     * 使用抗锯齿-终端
     */
    @Column
    private Boolean termUseAntialiasing;

    /**
     * 解析超链接-终端
     */
    @Column
    private Boolean termParseHyperlink;

    /**
     * 鼠标中键粘贴-终端
     */
    @Column
    @Deprecated
    private Boolean termPasteByMiddle;

    /**
     * 背景图片-终端
     *
     * @deprecated 终端背景图已由主窗口背景图统一替代，后续版本将移除。
     */
    @Deprecated
    @Column
    private String termBackgroundImage;

    /**
     * 背景图片-主窗口
     */
    @Column
    private String windowBackgroundImage;

    /**
     * 主窗口背景图片透明度
     */
    @Column
    private Integer windowBackgroundOpacity = 75;

    /**
     * 主窗口背景图片填充模式：stretch/fit/center/tile，默认 fit（适合）
     */
    @Column
    private String windowBackgroundFillMode = ShellBackgroundFillMode.FIT.id();

    /**
     * 是否启用背景图
     */
    @Column
    private Boolean enableBackgroundImage = false;

    /**
     * 是否启用背景图轮播（背景图片为文件夹时生效）
     */
    @Column
    private Boolean windowBackgroundCarousel = false;

    /**
     * 背景图轮播间隔（秒），默认 300，最小 30，最大 86400
     */
    @Column
    private Integer windowBackgroundCarouselInterval = ShellBackgroundImageUtil.DEFAULT_CAROUSEL_INTERVAL_SECONDS;

    /**
     * 当前轮播的背景图片路径
     */
    @Column
    private String windowBackgroundCarouselFile;

    /**
     * 当前轮播背景图片的开始时间（epoch millis）
     */
    @Column
    private Long windowBackgroundCarouselTime;

    /**
     * 新版本提醒方式：always/day/week/month/off
     */
    @Column
    private String versionCheckReminder = "off";

    /**
     * 上次自动提醒时间（epoch millis）
     */
    @Column
    private Long versionCheckLastRemindTime;

    // /**
    //  * ssh协议，显示文件
    //  */
    // @Column
    // private Boolean sshShowFile;
    //
    // /**
    //  * ssh协议，显示服务监控
    //  */
    // @Column
    // private Boolean sshServerMonitor;
    //
    // /**
    //  * ssh协议，跟随终端目录
    //  */
    // @Column
    // private Boolean sshFollowTerminalDir;

    /**
     * 连接，显示类型
     */
    @Column
    private Boolean connectShowType;

    /**
     * 连接，显示更多信息
     */
    @Column
    private Boolean connectShowMoreInfo;

    /**
     * redis 键加载上限
     */
    @Column
    private Integer keyLoadLimit;

    /**
     * redis 行页码限制
     */
    @Column
    private Integer rowPageLimit;

    /**
     * 同步令牌
     */
    @Column
    private String syncToken;

    /**
     * 同步id
     */
    @Column
    private String syncId;

    /**
     * 更新时间
     */
    @Column
    private Long syncTime;

    /**
     * 同步类型
     * gitee
     * github
     */
    @Column
    private String syncType;

    /**
     * 同步密钥
     */
    @Column
    private Boolean syncKey;

    /**
     * 同步分组
     */
    @Column
    private Boolean syncGroup;

    /**
     * 同步片段
     */
    @Column
    private Boolean syncSnippet;

    /**
     * 同步连接
     */
    @Column
    private Boolean syncConnect;

    /**
     * 是否同步快捷键
     */
    @Column
    private Boolean syncShortcut;

    //    /**
    //     * 启用快捷键（旧配置字段，仅用于迁移）
    //     */
    //    @Deprecated
    //    @Column
    //    private Boolean enableShortcutKey;

    //    /**
    //     * 快捷键方案 JSON（旧配置字段，仅用于迁移）
    //     */
    //    @Deprecated
    //    @Column
    //    private String shortcutKeyConfig;

    /**
     * 图形模式
     * 0 性能
     * null、1 平衡（默认）
     * 2 兼容
     */
    @Column
    private Integer graphicMode;

    /**
     * 内存模式
     * 0 标准，1 压缩（尽量不走交换）
     * 2 压缩+交换
     * null 默认标准模式
     */
    @Column
    private Integer memoryMode;

    /**
     * x11，glx模式
     */
    @Column
    private Boolean x11Glx;

    /**
     * x11，端口，默认6000
     */
    @Column
    private Integer x11Port;

    /**
     * x11，认证
     */
    @Column
    private String x11Auth;

    /**
     * x11，本地模式
     */
    @Column
    private Boolean x11Local;

    /**
     * x11，点击获得焦点
     */
    @Column
    private Boolean x11FocusOnClick;

    /**
     * x11，单窗口模式
     */
    @Column
    private Boolean x11SingleWindow;

    /**
     * 获取redis键加载上限
     */
    public int getKeyLoadLimit() {
        return this.keyLoadLimit == null ? 1000 : this.keyLoadLimit;
    }

    /**
     * 设置redis键加载上限
     *
     * @param keyLoadLimit 键加载限制
     */
    public void setKeyLoadLimit(int keyLoadLimit) {
        this.keyLoadLimit = keyLoadLimit;
    }

    /**
     * 设置redis行页码限制
     *
     * @param rowPageLimit 行Page限制
     */
    public void setRowPageLimit(int rowPageLimit) {
        this.rowPageLimit = rowPageLimit;
    }

    /**
     * 获取redis行页码限制
     */
    public int getRowPageLimit() {
        return this.rowPageLimit == null ? 100 : this.rowPageLimit;
    }

    /**
     * 是否连接后收起左侧
     */
    public boolean isHiddenLeftAfterConnected() {
        return this.hiddenLeftAfterConnected == null || BooleanUtil.isTrue(this.hiddenLeftAfterConnected);
    }

    /**
     * 设置是否连接后收起左侧
     *
     * @param hiddenLeftAfterConnected hiddenLeftAfterConnected
     */
    public void setHiddenLeftAfterConnected(boolean hiddenLeftAfterConnected) {
        this.hiddenLeftAfterConnected = hiddenLeftAfterConnected;
    }

    /**
     * 是否布局1
     *
     * @return 结果
     */
    public boolean isLayout1() {
        return this.layout == null || this.layout == 1;
    }

    /**
     * 是否布局2
     *
     * @return 结果
     */
    public boolean isLayout2() {
        return this.layout != null && this.layout == 2;
    }

    /**
     * 获取布局
     *
     */
    public int getLayout() {
        return this.layout == null ? 1 : this.layout;
    }

    /**
     * 设置布局
     *
     * @param layout 布局
     */
    public void setLayout(int layout) {
        this.layout = layout;
    }

    /**
     * 是否显示标签序号
     */
    public boolean isShowTabIndex() {
        return BooleanUtil.isTrue(this.showTabIndex);
    }

    /**
     * 设置是否显示标签序号
     *
     * @param showTabIndex showTab索引
     */
    public void setShowTabIndex(boolean showTabIndex) {
        this.showTabIndex = showTabIndex;
    }

    /**
     * 是否显示字段类型
     */
    public boolean isShowColumnType() {
        return this.showColumnType == null || BooleanUtil.isTrue(this.showColumnType);
    }

    /**
     * 设置是否显示字段类型
     *
     * @param showColumnType show列类型
     */
    public void setShowColumnType(boolean showColumnType) {
        this.showColumnType = showColumnType;
    }

    /**
     * 是否显示字段注释
     */
    public boolean isShowColumnComment() {
        return this.showColumnComment == null || BooleanUtil.isTrue(this.showColumnComment);
    }

    /**
     * 设置是否显示字段注释
     *
     * @param showColumnComment show列Comment
     */
    public void setShowColumnComment(boolean showColumnComment) {
        this.showColumnComment = showColumnComment;
    }

    /**
     * 获取LLM思考强度
     *
     * @return 思考强度序号
     */
    public int getLlmThinkingLevel() {
        return LLMThinkingLevel.fromOrdinal(this.llmThinkingLevel).ordinal();
    }

    /**
     * 设置LLM思考强度
     *
     * @param llmThinkingLevel 思考强度序号
     */
    public void setLlmThinkingLevel(int llmThinkingLevel) {
        this.llmThinkingLevel = LLMThinkingLevel.fromOrdinal(llmThinkingLevel).ordinal();
    }

    /**
     * 是否显示模型思考过程
     *
     * @return 是否显示
     */
    public boolean isLlmShowThinking() {
        return this.llmShowThinking == null || this.llmShowThinking;
    }

    /**
     * 设置是否显示模型思考过程
     *
     * @param llmShowThinking 是否显示
     */
    public void setLlmShowThinking(boolean llmShowThinking) {
        this.llmShowThinking = llmShowThinking;
    }

    /**
     * 获取LLM Agent模式
     *
     * @return Agent模式序号
     */
    public int getLlmAgentMode() {
        return LLMAgentMode.fromOrdinal(this.llmAgentMode).ordinal();
    }

    /**
     * 设置LLM Agent模式
     *
     * @param llmAgentMode Agent模式序号
     */
    public void setLlmAgentMode(int llmAgentMode) {
        this.llmAgentMode = LLMAgentMode.fromOrdinal(llmAgentMode).ordinal();
    }

    /**
     * 获取LLM Agent编排策略
     *
     * @return 编排策略序号
     */
    public int getLlmAgentOrchestrationMode() {
        return LLMAgentOrchestrationMode.fromOrdinal(this.llmAgentOrchestrationMode).ordinal();
    }

    /**
     * 设置LLM Agent编排策略
     *
     * @param mode 编排策略序号
     */
    public void setLlmAgentOrchestrationMode(int mode) {
        this.llmAgentOrchestrationMode =
                LLMAgentOrchestrationMode.fromOrdinal(mode).ordinal();
    }

    /**
     * 获取LLM Agent最大并发数
     *
     * @return 最大并发数，0表示物理核心，-1表示无上限
     */
    public int getLlmAgentMaxConcurrency() {
        return LLMAgentConcurrency.normalize(
                this.llmAgentMaxConcurrency == null
                        ? LLMAgentConcurrency.PHYSICAL_CORES
                        : this.llmAgentMaxConcurrency);
    }

    /**
     * 设置LLM Agent最大并发数
     *
     * @param maxConcurrency 最大并发数，0表示物理核心，-1表示无上限
     */
    public void setLlmAgentMaxConcurrency(int maxConcurrency) {
        this.llmAgentMaxConcurrency = LLMAgentConcurrency.normalize(maxConcurrency);
    }

    /**
     * 获取LLM Agent最大计划步骤数
     *
     * @return 最大步骤数
     */
    public int getLlmAgentMaxSteps() {
        return LLMAgentStepLimit.normalize(
                this.llmAgentMaxSteps == null ? LLMAgentStepLimit.DEFAULT : this.llmAgentMaxSteps);
    }

    /**
     * 设置LLM Agent最大计划步骤数
     *
     * @param maxSteps 最大步骤数
     */
    public void setLlmAgentMaxSteps(int maxSteps) {
        this.llmAgentMaxSteps = LLMAgentStepLimit.normalize(maxSteps);
    }

    /**
     * 获取LLM Agent失败策略
     *
     * @return 失败策略序号
     */
    public int getLlmAgentFailurePolicy() {
        return LLMAgentFailurePolicy.fromOrdinal(this.llmAgentFailurePolicy).ordinal();
    }

    /**
     * 设置LLM Agent失败策略
     *
     * @param failurePolicy 失败策略序号
     */
    public void setLlmAgentFailurePolicy(int failurePolicy) {
        this.llmAgentFailurePolicy =
                LLMAgentFailurePolicy.fromOrdinal(failurePolicy).ordinal();
    }

    /**
     * 获取LLM Skill脚本模式
     *
     * @return 脚本模式
     */
    public int getLlmSkillScriptMode() {
        return LLMSkillScriptMode.fromOrdinal(this.llmSkillScriptMode).ordinal();
    }

    /**
     * 设置LLM Skill脚本模式
     *
     * @param scriptMode 脚本模式序号
     */
    public void setLlmSkillScriptMode(int scriptMode) {
        this.llmSkillScriptMode = LLMSkillScriptMode.fromOrdinal(scriptMode).ordinal();
    }

    /**
     * 获取LLM当前选择的模型
     *
     * @return 模型名称
     */
    public String getLlmModel() {
        return this.llmModel;
    }

    /**
     * 设置LLM当前选择的模型
     *
     * @param llmModel 模型名称
     */
    public void setLlmModel(String llmModel) {
        this.llmModel = llmModel == null ? null : llmModel.trim();
    }

    /**
     * 获取LLM当前选择的用户提示词id
     *
     * @return 提示词id
     */
    public String getLlmPromptUid() {
        return this.llmPromptUid;
    }

    /**
     * 设置LLM当前选择的用户提示词id
     *
     * @param llmPromptUid 提示词id
     */
    public void setLlmPromptUid(String llmPromptUid) {
        this.llmPromptUid = StringUtil.isBlank(llmPromptUid)
                ? null
                : llmPromptUid.trim();
    }

    /**
     * 获取LLM当前使用的供应商id
     *
     * @return 供应商id
     */
    public String getLlmProviderUid() {
        return this.llmProviderUid;
    }

    /**
     * 设置LLM当前使用的供应商id
     *
     * @param llmProviderUid 供应商id
     */
    public void setLlmProviderUid(String llmProviderUid) {
        this.llmProviderUid = llmProviderUid;
    }

    /**
     * 是否启用LLM流式传输
     *
     * @return 是否启用
     */
    public boolean isLlmStreaming() {
        return this.llmStreaming == null || this.llmStreaming;
    }

    /**
     * 设置是否启用LLM流式传输
     *
     * @param llmStreaming 是否启用
     */
    public void setLlmStreaming(boolean llmStreaming) {
        this.llmStreaming = llmStreaming;
    }

    /**
     * 获取LLM消息上限
     *
     * @return 消息上限
     */
    public int getLlmMaxMessages() {
        if (this.llmMaxMessages == null) {
            return LLMParameterUtil.DEFAULT_MAX_MESSAGES;
        }
        return LLMParameterUtil.normalizeMaxMessages(this.llmMaxMessages);
    }

    /**
     * 设置LLM消息上限
     *
     * @param llmMaxMessages 消息上限
     */
    public void setLlmMaxMessages(int llmMaxMessages) {
        this.llmMaxMessages = LLMParameterUtil.normalizeMaxMessages(llmMaxMessages);
    }

    /**
     * 获取LLM单次响应最大输出Token数
     *
     * @return 最大输出Token数
     */
    public int getLlmMaxOutputTokens() {
        return LLMParameterUtil.normalizeMaxOutputTokens(
                this.llmMaxOutputTokens == null
                        ? LLMParameterUtil.DEFAULT_MAX_OUTPUT_TOKENS
                        : this.llmMaxOutputTokens);
    }

    /**
     * 设置LLM单次响应最大输出Token数
     *
     * @param llmMaxOutputTokens 最大输出Token数
     */
    public void setLlmMaxOutputTokens(int llmMaxOutputTokens) {
        this.llmMaxOutputTokens = LLMParameterUtil.normalizeMaxOutputTokens(llmMaxOutputTokens);
    }

    /**
     * 获取LLM执行模式
     *
     * @return 执行模式序号
     */
    public int getLlmExecutionMode() {
        if (this.llmExecutionMode == null) {
            return LLMExecutionMode.APPROVE.ordinal();
        }
        return LLMExecutionMode.fromOrdinal(this.llmExecutionMode).ordinal();
    }

    /**
     * 设置LLM执行模式
     *
     * @param llmExecutionMode 执行模式序号
     */
    public void setLlmExecutionMode(int llmExecutionMode) {
        this.llmExecutionMode = LLMExecutionMode.fromOrdinal(llmExecutionMode).ordinal();
    }

    /**
     * 获取LLM工具访问模式
     *
     * @return 工具访问模式序号
     */
    public int getLlmToolAccessMode() {
        return LLMToolAccessMode.fromOrdinal(
                this.llmToolAccessMode == null
                        ? LLMToolAccessMode.SESSION_WITH_LOCAL.ordinal()
                        : this.llmToolAccessMode).ordinal();
    }

    /**
     * 设置LLM工具访问模式
     *
     * @param llmToolAccessMode 工具访问模式序号
     */
    public void setLlmToolAccessMode(int llmToolAccessMode) {
        this.llmToolAccessMode = LLMToolAccessMode.fromOrdinal(llmToolAccessMode).ordinal();
    }

    /**
     * 获取LLM请求超时时间（分钟）
     *
     * @return 超时时间，0表示无限制
     */
    public int getLlmTimeoutMinutes() {
        return LLMRequestTimeout.fromMinutes(this.llmTimeoutMinutes).getMinutes();
    }

    /**
     * 设置LLM请求超时时间（分钟）
     *
     * @param llmTimeoutMinutes 超时时间，0表示无限制
     */
    public void setLlmTimeoutMinutes(int llmTimeoutMinutes) {
        this.llmTimeoutMinutes = LLMRequestTimeout.fromMinutes(llmTimeoutMinutes).getMinutes();
    }

    @Override
    public void copy(Object o) {
        super.copy(o);
        if (o instanceof ShellSetting setting) {
            this.x11Path = setting.x11Path;
            //            this.efficiencyMode = setting.efficiencyMode;
            this.layout = setting.layout;
            this.graphicMode = setting.graphicMode;
            this.memoryMode = setting.memoryMode;
            this.showTabIndex = setting.showTabIndex;
            this.showColumnType = setting.showColumnType;
            this.showColumnComment = setting.showColumnComment;
            this.syncShortcut = setting.syncShortcut;
            this.connectShowType = setting.connectShowType;
            //            this.enableShortcutKey = setting.enableShortcutKey;
            //            this.shortcutKeyConfig = setting.shortcutKeyConfig;
            this.connectShowMoreInfo = setting.connectShowMoreInfo;
            this.hiddenLeftAfterConnected = setting.hiddenLeftAfterConnected;
            // 大模型
            this.llmStreaming = setting.llmStreaming;
            this.llmProviderUid = setting.llmProviderUid;
            this.llmModel = setting.llmModel;
            this.llmPromptUid = setting.llmPromptUid;
            this.llmMaxMessages = setting.llmMaxMessages;
            this.llmMaxOutputTokens = setting.llmMaxOutputTokens;
            this.llmThinkingLevel = setting.llmThinkingLevel;
            this.llmShowThinking = setting.llmShowThinking;
            this.llmAgentMode = setting.llmAgentMode;
            this.llmAgentOrchestrationMode = setting.llmAgentOrchestrationMode;
            this.llmAgentMaxConcurrency = setting.llmAgentMaxConcurrency;
            this.llmAgentMaxSteps = setting.llmAgentMaxSteps;
            this.llmAgentFailurePolicy = setting.llmAgentFailurePolicy;
            this.llmSkillScriptMode = setting.llmSkillScriptMode;
            this.llmExecutionMode = setting.llmExecutionMode;
            this.llmToolAccessMode = setting.llmToolAccessMode;
            this.llmTimeoutMinutes = setting.llmTimeoutMinutes;
            // 终端
            this.termBeep = setting.termBeep;
            this.termType = setting.termType;
            this.terminalEngine = setting.terminalEngine;
            this.termRefreshRate = setting.termRefreshRate;
            this.termCursorStyle = setting.termCursorStyle;
            this.termCursorBlinks = setting.termCursorBlinks;
            this.termMaxLineCount = setting.termMaxLineCount;
            this.termParseHyperlink = setting.termParseHyperlink;
            this.termCopyOnSelected = setting.termCopyOnSelected;
            this.termUseAntialiasing = setting.termUseAntialiasing;
            this.termBackgroundImage = setting.termBackgroundImage;
            this.windowBackgroundImage = setting.windowBackgroundImage;
            this.windowBackgroundOpacity = setting.windowBackgroundOpacity;
            this.windowBackgroundFillMode = setting.windowBackgroundFillMode;
            this.enableBackgroundImage = setting.enableBackgroundImage;
            this.windowBackgroundCarousel = setting.windowBackgroundCarousel;
            this.windowBackgroundCarouselInterval = setting.windowBackgroundCarouselInterval;
            this.windowBackgroundCarouselFile = setting.windowBackgroundCarouselFile;
            this.windowBackgroundCarouselTime = setting.windowBackgroundCarouselTime;
            this.versionCheckReminder = setting.versionCheckReminder;
            this.versionCheckLastRemindTime = setting.versionCheckLastRemindTime;
            // redis
            this.rowPageLimit = setting.rowPageLimit;
            this.keyLoadLimit = setting.keyLoadLimit;
            // zookeeper
            this.loadMode = setting.loadMode;
            this.viewport = setting.viewport;
            //            this.authMode = setting.authMode;
            this.nodeLoadLimit = setting.nodeLoadLimit;
            this.zkContentViewport = setting.zkContentViewport;
            // etcd
            this.etcdViewport = setting.etcdViewport;
            // xserver
            this.x11Glx = setting.x11Glx;
            this.x11Port = setting.x11Port;
            this.x11Auth = setting.x11Auth;
            this.x11Local = setting.x11Local;
            this.x11FocusOnClick = setting.x11FocusOnClick;
            this.x11SingleWindow = setting.x11SingleWindow;
        }
    }

    // public boolean isShowHiddenFile() {
    //     return this.showHiddenFile == null || BooleanUtil.isTrue(this.showHiddenFile);
    // }

    /**
     * 获取x11目录
     *
     * @return x11目录
     */
    @Deprecated
    public String x11Path() {
        if (StringUtil.isNotBlank(this.x11Path)) {
            return this.x11Path;
        }
        if (OSUtil.isMacOS()) {
            return "/opt/X11";
        }
        if (OSUtil.isWindows()) {
            return "C:/Program Files/VcXsrv";
        }
        return "";
    }

    /**
     * 获取x11可执行文件
     *
     * @return x11可执行文件
     */
    @Deprecated
    public String[] x11Binary() {
        if (OSUtil.isMacOS()) {
            return new String[]{"startx"};
        }
        if (OSUtil.isWindows()) {
            return new String[]{"vcxsrv.exe", "XWin_MobaX.exe", "XWin.exe"};
        }
        return null;
    }

    /**
     * 获取x11目录
     */
    @Deprecated
    public String getX11Path() {
        return x11Path;
    }

    /**
     * 设置x11目录
     *
     * @param x11Path x11路径
     */
    @Deprecated
    public void setX11Path(String x11Path) {
        this.x11Path = x11Path;
    }

    // public boolean getShowHiddenFile() {
    //     return showHiddenFile;
    // }
    //
    // public void setShowHiddenFile(Boolean showHiddenFile) {
    //     this.showHiddenFile = showHiddenFile;
    // }

    /**
     * 获取x11工作目录
     *
     * @return x11工作目录
     */
    @Deprecated
    public String x11WorkDir() {
        String x11Path = this.x11Path();
        if (StringUtil.isBlank(x11Path)) {
            return null;
        }
        if (OSUtil.isMacOS()) {
            return x11Path + "/bin/";
        }
        if (OSUtil.isWindows()) {
            return x11Path;
        }
        return null;
    }

    /**
     * 获取终端背景图片
     *
     * @deprecated 终端背景图已由主窗口背景图统一替代，后续版本将移除。
     */
    @Deprecated
    public String getTermBackgroundImage() {
        return termBackgroundImage;
    }

    /**
     * 设置终端背景图片
     *
     * @param termBackgroundImage termBackground图片
     * @deprecated 终端背景图已由主窗口背景图统一替代，后续版本将移除。
     */
    @Deprecated
    public void setTermBackgroundImage(String termBackgroundImage) {
        this.termBackgroundImage = termBackgroundImage;
    }

    /**
     * 获取主窗口背景图片
     */
    public String getWindowBackgroundImage() {
        return this.windowBackgroundImage;
    }

    /**
     * 设置主窗口背景图片
     *
     * @param windowBackgroundImage 窗口Background图片
     */
    public void setWindowBackgroundImage(String windowBackgroundImage) {
        this.windowBackgroundImage = windowBackgroundImage;
    }

    /**
     * 获取主窗口背景图片透明度
     */
    public int getWindowBackgroundOpacity() {
        return this.windowBackgroundOpacity == null ? 75 : this.windowBackgroundOpacity;
    }

    /**
     * 设置主窗口背景图片透明度
     *
     * @param windowBackgroundOpacity 窗口BackgroundOpacity
     */
    public void setWindowBackgroundOpacity(int windowBackgroundOpacity) {
        this.windowBackgroundOpacity = windowBackgroundOpacity;
    }

    /**
     * 获取主窗口背景图片填充模式标识
     *
     * @return 填充模式标识（stretch/fit/center/tile）
     */
    public String getWindowBackgroundFillMode() {
        return ShellBackgroundFillMode.of(this.windowBackgroundFillMode).id();
    }

    /**
     * 设置主窗口背景图片填充模式标识
     *
     * @param windowBackgroundFillMode 填充模式标识
     */
    public void setWindowBackgroundFillMode(String windowBackgroundFillMode) {
        this.windowBackgroundFillMode = ShellBackgroundFillMode.of(windowBackgroundFillMode).id();
    }

    /**
     * 是否启用背景图
     */
    public boolean isEnableBackgroundImage() {
        return this.enableBackgroundImage != null && this.enableBackgroundImage;
    }

    /**
     * 设置是否启用背景图
     *
     * @param enableBackgroundImage enableBackground图片
     */
    public void setEnableBackgroundImage(boolean enableBackgroundImage) {
        this.enableBackgroundImage = enableBackgroundImage;
    }

    /**
     * 是否启用背景图轮播
     */
    public boolean isWindowBackgroundCarousel() {
        return BooleanUtil.isTrue(this.windowBackgroundCarousel);
    }

    /**
     * 设置是否启用背景图轮播
     *
     * @param windowBackgroundCarousel 是否启用轮播
     */
    public void setWindowBackgroundCarousel(boolean windowBackgroundCarousel) {
        this.windowBackgroundCarousel = windowBackgroundCarousel;
    }

    /**
     * 获取背景图轮播间隔（秒）
     */
    public int getWindowBackgroundCarouselInterval() {
        return ShellBackgroundImageUtil.normalizeCarouselInterval(this.windowBackgroundCarouselInterval);
    }

    /**
     * 设置背景图轮播间隔（秒），超出范围时自动修正
     *
     * @param windowBackgroundCarouselInterval 轮播间隔（秒）
     */
    public void setWindowBackgroundCarouselInterval(int windowBackgroundCarouselInterval) {
        this.windowBackgroundCarouselInterval = ShellBackgroundImageUtil.normalizeCarouselInterval(windowBackgroundCarouselInterval);
    }

    /**
     * 获取当前轮播的背景图片路径
     */
    public String getWindowBackgroundCarouselFile() {
        return this.windowBackgroundCarouselFile;
    }

    /**
     * 设置当前轮播的背景图片路径
     *
     * @param windowBackgroundCarouselFile 当前轮播图片路径
     */
    public void setWindowBackgroundCarouselFile(String windowBackgroundCarouselFile) {
        this.windowBackgroundCarouselFile = windowBackgroundCarouselFile;
    }

    /**
     * 获取当前轮播背景图片的开始时间（epoch millis）
     */
    public Long getWindowBackgroundCarouselTime() {
        return this.windowBackgroundCarouselTime;
    }

    /**
     * 设置当前轮播背景图片的开始时间（epoch millis）
     *
     * @param windowBackgroundCarouselTime 当前轮播时间
     */
    public void setWindowBackgroundCarouselTime(Long windowBackgroundCarouselTime) {
        this.windowBackgroundCarouselTime = windowBackgroundCarouselTime;
    }

    /**
     * 背景图片是否为本地文件夹
     */
    @JSONField(serialize = false, deserialize = false)
    public boolean isWindowBackgroundImageDirectory() {
        return ShellBackgroundImageUtil.isDirectory(this.windowBackgroundImage);
    }

    /**
     * 获取终端类型
     */
    public String getTermType() {
        return termType;
    }

    /**
     * 设置终端类型
     *
     * @param termType term类型
     */
    public void setTermType(String termType) {
        this.termType = termType;
    }

    /**
     * 获取终端引擎
     */
    public String getTerminalEngine() {
        if (StringUtil.isBlank(this.terminalEngine)) {
            return TtyTerminalEngine.getDefaultEngine().id();
        }
        return this.terminalEngine;
    }

    /**
     * 设置终端引擎
     *
     * @param terminalEngine 终端Engine
     */
    public void setTerminalEngine(String terminalEngine) {
        this.terminalEngine = terminalEngine;
    }

    /**
     * 是否终端蜂鸣声
     */
    public boolean isTermBeep() {
        return termBeep == null || termBeep;
    }

    /**
     * 设置是否终端蜂鸣声
     *
     * @param termBeep termBeep
     */
    public void setTermBeep(boolean termBeep) {
        this.termBeep = termBeep;
    }

    /**
     * 获取终端光标样式
     */
    public int getTermCursorStyle() {
        return termCursorStyle;
    }

    /**
     * 设置终端光标样式
     *
     * @param termCursorStyle termCursorStyle
     */
    public void setTermCursorStyle(int termCursorStyle) {
        this.termCursorStyle = termCursorStyle;
    }

    /**
     * 获取终端光标闪烁
     */
    public int getTermCursorBlinks() {
        return termCursorBlinks == null ? 500 : termCursorBlinks;
    }

    /**
     * 设置终端光标闪烁
     *
     * @param termCursorBlinks termCursorBlinks
     */
    public void setTermCursorBlinks(Integer termCursorBlinks) {
        this.termCursorBlinks = termCursorBlinks;
    }

    /**
     * 获取终端最大行数
     */
    public Integer getTermMaxLineCount() {
        return termMaxLineCount == null ? 5000 : termMaxLineCount;
    }

    /**
     * 设置终端最大行数
     *
     * @param termMaxLineCount term最大值行数量
     */
    public void setTermMaxLineCount(Integer termMaxLineCount) {
        this.termMaxLineCount = termMaxLineCount;
    }

    /**
     * 是否终端选中时复制
     */
    public boolean isTermCopyOnSelected() {
        return BooleanUtil.isTrue(this.termCopyOnSelected);
    }

    /**
     * 设置是否终端选中时复制
     *
     * @param termCopyOnSelected term复制OnSelected
     */
    public void setTermCopyOnSelected(boolean termCopyOnSelected) {
        this.termCopyOnSelected = termCopyOnSelected;
    }

    /**
     * 是否终端鼠标中键粘贴
     */
    @Deprecated
    public boolean isTermPasteByMiddle() {
        return this.termPasteByMiddle == null || this.termPasteByMiddle;
    }

    /**
     * 设置是否终端鼠标中键粘贴
     *
     * @param termPasteByMiddle termPasteByMiddle
     */
    @Deprecated
    public void setTermPasteByMiddle(boolean termPasteByMiddle) {
        this.termPasteByMiddle = termPasteByMiddle;
    }

    /**
     * 获取终端刷新率
     */
    public Integer getTermRefreshRate() {
        return termRefreshRate == null || termRefreshRate <= 0 ? -1 : termRefreshRate;
    }

    /**
     * 设置终端刷新率
     *
     * @param termRefreshRate termRefresh比率
     */
    public void setTermRefreshRate(Integer termRefreshRate) {
        this.termRefreshRate = termRefreshRate;
    }

    /**
     * 是否终端使用抗锯齿
     */
    public boolean isTermUseAntialiasing() {
        return termUseAntialiasing == null ? Boolean.TRUE : termUseAntialiasing;
    }

    /**
     * 获取终端是否使用抗锯齿
     */
    public boolean getTermUseAntialiasing() {
        return termUseAntialiasing;
    }

    /**
     * 设置终端是否使用抗锯齿
     *
     * @param termUseAntialiasing termUseAntialiasing
     */
    public void setTermUseAntialiasing(boolean termUseAntialiasing) {
        this.termUseAntialiasing = termUseAntialiasing;
    }

    //    public boolean isEfficiencyMode() {
    //        return this.efficiencyMode == null || BooleanUtil.isTrue(this.efficiencyMode);
    //    }
    //
    //    public void setEfficiencyMode(boolean efficiencyMode) {
    //        this.efficiencyMode = efficiencyMode;
    //    }

    /**
     * 是否终端解析超链接
     */
    public boolean isTermParseHyperlink() {
        return termParseHyperlink == null ? Boolean.TRUE : termParseHyperlink;
    }

    /**
     * 设置是否终端解析超链接
     *
     * @param termParseHyperlink termParseHyperlink
     */
    public void setTermParseHyperlink(boolean termParseHyperlink) {
        this.termParseHyperlink = termParseHyperlink;
    }

    // public boolean isSshShowFile() {
    //     return this.sshShowFile == null || this.sshShowFile;
    // }
    //
    // public void setSshShowFile(Boolean sshShowFile) {
    //     this.sshShowFile = sshShowFile;
    // }
    //
    // public boolean isSshServerMonitor() {
    //     return BooleanUtil.isTrue(this.sshServerMonitor);
    // }
    //
    // public void setSshServerMonitor(Boolean sshServerMonitor) {
    //     this.sshServerMonitor = sshServerMonitor;
    // }
    //
    // public boolean isSshFollowTerminalDir() {
    //     return BooleanUtil.isTrue(this.sshFollowTerminalDir);
    // }
    //
    // public void setSshFollowTerminalDir(boolean sshFollowTerminalDir) {
    //     this.sshFollowTerminalDir = sshFollowTerminalDir;
    // }

    /**
     * 是否连接显示类型
     */
    public boolean isConnectShowType() {
        return this.connectShowType == null || this.connectShowType;
    }

    /**
     * 设置是否连接显示类型
     *
     * @param connectShowType connectShow类型
     */
    public void setConnectShowType(Boolean connectShowType) {
        this.connectShowType = connectShowType;
    }

    /**
     * 是否连接显示更多信息
     */
    public boolean isConnectShowMoreInfo() {
        return BooleanUtil.isTrue(this.connectShowMoreInfo);
    }

    /**
     * 设置是否连接显示更多信息
     *
     * @param connectShowMoreInfo connectShowMore信息
     */
    public void setConnectShowMoreInfo(boolean connectShowMoreInfo) {
        this.connectShowMoreInfo = connectShowMoreInfo;
    }

    /**
     * zookeeper 节点加载
     * 0|null 加载一级节点
     * 1 加载所有节点
     * 2 仅加载根节点
     */
    @Column
    private Byte loadMode;

    /**
     * zookeeper 节点视图
     * 0|null 节点名称
     * 1 节点路径
     */
    @Column
    private Byte viewport;

    /**
     * etcd 节点视图
     * 0|null 节点名称
     * 1 节点路径
     */
    @Column
    private Byte etcdViewport;

    /**
     * zookeeper 内容视图
     * 0|null list
     * 1 tree
     */
    @Deprecated
    @Column
    private Byte zkContentViewport;

    //    /**
    //     * zookeeper 节点认证
    //     * 0|null 自动认证
    //     * 1 不自动认证
    //     */
    //    @Column
    //    @Deprecated
    //    private Byte authMode;

    /**
     * zookeeper 节点加载限制
     * 0 无限制
     */
    @Column
    private Integer nodeLoadLimit;

    /**
     * 数据库记录加载限制
     */
    @Column
    private Integer recordPageLimit;

    //    /**
    //     * zookeeper 是否自动认证
    //     *
    //     * @return 结果
    //     */
    //    @JSONField(serialize = false, deserialize = false)
    //    public boolean isAutoAuth() {
    //        return this.authMode == null || this.authMode == 0;
    //    }

    /**
     * zookeeper 是否加载所有节点
     *
     * @return 结果
     */
    @JSONField(serialize = false, deserialize = false)
    public boolean isLoadAll() {
        return this.loadMode != null && this.loadMode == 1;
    }

    /**
     * zookeeper 是否显示节点名称
     *
     * @return 结果
     */
    @JSONField(serialize = false, deserialize = false)
    public boolean isShowNodeName() {
        return this.viewport != null && this.viewport == 0;
    }

    /**
     * zookeeper 是否显示节点路径
     *
     * @return 结果
     */
    @JSONField(serialize = false, deserialize = false)
    public boolean isShowNodePath() {
        return this.viewport == null || this.viewport == 1;
    }

    /**
     * etcd 是否显示节点名称
     *
     * @return 结果
     */
    @JSONField(serialize = false, deserialize = false)
    public boolean isShowEtcdNodeName() {
        return this.etcdViewport != null && this.etcdViewport == 0;
    }

    /**
     * etcd 是否显示节点路径
     *
     * @return 结果
     */
    @JSONField(serialize = false, deserialize = false)
    public boolean isShowEtcdNodePath() {
        return this.etcdViewport == null || this.etcdViewport == 1;
    }

    /**
     * zookeeper 是否加载一级节点
     *
     * @return 结果
     */
    @JSONField(serialize = false, deserialize = false)
    public boolean isLoadFirst() {
        return this.loadMode == null || this.loadMode == 0;
    }

    /**
     * zookeeper 是否仅加载根节点
     *
     * @return 结果
     */
    @JSONField(serialize = false, deserialize = false)
    public boolean isLoadRoot() {
        return this.loadMode != null && this.loadMode == 2;
    }

    /**
     * zookeeper 获取节点加载限制
     *
     * @return 节点加载限制
     */
    @JSONField(serialize = false, deserialize = false)
    public int nodeLoadLimit() {
        return this.nodeLoadLimit == null ? 1000 : this.nodeLoadLimit;
    }

    /**
     * 获取节点加载模式
     */
    public Byte getLoadMode() {
        return loadMode;
    }

    /**
     * 设置节点加载模式
     *
     * @param loadMode 加载模式
     */
    public void setLoadMode(Byte loadMode) {
        this.loadMode = loadMode;
    }

    /**
     * 获取节点视图
     */
    public Byte getViewport() {
        return viewport;
    }

    /**
     * 设置节点视图
     *
     * @param viewport 参数
     */
    public void setViewport(Byte viewport) {
        this.viewport = viewport;
    }

    /**
     * 获取etcd节点视图
     *
     * @return 结果
     */
    public Byte getEtcdViewport() {
        return etcdViewport;
    }

    /**
     * 设置etcd节点视图
     *
     * @param etcdViewport 参数
     */
    public void setEtcdViewport(Byte etcdViewport) {
        this.etcdViewport = etcdViewport;
    }

    /**
     * 获取zk内容视图
     *
     * @deprecated zk 已移除列表模式
     */
    @Deprecated
    public Byte getZkContentViewportViewport() {
        return zkContentViewport;
    }

    /**
     * 设置zk内容视图
     *
     * @param zkContentViewport zkContentViewport
     * @deprecated zk 已移除列表模式
     */
    @Deprecated
    public void setZkContentViewport(Byte zkContentViewport) {
        this.zkContentViewport = zkContentViewport;
    }

    /**
     * zookeeper 是否list视图
     *
     * @return 结果
     * @deprecated zk 已移除列表模式
     */
    @Deprecated
    @JSONField(serialize = false, deserialize = false)
    public boolean isZkContentListViewport() {
        return zkContentViewport == null || zkContentViewport == 0;
    }

    /**
     * zookeeper 是否tree视图
     *
     * @return 结果
     * @deprecated zk 已移除列表模式
     */
    @Deprecated
    @JSONField(serialize = false, deserialize = false)
    public boolean isZkContentTreeViewport() {
        return zkContentViewport != null && zkContentViewport == 1;
    }

    //
    //    public Byte getAuthMode() {
    //        return authMode;
    //    }
    //
    //    public void setAuthMode(Byte authMode) {
    //        this.authMode = authMode;
    //    }

    /**
     * 获取节点加载限制
     */
    public Integer getNodeLoadLimit() {
        return nodeLoadLimit;
    }

    /**
     * 设置节点加载限制
     *
     * @param nodeLoadLimit 节点加载限制
     */
    public void setNodeLoadLimit(Integer nodeLoadLimit) {
        this.nodeLoadLimit = nodeLoadLimit;
    }

    /**
     * 获取同步id
     */
    public String getSyncId() {
        return syncId;
    }

    /**
     * 设置同步id
     *
     * @param syncId sync标识
     */
    public void setSyncId(String syncId) {
        this.syncId = syncId;
    }

    /**
     * 获取上次自动提醒时间
     *
     * @return 上次自动提醒时间（epoch millis）
     */
    public Long getVersionCheckLastRemindTime() {
        return versionCheckLastRemindTime;
    }

    /**
     * 设置上次自动提醒时间
     *
     * @param versionCheckLastRemindTime 上次自动提醒时间（epoch millis）
     */
    public void setVersionCheckLastRemindTime(Long versionCheckLastRemindTime) {
        this.versionCheckLastRemindTime = versionCheckLastRemindTime;
    }

    /**
     * 获取新版本提醒方式
     *
     * @return 提醒方式：always/day/week/month/off
     */
    public String getVersionCheckReminder() {
        return versionCheckReminder;
    }

    /**
     * 设置新版本提醒方式
     *
     * @param versionCheckReminder 提醒方式：always/day/week/month/off
     */
    public void setVersionCheckReminder(String versionCheckReminder) {
        this.versionCheckReminder = versionCheckReminder;
    }

    /**
     * 获取同步时间
     */
    public Long getSyncTime() {
        return syncTime;
    }

    /**
     * 设置同步时间
     *
     * @param syncTime sync时间
     */
    public void setSyncTime(Long syncTime) {
        this.syncTime = syncTime;
    }

    /**
     * 获取同步类型
     */
    public String getSyncType() {
        return syncType;
    }

    /**
     * 设置同步类型
     *
     * @param syncType sync类型
     */
    public void setSyncType(String syncType) {
        this.syncType = syncType;
    }

    /**
     * 是否同步密钥
     */
    public boolean isSyncKey() {
        return syncKey == null || syncKey;
    }

    /**
     * 设置是否同步密钥
     *
     * @param syncKey sync键
     */
    public void setSyncKey(boolean syncKey) {
        this.syncKey = syncKey;
    }

    /**
     * 是否同步分组
     */
    public boolean isSyncGroup() {
        return syncGroup == null || syncGroup;
    }

    /**
     * 设置是否同步分组
     *
     * @param syncGroup sync组
     */
    public void setSyncGroup(boolean syncGroup) {
        this.syncGroup = syncGroup;
    }

    /**
     * 是否同步片段
     */
    public boolean isSyncSnippet() {
        return syncSnippet == null || syncSnippet;
    }

    /**
     * 设置是否同步片段
     *
     * @param syncSnippet syncSnippet
     */
    public void setSyncSnippet(boolean syncSnippet) {
        this.syncSnippet = syncSnippet;
    }

    /**
     * 是否同步连接
     */
    public boolean isSyncConnect() {
        return syncConnect == null || syncConnect;
    }

    /**
     * 设置是否同步连接
     *
     * @param syncConnect syncConnect
     */
    public void setSyncConnect(boolean syncConnect) {
        this.syncConnect = syncConnect;
    }

    /**
     * 是否同步快捷键
     */
    public boolean isSyncShortcut() {
        return this.syncShortcut == null || this.syncShortcut;
    }

    /**
     * 设置是否同步快捷键
     *
     * @param syncShortcut syncShortcut
     */
    public void setSyncShortcut(boolean syncShortcut) {
        this.syncShortcut = syncShortcut;
    }

    /**
     * 获取同步令牌
     */
    public String getSyncToken() {
        return syncToken;
    }

    /**
     * 设置同步令牌
     *
     * @param syncToken sync令牌
     */
    public void setSyncToken(String syncToken) {
        this.syncToken = syncToken;
    }

    /**
     * 是否gitee同步类型
     *
     * @return 结果
     */
    @JSONField(serialize = false, deserialize = false)
    public boolean isGiteeType() {
        return syncType == null || StringUtil.equalsIgnoreCase(syncType, "gitee");
    }

    /**
     * 是否github同步类型
     *
     * @return 结果
     */
    @JSONField(serialize = false, deserialize = false)
    public boolean isGithubType() {
        return StringUtil.equalsIgnoreCase(syncType, "github");
    }

    /**
     * 获取数据库记录加载限制
     */
    public int getRecordPageLimit() {
        return recordPageLimit == null ? 100 : recordPageLimit;
    }

    /**
     * 设置数据库记录加载限制
     *
     * @param recordPageLimit 记录Page限制
     */
    public void setRecordPageLimit(int recordPageLimit) {
        this.recordPageLimit = recordPageLimit;
    }

    //    /**
    //     * 是否启用快捷键
    //     */
    //    @Deprecated
    //    public boolean isEnableShortcutKey() {
    //        return this.enableShortcutKey == null || this.enableShortcutKey;
    //    }
    //
    //    /**
    //     * 设置是否启用快捷键
    //     */
    //    @Deprecated
    //    public void setEnableShortcutKey(boolean enableShortcutKey) {
    //        this.enableShortcutKey = enableShortcutKey;
    //    }
    //
    //    /**
    //     * 获取快捷键方案配置
    //     */
    //    @Deprecated
    //    public String getShortcutKeyConfig() {
    //        return this.shortcutKeyConfig;
    //    }
    //
    //    /**
    //     * 设置快捷键方案配置
    //     */
    //    @Deprecated
    //    public void setShortcutKeyConfig(String shortcutKeyConfig) {
    //        this.shortcutKeyConfig = shortcutKeyConfig;
    //    }

    /**
     * mongo记录每页限制
     */
    @Column
    private Integer mongoRecordPageLimit;

    /**
     * 设置mongo记录每页限制
     *
     * @param mongoRecordPageLimit mongo记录Page限制
     */
    public void setMongoRecordPageLimit(int mongoRecordPageLimit) {
        this.mongoRecordPageLimit = mongoRecordPageLimit;
    }

    /**
     * 获取mongo记录每页限制
     */
    public int getMongoRecordPageLimit() {
        if (this.mongoRecordPageLimit == null || this.mongoRecordPageLimit <= 0) {
            return 100;
        }
        return this.mongoRecordPageLimit;
    }

    /**
     * 终端背景图片是否失效
     *
     * @return 结果
     * @deprecated 终端背景图已由主窗口背景图统一替代，后续版本将移除。
     */
    @Deprecated
    @JSONField(serialize = false, deserialize = false)
    public boolean isTermBackgroundImageInvalid() {
        if (StringUtil.startWithAnyIgnoreCase(this.termBackgroundImage, "http", "https")) {
            return false;
        }
        if (FileUtil.exists(this.termBackgroundImage)) {
            return false;
        }
        return true;
    }

    /**
     * 获取终端背景图片url
     *
     * @return 终端背景图片url
     * @deprecated 终端背景图已由主窗口背景图统一替代，后续版本将移除。
     */
    @Deprecated
    @JSONField(serialize = false, deserialize = false)
    public String getTermBackgroundImageUrl() {
        // 处理图片
        if (StringUtil.isNotBlank(this.termBackgroundImage) && !StringUtil.startWithAnyIgnoreCase(this.termBackgroundImage, "http", "https")) {
            return ResourceUtil.getLocalFileUrl(this.termBackgroundImage);
        }
        return this.termBackgroundImage;
    }

    /**
     * 主窗口背景图片是否失效
     */
    @JSONField(serialize = false, deserialize = false)
    public boolean isWindowBackgroundImageInvalid() {
        if (StringUtil.isBlank(this.windowBackgroundImage)) {
            return true;
        }
        if (StringUtil.startWithAnyIgnoreCase(this.windowBackgroundImage, "http", "https")) {
            return false;
        }
        // 文件夹作为背景时，必须至少包含一张图片
        if (this.isWindowBackgroundImageDirectory()) {
            return !ShellBackgroundImageUtil.hasImages(new File(this.windowBackgroundImage));
        }
        if (FileUtil.exists(this.windowBackgroundImage)) {
            return false;
        }
        return true;
    }

    /**
     * 获取主窗口背景图片url（文件夹背景时返回当前轮播图片或排序后的第一张图片）
     */
    @JSONField(serialize = false, deserialize = false)
    public String getWindowBackgroundImageUrl() {
        if (StringUtil.isBlank(this.windowBackgroundImage)) {
            return this.windowBackgroundImage;
        }
        if (StringUtil.startWithAnyIgnoreCase(this.windowBackgroundImage, "http", "https")) {
            return this.windowBackgroundImage;
        }
        String path = this.windowBackgroundImage;
        if (this.isWindowBackgroundImageDirectory()) {
            File image = ShellBackgroundImageUtil.resolveImage(new File(path), this.windowBackgroundCarouselFile);
            if (image == null) {
                return "";
            }
            path = image.getAbsolutePath();
        }
        return ResourceUtil.getLocalFileUrl(path);
    }

    /**
     * 获取Graphic模式
     *
     * @return 获取到的Graphic模式
     */
    public int getGraphicMode() {
        return graphicMode == null ? 1 : graphicMode;
    }

    /**
     * 设置Graphic模式
     *
     * @param graphicMode graphic模式
     */
    public void setGraphicMode(int graphicMode) {
        this.graphicMode = graphicMode;
    }

    /**
     * 获取内存模式（0 标准，1 压缩，2 压缩+交换；null 默认 0）
     *
     * @return 内存模式
     */
    public int getMemoryMode() {
        return memoryMode != null && memoryMode >= 0 && memoryMode <= 2 ? memoryMode : 0;
    }

    /**
     * 设置内存模式（0 标准，1 压缩，2 压缩+交换）
     *
     * @param memoryMode 内存模式
     */
    public void setMemoryMode(int memoryMode) {
        this.memoryMode = memoryMode >= 0 && memoryMode <= 2 ? memoryMode : 0;
    }

    /**
     * 判断是否为X11Glx
     *
     * @return 是否满足条件
     */
    public boolean isX11Glx() {
        return x11Glx == null || x11Glx;
    }

    /**
     * 设置X11Glx
     *
     * @param x11Glx x11Glx
     */
    public void setX11Glx(boolean x11Glx) {
        this.x11Glx = x11Glx;
    }

    /**
     * 获取X11端口
     *
     * @return 获取到的X11端口
     */
    public int getX11Port() {
        return x11Port == null ? 6010 : x11Port;
    }

    /**
     * 设置X11端口
     *
     * @param x11Port x11端口
     */
    public void setX11Port(int x11Port) {
        this.x11Port = x11Port;
    }

    /**
     * 获取X11Auth
     *
     * @return 获取到的X11Auth
     */
    public String getX11Auth() {
        return x11Auth;
    }

    /**
     * 设置X11Auth
     *
     * @param x11Auth x11Auth
     */
    public void setX11Auth(String x11Auth) {
        this.x11Auth = x11Auth;
    }

    /**
     * 判断是否为X11Local
     *
     * @return 是否满足条件
     */
    public boolean isX11Local() {
        return x11Local == null || x11Glx;
    }

    /**
     * 设置X11Local
     *
     * @param x11Local x11Local
     */
    public void setX11Local(boolean x11Local) {
        this.x11Local = x11Local;
    }

    /**
     * 判断是否为X11Single窗口
     *
     * @return 是否满足条件
     */
    public boolean isX11SingleWindow() {
        return BooleanUtil.isTrue(x11SingleWindow);
    }

    /**
     * 设置X11Single窗口
     *
     * @param x11SingleWindow x11Single窗口
     */
    public void setX11SingleWindow(boolean x11SingleWindow) {
        this.x11SingleWindow = x11SingleWindow;
    }

    /**
     * 判断是否为X11FocusOnClick
     *
     * @return 是否满足条件
     */
    public boolean isX11FocusOnClick() {
        return BooleanUtil.isTrue(x11FocusOnClick);
    }

    /**
     * 设置X11FocusOnClick
     *
     * @param x11FocusOnClick x11FocusOnClick
     */
    public void setX11FocusOnClick(boolean x11FocusOnClick) {
        this.x11FocusOnClick = x11FocusOnClick;
    }

    /**
     * 是否开启了更新提醒。
     *
     * @return 是否开启
     */
    @JSONField(serialize = false, deserialize = false)
    public boolean isReminderEnabled() {
        String reminder = this.getVersionCheckReminder();
        return "always".equals(reminder)
                || "day".equals(reminder)
                || "week".equals(reminder)
                || "month".equals(reminder);
    }

}
