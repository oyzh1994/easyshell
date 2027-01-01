package cn.oyzh.easyshell.resp;

import java.util.Map;

/**
 * RESP Stream 条目
 *
 * @author oyzh
 * @since 2027-01-02
 */
public class ShellRespStreamEntry {

    private final ShellRespStreamEntryId id;
    private final Map<String, String> fields;

    public ShellRespStreamEntry(ShellRespStreamEntryId id, Map<String, String> fields) {
        this.id = id;
        this.fields = fields;
    }

    public ShellRespStreamEntryId getID() {
        return id;
    }

    public ShellRespStreamEntryId getId() {
        return id;
    }

    public Map<String, String> getFields() {
        return fields;
    }
}
