package cn.oyzh.easyshell.data.internal;

import cn.oyzh.common.file.FileUtil;
import cn.oyzh.common.util.StringUtil;
import cn.oyzh.common.util.UUIDUtil;
import cn.oyzh.easyshell.domain.ShellConnect;
import cn.oyzh.easyshell.domain.ShellGroup;
import cn.oyzh.easyshell.domain.ShellJumpConfig;
import cn.oyzh.easyshell.domain.ShellProxyConfig;
import cn.oyzh.easyshell.domain.ShellSSLConfig;
import cn.oyzh.easyshell.internal.ShellPrototype;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.sun.jna.platform.win32.Advapi32Util;
import com.sun.jna.platform.win32.WinReg;

import javax.xml.stream.XMLInputFactory;
import javax.xml.stream.XMLStreamConstants;
import javax.xml.stream.XMLStreamException;
import javax.xml.stream.XMLStreamReader;
import java.io.File;
import java.io.StringReader;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.Charset;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/**
 * DBX / Navicat / FinalShell / MobaXterm / DBeaver / DataGrip 连接配置解析器（纯 Java，不直接读写存储）
 *
 * @author oyzh
 * @since 2026-12-30
 */
public class ShellExternalConnectImporter {

    private record MemberSeed(String host, int port) {
    }

    private record NodeData(Map<String, String> values, List<MemberSeed> members, String tag) {
    }

    private ShellExternalConnectImporter() {
    }

    /**
     * 解析外部导入文件为 EasyShell 连接与分组（新分配 UUID，不覆盖本地已有记录）
     */
    public static ShellExternalImportResult parse(File file, ShellImportSource source, String passphrase)
            throws ShellConfigImportException {
        if (source == ShellImportSource.FINALSHELL) {
            return parseFinalShellFile(file);
        }
        if (source == ShellImportSource.MOBAXTERM) {
            return parseMobaXtermFile(file, passphrase);
        }
        if (source == ShellImportSource.DBEAVER) {
            return parseDbeaverFile(file);
        }
        String text = readFile(file, source);
        return parseText(text, source, passphrase);
    }

    static ShellExternalImportResult parseText(String text, ShellImportSource source, String passphrase)
            throws ShellConfigImportException {
        ShellExternalImportResult result;
        if (source == ShellImportSource.DBX) {
            result = parseDbx(text, passphrase);
        } else if (source == ShellImportSource.NAVICAT) {
            result = parseNavicat(text);
        } else if (source == ShellImportSource.FINALSHELL) {
            result = parseFinalShell(text);
        } else if (source == ShellImportSource.MOBAXTERM) {
            result = parseMobaXterm(text, passphrase);
        } else if (source == ShellImportSource.DBEAVER) {
            result = parseDbeaver(text, null);
        } else if (source == ShellImportSource.DATAGRIP) {
            result = parseDataGrip(text);
        } else {
            throw new ShellConfigImportException(ShellConfigImportException.Reason.INVALID_FORMAT);
        }
        if (result.getConnects().isEmpty()) {
            throw new ShellConfigImportException(ShellConfigImportException.Reason.NO_SUPPORTED_CONNECT);
        }
        return result;
    }

    private static String readFile(File file, ShellImportSource source) throws ShellConfigImportException {
        if (file == null || source == null || source == ShellImportSource.EASYSHELL) {
            throw new ShellConfigImportException(ShellConfigImportException.Reason.INVALID_FORMAT);
        }
        if (!file.exists() || !file.isFile() || file.length() == 0 || !source.accept(file)) {
            throw new ShellConfigImportException(ShellConfigImportException.Reason.INVALID_FORMAT);
        }
        try {
            String text = FileUtil.readUtf8String(file);
            if (text != null && text.startsWith("\uFEFF")) {
                text = text.substring(1);
            }
            if (StringUtil.isBlank(text)) {
                throw new ShellConfigImportException(ShellConfigImportException.Reason.INVALID_FORMAT);
            }
            return text;
        } catch (ShellConfigImportException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new ShellConfigImportException(ShellConfigImportException.Reason.INVALID_FORMAT, ex);
        }
    }

    private static Object parseJson(String text) throws ShellConfigImportException {
        try {
            return JSON.parse(text);
        } catch (Exception ex) {
            throw new ShellConfigImportException(ShellConfigImportException.Reason.INVALID_FORMAT, ex);
        }
    }

    private static ShellExternalImportResult parseDbx(String text, String passphrase)
            throws ShellConfigImportException {
        Object root = parseJson(text);
        if (root instanceof JSONObject object && ShellDbxCrypto.isEncryptedEnvelope(object)) {
            String plain = ShellDbxCrypto.decrypt(object, passphrase);
            return parseDbx(plain, passphrase);
        }
        JSONArray items = null;
        JSONObject layout = null;
        Map<String, JSONObject> profiles = new HashMap<>();
        if (root instanceof JSONArray array) {
            items = array;
        } else if (root instanceof JSONObject object) {
            items = object.getJSONArray("connections");
            layout = object.getJSONObject("layout");
            JSONArray profileArray = object.getJSONArray("tunnelProfiles");
            if (profileArray != null) {
                for (int i = 0; i < profileArray.size(); i++) {
                    JSONObject profile = profileArray.getJSONObject(i);
                    if (profile != null && StringUtil.isNotBlank(profile.getString("id"))) {
                        profiles.put(profile.getString("id"), profile);
                    }
                }
            }
        }
        if (items == null) {
            throw new ShellConfigImportException(ShellConfigImportException.Reason.INVALID_FORMAT);
        }

        Map<String, String> layoutGroupBySourceId = new HashMap<>();
        Map<String, String> sourceGroupIdToGid = new HashMap<>();
        if (layout != null) {
            collectLayoutGroups(layout.getJSONArray("groups"), sourceGroupIdToGid);
            collectLayoutOrder(layout.getJSONArray("order"), null, sourceGroupIdToGid,
                    layoutGroupBySourceId, new HashSet<>());
        }

        Map<String, ShellGroup> allGroups = new LinkedHashMap<>();
        if (layout != null) {
            JSONArray groups = layout.getJSONArray("groups");
            if (groups != null) {
                for (int i = 0; i < groups.size(); i++) {
                    JSONObject groupObj = groups.getJSONObject(i);
                    if (groupObj == null || StringUtil.isBlank(groupObj.getString("id"))) {
                        continue;
                    }
                    String gid = sourceGroupIdToGid.get(groupObj.getString("id"));
                    if (gid != null) {
                        ShellGroup group = new ShellGroup();
                        group.setGid(gid);
                        group.setName(StringUtil.blankToDefault(groupObj.getString("name"), groupObj.getString("id")));
                        group.setExpand(!groupObj.getBooleanValue("collapsed"));
                        allGroups.put(gid, group);
                    }
                }
            }
        }

        List<ShellConnect> connects = new ArrayList<>();
        Map<String, ShellGroup> namedGroups = new LinkedHashMap<>();
        Set<String> seenIdentities = new HashSet<>();
        int skipped = 0;
        for (int i = 0; i < items.size(); i++) {
            JSONObject item = items.getJSONObject(i);
            if (item == null) {
                skipped++;
                continue;
            }
            try {
                ShellConnect connect = fromDbx(item, profiles);
                if (connect == null) {
                    skipped++;
                    continue;
                }
                if (!seenIdentities.add(identityKey(connect))) {
                    continue;
                }
                String sourceId = item.getString("id");
                String targetGroupId = StringUtil.isNotBlank(sourceId)
                        ? layoutGroupBySourceId.get(sourceId) : null;
                if (targetGroupId == null) {
                    String groupName = firstNonBlank(item.getString("group_name"), item.getString("group"));
                    if (groupName != null) {
                        targetGroupId = namedGroupId(groupName, namedGroups);
                    }
                }
                connect.setGroupId(targetGroupId);
                connects.add(connect);
            } catch (Exception ex) {
                skipped++;
            }
        }
        for (ShellGroup group : namedGroups.values()) {
            allGroups.putIfAbsent(group.getGid(), group);
        }
        List<ShellGroup> groups = pruneGroups(connects, allGroups);
        return new ShellExternalImportResult(connects, groups, skipped);
    }

    private static List<ShellGroup> pruneGroups(List<ShellConnect> connects, Map<String, ShellGroup> allGroups) {
        Set<String> usedGids = new HashSet<>();
        for (ShellConnect connect : connects) {
            if (StringUtil.isNotBlank(connect.getGroupId()) && allGroups.containsKey(connect.getGroupId())) {
                usedGids.add(connect.getGroupId());
            } else {
                connect.setGroupId(null);
            }
        }
        List<ShellGroup> result = new ArrayList<>();
        for (ShellGroup group : allGroups.values()) {
            if (usedGids.contains(group.getGid())) {
                result.add(group);
            }
        }
        return result;
    }

    private static List<ShellGroup> pruneNamedGroups(List<ShellConnect> connects,
                                                     Map<String, ShellGroup> namedGroups) {
        Map<String, ShellGroup> allGroups = new LinkedHashMap<>();
        for (ShellGroup group : namedGroups.values()) {
            allGroups.put(group.getGid(), group);
        }
        return pruneGroups(connects, allGroups);
    }

    private static void collectLayoutGroups(JSONArray groups, Map<String, String> sourceGroupIdToGid) {
        if (groups == null) {
            return;
        }
        for (int i = 0; i < groups.size(); i++) {
            JSONObject group = groups.getJSONObject(i);
            if (group == null || StringUtil.isBlank(group.getString("id"))) {
                continue;
            }
            sourceGroupIdToGid.putIfAbsent(group.getString("id"), UUIDUtil.uuidSimple());
        }
    }

