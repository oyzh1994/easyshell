package cn.oyzh.easyshell.zk.query;

import java.util.Collection;
import java.util.HashSet;
import java.util.Set;

/**
 * zk查询工具类
 *
 * @author oyzh
 * @since 2025-09-04
 */
public class ShellZKQueryUtil {
    /**
     * 私有构造，禁止实例化
     */
    private ShellZKQueryUtil() {
    }

    /**
     * 节点列表
     */
    private static final Set<String> NODES = new HashSet<>();

    /**
     * 关键字
     */
    private static final Set<String> KEYWORDS = new HashSet<>();

    /**
     * 参数
     */
    private static final Set<String> PARAMS = new HashSet<>();

    static {
        // 关键字
        // 数据
        KEYWORDS.add("get");
        KEYWORDS.add("set");
        KEYWORDS.add("sync");
        // 节点
        KEYWORDS.add("rmr");
        KEYWORDS.add("delete");
        KEYWORDS.add("deleteall");
        KEYWORDS.add("create");
        // 权限
        KEYWORDS.add("setAcl");
        KEYWORDS.add("getAcl");
        // 子节点
        KEYWORDS.add("ls");
        KEYWORDS.add("ls2");
        KEYWORDS.add("stat");
        KEYWORDS.add("getEphemerals");
        KEYWORDS.add("getAllChildrenNumber");
        // 配额
        KEYWORDS.add("setquota");
        KEYWORDS.add("delquota");
        KEYWORDS.add("listquota");
        //  其他
        KEYWORDS.add("whoami");
        KEYWORDS.add("srvr");
        KEYWORDS.add("mntr");
        KEYWORDS.add("envi");
        KEYWORDS.add("conf");
        KEYWORDS.add("cons");
        KEYWORDS.add("ruok");
        KEYWORDS.add("crst");
        KEYWORDS.add("srst");
        KEYWORDS.add("stat4");
        KEYWORDS.add("wchc");
        KEYWORDS.add("wchs");
        KEYWORDS.add("wchp");
        KEYWORDS.add("dump");
        KEYWORDS.add("reqs");
        KEYWORDS.add("dirs");

        // 参数
        PARAMS.add("-s");
        PARAMS.add("-e");
        PARAMS.add("-c");
        PARAMS.add("-n");
        PARAMS.add("-b");
        PARAMS.add("-v");
    }

    /**
     * 获取Keywords
     *
     * @return 获取到的Keywords
     */
    public static Set<String> getKeywords() {
        return KEYWORDS;
    }

    /**
     * 获取Nodes
     *
     * @return 获取到的Nodes
     */
    public static Set<String> getNodes() {
        return NODES;
    }

    /**
     * 获取参数
     *
     * @return 获取到的参数
     */
    public static Set<String> getParams() {
        return PARAMS;
    }

    /**
     * 设置Nodes
     *
     * @param nodes 参数
     */
    public static void setNodes(Collection<String> nodes) {
        NODES.clear();
        if (nodes != null) {
            NODES.addAll(nodes);
        }
    }
}
