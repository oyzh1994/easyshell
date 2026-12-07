package cn.oyzh.easyshell.http.script;

import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.common.json.JSONUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.domain.http.ShellHttpEnvironment;
import cn.oyzh.easyshell.domain.http.ShellHttpRequest;
import cn.oyzh.easyshell.http.ShellHttpCookie;
import cn.oyzh.easyshell.http.ShellHttpKeyValue;
import cn.oyzh.easyshell.http.ShellHttpUtil;
import cn.oyzh.easyshell.http.ShellHttpResponse;
import cn.oyzh.easyshell.store.http.ShellHttpEnvironmentStore;
import org.openjdk.nashorn.api.scripting.ScriptObjectMirror;

import java.lang.reflect.Array;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Pattern;

/**
 * Postman 风格请求脚本 API。
 *
 * @author oyzh
 * @since 2026-11-08
 */
public class ShellHttpScriptApi {

    private final ShellHttpScriptContext context;

    private final Environment environment;

    private final Variables variables;

    private final Request request;

    private final Response response;

    /**
     * 构造ShellHttpScriptApi实例
     *
     * @param context 上下文
     */
    public ShellHttpScriptApi(ShellHttpScriptContext context) {
        this.context = context;
        this.environment = new Environment(context);
        this.variables = new Variables(context);
        this.request = new Request(context);
        this.response = new Response(context);
    }

    /**
     * 获取Environment
     *
     * @return 获取到的Environment
     */
    public Environment getEnvironment() {
        return environment;
    }

    /**
     * 获取Variables
     *
     * @return 获取到的Variables
     */
    public Variables getVariables() {
        return variables;
    }

    /**
     * 获取请求
     *
     * @return 获取到的请求
     */
    public Request getRequest() {
        return request;
    }

    /**
     * 获取响应
     *
     * @return 获取到的响应
     */
    public Response getResponse() {
        return response;
    }

    /**
     * 注册测试
     *
     * @param name     测试名称
     * @param callback 测试函数
     */
    public void test(String name, Object callback) {
        try {
            if (callback instanceof ScriptObjectMirror mirror && mirror.isFunction()) {
                mirror.call(null);
            } else {
                throw new IllegalArgumentException("pm.test callback is not a function");
            }
            context.addTestResult(name, true, null);
        } catch (Throwable ex) {
            context.addTestResult(name, false, ex.getMessage() == null ? ex.toString() : ex.getMessage());
        }
    }

    /**
     * 断言
     *
     * @param actual 实际值
     * @return 断言
     */
    public Expect expect(Object actual) {
        return new Expect(actual);
    }

    /**
     * 简单断言对象
     */
    public static class Expect {

        private final Object actual;

        private final boolean negate;

        /**
         * 构造Expect实例
         *
         * @param actual 参数
         */
        private Expect(Object actual) {
            this(actual, false);
        }

        /**
         * 构造Expect实例
         *
         * @param actual 参数
         * @param negate 参数
         */
        private Expect(Object actual, boolean negate) {
            this.actual = actual;
            this.negate = negate;
        }

        /**
         * 获取To
         *
         * @return 获取到的To
         */
        public Expect getTo() {
            return this;
        }

        /**
         * 获取Be
         *
         * @return 获取到的Be
         */
        public Expect getBe() {
            return this;
        }

        /**
         * 获取Have
         *
         * @return 获取到的Have
         */
        public Expect getHave() {
            return this;
        }

        /**
         * 获取
         *
         * @return 获取到的
         */
        public Expect getAn() {
            return this;
        }

        /**
         * 获取Not
         *
         * @return 获取到的Not
         */
        public Expect getNot() {
            return new Expect(this.actual, !this.negate);
        }

        /**
         * 执行equal处理
         *
         * @param expected 参数
         */
        public void equal(Object expected) {
            this.assertion(Objects.equals(this.actual, expected),
                    "Expected " + expected + " but got " + this.actual);
        }

        /**
         * 执行eql处理
         *
         * @param expected 参数
         */
        public void eql(Object expected) {
            this.equal(expected);
        }

        /**
         * 执行处理
         *
         * @param type 类型
         */
        public void a(Object type) {
            this.assertion(this.isType(type), "Expected " + type + " but got " + this.actual);
        }

