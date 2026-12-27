package cn.oyzh.easyshell.zk;

import cn.oyzh.common.Const;
import cn.oyzh.common.dto.FriendlyInfo;
import cn.oyzh.easyshell.util.ShellI18nHelper;
import org.apache.zookeeper.data.Stat;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/**
 * zk状态解析器
 *
 * @author oyzh
 * @since 2025-09-04
 */
public class ShellZKStatParser implements Function<Stat, List<FriendlyInfo<Stat>>> {

    /**
     * 当前实例
     */
    public final static ShellZKStatParser INSTANCE = new ShellZKStatParser();

    @Override
    public List<FriendlyInfo<Stat>> apply( Stat stat) {
        List<FriendlyInfo<Stat>> statInfos = new ArrayList<>();

        // 创建节点事务ID
        FriendlyInfo<Stat> czxid = new FriendlyInfo<>();
        czxid.name("czxid");
        czxid.value(stat.getCzxid());
        czxid.friendlyName(ShellI18nHelper.zkStatCzxid());
        czxid.friendlyValue(czxid.value());

        // 最后修改节点事务ID
        FriendlyInfo<Stat> mzxid = new FriendlyInfo<>();
        mzxid.name("mzxid");
        mzxid.value(stat.getMzxid());
        mzxid.friendlyName(ShellI18nHelper.zkStatMzxid());
        mzxid.friendlyValue(mzxid.value());

        // 最后修改子节点事务ID
        FriendlyInfo<Stat> pzxid = new FriendlyInfo<>();
        pzxid.name("pzxid");
        pzxid.value(stat.getPzxid());
        pzxid.friendlyName(ShellI18nHelper.zkStatPzxid());
        pzxid.friendlyValue(pzxid.value());

        // 创建时间
        FriendlyInfo<Stat> ctime = new FriendlyInfo<>();
        ctime.name("ctime");
        ctime.value(stat.getCtime());
        ctime.friendlyName(ShellI18nHelper.zkStatCtime());
        if (ctime.value().equals(0L)) {
            ctime.friendlyValue("");
        } else {
            ctime.friendlyValue(Const.DATE_TIME_FORMAT.format(ctime.value()));
        }

        // 最后修改时间
        FriendlyInfo<Stat> mtime = new FriendlyInfo<>();
        mtime.name("mtime");
        mtime.value(stat.getMtime());
        mtime.friendlyName(ShellI18nHelper.zkStatMtime());
        if (mtime.value().equals(0L)) {
            mtime.friendlyValue("");
        } else {
            mtime.friendlyValue(Const.DATE_TIME_FORMAT.format(mtime.value()));
        }

        // 数据版本号
        FriendlyInfo<Stat> version = new FriendlyInfo<>();
        version.name("version");
        version.value(stat.getVersion());
        version.friendlyName(ShellI18nHelper.zkStatVersion());
        version.friendlyValue(version.value());

        // 权限版本号
        FriendlyInfo<Stat> aversion = new FriendlyInfo<>();
        aversion.name("aversion");
        aversion.value(stat.getAversion());
        aversion.friendlyName(ShellI18nHelper.zkStatAversion());
        aversion.friendlyValue(aversion.value());

        // 子节点版本号
        FriendlyInfo<Stat> cversion = new FriendlyInfo<>();
        cversion.name("cversion");
        cversion.value(stat.getCversion());
        cversion.friendlyName(ShellI18nHelper.zkStatCversion());
        cversion.friendlyValue(cversion.value());

        // 子节点数量
        FriendlyInfo<Stat> numChildren = new FriendlyInfo<>();
        numChildren.name("numChildren");
        numChildren.value(stat.getNumChildren());
        numChildren.friendlyName(ShellI18nHelper.zkStatNumChildren());
        numChildren.friendlyValue(numChildren.value());

        // 数据长度
        FriendlyInfo<Stat> dataLength = new FriendlyInfo<>();
        dataLength.name("dataLength");
        dataLength.value(stat.getDataLength());
        dataLength.friendlyName(ShellI18nHelper.zkStatDataLength());
        dataLength.friendlyValue(dataLength.value());

        // 会话ID
        FriendlyInfo<Stat> ephemeralOwner = new FriendlyInfo<>();
        ephemeralOwner.name("ephemeralOwner");
        ephemeralOwner.value(stat.getEphemeralOwner());
        ephemeralOwner.friendlyName(ShellI18nHelper.zkStatEphemeralOwner());
        ephemeralOwner.friendlyValue(ephemeralOwner.value());

        // 将各个属性的FriendlyInfo添加到statInfos列表中
        statInfos.add(czxid);
        statInfos.add(mzxid);
        statInfos.add(pzxid);
        statInfos.add(ctime);
        statInfos.add(mtime);
        statInfos.add(version);
        statInfos.add(aversion);
        statInfos.add(cversion);
        statInfos.add(dataLength);
        statInfos.add(numChildren);
        statInfos.add(ephemeralOwner);

        // 返回包含Stat对象各个属性的FriendlyInfo列表
        return statInfos;
    }
}
