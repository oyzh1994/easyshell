package cn.oyzh.easyshell.data.internal;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.internal.ShellPrototype;
import com.alibaba.fastjson2.JSONObject;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 外部导入（DBX / Navicat / DBeaver / DataGrip）协议类型与主机字段映射
 *
 * @author oyzh
 * @since 2026-12-30
 */
final class ShellExternalTypeMapper {

    /**
     * 类型规格：EasyShell 协议原型与默认端口
     */
    record TypeSpec(String prototype, int defaultPort) {
    }

    /**
     * JDBC URL 解析结果
     */
    record JdbcEndpoint(String host, int port, String database, String user, String password,
                         String urlParams, boolean ssl) {
    }

    private static final Map<String, TypeSpec> TYPES = Map.ofEntries(
            Map.entry("mysql", new TypeSpec(ShellPrototype.MYSQL, 3306)),
            Map.entry("mariadb", new TypeSpec(ShellPrototype.MARIADB, 3306)),
            Map.entry("postgres", new TypeSpec(ShellPrototype.POSTGRESQL, 5432)),
            Map.entry("postgresql", new TypeSpec(ShellPrototype.POSTGRESQL, 5432)),
            Map.entry("cockroachdb", new TypeSpec(ShellPrototype.COCKROACHDB, 26257)),
            Map.entry("cockroach", new TypeSpec(ShellPrototype.COCKROACHDB, 26257)),
            Map.entry("crdb", new TypeSpec(ShellPrototype.COCKROACHDB, 26257)),
            Map.entry("sqlite", new TypeSpec(ShellPrototype.SQLITE, 0)),
            Map.entry("duckdb", new TypeSpec(ShellPrototype.DUCKDB, 0)),
            Map.entry("access", new TypeSpec(ShellPrototype.ACCESS, 0)),
            Map.entry("redis", new TypeSpec(ShellPrototype.REDIS, 6379)),
            Map.entry("valkey", new TypeSpec(ShellPrototype.VALKEY, 6379)),
            Map.entry("tendis", new TypeSpec(ShellPrototype.TENDIS, 6379)),
            Map.entry("garnet", new TypeSpec(ShellPrototype.GARNET, 6379)),
            Map.entry("kvrocks", new TypeSpec(ShellPrototype.KVROCKS, 6666)),
            Map.entry("dragonfly", new TypeSpec(ShellPrototype.DRAGONFLY, 6379)),
            Map.entry("pika", new TypeSpec(ShellPrototype.PIKA, 9221)),
            Map.entry("pikiwidb", new TypeSpec(ShellPrototype.PIKA, 9221)),
            Map.entry("clickhouse", new TypeSpec(ShellPrototype.CLICKHOUSE, 8123)),
            Map.entry("cratedb", new TypeSpec(ShellPrototype.CRATEDB, 5432)),
            Map.entry("sqlserver", new TypeSpec(ShellPrototype.SQLSERVER, 1433)),
            Map.entry("mssql", new TypeSpec(ShellPrototype.SQLSERVER, 1433)),
            Map.entry("mongodb", new TypeSpec(ShellPrototype.MONGO, 27017)),
            Map.entry("mongo", new TypeSpec(ShellPrototype.MONGO, 27017)),
            Map.entry("oracle", new TypeSpec(ShellPrototype.ORACLE, 1521)),
            Map.entry("dameng", new TypeSpec(ShellPrototype.DAMENG, 5236)),
            Map.entry("dm", new TypeSpec(ShellPrototype.DAMENG, 5236)),
            Map.entry("kingbase", new TypeSpec(ShellPrototype.KINGBASE, 54321)),
            Map.entry("kingbasees", new TypeSpec(ShellPrototype.KINGBASE, 54321)),
            Map.entry("opengauss", new TypeSpec(ShellPrototype.OPENGAUSS, 5432)),
            Map.entry("firebird", new TypeSpec(ShellPrototype.FIREBIRD, 3050)),
            Map.entry("questdb", new TypeSpec(ShellPrototype.QUESTDB, 8812)),
            Map.entry("phoenix", new TypeSpec(ShellPrototype.PHOENIX, 8765)),
            Map.entry("hive", new TypeSpec(ShellPrototype.HIVE, 10000)),
            Map.entry("hiveserver2", new TypeSpec(ShellPrototype.HIVE, 10000)),
            Map.entry("db2", new TypeSpec(ShellPrototype.DB2, 50000)),
            Map.entry("oceanbase", new TypeSpec(ShellPrototype.OCEANBASE, 2883)),
            Map.entry("oceanbase-mysql", new TypeSpec(ShellPrototype.OCEANBASE, 2883)),
            Map.entry("oceanbasemysql", new TypeSpec(ShellPrototype.OCEANBASE, 2883)),
            Map.entry("etcd", new TypeSpec(ShellPrototype.ETCD, 2379)),
            Map.entry("memcached", new TypeSpec(ShellPrototype.MEMCACHED, 11211)),
            Map.entry("zookeeper", new TypeSpec(ShellPrototype.ZOOKEEPER, 2181)),
            Map.entry("mqtt", new TypeSpec(ShellPrototype.MQTT, 1883)),
            Map.entry("h2", new TypeSpec(ShellPrototype.H2, 9092)),
            Map.entry("hsqldb", new TypeSpec(ShellPrototype.HSQLDB, 9001)),
            Map.entry("hsql", new TypeSpec(ShellPrototype.HSQLDB, 9001)),
            Map.entry("hypersql", new TypeSpec(ShellPrototype.HSQLDB, 9001)),
            Map.entry("1", new TypeSpec(ShellPrototype.MYSQL, 3306)),
            Map.entry("2", new TypeSpec(ShellPrototype.POSTGRESQL, 5432)),
            Map.entry("3", new TypeSpec(ShellPrototype.SQLITE, 0)),
            Map.entry("4", new TypeSpec(ShellPrototype.ORACLE, 1521)),
            Map.entry("5", new TypeSpec(ShellPrototype.MARIADB, 3306)),
            Map.entry("7", new TypeSpec(ShellPrototype.SQLSERVER, 1433)),
            Map.entry("8", new TypeSpec(ShellPrototype.MONGO, 27017)),
            Map.entry("9", new TypeSpec(ShellPrototype.REDIS, 6379))
    );

