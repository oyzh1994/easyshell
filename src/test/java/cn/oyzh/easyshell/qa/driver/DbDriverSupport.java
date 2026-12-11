package cn.oyzh.easyshell.qa.driver;

import cn.oyzh.fx.db.column.DBColumn;

import java.util.ArrayList;
import java.util.List;

/**
 * 方言适配器公共辅助。
 *
 * @author oyzh
 * @since 2026-12-11
 */
public final class DbDriverSupport {

    private DbDriverSupport() {
    }

    /**
     * 触发 JDBC provider 上下文静态初始化（单类单独运行时必须）。
     */
    public static void initializeDriverContext() {
        try {
            Class.forName("cn.oyzh.easyshell.driver.ShellJdbcDriverContext");
        } catch (ClassNotFoundException ignored) {
        }
    }

    /**
     * 把通用列集合收窄为方言列类型。
     *
     * @param columns 通用列
     * @param type    方言列类型
     * @param <T>     方言列类型
     * @return 方言列集合
     */
    public static <T extends DBColumn> List<T> cast(List<DBColumn> columns, Class<T> type) {
        List<T> result = new ArrayList<>();
        if (columns == null) {
            return result;
        }
        for (DBColumn column : columns) {
            result.add(type.cast(column));
        }
        return result;
    }

    /**
     * 把通用对象集合收窄为指定方言类型（允许 null 集合，返回空列表）。
     *
     * @param source 通用对象集合
     * @param type   目标类型
     * @param <S>    源对象类型
     * @param <T>    目标对象类型
     * @return 方言对象集合
     */
    public static <S, T> List<T> castAny(List<S> source, Class<T> type) {
        List<T> result = new ArrayList<>();
        if (source == null) {
            return result;
        }
        for (S item : source) {
            result.add(type.cast(item));
        }
        return result;
    }

    /**
     * 驱动是否可达（文件型方言恒可用）。
     *
     * @param driver 驱动
     * @return 可用返回 true
     */
    public static boolean safeOpen(DbDriver driver) {
        try {
            driver.open();
            return true;
        } catch (Throwable ex) {
            System.err.println("[QA] skip driver " + driver.id() + ": " + ex);
            return false;
        }
    }
}
