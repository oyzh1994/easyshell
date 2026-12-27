package cn.oyzh.easyshell.query.zk;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.common.util.CollectionUtil;
import cn.oyzh.easyshell.util.zk.ShellZKACLUtil;
import org.apache.zookeeper.CreateMode;
import org.apache.zookeeper.data.ACL;

import java.util.ArrayList;
import java.util.List;

/**
 * zk查询参数
 *
 * @author oyzh
 * @since 2025-09-04
 */
public class ShellZKQueryParam {

    /**
     * 内容
     */
    private String content;

    /**
     * 获取Content
     *
     * @return 获取到的Content
     */
    public String getContent() {
        return content;
    }

    /**
     * 参数
     */
    private List<String> params;

    /**
     * 设置内容
     *
     * @param content 内容
     */
    public void setContent(String content) {
        this.content = content;
        String[] arr = this.content.trim().split(" ");
        this.params = new ArrayList<>();
        for (String s : arr) {
            if (!s.isBlank()) {
                this.params.add(s);
            }
        }
    }

    /**
     * 判断是否为Ls
     *
     * @return 是否满足条件
     */
    public boolean isLs() {
        return "ls".equalsIgnoreCase(this.getCommand());
    }

    /**
     * 判断是否为GetEphemerals
     *
     * @return 是否满足条件
     */
    public boolean isGetEphemerals() {
        return "getEphemerals".equalsIgnoreCase(this.getCommand());
    }

    /**
     * 判断是否为GetAll子级数值
     *
     * @return 是否满足条件
     */
    public boolean isGetAllChildrenNumber() {
        return "getAllChildrenNumber".equalsIgnoreCase(this.getCommand());
    }

    /**
     * 判断是否为Whoami
     *
     * @return 是否满足条件
     */
    public boolean isWhoami() {
        return "whoami".equalsIgnoreCase(this.getCommand());
    }

    /**
     * 判断是否为Srvr
     *
     * @return 是否满足条件
     */
    public boolean isSrvr() {
        return "srvr".equalsIgnoreCase(this.getCommand());
    }

    /**
     * 判断是否为Mntr
     *
     * @return 是否满足条件
     */
    public boolean isMntr() {
        return "mntr".equalsIgnoreCase(this.getCommand());
    }

    /**
     * 判断是否为Envi
     *
     * @return 是否满足条件
     */
    public boolean isEnvi() {
        return "envi".equalsIgnoreCase(this.getCommand());
    }

    /**
     * 判断是否为配置
     *
     * @return 是否满足条件
     */
    public boolean isConf() {
        return "conf".equalsIgnoreCase(this.getCommand());
    }

    /**
     * 判断是否为Cons
     *
     * @return 是否满足条件
     */
    public boolean isCons() {
        return "cons".equalsIgnoreCase(this.getCommand());
    }

    /**
     * 判断是否为Ruok
     *
     * @return 是否满足条件
     */
    public boolean isRuok() {
        return "ruok".equalsIgnoreCase(this.getCommand());
    }

    /**
     * 判断是否为Crst
     *
     * @return 是否满足条件
     */
    public boolean isCrst() {
        return "crst".equalsIgnoreCase(this.getCommand());
    }

    /**
     * 判断是否为Srst
     *
     * @return 是否满足条件
     */
    public boolean isSrst() {
        return "srst".equalsIgnoreCase(this.getCommand());
    }

    /**
     * 判断是否为Stat4
     *
     * @return 是否满足条件
     */
    public boolean isStat4() {
        return "stat4".equalsIgnoreCase(this.getCommand());
    }

    /**
     * 判断是否为Wchc
     *
     * @return 是否满足条件
     */
    public boolean isWchc() {
        return "wchc".equalsIgnoreCase(this.getCommand());
    }

    /**
     * 判断是否为Wchs
     *
     * @return 是否满足条件
     */
    public boolean isWchs() {
        return "wchs".equalsIgnoreCase(this.getCommand());
    }

    /**
     * 判断是否为Wchp
     *
     * @return 是否满足条件
     */
    public boolean isWchp() {
        return "wchp".equalsIgnoreCase(this.getCommand());
    }

    /**
     * 判断是否为Dump
     *
     * @return 是否满足条件
     */
    public boolean isDump() {
        return "dump".equalsIgnoreCase(this.getCommand());
    }