        /**
         * 执行处理
         *
         * @param type 类型
         */
        public void an(Object type) {
            this.a(type);
        }

        /**
         * 执行include处理
         *
         * @param expected 参数
         */
        public void include(Object expected) {
            this.assertion(this.contains(expected), "Expected value to include " + expected);
        }

        /**
         * 执行contain处理
         *
         * @param expected 参数
         */
        public void contain(Object expected) {
            this.include(expected);
        }

        /**
         * 执行属性处理
         *
         * @param name 名称
         */
        public void property(String name) {
            this.assertion(this.hasProperty(name), "Expected property " + name);
        }

        /**
         * 执行长度处理
         *
         * @param length 长度
         */
        public void lengthOf(int length) {
            this.assertion(this.length() == length,
                    "Expected length " + length + " but got " + this.length());
        }

        /**
         * 执行above处理
         *
         * @param expected 参数
         */
        public void above(Object expected) {
            this.assertion(this.compare(expected) > 0, "Expected value above " + expected);
        }

        /**
         * 执行below处理
         *
         * @param expected 参数
         */
        public void below(Object expected) {
            this.assertion(this.compare(expected) < 0, "Expected value below " + expected);
        }

        /**
         * 匹配
         *
         * @param regex 正则
         */
        public void match(String regex) {
            this.assertion(this.actual != null
                            && Pattern.compile(regex).matcher(String.valueOf(this.actual)).find(),
                    "Expected value to match " + regex);
        }

        /**
         * 获取True
         *
         * @return 是否满足条件
         */
        public boolean getTrue() {
            this.assertion(Boolean.TRUE.equals(this.actual), "Expected true but got " + this.actual);
            return true;
        }

        /**
         * 获取False
         *
         * @return 是否满足条件
         */
        public boolean getFalse() {
            this.assertion(Boolean.FALSE.equals(this.actual), "Expected false but got " + this.actual);
            return true;
        }

        /**
         * 获取Null
         *
         * @return 是否满足条件
         */
        public boolean getNull() {
            this.assertion(this.actual == null, "Expected null but got " + this.actual);
            return true;
        }

        /**
         * 获取Ok
         *
         * @return 是否满足条件
         */
        public boolean getOk() {
            this.assertion(this.actual != null && !Boolean.FALSE.equals(this.actual),
                    "Expected truthy value");
            return true;
        }

        /**
         * 执行assertion处理
         *
         * @param condition 条件
         * @param message 消息
         */
        private void assertion(boolean condition, String message) {
            if (this.negate ? condition : !condition) {
                throw new AssertionError(message);
            }
        }

        /**
         * 判断是否为类型
         *
         * @param type 类型
         * @return 是否满足条件
         */
        private boolean isType(Object type) {
            if (this.actual == null) {
                return "null".equalsIgnoreCase(String.valueOf(type));
            }
            String expected = String.valueOf(type).toLowerCase(Locale.ROOT);
            return switch (expected) {
                case "string" -> this.actual instanceof CharSequence;
                case "number" -> this.actual instanceof Number;
                case "boolean" -> this.actual instanceof Boolean;
                case "array", "list" -> this.actual instanceof Collection<?>
                        || this.actual.getClass().isArray();
                case "object", "map" -> this.actual instanceof Map<?, ?>;
                default -> false;
            };
        }

        /**
         * 判断是否操作
         *
         * @param expected 参数
         * @return 是否满足条件
         */
        private boolean contains(Object expected) {
            if (this.actual instanceof CharSequence text) {
                return expected != null && text.toString().contains(String.valueOf(expected));
            }
            if (this.actual instanceof Collection<?> collection) {
                return collection.contains(expected);
            }
            if (this.actual instanceof Map<?, ?> map) {
                return map.containsKey(expected);
            }
            if (this.actual != null && this.actual.getClass().isArray()) {
                int length = Array.getLength(this.actual);
                for (int i = 0; i < length; i++) {
                    if (Objects.equals(Array.get(this.actual, i), expected)) {
                        return true;
                    }
                }
            }
            return false;
        }

        /**
         * 判断是否包含属性
         *
         * @param name 名称
         * @return 是否满足条件
         */
        private boolean hasProperty(String name) {
            return this.actual instanceof Map<?, ?> map && map.containsKey(name);
        }

