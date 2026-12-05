package cn.oyzh.easyshell.dto;

import cn.oyzh.common.dto.Project;
import cn.oyzh.common.json.JSONUtil;
import cn.oyzh.common.log.JulLog;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.domain.ShellGroup;
import cn.oyzh.easyshell.domain.ShellKey;
import cn.oyzh.easyshell.domain.ShellSnippet;
import cn.oyzh.easyshell.domain.ShellShortcut;
import com.alibaba.fastjson2.JSONObject;

import java.util.ArrayList;
import java.util.List;

/**
 * shell连接导出对象
 *
 * @author oyzh
 * @since 2025-03-03
 */
public class ShellDataExport {

    /**
     * 导出程序版本号
     */
    private String version;

    /**
     * 平台
     */
    private String platform;

    /**
     * 密钥
     */
    private List<ShellKey> keys;

    /**
     * 分组
     */
    private List<ShellGroup> groups;

    /**
     * 片段
     */
    private List<ShellSnippet> snippets;

    /**
     * 连接
     */
    private List<ShellConnect> connects;

    /**
     * 快捷键
     */
    private List<ShellShortcut> shortcuts;

    /**
     * 从shell连接数据生成
     *
     * @param shellConnects 连接列表
     * @return ShellDataExport
     */
    public static ShellDataExport fromConnects(List<ShellConnect> shellConnects) {
        ShellDataExport export = new ShellDataExport();
        Project project = Project.load();
        export.version = project.getVersion();
        export.connects = shellConnects;
        export.platform = System.getProperty("os.name");
        return export;
    }

    /**
     * 生成导出对象
     *
     * @return ShellDataExport
     */
    public static ShellDataExport of() {
        ShellDataExport export = new ShellDataExport();
        Project project = Project.load();
        export.version = project.getVersion();
        export.platform = System.getProperty("os.name");
        return export;
    }

    /**
     * 获取导出程序版本号
     */
    public String getVersion() {
        return version;
    }

    /**
     * 设置导出程序版本号
     *
     * @param version 版本
     */
    public void setVersion(String version) {
        this.version = version;
    }

    /**
     * 获取平台
     */
    public String getPlatform() {
        return platform;
    }

    /**
     * 设置平台
     *
     * @param platform 参数
     */
    public void setPlatform(String platform) {
        this.platform = platform;
    }

    /**
     * 获取密钥列表
     */
    public List<ShellKey> getKeys() {
        return keys;
    }

    /**
     * 设置密钥列表
     *
     * @param keys 参数
     */
    public void setKeys(List<ShellKey> keys) {
        this.keys = keys;
    }

    /**
     * 获取片段列表
     */
    public List<ShellSnippet> getSnippets() {
        return snippets;
    }

    /**
     * 设置片段列表
     *
     * @param snippets 参数
     */
    public void setSnippets(List<ShellSnippet> snippets) {
        this.snippets = snippets;
    }

    /**
     * 获取分组列表
     */
    public List<ShellGroup> getGroups() {
        return groups;
    }

    /**
     * 设置分组列表
     *
     * @param groups 参数
     */
    public void setGroups(List<ShellGroup> groups) {
        this.groups = groups;
    }

    /**
     * 获取连接列表
     */
    public List<ShellConnect> getConnects() {
        return connects;
    }

    /**
     * 设置连接列表
     *
     * @param connects 参数
     */
    public void setConnects(List<ShellConnect> connects) {
        this.connects = connects;
    }

    /**
     * 获取快捷键配置
     */
    public List<ShellShortcut> getShortcuts() {
        return this.shortcuts;
    }

    /**
     * 设置快捷键配置
     *
     * @param shortcuts 参数
     */
    public void setShortcuts(List<ShellShortcut> shortcuts) {
        this.shortcuts = shortcuts;
    }

    /**
     * 从json对象数据生成
     *
     * @param json json字符串
     * @return ShellDataExport
     */
    public static ShellDataExport fromJSON(String json) {
        if (JulLog.isInfoEnabled()) {
            JulLog.info("json: {}", json);
        }
        JSONObject object = JSONUtil.parseObject(json);
        ShellDataExport export = new ShellDataExport();
        export.connects = new ArrayList<>(12);
        export.version = object.getString("version");
        export.platform = object.getString("platform");
        export.keys = JSONUtil.toList(object, "keys", ShellKey.class);
        export.groups = JSONUtil.toList(object, "groups", ShellGroup.class);
        export.connects = JSONUtil.toList(object, "connects", ShellConnect.class);
        export.snippets = JSONUtil.toList(object, "snippets", ShellSnippet.class);
        export.shortcuts = JSONUtil.toList(object, "shortcuts", ShellShortcut.class);
        return export;
    }

    /**
     * 转成json字符串
     *
     * @return json字符串
     */
    public String toJSONString() {
        return JSONUtil.toJson(this);
    }
}
