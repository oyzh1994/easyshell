package cn.oyzh.easyshell.sync.importer;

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

import javax.xml.stream.XMLInputFactory;
import javax.xml.stream.XMLStreamConstants;
import javax.xml.stream.XMLStreamException;
import javax.xml.stream.XMLStreamReader;
import java.io.File;
import java.io.StringReader;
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

/**
 * DBX / Navicat 连接配置解析器（纯 Java，不直接读写存储）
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
