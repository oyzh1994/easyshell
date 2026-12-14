package cn.oyzh.easyshell.tabs.db;

import cn.oyzh.easyshell.tabs.db.ShellDBTabIdentity;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.db.query.ShellQueryTarget;
import cn.oyzh.easyshell.db.record.ShellRecordTarget;
import cn.oyzh.easyshell.db.terminal.ShellTerminalTarget;
import cn.oyzh.easyshell.db.routine.ShellRoutineTarget;
import cn.oyzh.easyshell.db.view.ShellViewTarget;
import cn.oyzh.easyshell.db.table.ShellTableTarget;
import cn.oyzh.easyshell.tabs.db.query.ShellDBQueryMainTab;
import cn.oyzh.easyshell.tabs.db.routine.ShellDBFunctionDesignTab;
import cn.oyzh.easyshell.tabs.db.routine.ShellDBProcedureDesignTab;
import cn.oyzh.easyshell.tabs.db.table.ShellDBTableDesignTab;
import cn.oyzh.easyshell.tabs.db.view.ShellDBViewDesignTab;
import cn.oyzh.easyshell.tabs.db.record.ShellDBRecordTab;
import cn.oyzh.easyshell.tabs.db.terminal.ShellDBTerminalTab;
import javafx.scene.control.Tab;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * 库/模式作用域标签页工具
 * <p>
 * 查询页、终端页、记录页是各数据库共用的标签页，不继承方言设计页基类，
 * 因此关闭库/模式时只清理设计页会留下这些页面。本工具按「来源节点」或「作用域名」
 * 识别属于该库/模式的共用标签页，供各方言标签面板统一调用。
 *
 * @author oyzh
 * @since 2026-12-10
 */
public final class ShellDBScopeTabUtil {

    /**
     * 私有构造，禁止实例化
     */
    private ShellDBScopeTabUtil() {
    }

    /**
     * 找出属于指定库/模式的共用标签页
     *
     * @param tabs   当前标签页集合
     * @param dbItem 库或模式节点
     * @param scope  作用域名称（库名或模式名）
     * @return 待关闭的标签页
     */
    public static List<Tab> scopeTabs(Collection<Tab> tabs, Object dbItem, String scope) {
        List<Tab> result = new ArrayList<>();
        if (tabs == null) {
            return result;
        }
        for (Tab tab : tabs) {
            if (belongsTo(tab, dbItem, scope)) {
                result.add(tab);
            }
        }
        return result;
    }

    /**
     * 判断标签页是否属于指定作用域
     */
    private static boolean belongsTo(Tab tab, Object dbItem, String scope) {
        if (tab instanceof ShellDBQueryMainTab queryTab) {
            ShellQueryTarget target = queryTab.target();
            // 来源节点优先：同连接不同库可能存在同名模式，仅按名称比较会误关
            return target != null && (ShellDBTabIdentity.sameScope(target.source(), dbItem) || sameScope(target.scope(), scope));
        }
        if (tab instanceof ShellDBTerminalTab terminalTab) {
            ShellTerminalTarget target = terminalTab.target();
            return target != null && (ShellDBTabIdentity.sameScope(target.source(), dbItem) || sameScope(target.scope(), scope));
        }
        if (tab instanceof ShellDBRecordTab recordTab) {
            ShellRecordTarget target = recordTab.target();
            // 记录页来源是表/视图节点，只能按作用域名匹配
            return target != null && sameScope(target.scope(), scope);
        }
        if (tab instanceof ShellDBViewDesignTab viewTab) {
            ShellViewTarget<?> target = viewTab.target();
            return target != null && (ShellDBTabIdentity.sameScope(target, dbItem) || sameScope(viewTab.scope(), scope));
        }
        if (tab instanceof ShellDBFunctionDesignTab functionTab) {
            ShellRoutineTarget target = functionTab.target();
            return target != null && (ShellDBTabIdentity.sameScope(target, dbItem) || sameScope(functionTab.scope(), scope));
        }
        if (tab instanceof ShellDBProcedureDesignTab procedureTab) {
            ShellRoutineTarget target = procedureTab.target();
            return target != null && (ShellDBTabIdentity.sameScope(target, dbItem) || sameScope(procedureTab.scope(), scope));
        }
        if (tab instanceof ShellDBTableDesignTab tableTab) {
            ShellTableTarget<?> target = tableTab.target();
            return target != null && (ShellDBTabIdentity.sameScope(target, dbItem) || sameScope(tableTab.scope(), scope));
        }
        return false;
    }

    /**
     * 作用域名称比较，忽略大小写；空名称不参与匹配
     */
    private static boolean sameScope(String left, String right) {
        return StringUtil.isNotBlank(right) && StringUtil.equalsIgnoreCase(left, right);
    }
}
