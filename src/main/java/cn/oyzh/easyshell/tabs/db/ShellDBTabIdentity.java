package cn.oyzh.easyshell.tabs.db;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db.record.ShellRecordTarget;
import cn.oyzh.easyshell.db.terminal.ShellTerminalTarget;
import cn.oyzh.easyshell.internal.ShellBaseClient;
import cn.oyzh.easyshell.trees.db.ShellDBTreeItem;
import cn.oyzh.easyshell.trees.db.object.ShellDBTableTreeItem;
import cn.oyzh.easyshell.trees.db.object.ShellDBViewTreeItem;
import cn.oyzh.easyshell.trees.db.scope.ShellDBScopeTarget;
import cn.oyzh.fx.db.DBDialect;

/**
 * 数据库标签页业务身份判定。
 * <p>
 * 树节点刷新会重建作用域节点、表/视图/函数节点及其承载的业务对象；如果按对象引用判重，
 * 刷新后同一个数据库对象会被当成新对象，导致重复打开标签页。这里统一按连接、库/模式、
 * 对象类型与名称组成业务身份，保证刷新前后判定一致。
 *
 * @author oyzh
 * @since 2026-12-15
 */
public final class ShellDBTabIdentity {

    private ShellDBTabIdentity() {
    }

    private record ScopeKey(String connectName, String dbName, String schema) {
    }

    /**
     * 判断两个作用域是否为同一业务作用域
     *
     * @param left  左侧对象
     * @param right 右侧对象
     * @return 是否相同
     */
    public static boolean sameScope(Object left, Object right) {
        if (left == right) {
            return true;
        }
        ScopeKey a = scopeKey(left);
        ScopeKey b = scopeKey(right);
        return a != null && b != null
                && StringUtil.equals(a.connectName(), b.connectName())
                && StringUtil.equals(a.dbName(), b.dbName())
                && StringUtil.equals(a.schema(), b.schema());
    }

    /**
     * 判断记录页目标是否指向指定树节点上的同名表/视图
     *
     * @param target 记录页目标
     * @param source 查找来源（表/视图树节点或作用域节点）
     * @param name   表/视图名称
     * @return 是否相同
     */
    public static boolean sameRecordSource(ShellRecordTarget target, Object source, String name) {
        if (target == null || source == null) {
            return false;
        }
        String connectName = target.connectName();
        String scope = target.scope();
        if (source instanceof ShellDBTreeItem<?, ?> item) {
            if (!StringUtil.equals(connectName, item.connectName())
                    || !StringUtil.equals(scope, item.scopeName())
                    || !StringUtil.equals(name, target.objectName())) {
                return false;
            }
            // 通用 JDBC 分层结构（库+模式）下 scope 只有模式名，必须再比对库名，
            // 否则 db1.public.t 与 db2.public.t 会被当成同一记录页
            if (target.getDialect() == DBDialect.JDBC
                    && target.source() instanceof ShellDBTreeItem<?, ?> targetItem
                    && !StringUtil.equals(targetItem.dbName(), item.dbName())) {
                return false;
            }
            // 只有来源本身是表/视图对象节点时才能用对象类型区分；
            // 来源为模式/库/根节点时没有对象类型语义，不能据此排除视图记录页。
            boolean viewSource = item instanceof ShellDBViewTreeItem<?, ?, ?, ?>;
            boolean objectSource = viewSource || item instanceof ShellDBTableTreeItem<?, ?, ?, ?>;
            return !objectSource || target.view() == viewSource;
        }
        ScopeKey key = scopeKey(source);
        return key != null
                && StringUtil.equals(connectName, key.connectName())
                && StringUtil.equals(scope, key.schema() == null ? key.dbName() : key.schema())
                && StringUtil.equals(name, target.objectName());
    }

    private static ScopeKey scopeKey(Object value) {
        if (value instanceof ShellDBScopeTarget<?> target) {
            return new ScopeKey(connectName(target.client()), target.dbName(), target.schema());
        }
        if (value instanceof ShellDBTreeItem<?, ?> item) {
            return new ScopeKey(item.connectName(), item.dbName(), item.schema());
        }
        if (value instanceof ShellTerminalTarget target) {
            return new ScopeKey(target.connectName(), target.database(), target.scope());
        }
        return null;
    }

    private static String connectName(Object client) {
        return client instanceof ShellBaseClient baseClient ? baseClient.connectName() : null;
    }
}
