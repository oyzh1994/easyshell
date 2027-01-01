package cn.oyzh.easyshell.dto.kvrocks;

import cn.oyzh.easyshell.kvrocks.ShellKVRocksClient;

/**
 * redis订阅发布项目
 *
 * @author oyzh
 * @since 2027-01-02
 */
public class ShellKVRocksPubsubItem {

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
    public ShellKVRocksClient getClient() {
        return client;
    }

    /**
     * 设置redis客户端
     *
     * @param client 客户端
     */
    public void setClient(ShellKVRocksClient client) {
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
    private ShellKVRocksClient client;

}
