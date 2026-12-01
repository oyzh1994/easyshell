package cn.oyzh.easyshell.db.data;

/**
 * 数据对象类型
 * <p>
 * 与旧 Provider 专用页面的页签一一对应，用于导出、导入、传输的对象选择。
 *
 * @author oyzh
 * @since 2026-12-01
 */
public enum ShellDataObjectType {

    /**
     * 表，MongoDB 中对应集合
     */
    TABLE,

    /**
     * 视图
     */
    VIEW,

    /**
     * 函数
     */
    FUNCTION,

    /**
     * 存储过程
     */
    PROCEDURE,

    /**
     * 触发器
     */
    TRIGGER,

    /**
     * 序列
     */
    SEQUENCE,

    /**
     * 事件
     */
    EVENT,

    /**
     * 用户自定义类型
     */
    CUSTOM_TYPE,
}
