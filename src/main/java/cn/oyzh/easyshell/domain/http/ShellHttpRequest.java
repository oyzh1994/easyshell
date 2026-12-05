package cn.oyzh.easyshell.domain.http;

import cn.oyzh.common.json.JSONUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.common.util.UUIDUtil;
import cn.oyzh.easyshell.http.ShellHttpKeyValue;
import cn.oyzh.store.jdbc.Column;
import cn.oyzh.store.jdbc.PrimaryKey;
import cn.oyzh.store.jdbc.Table;
import com.alibaba.fastjson2.annotation.JSONField;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * HTTP 请求实体。
 *
 * @author oyzh
 * @since 2026-11-08
 */
@Table("t_http_request")
public class ShellHttpRequest implements Serializable {

    public static final String METHOD_GET = "GET";
    public static final String METHOD_POST = "POST";
    public static final String METHOD_PUT = "PUT";
    public static final String METHOD_PATCH = "PATCH";
    public static final String METHOD_DELETE = "DELETE";
    public static final String METHOD_HEAD = "HEAD";
    public static final String METHOD_OPTIONS = "OPTIONS";
    public static final String BODY_NONE = "none";
    public static final String BODY_RAW = "raw";
    public static final String BODY_FORM = "form";
    public static final String BODY_FORM_DATA = "formData";
    public static final String BODY_BINARY = "binary";
    public static final String AUTH_NONE = "none";
    public static final String AUTH_BASIC = "basic";
    public static final String AUTH_DIGEST = "digest";
    public static final String AUTH_OAUTH2 = "oauth2";
    public static final String AUTH_BEARER = "bearer";
    public static final String AUTH_API_KEY = "apiKey";
    public static final String PLACEMENT_HEADER = "header";
    public static final String PLACEMENT_QUERY = "query";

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
     * 所属集合id
     */
    @Column
    private String collectionId;

    /**
     * 请求名称
     */
    @Column
    private String name = "";

    /**
     * HTTP 方法
     */
    @Column
    private String method = METHOD_GET;

    /**
     * 请求地址
     */
    @Column
    private String url = "";

    /**
     * 查询参数 JSON
     */
    @Column
    private String paramsJson;

    /**
     * 请求头 JSON
     */
    @Column
    private String headersJson;

    /**
     * 请求体类型
     */
    @Column
    private String bodyType = BODY_NONE;

    /**
     * Raw 请求体内容类型
     */
    @Column
    private String bodyContentType = "application/json";

    /**
     * Raw 请求体
     */
    @Column
    private String body = "";

    /**
     * 表单请求体 JSON
     */
    @Column
    private String formBodyJson;

    /**
     * 认证类型
     */
    @Column
    private String authType = AUTH_NONE;

    /**
     * Basic 用户名
     */
    @Column
    private String authUser = "";

    /**
     * Basic 密码
     */
    @Column
    private String authPassword = "";

    /**
     * Bearer Token
     */
    @Column
    private String authToken = "";

    /**
     * API Key 名称
     */
    @Column
    private String authKeyName = "X-API-Key";

    /**
     * API Key
     */
    @Column
    private String authKeyValue = "";

    /**
     * API Key 位置
     */
    @Column
    private String authKeyPlacement = PLACEMENT_HEADER;

    /**
     * OAuth 2.0 Token URL
     */
    @Column
    private String oauth2TokenUrl = "";

    /**
     * OAuth 2.0 Client ID
     */
    @Column
    private String oauth2ClientId = "";

    /**
     * OAuth 2.0 Client Secret
     */
    @Column
    private String oauth2ClientSecret = "";

    /**
     * OAuth 2.0 Scope
     */
    @Column
    private String oauth2Scope = "";

    /**
     * HTTP 版本，空值使用工作区设置
     */
    @Column
    private String httpVersion;

    /**
     * 是否跟随重定向，空值使用工作区设置
     */
    @Column
    private Boolean followRedirects;

    /**
     * 是否发送 no-cache 请求头，空值使用工作区设置
     */
    @Column
    private Boolean sendNoCacheHeader;

    /**
     * 请求超时秒数，空值使用工作区设置
     */
    @Column
    private Integer timeoutSeconds;

    /**
     * 查询参数，运行期数据
     */
    @JSONField(serialize = false, deserialize = false)
    private transient List<ShellHttpKeyValue> params;

    /**
     * 请求头，运行期数据
     */
    @JSONField(serialize = false, deserialize = false)
    private transient List<ShellHttpKeyValue> headers;

