package cn.oyzh.easyshell.zk.util;

import cn.oyzh.easyshell.zk.event.ShellZKEventUtil;
import org.apache.zookeeper.CreateMode;
import org.apache.zookeeper.data.ACL;

import java.util.ArrayList;
import java.util.List;

/**
 * @author oyzh
 * @since 2025-09-05
 */

public class ShellZKClientActionUtil {
    /**
     * 私有构造，禁止实例化
     */
    private ShellZKClientActionUtil() {
    }

    // public static void forAction(Record record) {
    //     String connectName = ThreadLocalUtil.getVal("connectName");
    //     if (connectName != null) {
    //         if (record instanceof SetDataRequest request) {
    //             ShellZKClientActionArgument arg1 = ShellZKClientActionArgument.ofArgument("-v", request.getVersion());
    //             ShellZKClientActionArgument arg2 = ShellZKClientActionArgument.ofArgument(request.getPath());
    //             ShellZKClientActionArgument arg3 = ShellZKClientActionArgument.ofArgument(new String(request.getData()));
    //             ShellEventUtil.zkClientAction(connectName, "set", arg1, arg2, arg3);
    //         } else if (record instanceof GetDataRequest request) {
    //             if (request.getWatch()) {
    //                 ShellZKClientActionArgument arg1 = ShellZKClientActionArgument.ofArgument("-v", request.getWatch());
    //                 ShellZKClientActionArgument arg2 = ShellZKClientActionArgument.ofArgument(request.getPath());
    //                 ShellEventUtil.zkClientAction(connectName, "get", arg1, arg2);
    //             } else {
    //                 ShellZKClientActionArgument arg2 = ShellZKClientActionArgument.ofArgument(request.getPath());
    //                 ShellEventUtil.zkClientAction(connectName, "get", arg2);
    //             }
    //         } else if (record instanceof CreateRequest request) {
    //         }
    //     }
    // }

    /**
     * 执行forAction处理
     *
     * @param connectName connect名称
     * @param action 参数
     */
    public static void forAction(String connectName, String action) {
        ShellZKEventUtil.zkClientAction(connectName, action);
    }

    /**
     * 执行for创建Action处理
     *
     * @param connectName connect名称
     * @param path 路径
     * @param data 数据
     * @param createMode 创建模式
     * @param aclList acl列表
     * @param ttl 参数
     */
    public static void forCreateAction(String connectName, String path, byte[] data, CreateMode createMode, List<? extends ACL> aclList, Long ttl) {
        List<ShellZKClientActionArgument> arguments = new ArrayList<>(12);
        if (createMode.isSequential()) {
            arguments.add(ShellZKClientActionArgument.ofArgument("-s"));
        }
        if (createMode.isEphemeral()) {
            arguments.add(ShellZKClientActionArgument.ofArgument("-e"));
        }
        if (createMode.isContainer()) {
            arguments.add(ShellZKClientActionArgument.ofArgument("-c"));
        }
        if (ttl != null) {
            arguments.add(ShellZKClientActionArgument.ofArgument("-t", ttl));
        }
        arguments.add(ShellZKClientActionArgument.ofArgument(path));
        if (data == null) {
            arguments.add(ShellZKClientActionArgument.ofArgument(""));
        } else {
            arguments.add(ShellZKClientActionArgument.ofArgument(new String(data)));
        }
        arguments.add(ShellZKClientActionArgument.ofArgument(ShellZKACLUtil.toAclStr(aclList)));
        ShellZKEventUtil.zkClientAction(connectName, "create", arguments);
    }

    /**
     * 执行forSetAction处理
     *
     * @param connectName connect名称
     * @param path 路径
     * @param data 数据
     * @param version 版本
     * @param stat 参数
     */
    public static void forSetAction(String connectName, String path, byte[] data, Integer version, boolean stat) {
        List<ShellZKClientActionArgument> arguments = new ArrayList<>(12);
        if (stat) {
            arguments.add(ShellZKClientActionArgument.ofArgument("-s"));
        }
        if (version != null) {
            arguments.add(ShellZKClientActionArgument.ofArgument("-v", version));
        }
        arguments.add(ShellZKClientActionArgument.ofArgument(path));
        if (data == null) {
            arguments.add(ShellZKClientActionArgument.ofArgument(""));
        } else {
            arguments.add(ShellZKClientActionArgument.ofArgument(new String(data)));
        }
        ShellZKEventUtil.zkClientAction(connectName, "set", arguments);
    }

