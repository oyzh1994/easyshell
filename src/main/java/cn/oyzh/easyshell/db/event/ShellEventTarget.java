package cn.oyzh.easyshell.db.event;

import cn.oyzh.easyshell.greatsql.generator.event.GreatsqlEventAlertSqlGenerator;
import cn.oyzh.easyshell.greatsql.generator.event.GreatsqlEventCreateSqlGenerator;
import cn.oyzh.easyshell.internal.ShellBaseClient;
import cn.oyzh.easyshell.query.ShellQueryEditor;
import cn.oyzh.easyshell.query.greatsql.ShellGreatsqlQueryEditor;
import cn.oyzh.easyshell.query.mariadb.ShellMariadbQueryEditor;
import cn.oyzh.easyshell.query.dolt.ShellDoltQueryEditor;
import cn.oyzh.easyshell.query.polardbx.ShellPolardbxQueryEditor;
import cn.oyzh.easyshell.query.mysql.ShellMysqlQueryEditor;
import cn.oyzh.easyshell.trees.db.group.ShellDBEventsTreeItem;
import cn.oyzh.fx.db.DBClient;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.db.event.DBEvent;
import cn.oyzh.fx.db.object.DBDialectObject;
import cn.oyzh.fx.db.param.DBEventAlertParam;
import cn.oyzh.fx.db.param.DBEventCreateParam;
import cn.oyzh.fx.db.util.DBUtil;
import cn.oyzh.easyshell.mariadb.generator.event.MariadbEventAlertSqlGenerator;
import cn.oyzh.easyshell.dolt.generator.event.DoltEventAlertSqlGenerator;
import cn.oyzh.easyshell.mariadb.generator.event.MariadbEventCreateSqlGenerator;
import cn.oyzh.easyshell.dolt.generator.event.DoltEventCreateSqlGenerator;
import cn.oyzh.easyshell.polardbx.generator.event.PolardbxEventAlertSqlGenerator;
import cn.oyzh.easyshell.polardbx.generator.event.PolardbxEventCreateSqlGenerator;
import cn.oyzh.easyshell.mysql.generator.event.MysqlEventAlertSqlGenerator;
import cn.oyzh.easyshell.mysql.generator.event.MysqlEventCreateSqlGenerator;
import cn.oyzh.fx.db.generator.DBEventAlertSqlGenerator;
import cn.oyzh.fx.db.generator.DBEventCreateSqlGenerator;

/**
 * 事件设计目标公共契约。
 * <p>
 * 统一事件设计页通过本契约完成作用域信息、事件对象创建、定义编辑器、补全绑定、CRUD 与
 * SQL 预览分派；各支持事件的方言作用域节点（库节点）实现本契约即可复用统一设计页。
 * 目前 MySQL/MariaDB/GreatSQL 支持事件，新增方言时只需在此扩展分派分支。
 *
 * @author oyzh
 * @since 2026-12-15
 */
public interface ShellEventTarget<C extends ShellBaseClient & DBClient> extends DBDialectObject {

    /**
     * 获取客户端
     *
     * @return 客户端
     */
    C client();

    /**
     * 获取所属库名称
     *
     * @return 库名称
     */
    String dbName();

    /**
     * 获取所属模式名称
     *
     * @return 模式名称
     */
    String schema();

    /**
     * 获取连接名称
     *
     * @return 连接名称
     */
    String connectName();

    /**
     * 获取连接用户名
     *
     * @return 用户名
     */
    String userName();

    /**
     * 获取事件分组子节点（新建成功后挂树用）
     *
     * @return 事件分组节点
     */
    ShellDBEventsTreeItem<C> getEventTypeChild();

    /**
     * 新建方言事件对象
     *
     * @return 事件对象
     */
    default DBEvent newEvent() {
        return this.client().newEventInstance();
    }