    private static void collectLayoutOrder(JSONArray order, String currentGroupGid,
                                           Map<String, String> groupIdToGid,
                                           Map<String, String> layoutGroupBySourceId,
                                           Set<String> visitedGroupIds) {
        if (order == null) {
            return;
        }
        for (int i = 0; i < order.size(); i++) {
            JSONObject entry = order.getJSONObject(i);
            if (entry == null) {
                continue;
            }
            String type = entry.getString("type");
            if ("connection".equals(type) && StringUtil.isNotBlank(entry.getString("id")) && currentGroupGid != null) {
                layoutGroupBySourceId.put(entry.getString("id"), currentGroupGid);
            } else if ("group".equals(type)) {
                String gid = groupIdToGid.get(entry.getString("id"));
                String nextGid = gid != null ? gid : currentGroupGid;
                JSONArray connectionIds = entry.getJSONArray("connectionIds");
                if (connectionIds != null && nextGid != null) {
                    for (int j = 0; j < connectionIds.size(); j++) {
                        String connId = connectionIds.getString(j);
                        if (StringUtil.isNotBlank(connId)) {
                            layoutGroupBySourceId.put(connId, nextGid);
                        }
                    }
                }
                if (nextGid != null && entry.getString("id") != null
                        && visitedGroupIds.add(entry.getString("id") + "@" + nextGid)) {
                    collectLayoutOrder(entry.getJSONArray("children"), nextGid, groupIdToGid,
                            layoutGroupBySourceId, visitedGroupIds);
                }
            }
        }
    }

    private static String namedGroupId(String name, Map<String, ShellGroup> namedGroups) {
        ShellGroup group = namedGroups.get(name);
        if (group == null) {
            group = new ShellGroup();
            group.setGid(UUIDUtil.uuidSimple());
            group.setName(name);
            group.setExpand(true);
            namedGroups.put(name, group);
        }
        return group.getGid();
    }

    private static ShellConnect fromDbx(JSONObject item, Map<String, JSONObject> profiles) {
        String rawType = firstNonBlank(item.getString("db_type"), item.getString("database_type"));
        ShellExternalTypeMapper.TypeSpec spec = ShellExternalTypeMapper.resolveDbxType(rawType,
                item.getString("driver_profile"));
        if (spec == null) {
            return null;
        }
        int port = ShellExternalTypeMapper.intValue(item, "port", 0);
        if (port <= 0) {
            port = ShellExternalTypeMapper.portFromHost(item.getString("host"), spec.defaultPort());
        }
        String rawHost = item.getString("host");
        String database = trimToNull(item.getString("database"));
        ShellConnect connect = new ShellConnect();
        connect.setId(UUIDUtil.uuidSimple());
        connect.setType(spec.prototype());
        String name = trimToNull(item.getString("name"));
        String user = firstNonBlank(item.getString("username"), item.getString("user"));
        connect.setUser(user);
        connect.setPassword(item.getString("password"));
        connect.setRemark(item.getString("note"));
        int timeout = ShellExternalTypeMapper.intValue(item, "connect_timeout_secs", 0);
        if (timeout > 0) {
            connect.setConnectTimeOut(timeout);
        }
        connect.setReadonly(Boolean.TRUE.equals(item.getBoolean("read_only")));

        if (ShellExternalTypeMapper.isFileType(spec.prototype())) {
            String path = firstNonBlank(rawHost, database);
            if (path == null) {
                return null;
            }
            connect.setHost(path);
            connect.setName(name != null ? name : new File(path).getName());
        } else if (ShellPrototype.H2.equals(spec.prototype())) {
            String h2Host = firstNonBlank(rawHost, database);
            if (h2Host == null) {
                return null;
            }
            boolean fileLike = h2Host.contains("/") || h2Host.contains("\\")
                    || h2Host.toLowerCase(Locale.ROOT).endsWith(".db");
            if (fileLike) {
                connect.setHost(h2Host);
                connect.setEnvironment("urlMode=file\ncreateIfMissing=false\n");
            } else {
                connect.setHost(ShellExternalTypeMapper.hostWithPort(h2Host, port));
                connect.setDatabase(database);
                connect.setEnvironment("urlMode=tcp\ncreateIfMissing=false\n");
            }
            connect.setName(name != null ? name : h2Host);
        } else if (ShellPrototype.HSQLDB.equals(spec.prototype())) {
            String hsqldbValue = firstNonBlank(rawHost, database);
            if (hsqldbValue == null) {
                return null;
            }
            String lower = hsqldbValue.toLowerCase(Locale.ROOT);
            if (lower.startsWith("mem:")) {
                String memName = hsqldbValue.substring("mem:".length());
                if (StringUtil.isBlank(memName)) {
                    return null;
                }
                connect.setHost(memName);
                connect.setEnvironment("urlMode=mem\ncreateIfMissing=false\n");
                connect.setName(name != null ? name : memName);
            } else {
                boolean filePrefixed = lower.startsWith("file:") || lower.startsWith("res:");
                String pathValue = filePrefixed ? hsqldbValue.substring(lower.indexOf(':') + 1) : hsqldbValue;
                boolean fileLike = filePrefixed || pathValue.contains("/") || pathValue.contains("\\")
                        || pathValue.toLowerCase(Locale.ROOT).endsWith(".script")
                        || pathValue.toLowerCase(Locale.ROOT).endsWith(".properties");
                if (fileLike) {
                    connect.setHost(pathValue);
                    connect.setEnvironment("urlMode=file\ncreateIfMissing=false\n");
                    connect.setName(name != null ? name : new File(pathValue).getName());
                } else {
                    connect.setHost(ShellExternalTypeMapper.hostWithPort(hsqldbValue, port > 0 ? port : 9001));
                    connect.setDatabase(database);
                    connect.setEnvironment("urlMode=tcp\ncreateIfMissing=false\n");
                    connect.setName(name != null ? name : hsqldbValue);
                }
            }
        } else {
            String networkHost = StringUtil.isBlank(rawHost) ? "127.0.0.1" : rawHost;
            connect.setHost(ShellExternalTypeMapper.hostWithPort(networkHost, port));
            connect.setName(name != null ? name : networkHost);
            if (ShellPrototype.MONGO.equals(spec.prototype())) {
                applyMongoFields(connect, database, item.getJSONArray("visible_databases"),
                        item.getString("url_params"));
            } else {
                connect.setDatabase(oracleDatabase(item, database));
            }
        }

        boolean ssl = Boolean.TRUE.equals(item.getBoolean("ssl"))
                || ShellExternalTypeMapper.truthyFlag(
                ShellExternalTypeMapper.queryParam(item.getString("url_params"), "ssl"))
                || ShellExternalTypeMapper.truthyFlag(
                ShellExternalTypeMapper.queryParam(item.getString("url_params"), "tls"));
        String sslModeText = item.getString("ssl_mode");
        if (sslModeText != null && sslModeText.trim().equalsIgnoreCase("disabled")) {
            ssl = false;
        }
        applySsl(connect, ssl, item.getString("ca_cert_path"),
                item.getString("client_cert_path"), item.getString("client_key_path"));
        applyDbxTransportLayers(connect, item.getJSONArray("transport_layers"), profiles);
        return connect;
    }

    private static String oracleDatabase(JSONObject item, String database) {
        if (StringUtil.isBlank(database)) {
            return database;
        }
        if ("sid".equalsIgnoreCase(item.getString("oracle_connection_type"))
                && !database.toLowerCase(Locale.ROOT).startsWith("sid:")) {
            return "sid:" + database;
        }
        return database;
    }

    private static void applyMongoFields(ShellConnect connect, String database,
                                         JSONArray visibleDatabases, String urlParams) {
        List<String> names = new ArrayList<>();
        if (visibleDatabases != null) {
            for (int i = 0; i < visibleDatabases.size(); i++) {
                String dbName = trimToNull(visibleDatabases.getString(i));
                if (dbName != null) {
                    names.add(dbName);
                }
            }
        }
        if (names.isEmpty() && StringUtil.isNotBlank(database)) {
            names.add(database);
        }
        if (!names.isEmpty()) {
            connect.setMongoSpecifiedDatabase(String.join(",", names));
        }
        if (StringUtil.isNotBlank(connect.getUser())) {
            String authSource = firstNonBlank(ShellExternalTypeMapper.queryParam(urlParams, "authSource"),
                    database, "admin");
            connect.setMongoAuthDatabase(authSource);
        }
    }

    private static void applySsl(ShellConnect connect, boolean ssl, String caCrt,
                                 String clientCrt, String clientKey) {
        connect.setSSLMode(ssl || StringUtil.isNotBlank(caCrt)
                || StringUtil.isNotBlank(clientCrt) || StringUtil.isNotBlank(clientKey));
        if (StringUtil.isNotBlank(caCrt) || StringUtil.isNotBlank(clientCrt)
                || StringUtil.isNotBlank(clientKey)) {
            ShellSSLConfig config = new ShellSSLConfig();
            config.setId(UUIDUtil.uuidSimple());
            config.setCaCrt(caCrt);
            config.setClientCrt(clientCrt);
            config.setClientKey(clientKey);
            connect.setSslConfig(config);
        }
    }

