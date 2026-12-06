package cn.oyzh.easyshell.event.db;

/**
 * 数据库对象种类
 * <p>
 * 变更事件只声明对象种类，订阅端按种类刷新对应缓存，
 * 避免每种对象在各方言页面里各自实现一份相同的处理模板。
 *
 * @author oyzh
 * @since 2026-12-06
 */
public enum ShellDBObjectKind {

    /**
     * 数据库
     */
    DATABASE,

    /**
     * 模式
     */
    SCHEMA,

    /**
     * 表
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
     * 序列
     */
    SEQUENCE,

    /**
     * 事件
     */
    EVENT,

    /**
     * 索引
     */
    INDEX,

    /**
     * 触发器
     */
    TRIGGER,

    /**
     * 类型
     */
    TYPE
}
