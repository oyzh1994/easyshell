package cn.oyzh.easyshell.domain.http;

import cn.oyzh.store.jdbc.Column;
import cn.oyzh.store.jdbc.PrimaryKey;
import cn.oyzh.store.jdbc.Table;
import cn.oyzh.common.util.UUIDUtil;

import java.io.Serializable;

/**
 * HTTP 请求脚本实体。
 *
 * @author oyzh
 * @since 2026-11-08
 */
@Table("t_http_request_script")
public class ShellHttpRequestScript implements Serializable {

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
     * 请求id
     */
    @Column
    private String requestId;

    /**
     * 请求前脚本
     */
    @Column
    private String preRequestScript = "";

    /**
     * 测试脚本
     */
    @Column
    private String testScript = "";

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
     * 获取请求标识
     *
     * @return 获取到的请求标识
     */
    public String getRequestId() {
        return requestId;
    }

    /**
     * 设置请求标识
     *
     * @param requestId 请求标识
     */
    public void setRequestId(String requestId) {
        this.requestId = requestId;
    }

    /**
     * 获取Pre请求Script
     *
     * @return 获取到的Pre请求Script
     */
    public String getPreRequestScript() {
        return preRequestScript == null ? "" : preRequestScript;
    }

    /**
     * 设置Pre请求Script
     *
     * @param preRequestScript pre请求Script
     */
    public void setPreRequestScript(String preRequestScript) {
        this.preRequestScript = preRequestScript == null ? "" : preRequestScript;
    }

    /**
     * 获取TestScript
     *
     * @return 获取到的TestScript
     */
    public String getTestScript() {
        return testScript == null ? "" : testScript;
    }

    /**
     * 设置TestScript
     *
     * @param testScript testScript
     */
    public void setTestScript(String testScript) {
        this.testScript = testScript == null ? "" : testScript;
    }

    /**
     * 复制脚本
     *
     * @param requestId 新请求id
     * @return 脚本
     */
    public ShellHttpRequestScript copy(String requestId) {
        ShellHttpRequestScript copy = new ShellHttpRequestScript();
        copy.setIid(this.iid);
        copy.setRequestId(requestId);
        copy.setPreRequestScript(this.getPreRequestScript());
        copy.setTestScript(this.getTestScript());
        return copy;
    }
}
