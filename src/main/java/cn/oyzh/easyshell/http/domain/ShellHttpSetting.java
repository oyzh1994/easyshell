package cn.oyzh.easyshell.http.domain;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.common.util.UUIDUtil;
import cn.oyzh.store.jdbc.Column;
import cn.oyzh.store.jdbc.PrimaryKey;
import cn.oyzh.store.jdbc.Table;

import java.io.Serializable;

/**
 * HTTP 工作区设置实体。
 *
 * @author oyzh
 * @since 2026-11-08
 */
@Table("t_http_setting")
public class ShellHttpSetting implements Serializable {

    public static final String VERSION_HTTP_1_1 = "HTTP/1.1";
    public static final String VERSION_HTTP_2 = "HTTP/2";

    /**
     * 数据id
     */
    @Column
    @PrimaryKey
    private String id = UUIDUtil.uuidSimple();

    /**
     * 所属连接id
     */
    @Column
    private String iid;

    /**
     * 默认请求超时秒数
     */
    @Column
    private int timeoutSeconds = 30;

    /**
     * HTTP 版本
     */
    @Column
    private String httpVersion = VERSION_HTTP_1_1;

    /**
     * 是否跟随重定向
     */
    @Column
    private Boolean followRedirects = true;

    /**
     * 是否校验 HTTPS 证书
     */
    @Column
    private Boolean verifySsl = true;

    /**
     * 是否自动美化 JSON
     */
    @Column
    private Boolean prettyJson = true;

    /**
     * 是否发送 no-cache 请求头
     */
    @Column
    private Boolean sendNoCacheHeader = true;

    /**
     * 最大响应大小，单位 MB
     */
    @Column
    private Integer maxResponseSizeMb = 50;

    /**
     * 当前环境id
     */
    @Column
    private String activeEnvironmentId;

    /**
     * 获取标识
     *
     * @return 获取到的标识
     */
    public String getId() {
        return id;
    }

    /**
     * 设置标识
     *
     * @param id 标识
     */
    public void setId(String id) {
        this.id = id;
    }

    /**
     * 获取Iid
     *
     * @return 获取到的Iid
     */
    public String getIid() {
        return iid;
    }

    /**
     * 设置Iid
     *
     * @param iid 参数
     */
    public void setIid(String iid) {
        this.iid = iid;
    }

    /**
     * 获取超时时间Seconds
     *
     * @return 获取到的超时时间Seconds
     */
    public int getTimeoutSeconds() {
        return this.timeoutSeconds <= 0 ? 30 : this.timeoutSeconds;
    }

    /**
     * 设置超时时间Seconds
     *
     * @param timeoutSeconds 超时时间Seconds
     */
    public void setTimeoutSeconds(int timeoutSeconds) {
        this.timeoutSeconds = timeoutSeconds;
    }

    /**
     * 获取Http版本
     *
     * @return 获取到的Http版本
     */
    public String getHttpVersion() {
        if (StringUtil.isBlank(this.httpVersion)
                || "HTTP_1_1".equalsIgnoreCase(this.httpVersion)
                || VERSION_HTTP_1_1.equalsIgnoreCase(this.httpVersion)) {
            return VERSION_HTTP_1_1;
        }
        if ("HTTP_2".equalsIgnoreCase(this.httpVersion)
                || VERSION_HTTP_2.equalsIgnoreCase(this.httpVersion)) {
            return VERSION_HTTP_2;
        }
        return VERSION_HTTP_1_1;
    }

    /**
     * 设置Http版本
     *
     * @param httpVersion http版本
     */
    public void setHttpVersion(String httpVersion) {
        this.httpVersion = httpVersion;
    }

    /**
     * 判断是否为FollowRedirects
     *
     * @return 是否满足条件
     */
    public boolean isFollowRedirects() {
        return this.followRedirects == null || this.followRedirects;
    }

    /**
     * 设置FollowRedirects
     *
     * @param followRedirects followRedirects
     */
    public void setFollowRedirects(boolean followRedirects) {
        this.followRedirects = followRedirects;
    }

    /**
     * 判断是否为VerifySsl
     *
     * @return 是否满足条件
     */
    public boolean isVerifySsl() {
        return this.verifySsl == null || this.verifySsl;
    }

    /**
     * 设置VerifySsl
     *
     * @param verifySsl verifySsl
     */
    public void setVerifySsl(boolean verifySsl) {
        this.verifySsl = verifySsl;
    }

    /**
     * 判断是否为SendNo缓存头信息
     *
     * @return 是否满足条件
     */
    public boolean isSendNoCacheHeader() {
        return this.sendNoCacheHeader == null || this.sendNoCacheHeader;
    }

    /**
     * 设置SendNo缓存头信息
     *
     * @param sendNoCacheHeader sendNo缓存头信息
     */
    public void setSendNoCacheHeader(boolean sendNoCacheHeader) {
        this.sendNoCacheHeader = sendNoCacheHeader;
    }

    /**
     * 判断是否为PrettyJSON
     *
     * @return 是否满足条件
     */
    public boolean isPrettyJson() {
        return this.prettyJson == null || this.prettyJson;
    }

    /**
     * 设置PrettyJSON
     *
     * @param prettyJson prettyJSON
     */
    public void setPrettyJson(boolean prettyJson) {
        this.prettyJson = prettyJson;
    }

    /**
     * 获取最大值响应大小Mb
     *
     * @return 获取到的最大值响应大小Mb
     */
    public int getMaxResponseSizeMb() {
        return this.maxResponseSizeMb == null || this.maxResponseSizeMb <= 0
                ? 50 : this.maxResponseSizeMb;
    }

    /**
     * 设置最大值响应大小Mb
     *
     * @param maxResponseSizeMb 最大值响应大小Mb
     */
    public void setMaxResponseSizeMb(int maxResponseSizeMb) {
        this.maxResponseSizeMb = maxResponseSizeMb;
    }

    /**
     * 获取ActiveEnvironment标识
     *
     * @return 获取到的ActiveEnvironment标识
     */
    public String getActiveEnvironmentId() {
        return activeEnvironmentId;
    }

    /**
     * 设置ActiveEnvironment标识
     *
     * @param activeEnvironmentId activeEnvironment标识
     */
    public void setActiveEnvironmentId(String activeEnvironmentId) {
        this.activeEnvironmentId = activeEnvironmentId;
    }

    /**
     * 复制设置，避免客户端持有可变对象。
     *
     * @return 设置副本
     */
    public ShellHttpSetting copy() {
        ShellHttpSetting copy = new ShellHttpSetting();
        copy.id = this.id;
        copy.iid = this.iid;
        copy.timeoutSeconds = this.getTimeoutSeconds();
        copy.httpVersion = this.getHttpVersion();
        copy.followRedirects = this.isFollowRedirects();
        copy.verifySsl = this.isVerifySsl();
        copy.prettyJson = this.isPrettyJson();
        copy.sendNoCacheHeader = this.isSendNoCacheHeader();
        copy.maxResponseSizeMb = this.getMaxResponseSizeMb();
        copy.activeEnvironmentId = this.activeEnvironmentId;
        return copy;
    }
}