    private static void applyDbxTransportLayers(ShellConnect connect, JSONArray layers,
                                                Map<String, JSONObject> profiles) {
        if (layers == null) {
            return;
        }
        List<ShellJumpConfig> jumps = new ArrayList<>();
        boolean proxyApplied = false;
        for (int i = 0; i < layers.size(); i++) {
            JSONObject layer = layers.getJSONObject(i);
            if (layer == null) {
                continue;
            }
            JSONObject merged = new JSONObject();
            String profileId = layer.getString("profile_id");
            if (StringUtil.isNotBlank(profileId) && profiles.get(profileId) != null) {
                merged.putAll(profiles.get(profileId));
            }
            merged.putAll(layer);
            if (Boolean.FALSE.equals(merged.getBoolean("enabled"))) {
                continue;
            }
            String type = merged.getString("type");
            if ("ssh".equalsIgnoreCase(type)) {
                ShellJumpConfig jump = buildJumpFromValues(
                        merged.getString("host"),
                        ShellExternalTypeMapper.intValue(merged, "port", 22),
                        firstNonBlank(merged.getString("user"), merged.getString("username")),
                        merged.getString("password"),
                        merged.getString("key_path"),
                        merged.getString("key_passphrase"),
                        merged.getString("auth_method"),
                        Boolean.TRUE.equals(merged.getBoolean("use_ssh_agent")),
                        ShellExternalTypeMapper.intValue(merged, "connect_timeout_secs", 10),
                        merged.getString("name"));
                if (jump != null) {
                    jumps.add(jump);
                }
            } else if ("proxy".equalsIgnoreCase(type) && !proxyApplied) {
                String proxyHost = ShellExternalTypeMapper.hostOnly(merged.getString("host"));
                if (StringUtil.isNotBlank(proxyHost)) {
                    String proxyType = merged.getString("proxy_type");
                    boolean http = "http".equalsIgnoreCase(proxyType);
                    ShellProxyConfig proxy = new ShellProxyConfig();
                    proxy.setId(UUIDUtil.uuidSimple());
                    proxy.setHost(proxyHost);
                    proxy.setPort(ShellExternalTypeMapper.intValue(merged, "port", http ? 8080 : 1080));
                    proxy.setProtocol(http ? "HTTP" : "SOCKS");
                    String proxyUser = firstNonBlank(merged.getString("username"), merged.getString("user"));
                    proxy.setUser(proxyUser);
                    proxy.setPassword(merged.getString("password"));
                    proxy.setAuthType(StringUtil.isNotBlank(proxyUser) ? "password" : "none");
                    connect.setProxyConfig(proxy);
                    connect.setEnableProxy(true);
                    proxyApplied = true;
                }
            }
        }
        if (!jumps.isEmpty()) {
            connect.setJumpConfigs(jumps);
        }
    }

    private static ShellJumpConfig buildJumpFromValues(String rawHost, int port, String user, String password,
                                                       String keyPath, String keyPassphrase, String authMethod,
                                                       boolean useAgent, int timeoutSecs, String name) {
        String host = ShellExternalTypeMapper.hostOnly(rawHost);
        if (StringUtil.isBlank(host) || StringUtil.isBlank(user)) {
            return null;
        }
        ShellJumpConfig jump = new ShellJumpConfig();
        jump.setId(UUIDUtil.uuidSimple());
        jump.setName(name);
        jump.setHost(host);
        jump.setPort(port > 0 ? port : 22);
        jump.setUser(user);
        jump.setPassword(password);
        jump.setEnabled(true);
        jump.setTimeout(timeoutSecs > 0 ? timeoutSecs * 1000 : 10_000);
        String normalizedAuth = authMethod == null ? "" : authMethod.toLowerCase(Locale.ROOT);
        if (useAgent || "agent".equals(normalizedAuth) || "sshagent".equals(normalizedAuth)) {
            jump.setAuthMethod("sshAgent");
        } else if (StringUtil.isNotBlank(keyPath)
                || ("key".equals(normalizedAuth) && StringUtil.isNotBlank(keyPath))) {
            jump.setAuthMethod("certificate");
            jump.setCertificatePath(keyPath);
            jump.setCertificatePwd(keyPassphrase);
        } else {
            jump.setAuthMethod("password");
        }
        return jump;
    }

    private static ShellExternalImportResult parseNavicat(String xml) throws ShellConfigImportException {
        XmlNode root = parseXml(xml);
        List<NodeData> candidates = new ArrayList<>();
        collectNavicatCandidates(root, candidates);

        List<ShellConnect> connects = new ArrayList<>();
        Map<String, ShellGroup> namedGroups = new LinkedHashMap<>();
        Set<String> seenKeys = new HashSet<>();
        int skipped = 0;
        for (NodeData data : candidates) {
            try {
                ShellConnect connect = fromNavicat(data);
                if (connect == null) {
                    skipped++;
                    continue;
                }
                String dedupKey = connect.getName() + "\u0000" + connect.getType() + "\u0000"
                        + connect.getHost() + "\u0000" + String.valueOf(connect.getDatabase());
                if (!seenKeys.add(dedupKey)) {
                    continue;
                }
                String groupName = firstNonBlank(data.values().get("group"),
                        data.values().get("groupname"), data.values().get("grouptitle"));
                if (groupName != null) {
                    connect.setGroupId(namedGroupId(groupName, namedGroups));
                }
                connects.add(connect);
            } catch (Exception ex) {
                skipped++;
            }
        }
        List<ShellGroup> groups = new ArrayList<>();
        Set<String> usedGroupIds = new HashSet<>();
        for (ShellConnect connect : connects) {
            if (StringUtil.isNotBlank(connect.getGroupId())) {
                usedGroupIds.add(connect.getGroupId());
            }
        }
        for (ShellGroup group : namedGroups.values()) {
            if (usedGroupIds.contains(group.getGid())) {
                groups.add(group);
            }
        }
        return new ShellExternalImportResult(connects, groups, skipped);
    }

    private static void collectNavicatCandidates(XmlNode node, List<NodeData> candidates) {
        if (node != null) {
            NodeData data = readNavicatNode(node);
            if (isNavicatCandidate(data)) {
                candidates.add(data);
            }
            for (XmlNode child : node.children) {
                collectNavicatCandidates(child, candidates);
            }
        }
    }

    private static XmlNode parseXml(String xml) throws ShellConfigImportException {
        XMLStreamReader reader = null;
        try {
            // 兼容部分 Navicat 导出文件首行非标准声明（如 < version="1.0" encoding="UTF-8"/>）
            String normalizedXml = xml.replaceFirst("^\\s*<(?:\\?xml|\\s+version\\b)[^>]*>", "");
            XMLInputFactory factory = XMLInputFactory.newDefaultFactory();
            factory.setProperty(XMLInputFactory.SUPPORT_DTD, Boolean.FALSE);
            factory.setProperty(XMLInputFactory.IS_SUPPORTING_EXTERNAL_ENTITIES, Boolean.FALSE);
            reader = factory.createXMLStreamReader(new StringReader(normalizedXml));
            XmlNode root = null;
            Deque<XmlNode> stack = new ArrayDeque<>();
            while (reader.hasNext()) {
                int event = reader.next();
                if (event == XMLStreamConstants.DTD) {
                    throw new XMLStreamException("DTD is not allowed");
                }
                if (event == XMLStreamConstants.START_ELEMENT) {
                    XmlNode node = new XmlNode(reader.getLocalName());
                    int count = reader.getAttributeCount();
                    for (int i = 0; i < count; i++) {
                        node.attrs.put(ShellExternalTypeMapper.normalizeKey(reader.getAttributeLocalName(i)),
                                reader.getAttributeValue(i));
                    }
                    XmlNode parent = stack.peekLast();
                    if (parent == null) {
                        if (root != null) {
                            throw new XMLStreamException("Multiple root elements");
                        }
                        root = node;
                    } else {
                        parent.children.add(node);
                    }
                    stack.addLast(node);
                } else if (event == XMLStreamConstants.CHARACTERS || event == XMLStreamConstants.CDATA) {
                    XmlNode current = stack.peekLast();
                    if (current != null) {
                        current.text.append(reader.getText());
                    }
                } else if (event == XMLStreamConstants.END_ELEMENT && !stack.isEmpty()) {
                    stack.removeLast();
                }
            }
            if (root == null) {
                throw new XMLStreamException("Empty XML document");
            }
            return root;
        } catch (Exception ex) {
            throw new ShellConfigImportException(ShellConfigImportException.Reason.INVALID_FORMAT, ex);
        } finally {
            if (reader != null) {
                try {
                    reader.close();
                } catch (Exception ignored) {
                }
            }
        }
    }

    private static NodeData readNavicatNode(XmlNode element) {
        Map<String, String> values = new HashMap<>(element.attrs);
        List<MemberSeed> members = new ArrayList<>();
        for (XmlNode childNode : element.children) {
            String childTag = ShellExternalTypeMapper.normalizeKey(childNode.tag);
            Map<String, String> childAttrs = childNode.attrs;
            if ("member".equals(childTag)) {
                String memberHost = getAny(childAttrs, "hostname", "host", "address");
                if (StringUtil.isNotBlank(memberHost)) {
                    members.add(new MemberSeed(memberHost, parsePort(getAny(childAttrs, "port"), 27017)));
                }
                continue;
            }
            String key = getAny(childAttrs, "name", "key", "property", "field");
            String value = getAny(childAttrs, "value", "val", "text", "data");
            String childText = childNode.text.toString().trim();
            if (StringUtil.isBlank(value)) {
                value = childText;
            }
            if (StringUtil.isNotBlank(key) && StringUtil.isNotBlank(value)) {
                values.put(ShellExternalTypeMapper.normalizeKey(key), value);
            }
            if (childNode.children.isEmpty() && StringUtil.isNotBlank(value)
                    && !values.containsKey(childTag)) {
                values.put(childTag, value);
            }
            for (Map.Entry<String, String> attrEntry : childAttrs.entrySet()) {
                values.putIfAbsent(childTag + attrEntry.getKey(), attrEntry.getValue());
            }
        }
        return new NodeData(values, members, element.tag);
    }

    private static final class XmlNode {
        private final String tag;
        private final Map<String, String> attrs = new HashMap<>();
        private final List<XmlNode> children = new ArrayList<>();
        private final StringBuilder text = new StringBuilder();

        private XmlNode(String tag) {
            this.tag = tag;
        }
    }

    private static boolean isNavicatCandidate(NodeData data) {
        String tag = ShellExternalTypeMapper.normalizeKey(data.tag());
        if ("member".equals(tag) || "advance".equals(tag)) {
            return false;
        }
        Map<String, String> values = data.values();
        String type = getAny(values, "connType", "databaseType", "driver", "connectionType", "type");
        String name = getAny(values, "name", "connectionName", "connName", "caption", "title");
        String host = getAny(values, "host", "server", "hostname", "serverHost", "address");
        String file = getSqlitePath(values);
        return (StringUtil.isNotBlank(name) || StringUtil.isNotBlank(host) || StringUtil.isNotBlank(file))
                && (StringUtil.isNotBlank(type) || StringUtil.isNotBlank(host) || StringUtil.isNotBlank(file));
    }

