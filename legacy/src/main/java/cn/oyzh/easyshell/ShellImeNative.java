package cn.oyzh.easyshell;

import java.lang.foreign.Arena;
import java.lang.foreign.FunctionDescriptor;
import java.lang.foreign.Linker;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.SymbolLookup;
import java.lang.foreign.ValueLayout;
import java.lang.invoke.MethodHandle;

/**
 * Linux 环境变量写入工具。
 *
 * <p>单独成类是为了让 {@code java.lang.foreign} 只在真正需要写环境变量时才解析，
 * 正常桌面环境直接走 {@link ShellImeEnv} 的轻量检查即可返回。</p>
 *
 * @author oyzh
 * @since 2026-12-10
 * @deprecated 已下沉为通用组件 {@code cn.oyzh.common.system.ImeNative}（base-common 模块），
 * 本类移至 java-disabled 仅作历史留存，勿再引用。
 */
@Deprecated
final class ShellImeNative {

    private ShellImeNative() {
    }

    /**
     * 调用 libc setenv。
     *
     * @param name      变量名
     * @param value     变量值
     * @param overwrite 是否覆盖
     */
    static void setenv(String name, String value, int overwrite) {
        try {
            Linker linker = Linker.nativeLinker();
            SymbolLookup lookup = linker.defaultLookup();
            MemorySegment symbol = lookup.find("setenv").orElseThrow();
            MethodHandle handle = linker.downcallHandle(symbol, FunctionDescriptor.of(
                    ValueLayout.JAVA_INT,
                    ValueLayout.ADDRESS,
                    ValueLayout.ADDRESS,
                    ValueLayout.JAVA_INT));
            try (Arena arena = Arena.ofConfined()) {
                handle.invoke(arena.allocateFrom(name), arena.allocateFrom(value), overwrite);
            }
        } catch (Throwable throwable) {
            throw new IllegalStateException("setenv failed: " + name, throwable);
        }
    }
}
