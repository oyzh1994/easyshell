package cn.oyzh.easyshell.llm.session;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.common.util.UUIDUtil;
import cn.oyzh.easyshell.llm.LLMMessage;
import cn.oyzh.i18n.I18nResourceBundle;
import com.alibaba.fastjson2.JSON;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * LLM会话工具类
 *
 * @author oyzh
 * @since 2026-10-31
 */
public final class LLMSessionUtil {

    /**
     * 构造LLMSessionUtil实例
     */
    private LLMSessionUtil() {
    }

    /**
     * 新建会话
     *
     * @param tab 绑定的Tab
     * @return 会话
     */
    public static LLMSession newSession(LLMSessionTab tab) {
        LLMSession session = new LLMSession();
        session.setUid(UUIDUtil.uuidSimple());
        session.setSessionTabId(tab == null ? null : tab.getId());
        session.setConnectId(tab == null ? null : tab.getConnectId());
        session.setTitle(tab == null || StringUtil.isBlank(tab.getName()) ? untitled() : tab.getName());
        return session;
    }

    /**
     * 解析会话关联的连接名称
     *
     * @param session      会话
     * @param connectNames 连接id与名称映射
     * @return 连接名称，关联不到或默认会话返回null
     */
    public static String resolveConnectName(LLMSession session, Map<String, String> connectNames) {
        if (session == null || session.isTemporary() || connectNames == null
                || StringUtil.isBlank(session.getConnectId())) {
            return null;
        }
        String connectName = connectNames.get(session.getConnectId());
        return StringUtil.isBlank(connectName) ? null : connectName;
    }

    /**
     * 判断会话是否匹配连接筛选
     *
     * @param session     会话
     * @param connectId   连接id
     * @param defaultOnly 是否仅筛选默认会话
     * @return 是否匹配
     */
    public static boolean matchesConnectFilter(LLMSession session, String connectId, boolean defaultOnly) {
        if (session == null) {
            return false;
        }
        if (defaultOnly) {
            return StringUtil.isBlank(session.getConnectId());
        }
        if (StringUtil.isBlank(connectId)) {
            return true;
        }
        return StringUtil.equals(connectId, session.getConnectId());
    }

    /**
     * 获取会话显示标题
     *
     * @param session 会话
     * @return 显示标题
     */
    public static String getDisplayTitle(LLMSession session) {
        if (session == null || StringUtil.isBlank(session.getTitle())) {
            return untitled();
        }
        return session.getTitle();
    }

    /**
     * Creates a detached snapshot safe to persist asynchronously.
     *
     * @param session source session
     * @return detached session, or {@code null}
     */
    public static LLMSession snapshot(LLMSession session) {
        if (session == null) {
            return null;
        }
        LLMSession result = new LLMSession();
        result.setUid(session.getUid());
        result.setTitle(session.getTitle());
        result.setMessages(session.getMessages());
        result.setCompactionState(session.getCompactionState());
        result.setSessionTabId(session.getSessionTabId());
        result.setConnectId(session.getConnectId());
        result.setCreateTime(session.getCreateTime());
        result.setUpdateTime(session.getUpdateTime());
        result.setTokenUsageStats(session.getTokenUsageStats());
        return result;
    }

    /**
     * 获取未命名会话标题
     *
     * @return 未命名会话标题
     */
    public static String untitled() {
        return i18n("shell.llm.untitled", "Untitled");
    }

    /**
     * 获取会话过期提示
     *
     * @return 会话过期提示
     */
    public static String sessionExpired() {
        return i18n("shell.llm.sessionExpired", "Session expired");
    }

    /**
     * 获取会话历史标题
     *
     * @return 会话历史标题
     */
    public static String sessionHistory() {
        return i18n("shell.llm.sessionHistory", i18n("base.history", "History"));
    }

    /**
     * 获取新建会话确认提示
     *
     * @return 确认提示
     */
    public static String newSessionConfirm() {
        return i18n("shell.llm.newSessionConfirm", "Create a new session? The current session will be saved.");
    }

    /**
     * 获取i18n
     *
     * @param key 键
     * @param defaultValue 默认值值
     * @return 结果字符串
     */
    private static String i18n(String key, String defaultValue) {
        try {
            if (I18nResourceBundle.containsI18nKey(key)) {
                String value = I18nResourceBundle.i18nString(key);
                if (StringUtil.isNotBlank(value)) {
                    return value;
                }
            }
        } catch (Exception ignored) {
        }
        return defaultValue;
    }