    /**
     * 创建事件定义编辑器
     *
     * @return 编辑器实例
     */
    default ShellQueryEditor newEventEditor() {
        DBDialect dialect = this.getDialect();
        if (dialect == null) {
            return null;
        }
        return switch (dialect) {
            case MYSQL -> new ShellMysqlQueryEditor();
            case MARIADB -> new ShellMariadbQueryEditor();
            case DOLT -> new ShellDoltQueryEditor();
            case GREATSQL -> new ShellGreatsqlQueryEditor();
            case POLARDBX -> new ShellPolardbxQueryEditor();
            default -> null;
        };
    }

    /**
     * 绑定定义编辑器的补全上下文
     *
     * @param editor 定义编辑器
     */
    default void bindEventCompletion(ShellQueryEditor editor) {
        if (editor != null) {
            editor.bindCompletion(this);
        }
    }

    /**
     * 新建事件的默认定义者（方言字面量）
     *
     * @return 默认定义者
     */
    default String defaultDefiner() {
        return DBUtil.wrap(this.userName(), this.getDialect()) + "@`%`";
    }

    /**
     * 查询事件
     *
     * @param eventName 事件名称
     * @param <E>       事件类型
     * @return 事件对象
     */
    default <E extends DBEvent> E designSelectEvent(String eventName) {
        return this.client().selectEvent(this.client().eventParam(this.dbName(), this.schema(), eventName));
    }

    /**
     * 创建事件
     *
     * @param event 事件对象
     * @param <E>   事件类型
     */
    default <E extends DBEvent> void designCreateEvent(E event) {
        DBEventCreateParam<E> param = new DBEventCreateParam<>(this.dbName(), this.schema());
        param.setEvent(event);
        this.client().applyScope(param, this.dbName(), this.schema());
        this.client().createEvent(param);
    }

    /**
     * 修改事件
     *
     * @param event 事件对象
     * @param <E>   事件类型
     */
    default <E extends DBEvent> void designAlertEvent(E event) {
        DBEventAlertParam<E> param = new DBEventAlertParam<>(this.dbName(), this.schema());
        param.setEvent(event);
        this.client().applyScope(param, this.dbName(), this.schema());
        this.client().alertEvent(param);
    }

    /**
     * 生成创建预览 SQL
     *
     * @param param 创建参数
     * @return SQL
     */
    default String createEventSql(DBEventCreateParam<?> param) {
        return switch (this.getDialect()) {
            case MYSQL -> DBEventCreateSqlGenerator.generateSqlSingle(param, MysqlEventCreateSqlGenerator.class);
            case MARIADB -> DBEventCreateSqlGenerator.generateSqlSingle(param, MariadbEventCreateSqlGenerator.class);
            case DOLT -> DBEventCreateSqlGenerator.generateSqlSingle(param, DoltEventCreateSqlGenerator.class);
            case GREATSQL -> DBEventCreateSqlGenerator.generateSqlSingle(param, GreatsqlEventCreateSqlGenerator.class);
            case POLARDBX -> DBEventCreateSqlGenerator.generateSqlSingle(param, PolardbxEventCreateSqlGenerator.class);
            default -> throw new UnsupportedOperationException("Event create preview is not supported by " + this.getDialect());
        };
    }

    /**
     * 生成修改预览 SQL
     *
     * @param param 修改参数
     * @return SQL
     */
    default String alertEventSql(DBEventAlertParam<?> param) {
        return switch (this.getDialect()) {
            case MYSQL -> DBEventAlertSqlGenerator.generateSqlSingle(param, MysqlEventAlertSqlGenerator.class);
            case MARIADB -> DBEventAlertSqlGenerator.generateSqlSingle(param, MariadbEventAlertSqlGenerator.class);
            case DOLT -> DBEventAlertSqlGenerator.generateSqlSingle(param, DoltEventAlertSqlGenerator.class);
            case GREATSQL -> DBEventAlertSqlGenerator.generateSqlSingle(param, GreatsqlEventAlertSqlGenerator.class);
            case POLARDBX -> DBEventAlertSqlGenerator.generateSqlSingle(param, PolardbxEventAlertSqlGenerator.class);
            default -> throw new UnsupportedOperationException("Event alert preview is not supported by " + this.getDialect());
        };
    }
}