    /**
     * 判断是否为Reqs
     *
     * @return 是否满足条件
     */
    public boolean isReqs() {
        return "reqs".equalsIgnoreCase(this.getCommand());
    }

    /**
     * 判断是否为Dirs
     *
     * @return 是否满足条件
     */
    public boolean isDirs() {
        return "dirs".equalsIgnoreCase(this.getCommand());
    }

    /**
     * 判断是否为Ls2
     *
     * @return 是否满足条件
     */
    public boolean isLs2() {
        return "ls2".equalsIgnoreCase(this.getCommand());
    }

    /**
     * 判断是否为Get
     *
     * @return 是否满足条件
     */
    public boolean isGet() {
        return "get".equalsIgnoreCase(this.getCommand());
    }

    /**
     * 判断是否为Set
     *
     * @return 是否满足条件
     */
    public boolean isSet() {
        return "set".equalsIgnoreCase(this.getCommand());
    }

    /**
     * 判断是否为创建
     *
     * @return 是否满足条件
     */
    public boolean isCreate() {
        return "create".equalsIgnoreCase(this.getCommand());
    }

    /**
     * 判断是否为Sync
     *
     * @return 是否满足条件
     */
    public boolean isSync() {
        return "sync".equalsIgnoreCase(this.getCommand());
    }

    /**
     * 判断是否为GetACL
     *
     * @return 是否满足条件
     */
    public boolean isGetACL() {
        return "getAcl".equalsIgnoreCase(this.getCommand());
    }

    /**
     * 判断是否为Stat
     *
     * @return 是否满足条件
     */
    public boolean isStat() {
        return "stat".equalsIgnoreCase(this.getCommand());
    }

    /**
     * 判断是否为SetQuota
     *
     * @return 是否满足条件
     */
    public boolean isSetQuota() {
        return "setquota".equalsIgnoreCase(this.getCommand());
    }

    /**
     * 判断是否为Listquota
     *
     * @return 是否满足条件
     */
    public boolean isListquota() {
        return "listquota".equalsIgnoreCase(this.getCommand());
    }

    /**
     * 判断是否为Rmr
     *
     * @return 是否满足条件
     */
    public boolean isRmr() {
        return "rmr".equalsIgnoreCase(this.getCommand());
    }

    /**
     * 判断是否为Deleteall
     *
     * @return 是否满足条件
     */
    public boolean isDeleteall() {
        return "deleteall".equalsIgnoreCase(this.getCommand());
    }

    /**
     * 判断是否为删除
     *
     * @return 是否满足条件
     */
    public boolean isDelete() {
        return "delete".equalsIgnoreCase(this.getCommand());
    }

    /**
     * 判断是否为SetACL
     *
     * @return 是否满足条件
     */
    public boolean isSetACL() {
        return "setAcl".equalsIgnoreCase(this.getCommand());
    }

    /**
     * 获取路径
     *
     * @return 获取到的路径
     */
    public String getPath() {
        try {
            if (this.isGetEphemerals()) {
                if (this.params.size() == 2) {
                    return this.params.get(1);
                }
            }
            if (this.isSync() || this.isLs2() || this.isGetAllChildrenNumber() || this.isStat() || this.isListquota()
                    || this.isRmr() || this.isDeleteall() || this.isDelete()) {
                return this.params.get(1);
            }
            if (this.isLs()) {
                if (this.hasParamStat()) {
                    return this.params.get(2);
                }
                return this.params.get(1);
            }
            if (this.isGet()) {
                if (this.hasParamStat()) {
                    return this.params.get(2);
                }
                return this.params.get(1);
            }
            if (this.isSet()) {
                if (this.hasParamStat()) {
                    return this.params.get(2);
                }
                return this.params.get(1);
            }
            if (this.isGetACL()) {
                if (this.hasParamStat()) {
                    return this.params.get(2);
                }
                return this.params.get(1);
            }
            if (this.isCreate()) {
                int index = 0;
                for (String param : this.params) {
                    if (index == 0 || param.equals("-s")
                            || param.equals("-c")
                            || param.equals("-e")) {
                        index++;
                        continue;
                    }
                    return param;
                }
            }
            if (this.isSetACL()) {
                int index = 0;
                for (String param : this.params) {
                    if (index == 0 || param.equals("-s")) {
                        index++;
                        continue;
                    }
                    return param;
                }
            }
            if (this.isSetQuota()) {
                int index = 0;
                boolean isParam = false;
                for (String param : this.params) {
                    if (index == 0) {
                        index++;
                        continue;
                    }
                    if (param.startsWith("-")) {
                        index++;
                        isParam = true;
                        continue;
                    }
                    if (isParam) {
                        isParam = false;
                        continue;
                    }
                    return param;
                }
            }
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
        }
        return null;
    }