    private ShellExternalTypeMapper() {
    }

    static TypeSpec resolveDbxType(String rawType, String driverProfile) {
        String key = rawType == null ? "" : rawType.trim().toLowerCase(Locale.ROOT);
        if (key.isEmpty() || "oceanbase-oracle".equals(key)) {
            return null;
        }
        String profile = driverProfile == null ? "" : driverProfile.toLowerCase(Locale.ROOT);
        if (key.equals("oceanbase") || profile.contains("oceanbase") && !key.equals("oracle")) {
            return TYPES.get("oceanbase");
        }
        TypeSpec direct = TYPES.get(key);
        return direct != null ? direct : TYPES.get(normalizeKey(key));
    }

    static TypeSpec resolveNavicatType(String rawType, String serviceProvider, int port) {
        String key = normalizeKey(rawType);
        String provider = serviceProvider == null ? "" : serviceProvider.toLowerCase(Locale.ROOT);
        if (key.equals("ssh") || key.equals("sftp") || key.equals("ftp") || key.equals("http") || key.equals("https")) {
            return null;
        }
        if (provider.contains("oceanbase")) {
            if (key.contains("oracle")) {
                return null;
            }
            return TYPES.get("oceanbase");
        }
        TypeSpec spec = TYPES.get(key);
        if (spec != null) {
            return spec;
        }
        return switch (port) {
            case 3306 -> TYPES.get("mysql");
            case 5432 -> TYPES.get("postgres");
            case 6379 -> TYPES.get("redis");
            case 27017 -> TYPES.get("mongodb");
            case 1433 -> TYPES.get("sqlserver");
            case 1521 -> TYPES.get("oracle");
            default -> null;
        };
    }

    static TypeSpec resolveJdbcSourceType(String rawType, String driver, String jdbcUrl, String dbms) {
        TypeSpec spec = resolveJdbcTypeName(rawType);
        if (spec == null) {
            spec = resolveJdbcTypeName(driver);
        }
        if (spec == null) {
            spec = resolveJdbcTypeName(dbms);
        }
        if (spec == null) {
            spec = resolveJdbcUrlType(jdbcUrl);
        }
        return spec;
    }