        /**
         * 获取长度
         *
         * @return 处理结果
         */
        private int length() {
            if (this.actual instanceof CharSequence text) {
                return text.length();
            }
            if (this.actual instanceof Collection<?> collection) {
                return collection.size();
            }
            if (this.actual != null && this.actual.getClass().isArray()) {
                return Array.getLength(this.actual);
            }
            return -1;
        }

        /**
         * 比较大小
         *
         * @param expected 参数
         * @return 处理结果
         */
        private int compare(Object expected) {
            if (!(this.actual instanceof Number left) || !(expected instanceof Number right)) {
                return 0;
            }
            return Double.compare(left.doubleValue(), right.doubleValue());
        }
    }

    /**
     * 环境变量 API
     */
    public static class Environment {

        private final ShellHttpScriptContext context;

        /**
         * 构造Environment实例
         *
         * @param context 上下文
         */
        private Environment(ShellHttpScriptContext context) {
            this.context = context;
        }

        /**
         * 获取
         *
         * @param key 键
         * @return 获取到的结果
         */
        public String get(String key) {
            ShellHttpEnvironment environment = this.context.getEnvironment();
            if (environment != null) {
                for (ShellHttpKeyValue row : environment.getValues()) {
                    if (row != null && row.isEnabled() && StringUtil.equals(row.getKey(), key)) {
                        return row.getValue();
                    }
                }
            }
            return this.context.getVariables().get(key);
        }

        /**
         * 设置
         *
         * @param key 键
         * @param value 值
         */
        public void set(String key, Object value) {
            String text = value == null ? "" : String.valueOf(value);
            this.context.getVariables().put(key, text);
            ShellHttpEnvironment environment = this.context.getEnvironment();
            if (environment == null) {
                return;
            }
            ShellHttpKeyValue target = null;
            for (ShellHttpKeyValue row : environment.getValues()) {
                if (row != null && StringUtil.equals(row.getKey(), key)) {
                    target = row;
                    break;
                }
            }
            if (target == null) {
                target = new ShellHttpKeyValue(key, text);
                environment.getValues().add(target);
            } else {
                target.setValue(text);
                target.setEnabled(true);
            }
            ShellHttpEnvironmentStore.INSTANCE.update(environment);
        }

        /**
         * 判断是否操作
         *
         * @param key 键
         * @return 是否满足条件
         */
        public boolean has(String key) {
            return this.get(key) != null;
        }

        /**
         * 清空
         */
        public void clear() {
            this.context.getVariables().clear();
            ShellHttpEnvironment environment = this.context.getEnvironment();
            if (environment == null) {
                return;
            }
            environment.getValues().removeIf(row -> row != null && row.isEnabled());
            ShellHttpEnvironmentStore.INSTANCE.update(environment);
        }

        /**
         * 执行unset处理
         *
         * @param key 键
         */
        public void unset(String key) {
            this.context.getVariables().remove(key);
            ShellHttpEnvironment environment = this.context.getEnvironment();
            if (environment == null) {
                return;
            }
            environment.getValues().removeIf(row -> row != null && StringUtil.equals(row.getKey(), key));
            ShellHttpEnvironmentStore.INSTANCE.update(environment);
        }
    }

    /**
     * 临时变量 API
     */
    public static class Variables {

        private final ShellHttpScriptContext context;

        /**
         * 构造Variables实例
         *
         * @param context 上下文
         */
        private Variables(ShellHttpScriptContext context) {
            this.context = context;
        }

        /**
         * 获取
         *
         * @param key 键
         * @return 获取到的结果
         */
        public String get(String key) {
            return this.context.getVariables().get(key);
        }

        /**
         * 设置
         *
         * @param key 键
         * @param value 值
         */
        public void set(String key, Object value) {
            this.context.getVariables().put(key, value == null ? "" : String.valueOf(value));
        }

        /**
         * 判断是否操作
         *
         * @param key 键
         * @return 是否满足条件
         */
        public boolean has(String key) {
            return this.context.getVariables().containsKey(key);
        }

        /**
         * 清空
         */
        public void clear() {
            this.context.getVariables().clear();
        }

        /**
         * 执行unset处理
         *
         * @param key 键
         */
        public void unset(String key) {
            this.context.getVariables().remove(key);
        }
    }