    private static ShellConnect fromNavicat(NodeData data) {
        Map<String, String> values = data.values();
        String rawType = getAny(values, "connType", "databaseType", "driver", "dbType", "connectionType", "type");
        int portValue = parsePort(getAny(values, "port", "serverPort"), 0);
        ShellExternalTypeMapper.TypeSpec spec = ShellExternalTypeMapper.resolveNavicatType(rawType,
                getAny(values, "serviceProvider"), portValue);
        if (spec == null) {
            return null;
        }
        int port = portValue > 0 ? portValue : spec.defaultPort();
        String sqlitePath = ShellPrototype.SQLITE.equals(spec.prototype()) ? getSqlitePath(values) : "";
        String hostAttr = getAny(values, "host", "server", "hostname", "serverHost", "address");
        String name = firstNonBlank(getAny(values, "name", "connectionName", "connName", "caption", "title"),
                hostAttr, sqlitePath);
        String database = firstNonBlank(getAny(values, "database", "databaseName", "initialDatabase",
                "serviceName", "schema"), null);
        String user = getAny(values, "user", "username", "uid");
        String password = ShellNavicatCrypto.decryptPassword(getAny(values, "password"));

        ShellConnect connect = new ShellConnect();
        connect.setId(UUIDUtil.uuidSimple());
        connect.setType(spec.prototype());
        connect.setUser(StringUtil.isBlank(user) ? null : user);
        connect.setPassword(password);
        connect.setName(name != null ? name : spec.prototype());

        if (ShellExternalTypeMapper.isFileType(spec.prototype())) {
            String path = firstNonBlank(sqlitePath, hostAttr,
                    getAny(values, "database", "databaseName", "databaseFile", "filename", "path"));
            if (path == null) {
                return null;
            }
            connect.setHost(path);
        } else if (ShellPrototype.MONGO.equals(spec.prototype())) {
            String mongoHost = hostAttr;
            int mongoPort = port;
            if (!data.members().isEmpty()) {
                mongoHost = data.members().get(0).host();
                mongoPort = data.members().get(0).port();
            } else {
                mongoHost = ShellExternalTypeMapper.hostOnly(firstNonBlank(mongoHost, "127.0.0.1"));
            }
            connect.setHost(ShellExternalTypeMapper.hostWithPort(mongoHost, mongoPort));
            connect.setMongoSpecifiedDatabase(database);
            if (StringUtil.isNotBlank(connect.getUser())) {
                connect.setMongoAuthDatabase(firstNonBlank(getAny(values, "authSource"), database, "admin"));
            }
        } else {
            connect.setHost(ShellExternalTypeMapper.hostWithPort(
                    StringUtil.isBlank(hostAttr) ? "127.0.0.1" : hostAttr, port));
            String sid = getAny(values, "sid");
            String oraServiceNameType = getAny(values, "oraServiceNameType", "serviceNameType");
            if (ShellPrototype.ORACLE.equals(spec.prototype()) && (StringUtil.isNotBlank(sid)
                    || "sid".equalsIgnoreCase(oraServiceNameType) && StringUtil.isNotBlank(database))) {
                String sidValue = StringUtil.isNotBlank(sid) ? sid : database;
                connect.setDatabase(sidValue.toLowerCase(Locale.ROOT).startsWith("sid:") ? sidValue : "sid:" + sidValue);
            } else {
                connect.setDatabase(database);
            }
        }

        boolean ssl = ShellExternalTypeMapper.truthyFlag(getAny(values, "ssl", "useSsl"));
        applySsl(connect, ssl, null, null, null);
        int keepAliveSecs = parsePort(getAny(values, "keepAliveInterval", "keepaliveInterval"), 0);
        if (keepAliveSecs > 0) {
            connect.setConnectTimeOut(keepAliveSecs);
        }

        applyNavicatSsh(connect, values);
        return connect;
    }

    private static void applyNavicatSsh(ShellConnect connect, Map<String, String> values) {
        String enabled = getAny(values, "ssh", "useSsh", "sshEnabled", "enableSsh", "useSshTunnel", "sshTunnelEnabled");
        if (!ShellExternalTypeMapper.truthyFlag(enabled)) {
            return;
        }
        String host = getAny(values, "sshHost", "sshTunnelHost", "tunnelHost");
        String user = getAny(values, "sshUserName", "sshUsername", "sshUser", "sshTunnelUserName", "tunnelUserName");
        String authValue = ShellExternalTypeMapper.normalizeKey(getAny(values,
                "sshAuthenMethod", "sshAuthMethod", "sshAuthenticationMethod", "sshAuthType"));
        String keyPath = getAny(values, "sshPrivateKey", "sshKeyFile", "sshKeyPath",
                "sshIdentityFile", "sshTunnelPrivateKey");
        boolean usesKey = authValue.contains("key") || (!authValue.contains("password") && StringUtil.isNotBlank(keyPath));
        String sshPassword = usesKey ? "" : ShellNavicatCrypto.decryptPassword(
                getAny(values, "sshPassword", "sshTunnelPassword"));
        String keyPassphrase = usesKey ? ShellNavicatCrypto.decryptPassword(
                getAny(values, "sshPassphrase", "sshKeyPassphrase", "sshPrivateKeyPassphrase")) : "";
        int port = parsePort(getAny(values, "sshPort", "sshTunnelPort", "tunnelPort"), 22);
        ShellJumpConfig jump = buildJumpFromValues(host, port, user, sshPassword, keyPath, keyPassphrase,
                usesKey ? "key" : "password", false, 10, null);
        if (jump != null) {
            connect.setJumpConfigs(List.of(jump));
        }
    }

    private static ShellExternalImportResult parseFinalShellFile(File file) throws ShellConfigImportException {
        if (file == null || !file.exists() || !ShellImportSource.FINALSHELL.accept(file)) {
            throw new ShellConfigImportException(ShellConfigImportException.Reason.INVALID_FORMAT);
        }
        if (file.isDirectory()) {
            return parseFinalShellDir(file);
        }
        if (file.length() == 0) {
            throw new ShellConfigImportException(ShellConfigImportException.Reason.INVALID_FORMAT);
        }
        String text = readFile(file, ShellImportSource.FINALSHELL);
        return parseFinalShell(text);
    }

    private static ShellExternalImportResult parseFinalShell(String text) throws ShellConfigImportException {
        if (text != null && text.startsWith("\uFEFF")) {
            text = text.substring(1);
        }
        Object root = parseJson(text);
        FinalShellCollector collector = new FinalShellCollector();
        collector.collect(root, null);
        if (collector.connects.isEmpty()) {
            throw new ShellConfigImportException(ShellConfigImportException.Reason.NO_SUPPORTED_CONNECT);
        }
        List<ShellGroup> groups = pruneNamedGroups(collector.connects, collector.namedGroups);
        return new ShellExternalImportResult(collector.connects, groups, collector.skipped);
    }

    private static final class FinalShellCollector {
        private final List<ShellConnect> connects = new ArrayList<>();
        private final Map<String, ShellGroup> namedGroups = new LinkedHashMap<>();
        private final Set<String> seenKeys = new HashSet<>();
        private int skipped;

        private void collect(Object node, String groupName) {
            if (node instanceof JSONArray array) {
                for (int i = 0; i < array.size(); i++) {
                    this.collect(array.get(i), groupName);
                }
                return;
            }
            if (!(node instanceof JSONObject object)) {
                return;
            }
            if (isFinalShellConnect(object)) {
                ShellConnect connect;
                try {
                    connect = fromFinalShell(object);
                } catch (Exception ex) {
                    connect = null;
                }
                if (connect == null) {
                    this.skipped++;
                    return;
                }
                if (this.seenKeys.add(identityKey(connect))) {
                    if (groupName != null) {
                        connect.setGroupId(namedGroupId(groupName, this.namedGroups));
                    }
                    this.connects.add(connect);
                }
                return;
            }
            String childGroup = trimToNull(object.getString("name"));
            if (childGroup != null) {
                childGroup = groupName == null ? childGroup : groupName + "/" + childGroup;
            } else {
                childGroup = groupName;
            }
            for (String key : object.keySet()) {
                Object value = object.get(key);
                if (value instanceof JSONObject || value instanceof JSONArray) {
                    this.collect(value, childGroup);
                }
            }
        }
    }

    private static boolean isFinalShellConnect(JSONObject object) {
        return object.containsKey("host") && (object.containsKey("conection_type")
                || object.containsKey("connection_type") || object.containsKey("user_name")
                || object.containsKey("parent_id"));
    }

    private static ShellConnect fromFinalShell(JSONObject item) {
        String rawHost = trimToNull(item.getString("host"));
        if (rawHost == null) {
            return null;
        }
        String rawType = firstNonBlank(item.getString("conection_type"), item.getString("connection_type"));
        String connectType;
        int defaultPort;
        if (rawType == null || "100".equals(rawType)) {
            connectType = "ssh";
            defaultPort = 22;
        } else if ("101".equals(rawType)) {
            connectType = "rdp";
            defaultPort = 3389;
        } else {
            return null;
        }
        int port = ShellExternalTypeMapper.intValue(item, "port", 0);
        if (port <= 0) {
            port = ShellExternalTypeMapper.portFromHost(rawHost, defaultPort);
        }
        String host = ShellExternalTypeMapper.hostOnly(rawHost);
        if (StringUtil.isBlank(host)) {
            return null;
        }
        ShellConnect connect = new ShellConnect();
        connect.setId(UUIDUtil.uuidSimple());
        connect.setType(connectType);
        connect.setHost(ShellExternalTypeMapper.hostWithPort(host, port));
        connect.setName(firstNonBlank(item.getString("name"), host));
        connect.setUser(trimToNull(item.getString("user_name")));
        connect.setPassword(ShellFinalShellCrypto.decryptPassword(item.getString("password")));
        String remark = trimToNull(item.getString("description"));
        if (remark != null) {
            connect.setRemark(remark);
        }
        if ("ssh".equals(connectType)) {
            String charset = trimToNull(item.getString("terminal_encoding"));
            if (charset != null) {
                connect.setCharset(charset);
            }
        }
        return connect;
    }