    static TypeSpec resolveJdbcUrlType(String jdbcUrl) {
        if (StringUtil.isBlank(jdbcUrl)) {
            return null;
        }
        String url = normalizeJdbcUrl(jdbcUrl.trim());
        if (!url.regionMatches(true, 0, "jdbc:", 0, 5)) {
            return null;
        }
        String rest = url.substring(5);
        int colon = rest.indexOf(':');
        String vendor = colon > 0 ? rest.substring(0, colon) : rest;
        return resolveJdbcTypeName(vendor);
    }

    private static String normalizeJdbcUrl(String url) {
        if (url.regionMatches(true, 0, "jdbc:", 0, 5)) {
            return url;
        }
        if (url.contains("://")) {
            return "jdbc:" + url;
        }
        return url;
    }

    private static TypeSpec resolveJdbcTypeName(String value) {
        if (StringUtil.isBlank(value)) {
            return null;
        }
        String key = normalizeKey(value.trim());
        if (key.isEmpty()) {
            return null;
        }
        TypeSpec direct = TYPES.get(key);
        if (direct != null) {
            return direct;
        }
        // 带版本后缀的驱动标识（如 mysql.8、oracle.2、sqlserver.4、kingbase8）
        String base = key;
        while (base.length() > 1 && Character.isDigit(base.charAt(base.length() - 1))) {
            base = base.substring(0, base.length() - 1);
        }
        if (!base.equals(key)) {
            TypeSpec stripped = TYPES.get(base);
            if (stripped != null) {
                return stripped;
            }
        }
        if (key.contains("mariadb")) {
            return TYPES.get("mariadb");
        }
        if (key.contains("mysql")) {
            return TYPES.get("mysql");
        }
        if (key.contains("postgresql") || key.contains("postgres")) {
            return TYPES.get("postgres");
        }
        if (key.contains("opengauss")) {
            return TYPES.get("opengauss");
        }
        if (key.contains("kingbase")) {
            return TYPES.get("kingbase");
        }
        if (key.contains("oceanbase")) {
            return key.contains("oracle") ? null : TYPES.get("oceanbase");
        }
        if (key.contains("oracle")) {
            return TYPES.get("oracle");
        }
        if (key.contains("sqlserver") || key.contains("microsoft") || key.contains("jtds")) {
            return TYPES.get("sqlserver");
        }
        if (key.contains("clickhouse")) {
            return TYPES.get("clickhouse");
        }
        if (key.contains("hive")) {
            return TYPES.get("hive");
        }
        if (key.contains("cratedb") || key.contains("crate-jdbc")) {
            return TYPES.get("cratedb");
        }
        if (key.contains("phoenix")) {
            return TYPES.get("phoenix");
        }
        if (key.contains("sqlite")) {
            return TYPES.get("sqlite");
        }
        if (key.contains("duckdb")) {
            return TYPES.get("duckdb");
        }
        if (key.contains("firebird")) {
            return TYPES.get("firebird");
        }
        if (key.contains("db2")) {
            return TYPES.get("db2");
        }
        if (key.contains("dameng") || key.contains("dmdriver") || key.startsWith("dmjdbc")) {
            return TYPES.get("dameng");
        }
        if (key.contains("hsqldb") || key.contains("hsql") || key.contains("hypersql")) {
            return TYPES.get("hsqldb");
        }
        if (key.contains("h2")) {
            return TYPES.get("h2");
        }
        if (key.contains("mongodb") || key.contains("mongo")) {
            return TYPES.get("mongodb");
        }
        if (key.contains("dragonfly")) {
            return TYPES.get("dragonfly");
        }
        if (key.contains("valkey")) {
            return TYPES.get("valkey");
        }
        if (key.contains("tendis")) {
            return TYPES.get("tendis");
        }
        if (key.contains("garnet")) {
            return TYPES.get("garnet");
        }
        if (key.contains("kvrocks")) {
            return TYPES.get("kvrocks");
        }
        if (key.contains("pika") || key.contains("pikiwidb")) {
            return TYPES.get("pika");
        }
        if (key.contains("redis")) {
            return TYPES.get("redis");
        }
        if (key.contains("zookeeper")) {
            return TYPES.get("zookeeper");
        }
        if (key.contains("etcd")) {
            return TYPES.get("etcd");
        }
        if (key.contains("memcached")) {
            return TYPES.get("memcached");
        }
        if (key.contains("mqtt")) {
            return TYPES.get("mqtt");
        }
        if (key.contains("ucanaccess") || key.contains("access")) {
            return TYPES.get("access");
        }
        return null;
    }