    /**
     * 表单请求体，运行期数据
     */
    @JSONField(serialize = false, deserialize = false)
    private transient List<ShellHttpKeyValue> formBody;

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
     * 获取Collection标识
     *
     * @return 获取到的Collection标识
     */
    public String getCollectionId() {
        return collectionId;
    }

    /**
     * 设置Collection标识
     *
     * @param collectionId collection标识
     */
    public void setCollectionId(String collectionId) {
        this.collectionId = collectionId;
    }

    /**
     * 获取名称
     *
     * @return 获取到的名称
     */
    public String getName() {
        return name;
    }

    /**
     * 设置名称
     *
     * @param name 名称
     */
    public void setName(String name) {
        this.name = name;
    }

    /**
     * 获取方法
     *
     * @return 获取到的方法
     */
    public String getMethod() {
        return method;
    }

    /**
     * 设置方法
     *
     * @param method 方法
     */
    public void setMethod(String method) {
        this.method = method;
    }

    /**
     * 获取URL
     *
     * @return 获取到的URL
     */
    public String getUrl() {
        return url;
    }

    /**
     * 设置URL
     *
     * @param url URL
     */
    public void setUrl(String url) {
        this.url = url;
    }

    /**
     * 获取参数JSON
     *
     * @return 获取到的参数JSON
     */
    public String getParamsJson() {
        return paramsJson;
    }

    /**
     * 设置参数JSON
     *
     * @param paramsJson 参数JSON
     */
    public void setParamsJson(String paramsJson) {
        this.paramsJson = paramsJson;
        this.params = null;
    }

    /**
     * 获取HeadersJSON
     *
     * @return 获取到的HeadersJSON
     */
    public String getHeadersJson() {
        return headersJson;
    }

    /**
     * 设置HeadersJSON
     *
     * @param headersJson headersJSON
     */
    public void setHeadersJson(String headersJson) {
        this.headersJson = headersJson;
        this.headers = null;
    }

    /**
     * 获取Form内容JSON
     *
     * @return 获取到的Form内容JSON
     */
    public String getFormBodyJson() {
        return formBodyJson;
    }

    /**
     * 设置Form内容JSON
     *
     * @param formBodyJson form内容JSON
     */
    public void setFormBodyJson(String formBodyJson) {
        this.formBodyJson = formBodyJson;
        this.formBody = null;
    }

    /**
     * 获取内容类型
     *
     * @return 获取到的内容类型
     */
    public String getBodyType() {
        return bodyType;
    }

    /**
     * 设置内容类型
     *
     * @param bodyType 内容类型
     */
    public void setBodyType(String bodyType) {
        this.bodyType = bodyType;
    }

    /**
     * 获取内容Content类型
     *
     * @return 获取到的内容Content类型
     */
    public String getBodyContentType() {
        return bodyContentType;
    }

    /**
     * 设置内容Content类型
     *
     * @param bodyContentType 内容Content类型
     */
    public void setBodyContentType(String bodyContentType) {
        this.bodyContentType = bodyContentType;
    }

    /**
     * 获取内容
     *
     * @return 获取到的内容
     */
    public String getBody() {
        return body;
    }

    /**
     * 设置内容
     *
     * @param body 内容
     */
    public void setBody(String body) {
        this.body = body;
    }

    /**
     * 获取Auth类型
     *
     * @return 获取到的Auth类型
     */
    public String getAuthType() {
        return authType;
    }

    /**
     * 设置Auth类型
     *
     * @param authType auth类型
     */
    public void setAuthType(String authType) {
        this.authType = authType;
    }

    /**
     * 获取Auth用户
     *
     * @return 获取到的Auth用户
     */
    public String getAuthUser() {
        return authUser;
    }

    /**
     * 设置Auth用户
     *
     * @param authUser auth用户
     */
    public void setAuthUser(String authUser) {
        this.authUser = authUser;
    }

    /**
     * 获取Auth密码
     *
     * @return 获取到的Auth密码
     */
    public String getAuthPassword() {
        return authPassword;
    }

    /**
     * 设置Auth密码
     *
     * @param authPassword auth密码
     */
    public void setAuthPassword(String authPassword) {
        this.authPassword = authPassword;
    }

    /**
     * 获取Auth令牌
     *
     * @return 获取到的Auth令牌
     */
    public String getAuthToken() {
        return authToken;
    }

    /**
     * 设置Auth令牌
     *
     * @param authToken auth令牌
     */
    public void setAuthToken(String authToken) {
        this.authToken = authToken;
    }