    /**
     * 请求 API
     */
    public static class Request {

        private final ShellHttpScriptContext context;

        /**
         * 构造Request实例
         *
         * @param context 上下文
         */
        private Request(ShellHttpScriptContext context) {
            this.context = context;
        }

        /**
         * 获取URL
         *
         * @return 获取到的URL
         */
        public RequestUrl getUrl() {
            return new RequestUrl(this.context);
        }

        /**
         * 设置URL
         *
         * @param url URL
         */
        public void setUrl(String url) {
            this.context.getRequest().setUrl(url);
        }

        /**
         * 获取内容
         *
         * @return 获取到的内容
         */
        public RequestBody getBody() {
            return new RequestBody(this.context);
        }

        /**
         * 添加查询参数
         *
         * @param query 查询
         */
        public void addQueryParams(String query) {
            this.getUrl().addQueryParams(query);
        }

        /**
         * 获取方法
         *
         * @return 获取到的方法
         */
        public String getMethod() {
            return this.context.getRequest().getMethod();
        }

        /**
         * 设置方法
         *
         * @param method 方法
         */
        public void setMethod(String method) {
            this.context.getRequest().setMethod(method);
        }

        /**
         * 获取Headers
         *
         * @return 获取到的Headers
         */
        public RequestHeaders getHeaders() {
            return new RequestHeaders(this.context.getRequest());
        }
    }

    /**
     * 请求地址 API
     */
    public static class RequestUrl {

        private final ShellHttpScriptContext context;

        /**
         * 构造RequestUrl实例
         *
         * @param context 上下文
         */
        private RequestUrl(ShellHttpScriptContext context) {
            this.context = context;
        }

        /**
         * 获取查询
         *
         * @return 获取到的查询
         */
        public RequestQuery getQuery() {
            return new RequestQuery(this.context);
        }

        /**
         * 添加查询参数
         *
         * @param query 查询
         */
        public void addQueryParams(String query) {
            if (StringUtil.isBlank(query)) {
                return;
            }
            String value = query.startsWith("?") ? query.substring(1) : query;
            for (ShellHttpKeyValue row : ShellHttpUtil.parseQuery("?" + value)) {
                this.context.getRequest().getParams().add(row);
            }
        }

        /**
         * 添加查询参数
         *
         * @param object 对象
         */
        public void addQueryParams(Object object) {
            String key = property(object, "key");
            String value = property(object, "value");
            if (StringUtil.isNotBlank(key)) {
                this.context.getRequest().getParams().add(new ShellHttpKeyValue(key, value));
            }
        }

        @Override
        public String toString() {
            return this.context.getRequest().getUrl();
        }
    }

    /**
     * 请求查询参数 API
     */
    public static class RequestQuery {

        private final ShellHttpScriptContext context;

        /**
         * 构造RequestQuery实例
         *
         * @param context 上下文
         */
        private RequestQuery(ShellHttpScriptContext context) {
            this.context = context;
        }

        /**
         * 获取
         *
         * @param key 键
         * @return 获取到的结果
         */
        public String get(String key) {
            for (ShellHttpKeyValue row : this.context.getRequest().getParams()) {
                if (row != null && row.isEnabled() && StringUtil.equals(row.getKey(), key)) {
                    return row.getValue();
                }
            }
            return null;
        }

        /**
         * 判断是否操作
         *
         * @param key 键
         * @return 是否满足条件
         */
        public boolean has(String key) {
            return this.get(key) != null;
        }

        /**
         * 添加
         *
         * @param key 键
         * @param value 值
         */
        public void add(String key, String value) {
            this.context.getRequest().getParams().add(new ShellHttpKeyValue(key, value));
        }

        /**
         * 添加
         *
         * @param object 对象
         */
        public void add(Object object) {
            String key = property(object, "key");
            String value = property(object, "value");
            if (StringUtil.isNotBlank(key)) {
                this.add(key, value);
            }
        }

        /**
         * 删除
         *
         * @param key 键
         */
        public void remove(String key) {
            this.context.getRequest().getParams().removeIf(
                    row -> row != null && StringUtil.equals(row.getKey(), key));
        }