    static JdbcEndpoint parseJdbcUrl(String jdbcUrl) {
        if (StringUtil.isBlank(jdbcUrl)) {
            return null;
        }
        String url = normalizeJdbcUrl(jdbcUrl.trim());
        if (!url.regionMatches(true, 0, "jdbc:", 0, 5)) {
            return null;
        }
        String rest = url.substring(5);
        int colon = rest.indexOf(':');
        if (colon <= 0) {
            return null;
        }
        String vendor = rest.substring(0, colon).toLowerCase(Locale.ROOT);
        String body = rest.substring(colon + 1);
        if ("sqlite".equals(vendor) || "duckdb".equals(vendor)) {
            return parseFileJdbcUrl(body);
        }
        if ("h2".equals(vendor)) {
            return parseH2JdbcUrl(body);
        }
        if ("hsqldb".equals(vendor)) {
            return parseHsqldbJdbcUrl(body);
        }
        if ("oracle".equals(vendor)) {
            return parseOracleJdbcUrl(body);
        }
        if ("sqlserver".equals(vendor) || "mssql".equals(vendor) || "jtds".equals(vendor)) {
            return parseSqlServerJdbcUrl(body);
        }
        return parseGenericJdbcUrl(body);
    }

    private static JdbcEndpoint parseFileJdbcUrl(String body) {
        String s = body == null ? "" : body.trim();
        String params = null;
        int q = s.indexOf('?');
        if (q >= 0) {
            params = s.substring(q + 1);
            s = s.substring(0, q);
        }
        return new JdbcEndpoint(null, 0, trimOrNull(s), null, null, trimOrNull(params), false);
    }

    private static JdbcEndpoint parseHsqldbJdbcUrl(String body) {
        String value = body == null ? "" : body.trim();
        String lower = value.toLowerCase(Locale.ROOT);
        if (lower.startsWith("mem:")) {
            return parseHsqldbFileJdbcUrl(value);
        }
        if (lower.startsWith("file:")) {
            return parseHsqldbFileJdbcUrl(value.substring("file:".length()));
        }
        if (lower.startsWith("res:")) {
            return parseHsqldbFileJdbcUrl(value.substring("res:".length()));
        }
        return parseGenericJdbcUrl(value);
    }

    private static JdbcEndpoint parseHsqldbFileJdbcUrl(String body) {
        String s = body == null ? "" : body.trim();
        String params = null;
        int split = -1;
        int semi = s.indexOf(';');
        int question = s.indexOf('?');
        if (semi >= 0 && question >= 0) {
            split = Math.min(semi, question);
        } else if (semi >= 0) {
            split = semi;
        } else if (question >= 0) {
            split = question;
        }
        if (split >= 0) {
            params = s.substring(split + 1);
            s = s.substring(0, split);
        }
        return new JdbcEndpoint(null, 0, trimOrNull(s), null, null, trimOrNull(params), false);
    }

    private static JdbcEndpoint parseH2JdbcUrl(String body) {
        String s = body == null ? "" : body.trim();
        String params = null;
        int q = s.indexOf('?');
        if (q >= 0) {
            params = s.substring(q + 1);
            s = s.substring(0, q);
        }
        int doubleSlash = s.indexOf("//");
        if (doubleSlash >= 0) {
            String rest = s.substring(doubleSlash + 2);
            String hostPort = rest;
            String database = null;
            int slash = rest.indexOf('/');
            if (slash >= 0) {
                hostPort = rest.substring(0, slash);
                database = rest.substring(slash + 1);
            }
            String host = hostPort;
            int port = 0;
            int lastColon = hostPort.lastIndexOf(':');
            if (lastColon > 0 && hostPort.indexOf(':') == lastColon) {
                host = hostPort.substring(0, lastColon);
                port = parsePortValue(hostPort.substring(lastColon + 1));
            }
            return new JdbcEndpoint(trimOrNull(host), port, trimOrNull(database), null, null,
                    trimOrNull(params), false);
        }
        String path = s;
        if (path.regionMatches(true, 0, "file:", 0, 5)) {
            path = path.substring(5);
        }
        return new JdbcEndpoint(null, 0, trimOrNull(path), null, null, trimOrNull(params), false);
    }

