package cn.oyzh.easyshell.module;

import java.util.ArrayList;
import java.util.List;

/**
 * 可卸载模块的类加载规格。
 *
 * <p>一个模块对应一组「一起加载、一起废弃」的类：应用自身的模块实现包（按包前缀声明，
 * 字节码从应用类路径资源读取，不需要单独打包）以及驱动目录里的第三方类库 jar。
 * 落在 {@code ownedPrefixes} 的类由模块加载器自己定义；其余类默认交给父加载器，
 * 保证接口、DTO、事件等共享类型在全应用内只有一份。</p>
 *
 * @author oyzh
 * @since 2026-12-16
 */
public final class ModuleSpec {

    /**
     * 模块标识。
     */
    private final String id;

    /**
     * 由模块加载器从应用资源定义字节码的包前缀（规范化后以点结尾）。
     */
    private final List<String> ownedPrefixes;

    /**
     * 额外强制父优先的包前缀（在加载器默认共享前缀之外追加）。
     */
    private final List<String> sharedPrefixes;

    /**
     * 构造ModuleSpec实例
     *
     * @param builder 构造器
     */
    private ModuleSpec(Builder builder) {
        this.id = builder.id;
        this.ownedPrefixes = List.copyOf(builder.ownedPrefixes);
        this.sharedPrefixes = List.copyOf(builder.sharedPrefixes);
    }

    /**
     * 创建模块规格构造器。
     *
     * @param id 模块标识
     * @return 构造器
     */
    public static Builder builder(String id) {
        return new Builder(id);
    }

    /**
     * 获取模块标识。
     *
     * @return 模块标识
     */
    public String id() {
        return this.id;
    }

    /**
     * 由本模块定义的包前缀。
     *
     * @return 包前缀列表
     */
    public List<String> ownedPrefixes() {
        return this.ownedPrefixes;
    }

    /**
     * 额外强制父优先的包前缀。
     *
     * @return 包前缀列表
     */
    public List<String> sharedPrefixes() {
        return this.sharedPrefixes;
    }

    /**
     * 判断类是否归本模块定义。
     *
     * @param className 类名
     * @return 归本模块返回 true
     */
    public boolean owns(String className) {
        if (className == null) {
            return false;
        }
        for (String prefix : this.ownedPrefixes) {
            if (className.startsWith(prefix)) {
                return true;
            }
        }
        return false;
    }

    /**
     * 判断类是否强制父优先（规格级声明，不含加载器内置默认共享前缀）。
     *
     * @param className 类名
     * @return 强制父优先返回 true
     */
    public boolean shared(String className) {
        if (className == null) {
            return false;
        }
        for (String prefix : this.sharedPrefixes) {
            if (className.startsWith(prefix)) {
                return true;
            }
        }
        return false;
    }

    /**
     * 规范化包前缀：去空白并补齐结尾的点。
     *
     * @param prefix 原始前缀
     * @return 规范化前缀
     */
    private static String normalize(String prefix) {
        if (prefix == null || prefix.isBlank()) {
            throw new IllegalArgumentException("package prefix is required");
        }
        String value = prefix.trim();
        return value.endsWith(".") ? value : value + ".";
    }

    /**
     * 模块规格构造器。
     */
    public static final class Builder {

        /**
         * 模块标识。
         */
        private final String id;

        /**
         * 由本模块定义的包前缀。
         */
        private final List<String> ownedPrefixes = new ArrayList<>();

        /**
         * 额外强制父优先的包前缀。
         */
        private final List<String> sharedPrefixes = new ArrayList<>();

        /**
         * 构造Builder实例
         *
         * @param id 模块标识
         */
        private Builder(String id) {
            if (id == null || id.isBlank()) {
                throw new IllegalArgumentException("module id is required");
            }
            this.id = id.trim();
        }

        /**
         * 声明由本模块定义的包前缀。
         *
         * @param prefix 包前缀（有无结尾的点均可）
         * @return 当前构造器
         */
        public Builder owned(String prefix) {
            this.ownedPrefixes.add(normalize(prefix));
            return this;
        }

        /**
         * 声明强制父优先的包前缀。
         *
         * @param prefix 包前缀（有无结尾的点均可）
         * @return 当前构造器
         */
        public Builder shared(String prefix) {
            this.sharedPrefixes.add(normalize(prefix));
            return this;
        }

        /**
         * 构造模块规格。
         *
         * @return 模块规格
         */
        public ModuleSpec build() {
            return new ModuleSpec(this);
        }
    }
}