        /**
         * 转换为对象
         *
         * @return 结果字符串
         */
        public Map<String, String> toObject() {
            Map<String, String> values = new java.util.LinkedHashMap<>();
            for (ShellHttpKeyValue row : this.context.getRequest().getParams()) {
                if (row != null && row.isEnabled() && StringUtil.isNotBlank(row.getKey())) {
                    values.put(row.getKey(), row.getValue());
                }
            }
            return values;
        }
    }

    /**
     * 请求体 API
     */
    public static class RequestBody {

        private final ShellHttpScriptContext context;

        /**
         * 构造RequestBody实例
         *
         * @param context 上下文
         */
        private RequestBody(ShellHttpScriptContext context) {
            this.context = context;
        }

        /**
         * 获取模式
         *
         * @return 获取到的模式
         */
        public String getMode() {
            String type = this.context.getRequest().getBodyType();
            if (ShellHttpRequest.BODY_RAW.equalsIgnoreCase(type)) {
                return "raw";
            }
            if (ShellHttpRequest.BODY_FORM.equalsIgnoreCase(type)) {
                return "urlencoded";
            }
            if (ShellHttpRequest.BODY_FORM_DATA.equalsIgnoreCase(type)) {
                return "formdata";
            }
            if (ShellHttpRequest.BODY_BINARY.equalsIgnoreCase(type)) {
                return "file";
            }
            return "none";
        }

        /**
         * 获取Raw
         *
         * @return 获取到的Raw
         */
        public String getRaw() {
            return this.context.getRequest().getBody();
        }

        /**
         * 设置Raw
         *
         * @param raw 参数
         */
        public void setRaw(String raw) {
            this.context.getRequest().setBody(raw);
            this.context.getRequest().setBodyType(ShellHttpRequest.BODY_RAW);
        }

        /**
         * 获取Urlencoded
         *
         * @return 获取到的Urlencoded
         */
        public RequestFormRows getUrlencoded() {
            return new RequestFormRows(this.context);
        }

        /**
         * 获取Formdata
         *
         * @return 获取到的Formdata
         */
        public RequestFormRows getFormdata() {
            return new RequestFormRows(this.context);
        }
    }

    /**
     * 请求表单字段 API
     */
    public static class RequestFormRows {

        private final ShellHttpScriptContext context;

        /**
         * 构造RequestFormRows实例
         *
         * @param context 上下文
         */
        private RequestFormRows(ShellHttpScriptContext context) {
            this.context = context;
        }

        /**
         * 获取
         *
         * @param key 键
         * @return 获取到的结果
         */
        public String get(String key) {
            for (ShellHttpKeyValue row : this.context.getRequest().getFormBody()) {
                if (row != null && row.isEnabled() && StringUtil.equals(row.getKey(), key)) {
                    return row.getValue();
                }
            }
            return null;
        }

        /**
         * 添加
         *
         * @param key 键
         * @param value 值
         */
        public void add(String key, String value) {
            this.context.getRequest().getFormBody().add(new ShellHttpKeyValue(key, value));
        }

        /**
         * 添加
         *
         * @param object 对象
         */
        public void add(Object object) {
            String key = property(object, "key");
            String value = property(object, "value");
            if (StringUtil.isNotBlank(key)) {
                this.add(key, value);
            }
        }

        /**
         * 删除
         *
         * @param key 键
         */
        public void remove(String key) {
            this.context.getRequest().getFormBody().removeIf(
                    row -> row != null && StringUtil.equals(row.getKey(), key));
        }

        /**
         * 转换为对象
         *
         * @return 结果字符串
         */
        public Map<String, String> toObject() {
            Map<String, String> values = new java.util.LinkedHashMap<>();
            for (ShellHttpKeyValue row : this.context.getRequest().getFormBody()) {
                if (row != null && row.isEnabled() && StringUtil.isNotBlank(row.getKey())) {
                    values.put(row.getKey(), row.getValue());
                }
            }
            return values;
        }
    }

    /**
     * 请求头 API
     */
    public static class RequestHeaders {

        private final ShellHttpRequest request;

        /**
         * 构造RequestHeaders实例
         *
         * @param request 请求
         */
        private RequestHeaders(ShellHttpRequest request) {
            this.request = request;
        }