    private static ShellExternalImportResult parseFinalShellDir(File dir) throws ShellConfigImportException {
        File connDir = dir;
        File nested = new File(dir, "conn");
        if (nested.isDirectory()) {
            connDir = nested;
        }
        Map<String, String> folderNames = new HashMap<>();
        Map<String, String> folderParents = new HashMap<>();
        List<File> jsonFiles = new ArrayList<>();
        collectFinalShellFiles(connDir, folderNames, folderParents, jsonFiles);
        jsonFiles.sort((a, b) -> a.getAbsolutePath().compareToIgnoreCase(b.getAbsolutePath()));

        List<ShellConnect> connects = new ArrayList<>();
        Map<String, ShellGroup> namedGroups = new LinkedHashMap<>();
        Set<String> seenKeys = new HashSet<>();
        int skipped = 0;
        for (File jsonFile : jsonFiles) {
            Object root;
            try {
                String text = FileUtil.readUtf8String(jsonFile);
                if (text != null && text.startsWith("\uFEFF")) {
                    text = text.substring(1);
                }
                root = JSON.parse(text);
            } catch (Exception ex) {
                skipped++;
                continue;
            }
            if (!(root instanceof JSONObject item) || !isFinalShellConnect(item)) {
                continue;
            }
            ShellConnect connect;
            try {
                connect = fromFinalShell(item);
            } catch (Exception ex) {
                connect = null;
            }
            if (connect == null) {
                skipped++;
                continue;
            }
            if (!seenKeys.add(identityKey(connect))) {
                continue;
            }
            String parentId = trimToNull(item.getString("parent_id"));
            String groupName = finalShellFolderPath(parentId, folderNames, folderParents);
            if (groupName != null) {
                connect.setGroupId(namedGroupId(groupName, namedGroups));
            }
            connects.add(connect);
        }
        if (connects.isEmpty()) {
            throw new ShellConfigImportException(ShellConfigImportException.Reason.NO_SUPPORTED_CONNECT);
        }
        List<ShellGroup> groups = pruneNamedGroups(connects, namedGroups);
        return new ShellExternalImportResult(connects, groups, skipped);
    }

    private static void collectFinalShellFiles(File dir, Map<String, String> folderNames,
                                               Map<String, String> folderParents, List<File> jsonFiles) {
        File[] files = dir.listFiles();
        if (files == null) {
            return;
        }
        for (File file : files) {
            if (file.isDirectory()) {
                String dirName = file.getName().toLowerCase(Locale.ROOT);
                if ("backup".equals(dirName) || "deleted".equals(dirName)) {
                    continue;
                }
                collectFinalShellFiles(file, folderNames, folderParents, jsonFiles);
                continue;
            }
            String name = file.getName();
            if (!name.toLowerCase(Locale.ROOT).endsWith(".json")) {
                continue;
            }
            if ("folder.json".equalsIgnoreCase(name)) {
                readFinalShellFolder(file, folderNames, folderParents);
            } else {
                jsonFiles.add(file);
            }
        }
    }

    private static void readFinalShellFolder(File file, Map<String, String> folderNames,
                                             Map<String, String> folderParents) {
        try {
            String text = FileUtil.readUtf8String(file);
            if (text != null && text.startsWith("\uFEFF")) {
                text = text.substring(1);
            }
            JSONObject object = JSON.parseObject(text);
            if (object == null) {
                return;
            }
            String folderName = firstNonBlank(object.getString("name"), object.getString("folder_name"),
                    object.getString("folderName"), object.getString("title"));
            if (StringUtil.isBlank(folderName)) {
                return;
            }
            File parent = file.getParentFile();
            String dirName = parent == null ? null : parent.getName();
            String folderId = firstNonBlank(object.getString("id"), object.getString("folder_id"),
                    object.getString("folderId"), dirName);
            String parentId = firstNonBlank(object.getString("parent_id"), object.getString("parentId"),
                    object.getString("pid"), "root");
            if (folderId != null) {
                folderNames.put(folderId, folderName);
                folderParents.put(folderId, parentId);
            }
            if (dirName != null && !folderNames.containsKey(dirName)) {
                folderNames.put(dirName, folderName);
                folderParents.putIfAbsent(dirName, parentId);
            }
        } catch (Exception ignored) {
            // 无法识别的文件夹配置直接跳过
        }
    }

    private static String finalShellFolderPath(String folderId, Map<String, String> folderNames,
                                               Map<String, String> folderParents) {
        if (StringUtil.isBlank(folderId) || "root".equalsIgnoreCase(folderId)) {
            return null;
        }
        List<String> names = new ArrayList<>();
        Set<String> visited = new HashSet<>();
        String current = folderId;
        while (StringUtil.isNotBlank(current) && !"root".equalsIgnoreCase(current) && visited.add(current)) {
            String name = folderNames.get(current);
            if (StringUtil.isBlank(name)) {
                break;
            }
            names.add(0, name);
            current = folderParents.get(current);
        }
        if (names.isEmpty()) {
            return null;
        }
        return String.join("/", names);
    }

    private static ShellExternalImportResult parseMobaXtermFile(File file, String passphrase)
            throws ShellConfigImportException {
        if (file == null || !file.exists() || !file.isFile() || file.length() == 0
                || !ShellImportSource.MOBAXTERM.accept(file)) {
            throw new ShellConfigImportException(ShellConfigImportException.Reason.INVALID_FORMAT);
        }
        byte[] bytes = FileUtil.readBytes(file);
        String text = decodeMobaText(bytes);
        if (StringUtil.isBlank(text)) {
            throw new ShellConfigImportException(ShellConfigImportException.Reason.INVALID_FORMAT);
        }
        return parseMobaXterm(text, passphrase);
    }

    private static String decodeMobaText(byte[] bytes) {
        if (bytes == null || bytes.length == 0) {
            return "";
        }
        int offset = 0;
        if (bytes.length >= 3 && (bytes[0] & 0xFF) == 0xEF
                && (bytes[1] & 0xFF) == 0xBB && (bytes[2] & 0xFF) == 0xBF) {
            offset = 3;
        }
        String utf8 = decodeStrict(bytes, offset, StandardCharsets.UTF_8);
        if (utf8 != null) {
            return utf8;
        }
        String gbk = decodeStrict(bytes, offset, Charset.forName("GBK"));
        if (gbk != null) {
            return gbk;
        }
        return new String(bytes, offset, bytes.length - offset, Charset.forName("windows-1252"));
    }

    private static String decodeStrict(byte[] bytes, int offset, Charset charset) {
        try {
            return charset.newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                    .decode(ByteBuffer.wrap(bytes, offset, bytes.length - offset)).toString();
        } catch (CharacterCodingException ex) {
            return null;
        }
    }

    private static final class IniSection {
        private final String name;
        private final Map<String, String> values = new LinkedHashMap<>();

        private IniSection(String name) {
            this.name = name;
        }

        private String getIgnoreCase(String key) {
            for (Map.Entry<String, String> entry : this.values.entrySet()) {
                if (entry.getKey().equalsIgnoreCase(key)) {
                    return entry.getValue();
                }
            }
            return null;
        }

        private String firstValue() {
            for (String value : this.values.values()) {
                if (StringUtil.isNotBlank(value)) {
                    return value.trim();
                }
            }
            return null;
        }
    }

    private static final class MobaIni {
        private final List<IniSection> sections = new ArrayList<>();

        private IniSection section(String name) {
            for (IniSection section : this.sections) {
                if (section.name.equalsIgnoreCase(name)) {
                    return section;
                }
            }
            return null;
        }
    }

    private static MobaIni parseIni(String text) {
        MobaIni ini = new MobaIni();
        IniSection current = new IniSection("");
        ini.sections.add(current);
        String normalized = text.startsWith("\uFEFF") ? text.substring(1) : text;
        String[] lines = normalized.split("\\r?\\n");
        for (String rawLine : lines) {
            String line = rawLine.trim();
            if (line.isEmpty() || line.startsWith(";")) {
                continue;
            }
            if (line.startsWith("#")) {
                // 单会话 .moba 文件可能只有裸会话串（#图标#类型%主机%端口%...）
                if (line.matches("^#\\d+#.*")) {
                    current.values.put("", line);
                }
                continue;
            }
            if (line.startsWith("[") && line.endsWith("]") && line.length() > 2) {
                current = new IniSection(line.substring(1, line.length() - 1).trim());
                ini.sections.add(current);
                continue;
            }
            int eq = line.indexOf('=');
            if (eq <= 0) {
                continue;
            }
            String key = line.substring(0, eq).trim();
            String value = line.substring(eq + 1).trim();
            current.values.put(key, value);
        }
        return ini;
    }

    private static String iniValue(MobaIni ini, String sectionName, String key) {
        IniSection section = ini.section(sectionName);
        if (section == null) {
            return null;
        }
        String value = section.getIgnoreCase(key);
        return value == null ? null : value.trim();
    }

