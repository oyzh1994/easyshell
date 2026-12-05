package cn.oyzh.easyshell.event.window;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.event.Event;

import java.util.List;

/**
 * 显示分屏页面事件
 *
 * @author oyzh
 * @since 2025-03-03
 */
public class ShellShowSplitEvent extends Event<String> {

    /**
     * 连接列表
     */
    private List<ShellConnect> connects;

    /**
     * 获取Connects
     *
     * @return 获取到的Connects
     */
    public List<ShellConnect> getConnects() {
        return connects;
    }

    /**
     * 设置Connects
     *
     * @param connects 参数
     */
    public void setConnects(List<ShellConnect> connects) {
        this.connects = connects;
    }
}
