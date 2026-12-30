package cn.oyzh.easyshell.data.internal;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

/**
 * Hsqldb 外部连接 JDBC URL 映射测试。
 *
 * @author oyzh
 * @since 2026-12-31
 */
public class ShellExternalHsqldbImportTest {

    @Test
    public void parsesTcpJdbcUrl() {
        ShellExternalTypeMapper.JdbcEndpoint endpoint = ShellExternalTypeMapper.parseJdbcUrl(
                "jdbc:hsqldb:hsql://127.0.0.1:19001/easyshell");
        assertEquals("127.0.0.1", endpoint.host());
        assertEquals(19001, endpoint.port());
        assertEquals("easyshell", endpoint.database());
    }

    @Test
    public void parsesFileJdbcUrlAndStripsProperties() {
        ShellExternalTypeMapper.JdbcEndpoint endpoint = ShellExternalTypeMapper.parseJdbcUrl(
                "jdbc:hsqldb:file:/opt/hsqldb/data/easyshell;shutdown=true;readonly=false");
        assertNull(endpoint.host());
        assertEquals(0, endpoint.port());
        assertEquals("/opt/hsqldb/data/easyshell", endpoint.database());
        assertEquals("shutdown=true;readonly=false", endpoint.urlParams());

        ShellExternalTypeMapper.JdbcEndpoint windows = ShellExternalTypeMapper.parseJdbcUrl(
                "jdbc:hsqldb:file:C:\\data\\easyshell;shutdown=true");
        assertEquals("C:\\data\\easyshell", windows.database());
        assertEquals("shutdown=true", windows.urlParams());
    }

    @Test
    public void keepsMemDatabaseMarker() {
        ShellExternalTypeMapper.JdbcEndpoint endpoint = ShellExternalTypeMapper.parseJdbcUrl(
                "jdbc:hsqldb:mem:qa_mem");
        assertNull(endpoint.host());
        assertEquals("mem:qa_mem", endpoint.database());
    }

    @Test
    public void parsesResJdbcUrlAsFileLikePath() {
        ShellExternalTypeMapper.JdbcEndpoint endpoint = ShellExternalTypeMapper.parseJdbcUrl(
                "jdbc:hsqldb:res:data/sample");
        assertEquals("data/sample", endpoint.database());
    }
}