    /**
     * 获取Auth键名称
     *
     * @return 获取到的Auth键名称
     */
    public String getAuthKeyName() {
        return authKeyName;
    }

    /**
     * 设置Auth键名称
     *
     * @param authKeyName auth键名称
     */
    public void setAuthKeyName(String authKeyName) {
        this.authKeyName = authKeyName;
    }

    /**
     * 获取Auth键值
     *
     * @return 获取到的Auth键值
     */
    public String getAuthKeyValue() {
        return authKeyValue;
    }

    /**
     * 设置Auth键值
     *
     * @param authKeyValue auth键值
     */
    public void setAuthKeyValue(String authKeyValue) {
        this.authKeyValue = authKeyValue;
    }

    /**
     * 获取Auth键Placement
     *
     * @return 获取到的Auth键Placement
     */
    public String getAuthKeyPlacement() {
        return authKeyPlacement;
    }

    /**
     * 设置Auth键Placement
     *
     * @param authKeyPlacement auth键Placement
     */
    public void setAuthKeyPlacement(String authKeyPlacement) {
        this.authKeyPlacement = authKeyPlacement;
    }

    /**
     * 获取Oauth2令牌URL
     *
     * @return 获取到的Oauth2令牌URL
     */
    public String getOauth2TokenUrl() {
        return oauth2TokenUrl;
    }

    /**
     * 设置Oauth2令牌URL
     *
     * @param oauth2TokenUrl oauth2令牌URL
     */
    public void setOauth2TokenUrl(String oauth2TokenUrl) {
        this.oauth2TokenUrl = oauth2TokenUrl;
    }

    /**
     * 获取Oauth2客户端标识
     *
     * @return 获取到的Oauth2客户端标识
     */
    public String getOauth2ClientId() {
        return oauth2ClientId;
    }

    /**
     * 设置Oauth2客户端标识
     *
     * @param oauth2ClientId oauth2客户端标识
     */
    public void setOauth2ClientId(String oauth2ClientId) {
        this.oauth2ClientId = oauth2ClientId;
    }

    /**
     * 获取Oauth2客户端Secret
     *
     * @return 获取到的Oauth2客户端Secret
     */
    public String getOauth2ClientSecret() {
        return oauth2ClientSecret;
    }

    /**
     * 设置Oauth2客户端Secret
     *
     * @param oauth2ClientSecret oauth2客户端Secret
     */
    public void setOauth2ClientSecret(String oauth2ClientSecret) {
        this.oauth2ClientSecret = oauth2ClientSecret;
    }

    /**
     * 获取Oauth2作用域
     *
     * @return 获取到的Oauth2作用域
     */
    public String getOauth2Scope() {
        return oauth2Scope;
    }

    /**
     * 设置Oauth2作用域
     *
     * @param oauth2Scope oauth2作用域
     */
    public void setOauth2Scope(String oauth2Scope) {
        this.oauth2Scope = oauth2Scope;
    }