    private static JdbcEndpoint parseOracleJdbcUrl(String body) {
        String s = body == null ? "" : body.trim();
        int at = s.indexOf('@');
        if (at >= 0) {
            s = s.substring(at + 1).trim();
        }
        String params = null;
        int q = s.indexOf('?');
        if (q >= 0) {
            params = s.substring(q + 1);
            s = s.substring(0, q);
        }
        if (s.startsWith("(")) {
            String host = findOracleField(s, "HOST");
            int port = parsePortValue(findOracleField(s, "PORT"));
            String service = findOracleField(s, "SERVICE_NAME");
            String sid = findOracleField(s, "SID");
            String database = service != null ? service : sid == null ? null : "sid:" + sid;
            return new JdbcEndpoint(trimOrNull(host), port, trimOrNull(database), null, null,
                    trimOrNull(params), false);
        }
        if (s.startsWith("//")) {
            s = s.substring(2);
        }
        String hostPart = s;
        String database = null;
        int slash = s.indexOf('/');
        if (slash >= 0) {
            hostPart = s.substring(0, slash);
            database = s.substring(slash + 1);
        }
        String host = hostPart;
        int port = 0;
        String[] parts = hostPart.split(":");
        if (parts.length >= 3) {
            host = parts[0];
            port = parsePortValue(parts[1]);
            if (database == null) {
                database = "sid:" + parts[2];
            }
        } else if (parts.length == 2) {
            host = parts[0];
            port = parsePortValue(parts[1]);
        } else if (parts.length == 1) {
            host = parts[0];
        }
        return new JdbcEndpoint(trimOrNull(host), port, trimOrNull(database), null, null,
                trimOrNull(params), false);
    }

    private static String findOracleField(String text, String field) {
        Matcher matcher = Pattern.compile("(?i)\\b" + field + "\\s*=\\s*([^\\s()]+)").matcher(text);
        if (matcher.find()) {
            return matcher.group(1).replace("\"", "").trim();
        }
        return null;
    }

    private static JdbcEndpoint parseSqlServerJdbcUrl(String body) {
        String s = body == null ? "" : body.trim();
        if (s.regionMatches(true, 0, "sqlserver:", 0, 10)) {
            s = s.substring(10).trim();
        }
        if (s.startsWith("//")) {
            s = s.substring(2);
        }
        String[] parts = s.split(";");
        String authority = parts.length > 0 ? parts[0].trim() : "";
        String database = null;
        int slash = authority.indexOf('/');
        if (slash >= 0) {
            database = authority.substring(slash + 1);
            authority = authority.substring(0, slash);
        }
        String host = authority;
        int port = 0;
        int lastColon = authority.lastIndexOf(':');
        if (lastColon > 0 && authority.indexOf(':') == lastColon) {
            host = authority.substring(0, lastColon);
            port = parsePortValue(authority.substring(lastColon + 1));
        }
        String user = null;
        String password = null;
        boolean ssl = false;
        for (int i = 1; i < parts.length; i++) {
            String part = parts[i].trim();
            int eq = part.indexOf('=');
            if (eq <= 0) {
                continue;
            }
            String key = normalizeKey(part.substring(0, eq));
            String value = part.substring(eq + 1).trim();
            if ("databasename".equals(key) || "database".equals(key)) {
                database = value;
            } else if ("user".equals(key) || "username".equals(key)) {
                user = value;
            } else if ("password".equals(key)) {
                password = value;
            } else if ("encrypt".equals(key) || "ssl".equals(key) || "usessl".equals(key)) {
                ssl = truthyFlag(value);
            }
        }
        return new JdbcEndpoint(trimOrNull(host), port, trimOrNull(database), trimOrNull(user),
                trimOrNull(password), null, ssl);
    }

