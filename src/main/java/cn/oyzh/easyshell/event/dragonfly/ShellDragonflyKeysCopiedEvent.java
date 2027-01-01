package cn.oyzh.easyshell.event.dragonfly;

import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.event.Event;
import cn.oyzh.event.EventFormatter;
import cn.oyzh.easyshell.util.ShellI18nHelper;

import java.util.List;

/**
 * dragonfly多个键复制事件
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class ShellDragonflyKeysCopiedEvent extends Event<List<String>> implements EventFormatter {

    /**
     * 源数据库
     */
    private int sourceDB;

    /**
     * 目标数据库
     */
    private int targetDB;

    /**
     * 连接
     */
    private ShellConnect connect;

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

    @Override
    public String eventFormat() {
return ShellI18nHelper.dragonflyKeysCopied(connect.getName(), this.data(), sourceDB, this.targetDB);
    }

    /**
     * 获取来源数据库
     *
     * @return 获取到的来源数据库
     */
    public int getSourceDB() {
        return sourceDB;
    }

    /**
     * 设置来源数据库
     *
     * @param sourceDB 来源数据库
     */
    public void setSourceDB(int sourceDB) {
        this.sourceDB = sourceDB;
    }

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