    /**
     * 获取Http版本
     *
     * @return 获取到的Http版本
     */
    public String getHttpVersion() {
        return httpVersion;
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
     * 获取FollowRedirects
     *
     * @return 是否满足条件
     */
    public Boolean getFollowRedirects() {
        return followRedirects;
    }

    /**
     * 设置FollowRedirects
     *
     * @param followRedirects followRedirects
     */
    public void setFollowRedirects(Boolean followRedirects) {
        this.followRedirects = followRedirects;
    }

    /**
     * 获取SendNo缓存头信息
     *
     * @return 是否满足条件
     */
    public Boolean getSendNoCacheHeader() {
        return sendNoCacheHeader;
    }

    /**
     * 设置SendNo缓存头信息
     *
     * @param sendNoCacheHeader sendNo缓存头信息
     */
    public void setSendNoCacheHeader(Boolean sendNoCacheHeader) {
        this.sendNoCacheHeader = sendNoCacheHeader;
    }

    /**
     * 获取超时时间Seconds
     *
     * @return 获取到的超时时间Seconds
     */
    public Integer getTimeoutSeconds() {
        return timeoutSeconds;
    }

    /**
     * 设置超时时间Seconds
     *
     * @param timeoutSeconds 超时时间Seconds
     */
    public void setTimeoutSeconds(Integer timeoutSeconds) {
        this.timeoutSeconds = timeoutSeconds;
    }

    /**
     * 获取参数
     *
     * @return 获取到的参数
     */
    @JSONField(serialize = false, deserialize = false)
    public List<ShellHttpKeyValue> getParams() {
        if (this.params == null) {
            this.params = decode(this.paramsJson);
        }
        return this.params;
    }

    /**
     * 设置参数
     *
     * @param params 参数
     */
    public void setParams(List<ShellHttpKeyValue> params) {
        this.params = params;
        this.paramsJson = JSONUtil.toJson(params);
    }

    /**
     * 获取Headers
     *
     * @return 获取到的Headers
     */
    @JSONField(serialize = false, deserialize = false)
    public List<ShellHttpKeyValue> getHeaders() {
        if (this.headers == null) {
            this.headers = decode(this.headersJson);
        }
        return this.headers;
    }

    /**
     * 设置Headers
     *
     * @param headers 参数
     */
    public void setHeaders(List<ShellHttpKeyValue> headers) {
        this.headers = headers;
        this.headersJson = JSONUtil.toJson(headers);
    }

    /**
     * 获取Form内容
     *
     * @return 获取到的Form内容
     */
    @JSONField(serialize = false, deserialize = false)
    public List<ShellHttpKeyValue> getFormBody() {
        if (this.formBody == null) {
            this.formBody = decode(this.formBodyJson);
        }
        return this.formBody;
    }

    /**
     * 设置Form内容
     *
     * @param formBody form内容
     */
    public void setFormBody(List<ShellHttpKeyValue> formBody) {
        this.formBody = formBody;
        this.formBodyJson = JSONUtil.toJson(formBody);
    }

    /**
     * 同步 JSON 字段。
     */
    public void syncJson() {
        this.paramsJson = JSONUtil.toJson(this.getParams());
        this.headersJson = JSONUtil.toJson(this.getHeaders());
        this.formBodyJson = JSONUtil.toJson(this.getFormBody());
    }

    /**
     * 获取规范化的请求方法。
     *
     * @return 请求方法
     */
    @JSONField(serialize = false, deserialize = false)
    public String normalizedMethod() {
        return StringUtil.blankToDefault(this.method, METHOD_GET).trim().toUpperCase(Locale.ROOT);
    }

    /**
     * 复制请求并生成新标识。
     *
     * @return 新请求
     */
    public ShellHttpRequest copy() {
        ShellHttpRequest copy = new ShellHttpRequest();
        copy.iid = this.iid;
        copy.collectionId = this.collectionId;
        copy.name = this.name;
        copy.method = this.method;
        copy.url = this.url;
        copy.params = copyRows(this.getParams());
        copy.headers = copyRows(this.getHeaders());
        copy.bodyType = this.bodyType;
        copy.bodyContentType = this.bodyContentType;
        copy.body = this.body;
        copy.formBody = copyRows(this.getFormBody());
        copy.authType = this.authType;
        copy.authUser = this.authUser;
        copy.authPassword = this.authPassword;
        copy.authToken = this.authToken;
        copy.authKeyName = this.authKeyName;
        copy.authKeyValue = this.authKeyValue;
        copy.authKeyPlacement = this.authKeyPlacement;
        copy.oauth2TokenUrl = this.oauth2TokenUrl;
        copy.oauth2ClientId = this.oauth2ClientId;
        copy.oauth2ClientSecret = this.oauth2ClientSecret;
        copy.oauth2Scope = this.oauth2Scope;
        copy.httpVersion = this.httpVersion;
        copy.followRedirects = this.followRedirects;
        copy.sendNoCacheHeader = this.sendNoCacheHeader;
        copy.timeoutSeconds = this.timeoutSeconds;
        copy.syncJson();
        return copy;
    }

    /**
     * 复制Rows
     *
     * @param rows 参数
     * @return 结果集合
     */
    public static List<ShellHttpKeyValue> copyRows(List<ShellHttpKeyValue> rows) {
        List<ShellHttpKeyValue> copy = new ArrayList<>();
        if (rows != null) {
            for (ShellHttpKeyValue row : rows) {
                if (row != null) {
                    copy.add(row.copy());
                }
            }
        }
        return copy;
    }

    /**
     * 解码
     *
     * @param json JSON
     * @return 结果集合
     */
    private static List<ShellHttpKeyValue> decode(String json) {
        if (StringUtil.isBlank(json)) {
            return new ArrayList<>();
        }
        try {
            List<ShellHttpKeyValue> list = JSONUtil.toList(json, ShellHttpKeyValue.class);
            return list == null ? new ArrayList<>() : list;
        } catch (Exception ex) {
            return new ArrayList<>();
        }
    }
}