    private static JdbcEndpoint parseGenericJdbcUrl(String body) {
        String s = body == null ? "" : body.trim();
        String params = null;
        int q = s.indexOf('?');
        if (q >= 0) {
            params = s.substring(q + 1);
            s = s.substring(0, q);
        }
        String authorityBody = s;
        int doubleSlash = authorityBody.indexOf("//");
        if (doubleSlash >= 0) {
            authorityBody = authorityBody.substring(doubleSlash + 2);
        } else if (authorityBody.startsWith(":")) {
            authorityBody = authorityBody.substring(1);
        }
        String hostPort = authorityBody;
        String path = null;
        int slash = authorityBody.indexOf('/');
        if (slash >= 0) {
            hostPort = authorityBody.substring(0, slash);
            path = authorityBody.substring(slash + 1);
        }
        String userInfo = null;
        int at = hostPort.lastIndexOf('@');
        if (at >= 0) {
            userInfo = hostPort.substring(0, at);
            hostPort = hostPort.substring(at + 1);
        }
        String host = null;
        int port = 0;
        if (StringUtil.isNotBlank(hostPort)) {
            String target = hostPort;
            int comma = target.indexOf(',');
            if (comma >= 0) {
                target = target.substring(0, comma);
            }
            target = target.trim();
            if (target.startsWith("[") && target.contains("]")) {
                int end = target.indexOf(']');
                host = target.substring(1, end);
                if (target.startsWith(":", end + 1)) {
                    port = parsePortValue(target.substring(end + 2));
                }
            } else {
                int lastColon = target.lastIndexOf(':');
                if (lastColon > 0 && target.indexOf(':') == lastColon) {
                    host = target.substring(0, lastColon);
                    port = parsePortValue(target.substring(lastColon + 1));
                } else {
                    host = target;
                }
            }
        }
        String user = null;
        String password = null;
        if (userInfo != null) {
            int split = userInfo.indexOf(':');
            user = decodeJdbcComponent(split >= 0 ? userInfo.substring(0, split) : userInfo);
            password = split >= 0 ? decodeJdbcComponent(userInfo.substring(split + 1)) : null;
        }
        String database = path == null ? null : trimOrNull(decodeJdbcComponent(path));
        String urlParams = trimOrNull(params);
        boolean ssl = detectJdbcSsl(urlParams);
        return new JdbcEndpoint(trimOrNull(host), port, database, trimOrNull(user),
                trimOrNull(password), urlParams, ssl);
    }

    private static boolean detectJdbcSsl(String urlParams) {
        if (StringUtil.isBlank(urlParams)) {
            return false;
        }
        String sslMode = queryParam(urlParams, "sslmode");
        return truthyFlag(queryParam(urlParams, "ssl"))
                || truthyFlag(queryParam(urlParams, "useSSL"))
                || truthyFlag(queryParam(urlParams, "tls"))
                || truthyFlag(queryParam(urlParams, "encrypt"))
                || "require".equalsIgnoreCase(sslMode)
                || "verify-ca".equalsIgnoreCase(sslMode)
                || "verify-full".equalsIgnoreCase(sslMode);
    }

    private static int parsePortValue(String value) {
        if (StringUtil.isBlank(value)) {
            return 0;
        }
        try {
            int port = Integer.parseInt(value.trim());
            return port > 0 && port <= 65535 ? port : 0;
        } catch (NumberFormatException ex) {
            return 0;
        }
    }

    private static String decodeJdbcComponent(String value) {
        String decoded = value;
        if (decoded != null && decoded.indexOf('%') >= 0) {
            try {
                decoded = URLDecoder.decode(decoded, StandardCharsets.UTF_8);
            } catch (IllegalArgumentException ignored) {
                // 非标准转义时保留原值
            }
        }
        return decoded;
    }

    private static String trimOrNull(String value) {
        return StringUtil.isBlank(value) ? null : value.trim();
    }

    static boolean isFileType(String prototype) {
        return ShellPrototype.SQLITE.equals(prototype)
                || ShellPrototype.DUCKDB.equals(prototype)
                || ShellPrototype.ACCESS.equals(prototype);
    }