    /**
     * 获取数据
     *
     * @return 获取到的数据
     */
    public String getData() {
        try {
            if (this.isSet()) {
                if (this.hasParamStat()) {
                    return this.params.get(3);
                }
                return this.params.get(2);
            }
            if (this.isCreate()) {
                int index = 0;
                for (String param : this.params) {
                    if (index == 0 || param.equals("-s")
                            || param.equals("-c")
                            || param.equals("-e")
                            || param.startsWith("/")) {
                        index++;
                        continue;
                    }
                    return param;
                }
            }
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
        }
        return null;
    }

    /**
     * 获取参数B
     *
     * @return 获取到的参数B
     */
    public long getParamB() {
        boolean isParam = false;
        for (String param : this.params) {
            if (param.equals("-b")) {
                isParam = true;
                continue;
            }
            if (isParam) {
                return Long.parseLong(param);
            }
        }
        return -1;
    }

    /**
     * 获取参数N
     *
     * @return 获取到的参数N
     */
    public int getParamN() {
        boolean isParam = false;
        for (String param : this.params) {
            if (param.equals("-n")) {
                isParam = true;
                continue;
            }
            if (isParam) {
                return Integer.parseInt(param);
            }
        }
        return -1;
    }

    /**
     * 获取参数V
     *
     * @return 获取到的参数V
     */
    public int getParamV() {
        boolean isParam = false;
        for (String param : this.params) {
            if (param.equals("-v")) {
                isParam = true;
                continue;
            }
            if (isParam) {
                return Integer.parseInt(param);
            }
        }
        return -1;
    }

    /**
     * 获取创建模式
     *
     * @return 获取到的创建模式
     */
    public CreateMode getCreateMode() {
        boolean ephemeral = false;
        boolean container = false;
        boolean sequential = false;
        for (String param : params) {
            if (param.equals("-e")) {
                ephemeral = true;
            } else if (param.equals("-c")) {
                container = true;
            } else if (param.equals("-s")) {
                sequential = true;
            }
        }
        if (container) {
            return CreateMode.CONTAINER;
        }
        if (sequential && ephemeral) {
            return CreateMode.EPHEMERAL_SEQUENTIAL;
        }
        if (ephemeral) {
            return CreateMode.EPHEMERAL;
        }
        if (sequential) {
            return CreateMode.PERSISTENT_SEQUENTIAL;
        }
        return CreateMode.PERSISTENT;
    }

    /**
     * 获取ACL
     *
     * @return 获取到的ACL
     */
    public List<ACL> getACL() {
        // 必须是可变列表：ZooKeeper 3.10 的 validateACL 会调用 aclList.contains(null)，
        // List.of 不可变列表对 contains(null) 抛 NPE，导致终端 create/setAcl 命令失败。
        List<ACL> aclList = new java.util.ArrayList<>(List.of(ShellZKACLUtil.OPEN_ACL));
        if (this.isCreate()) {
            int index = 0;
            for (String param : this.params) {
                if (index == 0 || param.equals("-s")
                        || param.equals("-c")
                        || param.equals("-e")
                        || param.startsWith("/")
                        || !param.contains(":")) {
                    index++;
                    continue;
                }
                aclList = ShellZKACLUtil.parseAcl(param);
            }
        } else if (this.isSetACL()) {
            int index = 0;
            for (String param : this.params) {
                if (index == 0 || param.equals("-s")
                        || param.equals("-v")
                        || param.startsWith("/")
                        || !param.contains(":")) {
                    index++;
                    continue;
                }
                aclList = ShellZKACLUtil.parseAcl(param);
            }
        }
        return aclList;
    }

    /**
     * 判断是否包含参数Stat
     *
     * @return 是否满足条件
     */
    public boolean hasParamStat() {
        if (this.isCreate()) {
            return false;
        }
        if (this.isLs2() || this.isStat()) {
            return true;
        }
        for (String param : this.params) {
            if ("-s".equals(param)) {
                return true;
            }
        }
        return false;
    }

    /**
     * 获取命令
     *
     * @return 获取到的命令
     */
    public String getCommand() {
        return CollectionUtil.getFirst(this.params);
    }
}