    /**
     * 将消息列表序列化为JSON
     *
     * @param messages 消息列表
     * @return JSON
     */
    public static String toJson(List<LLMMessage> messages) {
        if (CollectionUtil.isEmpty(messages)) {
            return "[]";
        }
        List<LLMSessionMessage> items = new ArrayList<>(messages.size());
        for (LLMMessage message : messages) {
            if (message == null) {
                continue;
            }
            // 询问卡片仅运行时交互；历史中降级为可读的纯文本消息，避免重新加载后无法渲染。
            if (message.isAskUser()) {
                LLMMessage persisted = message.toPersistedAskUserMessage();
                if (persisted == null) {
                    continue;
                }
                message = persisted;
            }
            // 瞬时系统提示（如“压缩中”）不写入历史，避免会话重开后停在中间态。
            if (message.isSystem() && !message.isSystemPersistent()) {
                continue;
            }
            LLMSessionMessage item = new LLMSessionMessage();
            item.setMessageId(message.getMessageId());
            item.setType(message.getType());
            item.setTime(message.getTime());
            item.setMessage(message.getMessage());
            item.setDisplayMessage(message.getDisplayMessage());
            item.setThinking(message.getThinking());
            item.setThinkingCollapsed(message.isThinkingCollapsed());
            item.setAgentTrace(message.getAgentTrace());
            item.setModel(message.getModel());
            item.setSessionTabId(message.getSessionTabId());
            item.setSystemPersistent(message.isSystem() && message.isSystemPersistent());
            List<File> files = message.getFiles();
            if (!files.isEmpty()) {
                List<String> paths = new ArrayList<>(files.size());
                for (File file : files) {
                    paths.add(file.getAbsolutePath());
                }
                item.setFilePaths(paths);
                item.setFilePath(paths.getFirst());
            }
            items.add(item);
        }
        return JSON.toJSONString(items);
    }

    /**
     * 从JSON恢复消息列表
     *
     * @param json JSON
     * @return 消息列表
     */
    public static List<LLMMessage> fromJson(String json) {
        if (StringUtil.isBlank(json)) {
            return List.of();
        }
        try {
            List<LLMSessionMessage> items = JSON.parseArray(json, LLMSessionMessage.class);
            if (CollectionUtil.isEmpty(items)) {
                return List.of();
            }
            List<LLMMessage> messages = new ArrayList<>(items.size());
            for (LLMSessionMessage item : items) {
                if (item == null || item.getType() == null) {
                    continue;
                }
                LLMMessage message = new LLMMessage(item.getType(), item.getTime());
                if (StringUtil.isNotBlank(item.getMessageId())) {
                    message.setMessageId(item.getMessageId());
                }
                message.setMessage(item.getMessage());
                message.setDisplayMessage(item.getDisplayMessage());
                message.setThinking(item.getThinking());
                message.setThinkingCollapsed(item.getThinkingCollapsed() != null
                        ? item.getThinkingCollapsed()
                        : StringUtil.isNotBlank(item.getThinking())
                        || StringUtil.isNotBlank(item.getAgentTrace()));
                message.setAgentTrace(item.getAgentTrace());
                message.setModel(item.getModel());
                message.setSessionTabId(item.getSessionTabId());
                if (message.isSystem()) {
                    // 历史中的系统提示均为已完成事件；缺省按持久化处理以兼容早期数据。
                    message.setSystemPersistent(item.getSystemPersistent() == null
                            || item.getSystemPersistent());
                }
                List<String> paths = item.getFilePaths();
                if (paths != null && !paths.isEmpty()) {
                    List<File> restored = new ArrayList<>(paths.size());
                    for (String path : paths) {
                        if (StringUtil.isNotBlank(path)) {
                            restored.add(new File(path));
                        }
                    }
                    message.setFiles(restored);
                } else if (StringUtil.isNotBlank(item.getFilePath())) {
                    // 兼容仅包含 filePath 的历史会话
                    message.setFile(new File(item.getFilePath()));
                }
                messages.add(message);
            }
            return messages;
        } catch (Exception ex) {
            JulLog.warn("parse llm session messages fail", ex);
            return List.of();
        }
    }
}