        /**
         * 获取
         *
         * @param key 键
         * @return 获取到的结果
         */
        public String get(String key) {
            for (ShellHttpKeyValue row : this.request.getHeaders()) {
                if (row != null && row.isEnabled() && StringUtil.equals(row.getKey(), key)) {
                    return row.getValue();
                }
            }
            return null;
        }

        /**
         * 判断是否操作
         *
         * @param key 键
         * @return 是否满足条件
         */
        public boolean has(String key) {
            return this.get(key) != null;
        }

        /**
         * 转换为对象
         *
         * @return 结果字符串
         */
        public Map<String, String> toObject() {
            Map<String, String> values = new java.util.LinkedHashMap<>();
            for (ShellHttpKeyValue row : this.request.getHeaders()) {
                if (row != null && row.isEnabled() && StringUtil.isNotBlank(row.getKey())) {
                    values.put(row.getKey(), row.getValue());
                }
            }
            return values;
        }

        /**
         * 添加
         *
         * @param key 键
         * @param value 值
         */
        public void add(String key, String value) {
            this.request.getHeaders().add(new ShellHttpKeyValue(key, value));
        }

        /**
         * 添加
         *
         * @param object 对象
         */
        public void add(Object object) {
            String key = property(object, "key");
            String value = property(object, "value");
            if (StringUtil.isNotBlank(key)) {
                this.add(key, value);
            }
        }

        /**
         * 执行upsert处理
         *
         * @param key 键
         * @param value 值
         */
        public void upsert(String key, String value) {
            for (ShellHttpKeyValue row : this.request.getHeaders()) {
                if (row != null && StringUtil.equals(row.getKey(), key)) {
                    row.setValue(value);
                    row.setEnabled(true);
                    return;
                }
            }
            this.add(key, value);
        }

        /**
         * 删除
         *
         * @param key 键
         */
        public void remove(String key) {
            this.request.getHeaders().removeIf(row -> row != null && StringUtil.equals(row.getKey(), key));
        }
    }

    /**
     * 响应 API
     */
    public static class Response {

        private final ShellHttpScriptContext context;

        /**
         * 构造Response实例
         *
         * @param context 上下文
         */
        private Response(ShellHttpScriptContext context) {
            this.context = context;
        }

        /**
         * 获取代码
         *
         * @return 获取到的代码
         */
        public int getCode() {
            ShellHttpResponse response = this.context.getResponse();
            return response == null ? 0 : response.getStatusCode();
        }

        /**
         * 获取状态
         *
         * @return 获取到的状态
         */
        public String getStatus() {
            ShellHttpResponse response = this.context.getResponse();
            return response == null ? null : response.getStatusText();
        }

        /**
         * 获取响应时间
         *
         * @return 获取到的响应时间
         */
        public long getResponseTime() {
            ShellHttpResponse response = this.context.getResponse();
            return response == null ? 0 : response.getDurationMs();
        }

        /**
         * 获取响应大小
         *
         * @return 获取到的响应大小
         */
        public long getResponseSize() {
            ShellHttpResponse response = this.context.getResponse();
            return response == null ? 0 : response.getSize();
        }

        /**
         * 获取Content类型
         *
         * @return 获取到的Content类型
         */
        public String getContentType() {
            ShellHttpResponse response = this.context.getResponse();
            return response == null ? null : response.getContentType();
        }

        /**
         * 获取文本
         *
         * @return 结果字符串
         */
        public String text() {
            ShellHttpResponse response = this.context.getResponse();
            return response == null ? null : response.getBody();
        }

        /**
         * 获取JSON
         *
         * @return 处理结果
         */
        public Object json() {
            String text = this.text();
            if (StringUtil.isBlank(text)) {
                return null;
            }
            return JSONUtil.parseObject(text);
        }

        /**
         * 获取Headers
         *
         * @return 获取到的Headers
         */
        public ResponseHeaders getHeaders() {
            return new ResponseHeaders(this.context.getResponse());
        }

        /**
         * 获取headers
         *
         * @return 处理结果
         */
        public ResponseHeaders headers() {
            return this.getHeaders();
        }

        /**
         * 获取Cookies
         *
         * @return 获取到的Cookies
         */
        public ResponseCookies getCookies() {
            return new ResponseCookies(this.context.getResponse());
        }

        /**
         * 获取To
         *
         * @return 获取到的To
         */
        public To getTo() {
            return new To(this.context);
        }
    }