    private static ShellExternalImportResult parseMobaXterm(String text, String passphrase)
            throws ShellConfigImportException {
        MobaIni ini = parseIni(text);
        boolean useRegistry = ShellMobaXtermCrypto.isWindows()
                && "1".equals(trimToNull(iniValue(ini, "Misc", "PasswordsInRegistry")));
        Map<String, String> iniPasswords = new LinkedHashMap<>();
        IniSection passwordsSection = ini.section("Passwords");
        if (passwordsSection != null) {
            for (Map.Entry<String, String> entry : passwordsSection.values.entrySet()) {
                if (StringUtil.isNotBlank(entry.getKey()) && StringUtil.isNotBlank(entry.getValue())) {
                    iniPasswords.put(entry.getKey().trim(), entry.getValue().trim());
                }
            }
        }
        Map<String, String> registryPasswords = useRegistry ? readMobaRegistryValues("P") : new LinkedHashMap<>();
        IniSection sesspassSection = ini.section("Sesspass");
        String sesspassBlob = sesspassSection == null ? null : sesspassSection.firstValue();
        String registryMasterBlob = useRegistry ? readMobaRegistryString("M") : null;
        String registrySessionP = useRegistry ? readMobaRegistryValue("SessionP") : null;
        boolean masterMode = StringUtil.isNotBlank(sesspassBlob) || StringUtil.isNotBlank(registryMasterBlob);
        Map<String, String> plainPasswords = new LinkedHashMap<>();
        if (masterMode) {
            if (!iniPasswords.isEmpty() || !registryPasswords.isEmpty()) {
                String inputPassphrase = passphrase == null ? "" : passphrase;
                boolean fromPassphrase = StringUtil.isNotBlank(inputPassphrase);
                byte[] masterKey;
                if (fromPassphrase) {
                    masterKey = ShellMobaXtermCrypto.masterKeyFromPassword(inputPassphrase);
                } else {
                    masterKey = dpapiMasterKey(ini, sesspassBlob, registryMasterBlob, registrySessionP);
                }
                if (masterKey == null) {
                    throw new ShellConfigImportException(ShellConfigImportException.Reason.PASSPHRASE_REQUIRED);
                }
                boolean failed = false;
                for (Map.Entry<String, String> entry : iniPasswords.entrySet()) {
                    String plain = ShellMobaXtermCrypto.decryptAes(masterKey, entry.getValue());
                    if (plain == null) {
                        failed = true;
                        break;
                    }
                    plainPasswords.put(entry.getKey().toLowerCase(Locale.ROOT), plain);
                }
                if (!failed) {
                    for (Map.Entry<String, String> entry : registryPasswords.entrySet()) {
                        String plain = ShellMobaXtermCrypto.decryptAes(masterKey, entry.getValue());
                        if (plain == null) {
                            failed = true;
                            break;
                        }
                        plainPasswords.put(entry.getKey().toLowerCase(Locale.ROOT), plain);
                    }
                }
                if (failed) {
                    if (fromPassphrase) {
                        throw new ShellConfigImportException(ShellConfigImportException.Reason.WRONG_PASSPHRASE);
                    }
                    throw new ShellConfigImportException(ShellConfigImportException.Reason.PASSPHRASE_REQUIRED);
                }
            }
        } else {
            // 无主密码：旧版可逆混淆算法
            String sessionP = iniValue(ini, "Misc", "SessionP");
            byte[] iniKey = ShellMobaXtermCrypto.obfuscationKey(ShellMobaXtermCrypto.systemUserName(),
                    ShellMobaXtermCrypto.systemHostName(), sessionP, null, null);
            for (Map.Entry<String, String> entry : iniPasswords.entrySet()) {
                String plain = ShellMobaXtermCrypto.decryptObfuscated(entry.getValue(), iniKey);
                if (plain != null) {
                    plainPasswords.put(entry.getKey().toLowerCase(Locale.ROOT), plain);
                }
            }
            for (Map.Entry<String, String> entry : registryPasswords.entrySet()) {
                String[] userHost = parseMobaPasswordName(entry.getKey());
                byte[] key = ShellMobaXtermCrypto.obfuscationKey(ShellMobaXtermCrypto.systemUserName(),
                        ShellMobaXtermCrypto.systemHostName(), null, userHost[0], userHost[1]);
                String plain = ShellMobaXtermCrypto.decryptObfuscated(entry.getValue(), key);
                if (plain != null) {
                    plainPasswords.put(entry.getKey().toLowerCase(Locale.ROOT), plain);
                }
            }
        }

        List<ShellConnect> connects = new ArrayList<>();
        Map<String, ShellGroup> namedGroups = new LinkedHashMap<>();
        Set<String> seenKeys = new HashSet<>();
        int skipped = 0;
        for (IniSection section : ini.sections) {
            if (!isMobaBookmarkSection(section.name)) {
                continue;
            }
            String subRep = trimToNull(section.getIgnoreCase("SubRep"));
            String groupPath = subRep == null ? null
                    : subRep.replace('\\', '/').replaceAll("^/+|/+$", "");
            if (StringUtil.isBlank(groupPath)) {
                groupPath = null;
            }
            for (Map.Entry<String, String> entry : section.values.entrySet()) {
                String sessionName = entry.getKey();
                String rawValue = entry.getValue();
                if (!isMobaSessionKey(sessionName) || rawValue == null || !rawValue.startsWith("#")) {
                    continue;
                }
                ShellConnect connect;
                try {
                    connect = fromMobaXtermSession(sessionName.trim(), rawValue.trim(), plainPasswords);
                } catch (Exception ex) {
                    connect = null;
                }
                if (connect == null) {
                    skipped++;
                    continue;
                }
                if (!seenKeys.add(identityKey(connect))) {
                    continue;
                }
                if (groupPath != null) {
                    connect.setGroupId(namedGroupId(groupPath, namedGroups));
                }
                connects.add(connect);
            }
        }
        if (connects.isEmpty()) {
            throw new ShellConfigImportException(ShellConfigImportException.Reason.NO_SUPPORTED_CONNECT);
        }
        List<ShellGroup> groups = pruneNamedGroups(connects, namedGroups);
        return new ShellExternalImportResult(connects, groups, skipped);
    }

    private static boolean isMobaBookmarkSection(String name) {
        if (StringUtil.isBlank(name)) {
            return true;
        }
        return "Bookmarks".equalsIgnoreCase(name)
                || name.toLowerCase(Locale.ROOT).matches("bookmarks_\\d+");
    }

    private static boolean isMobaSessionKey(String key) {
        return !"SubRep".equalsIgnoreCase(key) && !"ImgNum".equalsIgnoreCase(key);
    }

    private static ShellConnect fromMobaXtermSession(String name, String value,
                                                     Map<String, String> plainPasswords) {
        String[] parts = value.split("#", -1);
        if (parts.length < 3) {
            return null;
        }
        String[] params = parts[2].split("%", -1);
        if (params.length < 4) {
            return null;
        }
        String sessionType = params[0].trim();
        String connectType;
        int defaultPort;
        if ("0".equals(sessionType)) {
            connectType = "ssh";
            defaultPort = 22;
        } else if ("1".equals(sessionType)) {
            connectType = "telnet";
            defaultPort = 23;
        } else if ("4".equals(sessionType)) {
            connectType = "rdp";
            defaultPort = 3389;
        } else {
            return null;
        }
        String host = ShellExternalTypeMapper.hostOnly(trimToNull(params[1]));
        if (StringUtil.isBlank(host)) {
            return null;
        }
        int port = parsePort(params[2], defaultPort);
        String user = trimToNull(params[3]);
        if (user != null && ("<default>".equalsIgnoreCase(user) || "<none>".equalsIgnoreCase(user))) {
            user = null;
        }
        ShellConnect connect = new ShellConnect();
        connect.setId(UUIDUtil.uuidSimple());
        connect.setType(connectType);
        connect.setHost(ShellExternalTypeMapper.hostWithPort(host, port));
        connect.setName(StringUtil.isBlank(name) ? host : name);
        connect.setUser(user);
        connect.setPassword(findMobaPassword(plainPasswords, connectType, port, user, host));
        return connect;
    }

    private static String findMobaPassword(Map<String, String> plainPasswords, String connectType,
                                           int port, String user, String host) {
        if (plainPasswords == null || plainPasswords.isEmpty()) {
            return "";
        }
        String hostLower = host.toLowerCase(Locale.ROOT);
        String userPart = user == null ? "" : user.toLowerCase(Locale.ROOT);
        String userHost = userPart + "@" + hostLower;
        String type = connectType.toLowerCase(Locale.ROOT);
        List<String> candidates = new ArrayList<>();
        candidates.add(type + port + ":" + userHost);
        candidates.add(type + ":" + userHost);
        if (user != null) {
            candidates.add(userHost);
        }
        for (String candidate : candidates) {
            String password = plainPasswords.get(candidate);
            if (password != null) {
                return password;
            }
        }
        if (user == null) {
            for (Map.Entry<String, String> entry : plainPasswords.entrySet()) {
                String key = entry.getKey();
                if (key.endsWith("@" + hostLower)) {
                    String prefix = key.substring(0, key.length() - hostLower.length() - 1);
                    if (!prefix.contains(":") || prefix.startsWith(type)) {
                        return entry.getValue();
                    }
                }
            }
        }
        return "";
    }

    private static String[] parseMobaPasswordName(String name) {
        String rest = name == null ? "" : name;
        int at = rest.lastIndexOf('@');
        if (at < 0) {
            return new String[]{"", rest};
        }
        String user = rest.substring(0, at);
        int colon = user.indexOf(':');
        if (colon >= 0) {
            user = user.substring(colon + 1);
        }
        return new String[]{user, rest.substring(at + 1)};
    }

    private static byte[] dpapiMasterKey(MobaIni ini, String sesspassBlob, String registryMasterBlob,
                                         String registrySessionP) {
        if (StringUtil.isNotBlank(sesspassBlob)) {
            String sessionP = firstNonBlank(iniValue(ini, "Misc", "SessionP"), registrySessionP);
            byte[] key = ShellMobaXtermCrypto.masterKeyFromDpapi(sesspassBlob, sessionP);
            if (key != null) {
                return key;
            }
        }
        if (StringUtil.isNotBlank(registryMasterBlob)) {
            return ShellMobaXtermCrypto.masterKeyFromDpapi(registryMasterBlob, registrySessionP);
        }
        return null;
    }

