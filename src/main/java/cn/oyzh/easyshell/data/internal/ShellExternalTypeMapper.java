package cn.oyzh.easyshell.data.internal;

import cn.oyzh.common.util.StringUtil;
import cn.oyzh.easyshell.internal.ShellPrototype;
import com.alibaba.fastjson2.JSONObject;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Map;

/**
 * DBX / Navicat 协议类型与主机字段映射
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

    private static final Map<String, TypeSpec> TYPES = Map.ofEntries(
            Map.entry("mysql", new TypeSpec(ShellPrototype.MYSQL, 3306)),
            Map.entry("mariadb", new TypeSpec(ShellPrototype.MARIADB, 3306)),
            Map.entry("postgres", new TypeSpec(ShellPrototype.POSTGRESQL, 5432)),
            Map.entry("postgresql", new TypeSpec(ShellPrototype.POSTGRESQL, 5432)),
            Map.entry("sqlite", new TypeSpec(ShellPrototype.SQLITE, 0)),
            Map.entry("duckdb", new TypeSpec(ShellPrototype.DUCKDB, 0)),
            Map.entry("access", new TypeSpec(ShellPrototype.ACCESS, 0)),
            Map.entry("redis", new TypeSpec(ShellPrototype.REDIS, 6379)),
            Map.entry("valkey", new TypeSpec(ShellPrototype.VALKEY, 6379)),
            Map.entry("clickhouse", new TypeSpec(ShellPrototype.CLICKHOUSE, 8123)),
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
            Map.entry("db2", new TypeSpec(ShellPrototype.DB2, 50000)),
            Map.entry("oceanbase", new TypeSpec(ShellPrototype.OCEANBASE, 2883)),
            Map.entry("oceanbase-mysql", new TypeSpec(ShellPrototype.OCEANBASE, 2883)),
            Map.entry("oceanbasemysql", new TypeSpec(ShellPrototype.OCEANBASE, 2883)),
            Map.entry("etcd", new TypeSpec(ShellPrototype.ETCD, 2379)),
            Map.entry("zookeeper", new TypeSpec(ShellPrototype.ZOOKEEPER, 2181)),
            Map.entry("mqtt", new TypeSpec(ShellPrototype.MQTT, 1883)),
            Map.entry("h2", new TypeSpec(ShellPrototype.H2, 9092)),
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
