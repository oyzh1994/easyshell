package cn.oyzh.easyshell.memcached;

import cn.oyzh.easyshell.query.memcached.ShellMemcachedQueryPromptItem;
import cn.oyzh.easyshell.query.memcached.ShellMemcachedQueryResult;
import cn.oyzh.easyshell.query.memcached.ShellMemcachedQueryToken;
import cn.oyzh.easyshell.query.memcached.ShellMemcachedQueryTokenAnalyzer;
import cn.oyzh.easyshell.terminal.memcached.MemcachedCommandExecutor;
import cn.oyzh.easyshell.terminal.memcached.MemcachedCommandRegistry;
import cn.oyzh.easyshell.terminal.memcached.MemcachedCommandResult;
import cn.oyzh.easyshell.terminal.memcached.MemcachedCommandTokenizer;
import cn.oyzh.easyshell.terminal.memcached.MemcachedHelpCommandHandler;
import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

/**
 * Memcached 终端命令解析、查询与补全单元测试
 *
 * @author oyzh
 * @since 2027-01-01
 */
public class MemcachedTerminalAndQueryTest {

    @Test
    public void tokenizerHandlesQuotesEscapesAndErrors() {
        assertTrue(MemcachedCommandTokenizer.tokenize(null).isEmpty());
        assertTrue(MemcachedCommandTokenizer.tokenize("   ").isEmpty());
        assertEquals(List.of("set", "k", "hello world"), MemcachedCommandTokenizer.tokenize("set k \"hello world\""));
        assertEquals(List.of("set", "k", "a b"), MemcachedCommandTokenizer.tokenize("set k 'a b'"));
        assertEquals(List.of("set", "k", "a\"b"), MemcachedCommandTokenizer.tokenize("set k a\\\"b"));
        assertEquals(List.of("set", "k", "a\\b"), MemcachedCommandTokenizer.tokenize("set k 'a\\b'"));
        assertEquals(List.of("k", ""), MemcachedCommandTokenizer.tokenize("k \"\""));
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> MemcachedCommandTokenizer.tokenize("set k \"unterminated"));
        assertTrue(ex.getMessage().contains("Unterminated"));
    }

    @Test
    public void registryAliasesAndLookup() {
        assertEquals("get", MemcachedCommandRegistry.canonical("GET"));
        assertEquals("delete", MemcachedCommandRegistry.canonical("del"));
        assertEquals("delete", MemcachedCommandRegistry.canonical("RM"));
        assertEquals("keys", MemcachedCommandRegistry.canonical("ls"));
        assertEquals("keys", MemcachedCommandRegistry.canonical("keylist"));
        assertEquals("flush_all", MemcachedCommandRegistry.canonical("flushall"));
        assertTrue(MemcachedCommandRegistry.contains("flushall"));
        assertTrue(MemcachedCommandRegistry.contains("GET"));
        assertFalse(MemcachedCommandRegistry.contains("nosuch"));
        assertTrue(MemcachedCommandRegistry.find("del").isPresent());
        assertEquals("delete", MemcachedCommandRegistry.find("del").get().name());
        assertTrue(MemcachedCommandRegistry.find("nosuch").isEmpty());
        List<String> names = List.copyOf(MemcachedCommandRegistry.commandNames());
        for (String expected : List.of("get", "gets", "set", "add", "replace", "append", "prepend", "cas",
                "delete", "incr", "decr", "touch", "stats", "version", "flush_all", "keys", "verbosity", "help", "clear")) {
            assertTrue("缺少命令: " + expected, names.contains(expected));
        }
        List<String> prefixed = MemcachedCommandRegistry.findCommands("fl").stream()
                .map(d -> d.name()).toList();
        assertEquals(List.of("flush_all"), prefixed);
        assertEquals("delete", MemcachedCommandRegistry.aliases().get("del"));
        for (var descriptor : MemcachedCommandRegistry.commands()) {
            assertNotNull(descriptor.usage());
            assertNotNull(descriptor.description());
            assertFalse(descriptor.usage().isBlank());
        }
    }

    @Test
    public void helpRender() {
        assertEquals("", MemcachedHelpCommandHandler.render(null));
        String all = MemcachedHelpCommandHandler.render("help");
        assertTrue(all.contains("get <key>"));
        assertTrue(all.contains("flush_all [delay]"));
        assertTrue(all.contains("keys [limit]"));
        assertEquals("get <key> [key ...] - Get values by one or more keys",
                MemcachedHelpCommandHandler.render("help get"));
        assertEquals("delete <key> - Delete a key", MemcachedHelpCommandHandler.render("help del"));
        assertEquals("Unknown command: nope", MemcachedHelpCommandHandler.render("help nope"));
    }

    @Test
    public void emptyLineAndUnknownCommand() throws Exception {
        MemcachedCommandExecutor executor = new MemcachedCommandExecutor();
        MemcachedCommandResult result = executor.executeLine(null, "   ");
        assertNotNull(result);
        assertNull(result.getCommand());
        assertEquals("", result.getOutput());
        IllegalStateException noClient = assertThrows(IllegalStateException.class,
                () -> executor.executeLine(null, "version"));
        assertTrue(noClient.getMessage().contains("not connected"));
        ShellMemcachedClient stub = new ShellMemcachedClient(new cn.oyzh.easyshell.domain.ShellConnect()) {
        };
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> executor.executeLine(stub, "nosuchcmd x"));
        assertTrue(ex.getMessage().contains("Unknown command"));
    }

    @Test
    public void queryTokenAnalyzer() {
        ShellMemcachedQueryTokenAnalyzer analyzer = ShellMemcachedQueryTokenAnalyzer.INSTANCE;
        assertNull(analyzer.currentToken(null, 0));
        assertNull(analyzer.currentToken("", 0));
        assertNull(analyzer.currentToken("set k v", 0));
        ShellMemcachedQueryToken first = analyzer.currentToken("se", 2);
        assertNotNull(first);
        assertEquals("se", first.getContent());
        assertTrue(first.isPossibilityKeyword());
        ShellMemcachedQueryToken option = analyzer.currentToken("set k v --ex", 12);
        assertNotNull(option);
        assertEquals("-ex", option.getContent());
        assertTrue(option.getContent().startsWith("-"));
        assertNull(analyzer.currentToken("get k\nnext", 9));
        List<ShellMemcachedQueryPromptItem> prompts = analyzer.initPrompts(first, 0.1f);
        assertTrue(prompts.stream().anyMatch(p -> "set".equals(p.getContent())));
        assertTrue(analyzer.initPrompts(null, 0.1f).isEmpty());
        List<ShellMemcachedQueryPromptItem> optionPrompts = analyzer.initPrompts(option, 0.1f);
        assertTrue(optionPrompts.stream().anyMatch(p -> "--exptime".equals(p.getContent())));
        assertTrue(ShellMemcachedQueryTokenAnalyzer.OPTIONS.contains("--cas"));
    }

    @Test
    public void queryResultEmptyAndErrors() {
        ShellMemcachedQueryResult empty = ShellMemcachedQueryResult.execute(null, "  \n # comment\n");
        assertTrue(empty.isSuccess());
        assertEquals("Empty query", empty.getMessage());
        assertEquals("", empty.getOutput());
        ShellMemcachedQueryResult nullContent = ShellMemcachedQueryResult.execute(null, null);
        assertTrue(nullContent.isSuccess());
        assertEquals("Empty query", nullContent.getMessage());
        ShellMemcachedQueryResult error = ShellMemcachedQueryResult.execute(null, "version");
        assertFalse(error.isSuccess());
        assertTrue(error.getMessage().startsWith("Line 1: "));
        ShellMemcachedClient stub = new ShellMemcachedClient(new cn.oyzh.easyshell.domain.ShellConnect()) {
        };
        ShellMemcachedQueryResult unknown = ShellMemcachedQueryResult.execute(stub, "nosuchcmd x");
        assertFalse(unknown.isSuccess());
        assertTrue(unknown.getMessage().contains("Unknown command"));
        assertTrue(unknown.getCostMs() >= 0);
    }
}
