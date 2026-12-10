package cn.oyzh.easyshell.db;

import cn.oyzh.common.object.ObjectCopier;

import java.util.ArrayList;
import java.util.List;

/**
 * 数据库模型复制工具
 * <p>
 * 表设计页编辑的是模型副本，避免直接修改树节点持有的对象。模型类均提供无参构造并
 * 实现 {@link ObjectCopier}，因此可按实际类型反射创建副本，无需再为每种对象单独
 * 维护一个「编辑控件子类」来承载复制入口。
 *
 * @author oyzh
 * @since 2026-12-07
 */
public class ShellDBModelUtil {

    /**
     * 构造ShellDBModelUtil实例
     */
    private ShellDBModelUtil() {
    }

    /**
     * 复制模型对象
     *
     * @param source 源对象，允许为 {@code null}
     * @param <T>    模型类型
     * @return 副本，源对象为 {@code null} 时返回 {@code null}
     */
    @SuppressWarnings("unchecked")
    public static <T extends ObjectCopier<T>> T copyOf(T source) {
        if (source == null) {
            return null;
        }
        try {
            T copy = (T) source.getClass().getDeclaredConstructor().newInstance();
            copy.copy(source);
            return copy;
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to copy model object: " + source.getClass().getName(), ex);
        }
    }

    /**
     * 复制模型对象列表
     *
     * @param sources 源对象列表，允许为 {@code null}
     * @param <T>     模型类型
     * @return 副本列表
     */
    public static <T extends ObjectCopier<T>> List<T> copyOf(List<T> sources) {
        List<T> copies = new ArrayList<>();
        if (sources != null) {
            for (T source : sources) {
                copies.add(copyOf(source));
            }
        }
        return copies;
    }

    /**
     * 复制模型对象（面向接口声明的元素类型）。
     * <p>
     * 表设计页表格以 {@code DBColumn/DBIndex} 等接口作为元素类型，接口本身不继承
     * {@link ObjectCopier}，但方言实现类都实现了它。这里按运行时实际类型反射创建副本，
     * 并把结果按接口类型返回，避免为了复制再引入一层「编辑控件子类」。
     *
     * @param source 源对象，允许为 {@code null}
     * @param <T>    接口声明类型
     * @return 副本
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static <T> T copyAny(T source) {
        if (source == null) {
            return null;
        }
        try {
            Object copy = source.getClass().getDeclaredConstructor().newInstance();
            if (copy instanceof ObjectCopier copier) {
                copier.copy(source);
            }
            return (T) copy;
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to copy model object: " + source.getClass().getName(), ex);
        }
    }

    /**
     * 复制模型对象列表（面向接口声明的元素类型）。
     *
     * @param sources 源对象列表，允许为 {@code null}
     * @param <T>     接口声明类型
     * @return 副本列表
     */
    public static <T> List<T> copyList(List<? extends T> sources) {
        List<T> copies = new ArrayList<>();
        if (sources != null) {
            for (T source : sources) {
                copies.add(copyAny(source));
            }
        }
        return copies;
    }
}
