package cn.oyzh.easyshell.driver;

import cn.oyzh.common.driver.DriverPackage;
import cn.oyzh.common.driver.DriverVersionCheck;
import org.junit.Assert;
import org.junit.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * LLM 运行库的驱动声明测试。
 *
 * <p>LLM 类库（langchain4j 及传递依赖）已从发行包剪掉，按 id=llm 的伪协议驱动
 * 在运行期按需安装。这里钉住四件事：清单里这条声明完整且自带全部类库、
 * 开发态构建类路径仍能加载入口类（装完驱动 Append 之前编译不报错）、
 * 聊天入口的校验能找到它、以及「未装驱动绝不放行」这条硬约束。</p>
 *
 * @author oyzh
 * @since 2026-12-12
 */
public class LLMDriverDeclarationTest {

    /**
     * id=llm 的声明必须存在，且协议维度就是自身。
     */
    @Test
    public void llmDriverIsDeclared() {
        DriverPackage driver = ShellProtocolDriverRegistry.INSTANCE.findByProtocol("llm");
        Assert.assertNotNull("missing llm driver declaration in drivers.json", driver);
        Assert.assertEquals("llm", driver.getId());
        Assert.assertEquals(List.of("llm"), driver.getProtocols());
        Assert.assertNotNull("llm driver must declare a version", driver.getVersion());
        Assert.assertFalse("llm driver must be auto-downloadable", driver.getLibraries().isEmpty());
    }

    /**
     * 清单显式列全 LLM 类库：install 时按这里下载，不解析传递树，
     * beta36 的 artifact 才能与主线的 1.26.0 混用。
     */
    @Test
    public void llmLibrariesAreExplicit() {
        DriverPackage driver = ShellProtocolDriverRegistry.INSTANCE.findByProtocol("llm");
        List<String> libs = driver.getLibraries();
        Assert.assertTrue(libs.contains("dev.langchain4j:langchain4j-core:1.26.0"));
        Assert.assertTrue(libs.contains("dev.langchain4j:langchain4j-open-ai:1.26.0"));
        Assert.assertTrue(libs.contains("dev.langchain4j:langchain4j-mcp:1.26.0-beta36"));
        Assert.assertTrue(libs.contains("com.knuddels:jtokkit:1.1.0"));
        Assert.assertTrue(libs.contains("org.apache.opennlp:opennlp-tools:2.5.13"));
        Assert.assertTrue(libs.contains("org.commonmark:commonmark:0.33.0"));
    }

    /**
     * 开发态构建类路径上有 LLM 入口类，只保证源码能编译、装完驱动 Append 前有类可用；
     * 它不构成「驱动已安装」的证据，不能据此放行聊天。
     */
    @Test
    public void llmAnchorIsOnBuildClasspath() {
        Assert.assertTrue("llm anchor class missing from build classpath",
                ShellProtocolDriverGuard.classpathAvailable("llm"));
    }

    /**
     * 未装 LLM 驱动时，即使构建类路径里有 langchain4j，聊天也不得展开。
     */
    @Test
    public void chatRequiresInstalledDriver() throws Exception {
        Path emptyDriversDir = Files.createTempDirectory("easyshell-llm-guard");
        try {
            ShellProtocolDriverRegistry empty = new ShellProtocolDriverRegistry(emptyDriversDir);
            Assert.assertFalse("empty driver dir must not authorize chat",
                    ShellProtocolDriverGuard.llmInstalled(empty));
            Assert.assertTrue("test precondition: build classpath has llm classes",
                    ShellProtocolDriverGuard.classpathAvailable("llm"));
        } finally {
            Files.deleteIfExists(emptyDriversDir);
        }
    }

    /**
     * 聊天入口的校验必须命中 llm 声明，返回非空结论。
     */
    @Test
    public void chatGuardResolvesLlmCheck() {
        DriverVersionCheck check = ShellProtocolDriverRegistry.INSTANCE.checkByProtocol("llm");
        Assert.assertNotNull("chat guard cannot resolve llm driver", check);
        Assert.assertEquals("llm", check.driverId());
        Assert.assertTrue(check.protocols().contains("llm"));
    }
}
