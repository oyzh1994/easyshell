package cn.oyzh.easyshell.event.dragonfly;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.event.Event;

/**
 * dragonfly多个键移动事件
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellDragonflyKeysMovedEvent extends Event<Integer>   {

    /**
     * 目标数据库
     */
    private int targetDB;

    /**
     * 获取目标数据库
     *
     * @return 获取到的目标数据库
     */
    public int getTargetDB() {
        return targetDB;
    }

    /**
     * 设置目标数据库
     *
     * @param targetDB 目标数据库
     */
    public void setTargetDB(int targetDB) {
        this.targetDB = targetDB;
    }

    /**
     * 获取源数据库
     *
     * @return 源数据库
     */
    public int getSourceDB() {
        return this.data();
    }

    /**
     * 连接
     */
    private ShellConnect connect;

    /**
     * 获取Connect
     *
     * @return 获取到的Connect
     */
    public ShellConnect getConnect() {
        return connect;
    }

    /**
     * 设置Connect
     *
     * @param connect 参数
     */
    public void setConnect(ShellConnect connect) {
        this.connect = connect;
    }
}
