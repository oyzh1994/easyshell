package cn.oyzh.easyshell.dto.resp;

import cn.oyzh.easyshell.resp.ShellRespClient;

/**
 * redis订阅发布项目
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellRespPubsubItem {

    /**
     * 获取编号
     */
    public int getIndex() {
        return index;
    }

    /**
     * 设置编号
     *
     * @param index 索引
     */
    public void setIndex(int index) {
        this.index = index;
    }

    /**
     * 获取通道
     */
    public String getChannel() {
        return channel;
    }

    /**
     * 设置通道
     *
     * @param channel 通道
     */
    public void setChannel(String channel) {
        this.channel = channel;
    }

    /**
     * 获取redis客户端
     */
    public ShellRespClient getClient() {
        return client;
    }

    /**
     * 设置redis客户端
     *
     * @param client 客户端
     */
    public void setClient(ShellRespClient client) {
        this.client = client;
    }

    /**
     * 编号
     */
    private int index;

    /**
     * 通道
     */
    private String channel;

    /**
     * redis客户端
     */
    private ShellRespClient client;

}
