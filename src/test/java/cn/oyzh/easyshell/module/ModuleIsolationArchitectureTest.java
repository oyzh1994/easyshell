package cn.oyzh.easyshell.module;

import org.junit.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * 模块隔离架构检查：共享源码不得直接引用已注册模块的自有包。
 *
 * <p>模块自有类由 {@link ManagedModuleClassLoader} 从应用类路径资源重新定义，若共享类
 * 仍在常量池里引用同名类，父加载器会先加载出一份共享副本，既会被钉住无法卸载，
 * 也会与模块内定义的类形成两份不同的 Class。新增协议模块时本测试自动覆盖其
 * {@link ModuleSpec#ownedPrefixes()}。</p>
 *
 * @author oyzh
 * @since 2026-12-16
 */
public class ModuleIsolationArchitectureTest {

    /**
     * 主源码根目录。
     */
    private static final Path SOURCE_ROOT = Path.of("src/main/java");

    /**
     * 共享层源码（非模块自有包）不得出现模块自有包前缀的代码引用。
     *
     * @throws IOException 读取失败
     */
    @Test
    public void sharedSourcesDoNotReferenceOwnedPackages() throws IOException {
        List<ModuleSpec> specs = ShellProtocolModules.moduleSpecs();
        assertFalse("已注册协议模块不应为空", specs.isEmpty());
        List<String> violations = new ArrayList<>();
        List<Path> files;
        try (Stream<Path> stream = Files.walk(SOURCE_ROOT)) {
            files = stream.filter(path -> path.toString().endsWith(".java")).toList();
        }
        for (Path file : files) {
            String packageName = packageOf(file);
            if (isOwnedPackage(packageName, specs)) {
                continue;
            }
            String code = stripCommentsAndLiterals(Files.readString(file, StandardCharsets.UTF_8));
            for (ModuleSpec spec : specs) {
                for (String prefix : spec.ownedPrefixes()) {
                    if (code.contains(prefix)) {
                        violations.add(file + " -> " + prefix);
                    }
                }
            }
        }
        assertTrue("共享层不得直接引用模块自有包: " + violations, violations.isEmpty());
    }

    /**
     * 判断包是否属于模块自有包。
     *
     * @param packageName 包名
     * @param specs       模块规格
     * @return 属于任一模块自有包返回 true
     */
    private static boolean isOwnedPackage(String packageName, List<ModuleSpec> specs) {
        if (packageName.isEmpty()) {
            return false;
        }
        String qualified = packageName + ".";
        for (ModuleSpec spec : specs) {
            for (String prefix : spec.ownedPrefixes()) {
                if (qualified.startsWith(prefix)) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * 解析源文件的包名。
     *
     * @param file 源文件路径
     * @return 包名，缺失返回空串
     * @throws IOException 读取失败
     */
    private static String packageOf(Path file) throws IOException {
        for (String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
            String trimmed = line.trim();
            if (trimmed.startsWith("package ")) {
                String name = trimmed.substring("package ".length()).trim();
                if (name.endsWith(";")) {
                    name = name.substring(0, name.length() - 1).trim();
                }
                return name;
            }
        }
        return "";
    }

    /**
     * 去掉注释与字符串/字符字面量，保留 import、包名与类型引用等代码文本。
     *
     * @param source 源码
     * @return 仅含代码的文本
     */
    private static String stripCommentsAndLiterals(String source) {
        StringBuilder out = new StringBuilder(source.length());
        int length = source.length();
        int i = 0;
        while (i < length) {
            char c = source.charAt(i);
            if (c == '/' && i + 1 < length && source.charAt(i + 1) == '/') {
                i += 2;
                while (i < length && source.charAt(i) != '\n') {
                    i++;
                }
            } else if (c == '/' && i + 1 < length && source.charAt(i + 1) == '*') {
                i += 2;
                while (i + 1 < length && !(source.charAt(i) == '*' && source.charAt(i + 1) == '/')) {
                    i++;
                }
                i = Math.min(i + 2, length);
                out.append(' ');
            } else if (c == '"' && source.startsWith("\"\"\"", i)) {
                i += 3;
                while (i + 2 < length && !source.startsWith("\"\"\"", i)) {
                    i++;
                }
                i = Math.min(i + 3, length);
                out.append(' ');
            } else if (c == '"' || c == '\'') {
                char quote = c;
                i++;
                while (i < length) {
                    char next = source.charAt(i++);
                    if (next == '\\' && i < length) {
                        i++;
                    } else if (next == quote) {
                        break;
                    }
                }
                out.append(' ');
            } else {
                out.append(c);
                i++;
            }
        }
        return out.toString();
    }
}
