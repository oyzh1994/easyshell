package cn.oyzh.easyshell.iris;

import cn.oyzh.easyshell.db.data.adapter.IrisDataAdapter;
import cn.oyzh.easyshell.fx.ShellOsTypeComboBox;
import cn.oyzh.easyshell.internal.ShellPrototype;
import cn.oyzh.easyshell.qa.JavaFxToolkitSupport;
import cn.oyzh.fx.db.DBDialect;
import cn.oyzh.fx.plus.gui.svg.glyph.database.IrisSVGGlyph;
import org.junit.BeforeClass;
import org.junit.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

/**
 * InterSystems IRIS 专用协议架构隔离、驱动注册、图标与代码规范守卫测试。
 *
 * @author oyzh
 * @since 2026-12-30
 */
public class IrisIntegrationArchitectureTest {

    private static final Path MAIN_JAVA = Path.of("src", "main", "java", "cn", "oyzh", "easyshell");
    private static final Path MAIN_RES = Path.of("src", "main", "resources");
    private static final Pattern INLINE_JAVA_FQCN = Pattern.compile("\\bjava\\.(sql|time|math|util|io)\\.[A-Z][A-Za-z0-9]*\\b");
    private static final Pattern VAR_DECL = Pattern.compile("(?m)^\\s*var\\s+[A-Za-z_][A-Za-z0-9_]*\\s*=");

    /**
     * 启动 JavaFX toolkit 供控件与字形测试使用
     */
    @BeforeClass
    public static void setUpClass() {
        JavaFxToolkitSupport.ensureStarted();
    }

    @Test
    public void businessCodeUsesDedicatedProtocolOnly() throws Exception {
        List<Path> irisFiles;
        try (Stream<Path> stream = Files.walk(MAIN_JAVA)) {
            irisFiles = stream.filter(p -> p.toString().endsWith(".java"))
                    .filter(p -> p.toString().replace('\\', '/').contains("/iris/"))
                    .toList();
        }
        assertTrue("Expected non-empty IRIS dedicated sources", irisFiles.size() >= 50);
        for (Path file : irisFiles) {
            String text = Files.readString(file, StandardCharsets.UTF_8);
            String rel = file.toString();
            assertFalse(rel + " must not import com.intersystems vendor classes directly", text.contains("import com.intersystems"));
            assertFalse(rel + " must not reference generic ShellJdbcClient", text.contains("ShellJdbcClient"));
            assertFalse(rel + " must not use var keyword", VAR_DECL.matcher(text).find());
            assertFalse(rel + " must not call System.out/System.err", text.contains("System.out") || text.contains("System.err"));
            assertFalse(rel + " must not call printStackTrace", text.contains("printStackTrace()"));
            assertFalse(rel + " must be saved with LF line endings", text.contains("\r"));
            for (String line : text.split("\n")) {
                String trimmed = line.trim();
                if (!trimmed.startsWith("import ") && !trimmed.startsWith("*") && !trimmed.startsWith("//")) {
                    assertFalse(rel + " must not use inline java.* FQCN: " + trimmed, INLINE_JAVA_FQCN.matcher(trimmed).find());
                }
            }
            if (text.contains("public class ") || text.contains("public final class ") || text.contains("public abstract class ")) {
                assertTrue(rel + " must declare @author oyzh", text.contains("@author oyzh"));
                assertTrue(rel + " must declare @since 2026-12-30", text.contains("@since 2026-12-30"));
            }
        }
    }

    @Test
    public void driverDescriptorAndScopeMappingAreWired() throws Exception {
        String raw = Files.readString(MAIN_RES.resolve(Path.of("driver", "drivers.json")), StandardCharsets.UTF_8).replaceAll("\\s+", "");
        assertTrue("iris-jdbc driver id registered", raw.contains("\"id\":\"iris-jdbc\""));
        assertTrue("IRIS driver type registered", raw.contains("\"type\":\"IRIS\""));
        assertTrue("IRIS vendor driverClass configured", raw.contains("\"driverClass\":\"com.intersystems.jdbc.IRISDriver\""));
        assertTrue("IRIS maven coordinate configured", raw.contains("intersystems-jdbc"));
        assertTrue("IRIS default port 1972 configured", raw.contains("\"defaultPort\":1972"));
        assertEquals("Iris", ShellPrototype.IRIS);
        assertEquals("IRIS", DBDialect.IRIS.name());
        assertEquals("USER.SQLUser", IrisDataAdapter.scopeName("USER", "SQLUser"));
        assertEquals("USER", IrisDataAdapter.scopeDatabase("USER.SQLUser"));
        assertEquals("SQLUser", IrisDataAdapter.scopeSchema("USER.SQLUser"));
    }

    @Test
    public void fxmlAndResourcesHaveNoSqlServerResidue() throws Exception {
        Path tabsDir = MAIN_RES.resolve(Path.of("tabs", "iris"));
        Path connDir = MAIN_RES.resolve(Path.of("fxml", "connect", "iris"));
        assertTrue(Files.isDirectory(tabsDir));
        assertTrue(Files.isDirectory(connDir));
        try (Stream<Path> stream = Stream.concat(Files.walk(tabsDir), Files.walk(connDir))) {
            for (Path p : stream.filter(p -> p.toString().endsWith(".fxml")).toList()) {
                String text = Files.readString(p, StandardCharsets.UTF_8);
                assertFalse(p + " must not reference sqlserver package", text.contains("sqlserver"));
                assertFalse(p + " must not reference SqlServer glyph or class", text.contains("SqlServer") || text.contains("SQLServer"));
                assertFalse(p + " must not contain XML comment residue", text.contains("<!--"));
            }
        }
        String llm = Files.readString(MAIN_RES.resolve(Path.of("llm", "iris_tool.txt")), StandardCharsets.UTF_8);
        assertTrue("LLM tool prompt mentions namespace/schema scope", llm.toLowerCase().contains("namespace") && llm.contains("schema"));
    }

    @Test
    public void irisGlyphAndOsTypeComboBoxResolve() {
        IrisSVGGlyph glyph = new IrisSVGGlyph();
        assertNotNull(glyph);
        Object itemGlyph = ShellOsTypeComboBox.getGlyph("iris");
        assertNotNull(itemGlyph);
        assertTrue("ShellOsTypeComboBox.getGlyph('iris') must return IrisSVGGlyph", itemGlyph instanceof IrisSVGGlyph);
    }
}