    /**
     * 响应断言入口
     */
    public static class To {

        private final ShellHttpScriptContext context;

        private final Have have;

        /**
         * 构造To实例
         *
         * @param context 上下文
         */
        private To(ShellHttpScriptContext context) {
            this.context = context;
            this.have = new Have(context);
        }

        /**
         * 获取Have
         *
         * @return 获取到的Have
         */
        public Have getHave() {
            return this.have;
        }

        /**
         * 获取Be
         *
         * @return 获取到的Be
         */
        public Be getBe() {
            return new Be(this.context);
        }
    }

    /**
     * 响应断言
     */
    public static class Have {

        private final ShellHttpScriptContext context;

        /**
         * 构造Have实例
         *
         * @param context 上下文
         */
        private Have(ShellHttpScriptContext context) {
            this.context = context;
        }

        /**
         * 执行状态处理
         *
         * @param code 代码
         */
        public void status(int code) {
            ShellHttpResponse response = this.context.getResponse();
            int actual = response == null ? 0 : response.getStatusCode();
            if (actual != code) {
                throw new AssertionError("Expected status " + code + " but got " + actual);
            }
        }

        /**
         * 执行头信息处理
         *
         * @param name 名称
         */
        public void header(String name) {
            ShellHttpResponse response = this.context.getResponse();
            if (response == null || response.getHeaders() == null
                    || response.getHeaders().keySet().stream().noneMatch(key -> StringUtil.equals(key, name))) {
                throw new AssertionError("Missing header " + name);
            }
        }

        /**
         * 执行头信息处理
         *
         * @param name 名称
         * @param value 值
         */
        public void header(String name, String value) {
            ShellHttpResponse response = this.context.getResponse();
            String actual = response == null ? null : response.getHeaders().entrySet().stream()
                    .filter(entry -> StringUtil.equals(entry.getKey(), name))
                    .map(entry -> entry.getValue().isEmpty() ? null : entry.getValue().getFirst())
                    .findFirst().orElse(null);
            if (!StringUtil.equals(actual, value)) {
                throw new AssertionError("Expected header " + name + "=" + value
                        + " but got " + actual);
            }
        }

        /**
         * 执行内容处理
         *
         * @param expected 参数
         */
        public void body(String expected) {
            ShellHttpResponse response = this.context.getResponse();
            String actual = response == null ? null : response.getBody();
            if (!StringUtil.equals(actual, expected)) {
                throw new AssertionError("Response body does not match");
            }
        }

        /**
         * 执行JSON内容处理
         */
        public void jsonBody() {
            ShellHttpResponse response = this.context.getResponse();
            if (response == null || StringUtil.isBlank(response.getBody())
                    || JSONUtil.parseObject(response.getBody()) == null) {
                throw new AssertionError("Response body is not valid JSON");
            }
        }
    }

    /**
     * 响应状态断言。
     */
    public static class Be {

        private final ShellHttpScriptContext context;

        /**
         * 构造Be实例
         *
         * @param context 上下文
         */
        private Be(ShellHttpScriptContext context) {
            this.context = context;
        }

        /**
         * 获取Ok
         *
         * @return 是否满足条件
         */
        public boolean getOk() {
            return this.ok();
        }

        /**
         * 判断是否ok
         *
         * @return 是否满足条件
         */
        public boolean ok() {
            this.check(this.status() >= 200 && this.status() < 300, "ok");
            return true;
        }

        /**
         * 获取Success
         *
         * @return 是否满足条件
         */
        public boolean getSuccess() {
            return this.success();
        }

        /**
         * 判断是否success
         *
         * @return 是否满足条件
         */
        public boolean success() {
            this.check(this.status() >= 200 && this.status() < 300, "success");
            return true;
        }

        /**
         * 获取客户端错误
         *
         * @return 是否满足条件
         */
        public boolean getClientError() {
            return this.clientError();
        }

        /**
         * 判断是否客户端错误
         *
         * @return 是否满足条件
         */
        public boolean clientError() {
            this.check(this.status() >= 400 && this.status() < 500, "client error");
            return true;
        }

        /**
         * 获取服务端错误
         *
         * @return 是否满足条件
         */
        public boolean getServerError() {
            return this.serverError();
        }