    /**
     * 执行forLsAction处理
     *
     * @param connectName connect名称
     * @param path 路径
     * @param stat 参数
     * @param watch 参数
     * @param recursion 参数
     */
    public static void forLsAction(String connectName, String path, boolean stat, boolean watch, boolean recursion) {
        List<ShellZKClientActionArgument> arguments = new ArrayList<>(12);
        if (stat) {
            arguments.add(ShellZKClientActionArgument.ofArgument("-s"));
        }
        if (watch) {
            arguments.add(ShellZKClientActionArgument.ofArgument("-w"));
        }
        if (recursion) {
            arguments.add(ShellZKClientActionArgument.ofArgument("-R"));
        }
        arguments.add(ShellZKClientActionArgument.ofArgument(path));
        ShellZKEventUtil.zkClientAction(connectName, "ls", arguments);
    }

    /**
     * 执行forGetAction处理
     *
     * @param connectName connect名称
     * @param path 路径
     * @param stat 参数
     * @param watch 参数
     */
    public static void forGetAction(String connectName, String path, boolean stat, boolean watch) {
        List<ShellZKClientActionArgument> arguments = new ArrayList<>(12);
        if (stat) {
            arguments.add(ShellZKClientActionArgument.ofArgument("-s"));
        }
        if (watch) {
            arguments.add(ShellZKClientActionArgument.ofArgument("-w"));
        }
        arguments.add(ShellZKClientActionArgument.ofArgument(path));
        ShellZKEventUtil.zkClientAction(connectName, "get", arguments);
    }

    /**
     * 执行forSetAclAction处理
     *
     * @param connectName connect名称
     * @param path 路径
     * @param stat 参数
     * @param recursion 参数
     * @param version 版本
     * @param aclList acl列表
     */
    public static void forSetAclAction(String connectName, String path, boolean stat, boolean recursion, Integer version, List<? extends ACL> aclList) {
        List<ShellZKClientActionArgument> arguments = new ArrayList<>(12);
        if (stat) {
            arguments.add(ShellZKClientActionArgument.ofArgument("-s"));
        }
        if (version != null) {
            arguments.add(ShellZKClientActionArgument.ofArgument("-v", version));
        }
        if (recursion) {
            arguments.add(ShellZKClientActionArgument.ofArgument("-R"));
        }
        arguments.add(ShellZKClientActionArgument.ofArgument(path));
        arguments.add(ShellZKClientActionArgument.ofArgument(ShellZKACLUtil.toAclStr(aclList)));
        ShellZKEventUtil.zkClientAction(connectName, "setAcl", arguments);
    }

    /**
     * 执行forGetAclAction处理
     *
     * @param connectName connect名称
     * @param path 路径
     * @param watch 参数
     */
    public static void forGetAclAction(String connectName, String path, boolean watch) {
        List<ShellZKClientActionArgument> arguments = new ArrayList<>(12);
        if (watch) {
            arguments.add(ShellZKClientActionArgument.ofArgument("-w"));
        }
        arguments.add(ShellZKClientActionArgument.ofArgument(path));
        ShellZKEventUtil.zkClientAction(connectName, "getAcl", arguments);
    }

    /**
     * 执行forStatAction处理
     *
     * @param connectName connect名称
     * @param path 路径
     * @param watch 参数
     */
    public static void forStatAction(String connectName, String path, boolean watch) {
        List<ShellZKClientActionArgument> arguments = new ArrayList<>(12);
        if (watch) {
            arguments.add(ShellZKClientActionArgument.ofArgument("-w"));
        }
        arguments.add(ShellZKClientActionArgument.ofArgument(path));
        ShellZKEventUtil.zkClientAction(connectName, "stat", arguments);
    }

