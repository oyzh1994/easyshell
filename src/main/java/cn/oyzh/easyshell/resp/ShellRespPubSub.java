package cn.oyzh.easyshell.resp;

/**
 * RESP 订阅监听器（屏蔽 Jedis / Valkey PubSub 差异）
 *
 * @author oyzh
 * @since 2027-01-02
 */
public abstract class ShellRespPubSub {

    private Runnable unsubscribeAction;
    private volatile boolean subscribed;

    public void bind(Runnable unsubscribeAction) {
        this.unsubscribeAction = unsubscribeAction;
    }

    public void subscribed(boolean subscribed) {
        this.subscribed = subscribed;
    }

    public boolean isSubscribed() {
        return subscribed;
    }

    public void unsubscribe() {
        Runnable action = this.unsubscribeAction;
        if (action != null) {
            action.run();
        }
    }

    public void onPMessage(String pattern, String channel, String message) {
    }

    public void onPSubscribe(String pattern, int subscribedChannels) {
    }

    public void onPUnsubscribe(String pattern, int subscribedChannels) {
    }
}