        /**
         * 判断是否服务端错误
         *
         * @return 是否满足条件
         */
        public boolean serverError() {
            this.check(this.status() >= 500 && this.status() < 600, "server error");
            return true;
        }

        /**
         * 获取错误
         *
         * @return 是否满足条件
         */
        public boolean getError() {
            return this.error();
        }

        /**
         * 判断是否错误
         *
         * @return 是否满足条件
         */
        public boolean error() {
            this.check(this.status() >= 400, "error");
            return true;
        }

        /**
         * 获取Redirect
         *
         * @return 是否满足条件
         */
        public boolean getRedirect() {
            return this.redirect();
        }

        /**
         * 判断是否redirect
         *
         * @return 是否满足条件
         */
        public boolean redirect() {
            this.check(this.status() >= 300 && this.status() < 400, "redirect");
            return true;
        }

        /**
         * 获取状态
         *
         * @return 处理结果
         */
        private int status() {
            ShellHttpResponse response = this.context.getResponse();
            return response == null ? 0 : response.getStatusCode();
        }

        /**
         * 检查
         *
         * @param condition 条件
         * @param type 类型
         */
        private void check(boolean condition, String type) {
            if (!condition) {
                throw new AssertionError("Expected response to be " + type
                        + " but got " + this.status());
            }
        }
    }

    /**
     * 响应头 API
     */
    public static class ResponseHeaders {

        private final ShellHttpResponse response;

        /**
         * 构造ResponseHeaders实例
         *
         * @param response 响应
         */
        private ResponseHeaders(ShellHttpResponse response) {
            this.response = response;
        }

        /**
         * 获取
         *
         * @param key 键
         * @return 获取到的结果
         */
        public String get(String key) {
            if (this.response == null || this.response.getHeaders() == null) {
                return null;
            }
            List<String> values = this.response.getHeaders().get(key);
            if (values == null) {
                values = this.response.getHeaders().entrySet().stream()
                        .filter(entry -> StringUtil.equals(entry.getKey(), key))
                        .findFirst().map(Map.Entry::getValue).orElse(null);
            }
            return CollectionUtil.isEmpty(values) ? null : values.getFirst();
        }

        /**
         * 判断是否操作
         *
         * @param key 键
         * @return 是否满足条件
         */
        public boolean has(String key) {
            return this.get(key) != null;
        }

        /**
         * 转换为对象
         *
         * @return 结果字符串
         */
        public Map<String, String> toObject() {
            Map<String, String> values = new java.util.LinkedHashMap<>();
            if (this.response != null && this.response.getHeaders() != null) {
                this.response.getHeaders().forEach((key, headerValues) -> {
                    if (CollectionUtil.isNotEmpty(headerValues)) {
                        values.put(key, headerValues.getFirst());
                    }
                });
            }
            return values;
        }
    }

    /**
     * 响应 Cookie API。
     */
    public static class ResponseCookies {

        private final ShellHttpResponse response;

        /**
         * 构造ResponseCookies实例
         *
         * @param response 响应
         */
        private ResponseCookies(ShellHttpResponse response) {
            this.response = response;
        }

        /**
         * 获取
         *
         * @param name 名称
         * @return 获取到的结果
         */
        public ShellHttpCookie get(String name) {
            for (ShellHttpCookie cookie : ShellHttpCookie.parse(this.response)) {
                if (StringUtil.equals(cookie.getName(), name)) {
                    return cookie;
                }
            }
            return null;
        }

        /**
         * 判断是否操作
         *
         * @param name 名称
         * @return 是否满足条件
         */
        public boolean has(String name) {
            return this.get(name) != null;
        }

        /**
         * 转换为对象
         *
         * @return 结果字符串
         */
        public Map<String, String> toObject() {
            Map<String, String> values = new java.util.LinkedHashMap<>();
            for (ShellHttpCookie cookie : ShellHttpCookie.parse(this.response)) {
                values.put(cookie.getName(), cookie.getValue());
            }
            return values;
        }
    }

    /**
     * 获取属性
     *
     * @param object 对象
     * @param name 名称
     * @return 结果字符串
     */
    private static String property(Object object, String name) {
        if (object instanceof ScriptObjectMirror mirror) {
            Object value = mirror.get(name);
            return value == null ? null : String.valueOf(value);
        }
        return null;
    }
}