    /**
     * 执行forGetEphemeralsAction处理
     *
     * @param connectName connect名称
     * @param path 路径
     */
    public static void forGetEphemeralsAction(String connectName, String path) {
        List<ShellZKClientActionArgument> arguments = new ArrayList<>(12);
        arguments.add(ShellZKClientActionArgument.ofArgument(path));
        ShellZKEventUtil.zkClientAction(connectName, "getEphemerals", arguments);
    }

    /**
     * 执行forGetAll子级数值Action处理
     *
     * @param connectName connect名称
     * @param path 路径
     */
    public static void forGetAllChildrenNumberAction(String connectName, String path) {
        List<ShellZKClientActionArgument> arguments = new ArrayList<>(4);
        arguments.add(ShellZKClientActionArgument.ofArgument(path));
        ShellZKEventUtil.zkClientAction(connectName, "getAllChildrenNumber", arguments);
    }

    /**
     * 执行forSyncAction处理
     *
     * @param connectName connect名称
     * @param path 路径
     */
    public static void forSyncAction(String connectName, String path) {
        List<ShellZKClientActionArgument> arguments = new ArrayList<>(4);
        arguments.add(ShellZKClientActionArgument.ofArgument(path));
        ShellZKEventUtil.zkClientAction(connectName, "sync", arguments);
    }

    /**
     * 执行for删除Action处理
     *
     * @param connectName connect名称
     * @param path 路径
     * @param version 版本
     */
    public static void forDeleteAction(String connectName, String path, Integer version) {
        List<ShellZKClientActionArgument> arguments = new ArrayList<>(4);
        if (version != null) {
            arguments.add(ShellZKClientActionArgument.ofArgument("-v", version));
        }
        arguments.add(ShellZKClientActionArgument.ofArgument(path));
        ShellZKEventUtil.zkClientAction(connectName, "delete", arguments);
    }

    /**
     * 执行for列表QuotaAction处理
     *
     * @param connectName connect名称
     * @param path 路径
     */
    public static void forListQuotaAction(String connectName, String path) {
        List<ShellZKClientActionArgument> arguments = new ArrayList<>(4);
        arguments.add(ShellZKClientActionArgument.ofArgument(path));
        ShellZKEventUtil.zkClientAction(connectName, "listquota", arguments);
    }

    /**
     * 执行forDelQuotaAction处理
     *
     * @param connectName connect名称
     * @param path 路径
     * @param bytes 字节数组
     * @param count 数量
     */
    public static void forDelQuotaAction(String connectName, String path, boolean bytes, boolean count) {
        List<ShellZKClientActionArgument> arguments = new ArrayList<>(8);
        if (bytes) {
            arguments.add(ShellZKClientActionArgument.ofArgument("-b"));
        }
        if (count) {
            arguments.add(ShellZKClientActionArgument.ofArgument("-n"));
        }
        arguments.add(ShellZKClientActionArgument.ofArgument(path));
        ShellZKEventUtil.zkClientAction(connectName, "delquota", arguments);
    }

    /**
     * 执行forSetQuotaAction处理
     *
     * @param connectName connect名称
     * @param path 路径
     * @param bytes 字节数组
     * @param count 数量
     */
    public static void forSetQuotaAction(String connectName, String path, long bytes, long count) {
        List<ShellZKClientActionArgument> arguments = new ArrayList<>(8);
        if (bytes >= 0) {
            arguments.add(ShellZKClientActionArgument.ofArgument("-b", bytes));
        }
        if (count >= 0) {
            arguments.add(ShellZKClientActionArgument.ofArgument("-n", count));
        }
        arguments.add(ShellZKClientActionArgument.ofArgument(path));
        ShellZKEventUtil.zkClientAction(connectName, "setquota", arguments);
    }

    /**
     * 执行for添加AuthAction处理
     *
     * @param connectName connect名称
     * @param scheme 参数
     * @param auth 参数
     */
    public static void forAddAuthAction(String connectName, String scheme, String auth) {
        List<ShellZKClientActionArgument> arguments = new ArrayList<>(4);
        arguments.add(ShellZKClientActionArgument.ofArgument(scheme));
        arguments.add(ShellZKClientActionArgument.ofArgument(auth));
        ShellZKEventUtil.zkClientAction(connectName, "addauth", arguments);
    }
}