    private static Map<String, String> readMobaRegistryValues(String subKey) {
        Map<String, String> result = new LinkedHashMap<>();
        if (!ShellMobaXtermCrypto.isWindows()) {
            return result;
        }
        try {
            TreeMap<String, Object> values = Advapi32Util.registryGetValues(WinReg.HKEY_CURRENT_USER,
                    "Software\\Mobatek\\MobaXterm\\" + subKey);
            for (Map.Entry<String, Object> entry : values.entrySet()) {
                if (entry.getValue() instanceof String text && StringUtil.isNotBlank(text)) {
                    result.put(entry.getKey(), text.trim());
                }
            }
        } catch (Throwable ignored) {
            // 注册表项不存在或不可读时忽略
        }
        return result;
    }

    private static String readMobaRegistryString(String subKey) {
        for (String value : readMobaRegistryValues(subKey).values()) {
            if (StringUtil.isNotBlank(value)) {
                return value;
            }
        }
        return null;
    }

    private static String readMobaRegistryValue(String name) {
        if (!ShellMobaXtermCrypto.isWindows()) {
            return null;
        }
        try {
            return Advapi32Util.registryGetStringValue(WinReg.HKEY_CURRENT_USER,
                    "Software\\Mobatek\\MobaXterm", name);
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static ShellExternalImportResult parseDbeaverFile(File file) throws ShellConfigImportException {
        if (file == null || !file.exists() || !file.isFile() || file.length() == 0
                || !ShellImportSource.DBEAVER.accept(file)) {
            throw new ShellConfigImportException(ShellConfigImportException.Reason.INVALID_FORMAT);
        }
        String text = readFile(file, ShellImportSource.DBEAVER);
        JSONObject credentials = readDbeaverCredentials(file);
        ShellExternalImportResult result = parseDbeaver(text, credentials);
        if (result.getConnects().isEmpty()) {
            throw new ShellConfigImportException(ShellConfigImportException.Reason.NO_SUPPORTED_CONNECT);
        }
        return result;
    }

    private static JSONObject readDbeaverCredentials(File dataSourcesFile) {
        File parent = dataSourcesFile.getParentFile();
        if (parent == null) {
            return null;
        }
        File credentialsFile = new File(parent, "credentials-config.json");
        if (!credentialsFile.isFile() || credentialsFile.length() <= 16) {
            return null;
        }
        try {
            return ShellDbeaverCrypto.decryptCredentials(FileUtil.readBytes(credentialsFile));
        } catch (Exception ex) {
            return null;
        }
    }

    private static ShellExternalImportResult parseDbeaver(String text, JSONObject credentials)
            throws ShellConfigImportException {
        if (text != null && text.startsWith("\uFEFF")) {
            text = text.substring(1);
        }
        String trimmed = text == null ? "" : text.trim();
        if (trimmed.isEmpty()) {
            throw new ShellConfigImportException(ShellConfigImportException.Reason.INVALID_FORMAT);
        }
        if (trimmed.startsWith("<")) {
            return parseDbeaverLegacyXml(trimmed);
        }
        Object parsed = parseJson(trimmed);
        if (!(parsed instanceof JSONObject root)) {
            throw new ShellConfigImportException(ShellConfigImportException.Reason.INVALID_FORMAT);
        }
        JSONObject connections = root.getJSONObject("connections");
        if (connections == null) {
            connections = extractDbeaverConnections(root);
        }
        if (connections == null) {
            throw new ShellConfigImportException(ShellConfigImportException.Reason.INVALID_FORMAT);
        }
        JSONObject folders = root.getJSONObject("folders");
        List<ShellConnect> connects = new ArrayList<>();
        Map<String, ShellGroup> namedGroups = new LinkedHashMap<>();
        int skipped = 0;
        for (String connectionId : connections.keySet()) {
            JSONObject item = connections.getJSONObject(connectionId);
            if (item == null) {
                skipped++;
                continue;
            }
            ShellConnect connect;
            try {
                connect = fromDbeaver(connectionId, item, credentials);
            } catch (Exception ex) {
                connect = null;
            }
            if (connect == null) {
                skipped++;
                continue;
            }
            String folderName = dbeaverFolderName(folders, item.getString("folder"));
            if (folderName != null) {
                connect.setGroupId(namedGroupId(folderName, namedGroups));
            }
            connects.add(connect);
        }
        List<ShellGroup> groups = pruneNamedGroups(connects, namedGroups);
        return new ShellExternalImportResult(connects, groups, skipped);
    }

    private static JSONObject extractDbeaverConnections(JSONObject root) {
        JSONObject result = new JSONObject();
        for (String key : root.keySet()) {
            JSONObject entry = root.getJSONObject(key);
            if (entry != null && (entry.containsKey("provider") || entry.containsKey("configuration"))) {
                result.put(key, entry);
            }
        }
        return result.isEmpty() ? null : result;
    }

    private static ShellConnect fromDbeaver(String connectionId, JSONObject item, JSONObject credentials) {
        JSONObject config = item.getJSONObject("configuration");
        if (config == null) {
            config = new JSONObject();
        }
        String provider = firstNonBlank(item.getString("provider"), config.getString("provider"));
        String driver = firstNonBlank(item.getString("driver"), config.getString("driver"));
        String url = firstNonBlank(config.getString("url"), item.getString("url"));
        String dbms = firstNonBlank(item.getString("dbms"), config.getString("dbms"));
        ShellExternalTypeMapper.TypeSpec spec = ShellExternalTypeMapper.resolveJdbcSourceType(
                provider, driver, url, dbms);
        if (spec == null) {
            return null;
        }
        ShellExternalTypeMapper.JdbcEndpoint endpoint = ShellExternalTypeMapper.parseJdbcUrl(url);
        boolean usableEndpoint = endpoint != null && (url == null || !url.contains("${"));
        JSONObject authProps = config.getJSONObject("auth-properties");
        JSONObject providerProps = config.getJSONObject("provider-properties");
        JSONObject credential = dbeaverCredential(credentials, connectionId);
        String user = firstNonBlank(
                credential == null ? null : credential.getString("user"),
                credential == null ? null : credential.getString("username"),
                config.getString("user"),
                authProps == null ? null : authProps.getString("userName"),
                authProps == null ? null : authProps.getString("user"),
                item.getString("user"),
                usableEndpoint ? endpoint.user() : null);
        String password = firstNonBlank(
                credential == null ? null : credential.getString("password"),
                config.getString("password"),
                authProps == null ? null : authProps.getString("userPassword"),
                authProps == null ? null : authProps.getString("password"),
                item.getString("password"),
                usableEndpoint ? endpoint.password() : null);
        String host = firstNonBlank(usableEndpoint ? endpoint.host() : null,
                config.getString("host"), item.getString("host"));
        int port = usableEndpoint && endpoint.port() > 0 ? endpoint.port()
                : ShellExternalTypeMapper.intValue(config, "port",
                ShellExternalTypeMapper.intValue(item, "port", 0));
        String database = firstNonBlank(usableEndpoint ? endpoint.database() : null,
                config.getString("database"), item.getString("database"));
        boolean ssl = Boolean.TRUE.equals(config.getBoolean("ssl"))
                || Boolean.TRUE.equals(item.getBoolean("ssl"))
                || (usableEndpoint && endpoint.ssl())
                || providerProps != null
                && ShellExternalTypeMapper.truthyFlag(providerProps.getString("@dbeaver-ssl-enabled@"))
                || providerProps != null && ShellExternalTypeMapper.truthyFlag(providerProps.getString("ssl"));
        boolean readOnly = Boolean.TRUE.equals(item.getBoolean("read-only"))
                || Boolean.TRUE.equals(config.getBoolean("read-only"));
        String name = firstNonBlank(item.getString("name"), config.getString("name"));
        String note = firstNonBlank(item.getString("description"), config.getString("description"));
        String urlParams = usableEndpoint ? endpoint.urlParams() : null;
        return buildJdbcConnect(spec, name, note, host, port, database, user, password, readOnly, ssl, urlParams);
    }

    private static JSONObject dbeaverCredential(JSONObject credentials, String connectionId) {
        if (credentials == null || StringUtil.isBlank(connectionId)) {
            return null;
        }
        JSONObject entry = credentials.getJSONObject(connectionId);
        if (entry == null) {
            return null;
        }
        JSONObject connection = entry.getJSONObject("#connection");
        if (connection == null) {
            connection = entry.getJSONObject("connection");
        }
        return connection == null ? entry : connection;
    }

    private static String dbeaverFolderName(JSONObject folders, String folderId) {
        if (StringUtil.isBlank(folderId)) {
            return null;
        }
        if (folders == null) {
            return trimToNull(folderId);
        }
        Object folder = folders.get(folderId);
        if (folder instanceof JSONObject object) {
            return firstNonBlank(object.getString("name"), folderId);
        }
        if (folder instanceof String text) {
            return firstNonBlank(text, folderId);
        }
        return trimToNull(folderId);
    }

    private static ShellExternalImportResult parseDbeaverLegacyXml(String xml) throws ShellConfigImportException {
        XmlNode root = parseXml(xml);
        List<XmlNode> nodes = new ArrayList<>();
        collectXmlNodes(root, "connection", nodes);
        List<ShellConnect> connects = new ArrayList<>();
        int skipped = 0;
        for (XmlNode node : nodes) {
            ShellConnect connect;
            try {
                connect = fromDbeaverLegacy(node);
            } catch (Exception ex) {
                connect = null;
            }
            if (connect == null) {
                skipped++;
            } else {
                connects.add(connect);
            }
        }
        return new ShellExternalImportResult(connects, List.of(), skipped);
    }

    private static ShellConnect fromDbeaverLegacy(XmlNode node) {
        Map<String, String> attrs = node.attrs;
        String name = trimToNull(getAny(attrs, "name", "label"));
        String url = firstNonBlank(getAny(attrs, "url", "jdbcUrl"));
        String provider = trimToNull(getAny(attrs, "provider", "driver"));
        ShellExternalTypeMapper.TypeSpec spec = ShellExternalTypeMapper.resolveJdbcSourceType(
                provider, provider, url, null);
        if (spec == null) {
            spec = ShellExternalTypeMapper.resolveJdbcSourceType(getAny(attrs, "type"), null, url, null);
        }
        if (spec == null) {
            return null;
        }
        ShellExternalTypeMapper.JdbcEndpoint endpoint = ShellExternalTypeMapper.parseJdbcUrl(url);
        boolean usableEndpoint = endpoint != null && (url == null || !url.contains("${"));
        String host = firstNonBlank(usableEndpoint ? endpoint.host() : null,
                getAny(attrs, "host", "server"));
        int port = usableEndpoint && endpoint.port() > 0 ? endpoint.port()
                : parsePort(getAny(attrs, "port"), 0);
        String database = firstNonBlank(usableEndpoint ? endpoint.database() : null,
                getAny(attrs, "database", "db"));
        String user = firstNonBlank(usableEndpoint ? endpoint.user() : null,
                getAny(attrs, "user", "username"));
        String password = firstNonBlank(usableEndpoint ? endpoint.password() : null,
                attrs.get("password"));
        String note = trimToNull(getAny(attrs, "description", "note"));
        boolean readOnly = ShellExternalTypeMapper.truthyFlag(getAny(attrs, "readOnly", "readonly"));
        boolean ssl = usableEndpoint && endpoint.ssl();
        return buildJdbcConnect(spec, name, note, host, port, database, user, password, readOnly, ssl,
                usableEndpoint ? endpoint.urlParams() : null);
    }

    private static ShellExternalImportResult parseDataGrip(String xml) throws ShellConfigImportException {
        if (xml != null && xml.startsWith("\uFEFF")) {
            xml = xml.substring(1);
        }
        String text = xml == null ? "" : xml.trim();
        if (text.isEmpty()) {
            throw new ShellConfigImportException(ShellConfigImportException.Reason.INVALID_FORMAT);
        }
        if (!text.startsWith("<")) {
            text = text.replaceAll("#DataSourceSettings#[^\\r\\n]*", "")
                    .replaceAll("#LocalDataSource:[^\\r\\n]*", "")
                    .replace("#BEGIN#", "")
                    .replace("#END#", "")
                    .trim();
            int begin = text.indexOf('<');
            if (begin < 0) {
                throw new ShellConfigImportException(ShellConfigImportException.Reason.INVALID_FORMAT);
            }
            text = text.substring(begin);
        }
        if (text.startsWith("<data-source")) {
            text = "<root>" + text + "</root>";
        }
        XmlNode root = parseXml(text);
        List<XmlNode> nodes = new ArrayList<>();
        collectXmlNodes(root, "datasource", nodes);
        List<ShellConnect> connects = new ArrayList<>();
        int skipped = 0;
        for (XmlNode node : nodes) {
            ShellConnect connect;
            try {
                connect = fromDataGrip(node);
            } catch (Exception ex) {
                connect = null;
            }
            if (connect == null) {
                skipped++;
            } else {
                connects.add(connect);
            }
        }
        return new ShellExternalImportResult(connects, List.of(), skipped);
    }

    private static ShellConnect fromDataGrip(XmlNode node) {
        String driverRef = xmlChildText(node, "driver-ref");
        String jdbcDriver = xmlChildText(node, "jdbc-driver");
        String jdbcUrl = firstNonBlank(xmlChildText(node, "jdbc-url"),
                xmlChildText(node, "database-url"), xmlChildText(node, "url"));
        String dbms = dataGripDbms(node);
        ShellExternalTypeMapper.TypeSpec spec = ShellExternalTypeMapper.resolveJdbcSourceType(
                driverRef, jdbcDriver, jdbcUrl, dbms);
        if (spec == null) {
            return null;
        }
        String name = trimToNull(node.attrs.get("name"));
        String host = xmlChildText(node, "host");
        int port = parsePort(xmlChildText(node, "port"), 0);
        String database = xmlChildText(node, "database");
        String user = firstNonBlank(xmlChildText(node, "user-name"),
                dataGripProperty(node, "user", "username"));
        String password = firstNonBlank(xmlChildText(node, "password"),
                dataGripProperty(node, "password"));
        String note = firstNonBlank(xmlChildText(node, "remarks"), xmlChildText(node, "comment"));
        ShellExternalTypeMapper.JdbcEndpoint endpoint = ShellExternalTypeMapper.parseJdbcUrl(jdbcUrl);
        boolean usableEndpoint = endpoint != null && (jdbcUrl == null || !jdbcUrl.contains("${"));
        if (usableEndpoint) {
            host = firstNonBlank(endpoint.host(), host);
            if (endpoint.port() > 0) {
                port = endpoint.port();
            }
            database = firstNonBlank(endpoint.database(), database);
            user = firstNonBlank(user, endpoint.user());
            password = firstNonBlank(password, endpoint.password());
        }
        if (StringUtil.isBlank(host) && StringUtil.isBlank(database)) {
            return null;
        }
        boolean ssl = (usableEndpoint && endpoint.ssl()) || dataGripSsl(node);
        return buildJdbcConnect(spec, name, note, host, port, database, user, password, false, ssl,
                usableEndpoint ? endpoint.urlParams() : null);
    }

    private static ShellConnect buildJdbcConnect(ShellExternalTypeMapper.TypeSpec spec, String name, String note,
                                                 String host, int port, String database, String user,
                                                 String password, boolean readOnly, boolean ssl,
                                                 String urlParams) {
        JSONObject item = new JSONObject();
        item.put("db_type", spec.prototype());
        if (name != null) {
            item.put("name", name);
        }
        if (host != null) {
            item.put("host", host);
        }
        if (port > 0) {
            item.put("port", port);
        }
        if (database != null) {
            item.put("database", database);
        }
        if (user != null) {
            item.put("username", user);
        }
        if (password != null) {
            item.put("password", password);
        }
        if (note != null) {
            item.put("note", note);
        }
        if (urlParams != null) {
            item.put("url_params", urlParams);
        }
        item.put("ssl", ssl);
        item.put("read_only", readOnly);
        return fromDbx(item, Map.of());
    }

    private static void collectXmlNodes(XmlNode node, String normalizedTag, List<XmlNode> result) {
        if (node == null) {
            return;
        }
        if (normalizedTag.equals(ShellExternalTypeMapper.normalizeKey(node.tag))) {
            result.add(node);
        }
        for (XmlNode child : node.children) {
            collectXmlNodes(child, normalizedTag, result);
        }
    }

    private static String xmlChildText(XmlNode node, String... tags) {
        for (String tag : tags) {
            String normalized = ShellExternalTypeMapper.normalizeKey(tag);
            for (XmlNode child : node.children) {
                if (normalized.equals(ShellExternalTypeMapper.normalizeKey(child.tag))) {
                    String value = trimToNull(child.text.toString());
                    if (value != null) {
                        return value;
                    }
                }
            }
        }
        return null;
    }

    private static String dataGripDbms(XmlNode node) {
        if ("databaseinfo".equals(ShellExternalTypeMapper.normalizeKey(node.tag))) {
            String dbms = firstNonBlank(node.attrs.get("dbms"), xmlChildText(node, "dbms"));
            if (dbms != null) {
                return dbms;
            }
        }
        for (XmlNode child : node.children) {
            String found = dataGripDbms(child);
            if (found != null) {
                return found;
            }
        }
        return null;
    }

    private static String dataGripProperty(XmlNode node, String... names) {
        for (String name : names) {
            String value = findDataGripProperty(node, ShellExternalTypeMapper.normalizeKey(name));
            if (value != null) {
                return value;
            }
        }
        return null;
    }

    private static String findDataGripProperty(XmlNode node, String normalizedName) {
        for (XmlNode child : node.children) {
            if ("driverproperties".equals(ShellExternalTypeMapper.normalizeKey(child.tag))) {
                for (XmlNode property : child.children) {
                    String propName = firstNonBlank(property.attrs.get("name"), property.attrs.get("key"));
                    if (propName != null
                            && normalizedName.equals(ShellExternalTypeMapper.normalizeKey(propName))) {
                        String value = firstNonBlank(property.attrs.get("value"), property.text.toString());
                        if (value != null) {
                            return value;
                        }
                    }
                }
            }
            String nested = findDataGripProperty(child, normalizedName);
            if (nested != null) {
                return nested;
            }
        }
        return null;
    }

    private static boolean dataGripSsl(XmlNode node) {
        return ShellExternalTypeMapper.truthyFlag(dataGripProperty(node, "ssl", "useSSL"));
    }

    private static String getSqlitePath(Map<String, String> values) {
        return getAny(values, "databaseFile", "databaseFileName", "databaseFilename", "filename", "fileName",
                "path", "databasePath", "dbPath", "dbFile", "sqliteFile", "sqlitePath", "database", "databaseName");
    }

    private static String getAny(Map<String, String> values, String... keys) {
        for (String key : keys) {
            String value = values.get(ShellExternalTypeMapper.normalizeKey(key));
            if (StringUtil.isNotBlank(value)) {
                return value.trim();
            }
        }
        return "";
    }

    private static int parsePort(String value, int fallback) {
        if (StringUtil.isBlank(value)) {
            return fallback;
        }
        try {
            int port = Integer.parseInt(value.trim());
            return port > 0 && port <= 65535 ? port : fallback;
        } catch (NumberFormatException ex) {
            return fallback;
        }
    }

    private static String identityKey(ShellConnect connect) {
        return connect.getType() + "\u0000" + connect.getHost() + "\u0000"
                + String.valueOf(connect.getUser()) + "\u0000" + String.valueOf(connect.getDatabase());
    }

    private static String firstNonBlank(String... values) {
        for (String value : values) {
            if (StringUtil.isNotBlank(value)) {
                return value.trim();
            }
        }
        return null;
    }

    private static String trimToNull(String value) {
        return StringUtil.isBlank(value) ? null : value.trim();
    }
}