    static String normalizeKey(String value) {
        if (value == null) {
            return "";
        }
        StringBuilder builder = new StringBuilder(value.length());
        for (int i = 0; i < value.length(); i++) {
            char ch = value.charAt(i);
            if (ch >= 'A' && ch <= 'Z' || ch >= 'a' && ch <= 'z' || ch >= '0' && ch <= '9') {
                builder.append(Character.toLowerCase(ch));
            }
        }
        return builder.toString();
    }

    static String hostOnly(String rawHost) {
        String host = stripUriParts(rawHost);
        if (host.isEmpty()) {
            return host;
        }
        int comma = host.indexOf(',');
        if (comma >= 0) {
            host = host.substring(0, comma).trim();
        }
        if (host.startsWith("[") && host.contains("]")) {
            return host.substring(1, host.indexOf(']'));
        }
        int firstColon = host.indexOf(':');
        int lastColon = host.lastIndexOf(':');
        if (firstColon >= 0 && firstColon == lastColon) {
            return host.substring(0, firstColon);
        }
        return host;
    }

    static int portFromHost(String rawHost, int fallback) {
        String host = stripUriParts(rawHost);
        int comma = host.indexOf(',');
        if (comma >= 0) {
            host = host.substring(0, comma);
        }
        String portText = null;
        if (host.startsWith("[") && host.contains("]:")) {
            portText = host.substring(host.indexOf("]:") + 2);
        } else if (!host.startsWith("[") && host.indexOf(':') == host.lastIndexOf(':') && host.contains(":")) {
            portText = host.substring(host.lastIndexOf(':') + 1);
        }
        if (portText != null) {
            try {
                int port = Integer.parseInt(portText.trim());
                if (port > 0 && port <= 65535) {
                    return port;
                }
            } catch (NumberFormatException ignored) {
                // 非数字端口回退默认值
            }
        }
        return fallback;
    }

    static String hostWithPort(String rawHost, int port) {
        String host = hostOnly(rawHost);
        if (host.isEmpty()) {
            return host;
        }
        if (host.contains(":") && !host.startsWith("[")) {
            host = "[" + host + "]";
        }
        return port > 0 ? host + ":" + port : host;
    }

    static String queryParam(String urlParams, String name) {
        if (StringUtil.isBlank(urlParams) || StringUtil.isBlank(name)) {
            return "";
        }
        for (String pair : urlParams.split("&")) {
            int idx = pair.indexOf('=');
            String key = idx >= 0 ? pair.substring(0, idx) : pair;
            String value = idx >= 0 ? pair.substring(idx + 1) : "";
            try {
                key = URLDecoder.decode(key.trim(), StandardCharsets.UTF_8);
                value = URLDecoder.decode(value, StandardCharsets.UTF_8);
            } catch (IllegalArgumentException ignored) {
                // 非标准转义时按原文匹配
            }
            if (name.equalsIgnoreCase(key.trim())) {
                return value.trim();
            }
        }
        return "";
    }

    static int intValue(JSONObject object, String key, int fallback) {
        if (object == null) {
            return fallback;
        }
        Object value = object.get(key);
        if (value == null) {
            return fallback;
        }
        if (value instanceof Number number) {
            return number.intValue();
        }
        try {
            return Integer.parseInt(value.toString().trim());
        } catch (NumberFormatException ex) {
            return fallback;
        }
    }

    static boolean truthyFlag(String value) {
        if (value == null) {
            return false;
        }
        String normalized = value.trim().toLowerCase(Locale.ROOT);
        return normalized.equals("1") || normalized.equals("true") || normalized.equals("yes")
                || normalized.equals("y") || normalized.equals("on") || normalized.equals("checked");
    }

    private static String stripUriParts(String rawHost) {
        if (rawHost == null) {
            return "";
        }
        String value = rawHost.trim();
        int scheme = value.indexOf("://");
        if (scheme >= 0) {
            value = value.substring(scheme + 3);
        }
        int slash = value.indexOf('/');
        if (slash >= 0) {
            value = value.substring(0, slash);
        }
        int at = value.lastIndexOf('@');
        if (at >= 0) {
            value = value.substring(at + 1);
        }
        return value.trim();
    }
}
