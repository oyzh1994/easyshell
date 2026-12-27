package cn.oyzh.easyshell.db.info;

import cn.oyzh.common.log.JulLog;
import cn.oyzh.easyshell.controller.db.info.ShellDBDatabaseInfoController;
import cn.oyzh.easyshell.controller.db.info.ShellDBEventInfoController;
import cn.oyzh.easyshell.controller.db.info.ShellDBFunctionInfoController;
import cn.oyzh.easyshell.controller.db.info.ShellDBIndexInfoController;
import cn.oyzh.easyshell.controller.db.info.ShellDBProcedureInfoController;
import cn.oyzh.easyshell.controller.db.info.ShellDBSequenceInfoController;
import cn.oyzh.easyshell.controller.db.info.ShellDBTableInfoController;
import cn.oyzh.easyshell.controller.db.info.ShellDBTriggerInfoController;
import cn.oyzh.easyshell.controller.db.info.ShellDBTypeInfoController;
import cn.oyzh.easyshell.controller.db.info.ShellDBViewInfoController;
import cn.oyzh.fx.plus.information.MessageBox;
import cn.oyzh.fx.plus.window.StageAdapter;
import cn.oyzh.fx.plus.window.StageManager;

/**
 * 数据库对象信息页工厂
 * <p>
 * 数据库、表、视图、函数、过程、事件、序列、索引、触发器、类型各自使用独立的信息页，
 * 方言差异由树节点查询后生成的信息数据表达。
 *
 * @author oyzh
 * @since 2026-12-02
 */
public final class ShellInfoViewFactory {

    /**
     * 数据库信息
     *
     * @param provider 数据库信息数据提供者
     */
    public static void databaseInfo(ShellInfoProvider<ShellInfoDatabase> provider) {
        showInfo(ShellDBDatabaseInfoController.class, provider);
    }

    /**
     * 索引信息
     *
     * @param provider 索引信息数据提供者
     */
    public static void indexInfo(ShellInfoProvider<ShellInfoIndex> provider) {
        showInfo(ShellDBIndexInfoController.class, provider);
    }

    /**
     * 触发器信息
     *
     * @param provider 触发器信息数据提供者
     */
    public static void triggerInfo(ShellInfoProvider<ShellInfoTrigger> provider) {
        showInfo(ShellDBTriggerInfoController.class, provider);
    }

    /**
     * 类型信息
     *
     * @param provider 类型信息数据提供者
     */
    public static void typeInfo(ShellInfoProvider<ShellInfoType> provider) {
        showInfo(ShellDBTypeInfoController.class, provider);
    }

    /**
     * 表信息
     *
     * @param provider 表信息数据提供者
     */
    public static void tableInfo(ShellInfoProvider<ShellInfoTable> provider) {
        showInfo(ShellDBTableInfoController.class, provider);
    }

    /**
     * 视图信息
     *
     * @param provider 视图信息数据提供者
     */
    public static void viewInfo(ShellInfoProvider<ShellInfoDefinition> provider) {
        showInfo(ShellDBViewInfoController.class, provider);
    }

    /**
     * 函数信息
     *
     * @param provider 函数信息数据提供者
     */
    public static void functionInfo(ShellInfoProvider<ShellInfoDefinition> provider) {
        showInfo(ShellDBFunctionInfoController.class, provider);
    }

    /**
     * 过程信息
     *
     * @param provider 过程信息数据提供者
     */
    public static void procedureInfo(ShellInfoProvider<ShellInfoDefinition> provider) {
        showInfo(ShellDBProcedureInfoController.class, provider);
    }

    /**
     * 事件信息
     *
     * @param provider 事件信息数据提供者
     */
    public static void eventInfo(ShellInfoProvider<ShellInfoDefinition> provider) {
        showInfo(ShellDBEventInfoController.class, provider);
    }

    /**
     * 序列信息
     *
     * @param provider 序列信息数据提供者
     */
    public static void sequenceInfo(ShellInfoProvider<ShellInfoSequence> provider) {
        showInfo(ShellDBSequenceInfoController.class, provider);
    }

    /**
     * 显示信息窗口
     *
     * @param clazz    信息页控制器
     * @param provider 信息数据提供者
     */
    private static void showInfo(Class<?> clazz, Object provider) {
        try {
            StageAdapter adapter = StageManager.parseStage(clazz, StageManager.getPrimaryStage());
            adapter.setProp("provider", provider);
            adapter.display();
        } catch (Exception ex) {
            JulLog.error("Exception caught", ex);
            MessageBox.exception(ex, StageManager.getFrontWindow());
        }
    }

    /**
     * 私有构造
     */
    private ShellInfoViewFactory() {
    }
}
