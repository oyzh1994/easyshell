package cn.oyzh.easyshell.resp;

import java.util.Objects;

/**
 * RESP Stream 条目 ID
 *
 * @author oyzh
 * @since 2027-01-02
 */
public class ShellRespStreamEntryId {

    public static final ShellRespStreamEntryId NEW_ENTRY = new ShellRespStreamEntryId("*");
    public static final ShellRespStreamEntryId MINIMUM_ID = new ShellRespStreamEntryId("-");

    private final String value;

    public ShellRespStreamEntryId(String value) {
        this.value = value;
    }

    public String value() {
        return value;
    }

    public long getTime() {
        int index = value.indexOf('-');
        return Long.parseLong(index < 0 ? value : value.substring(0, index));
    }

    public long getSequence() {
        int index = value.indexOf('-');
        return index < 0 ? 0 : Long.parseLong(value.substring(index + 1));
    }

    @Override
    public String toString() {
        return value;
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof ShellRespStreamEntryId that && Objects.equals(value, that.value);
    }

    @Override
    public int hashCode() {
        return Objects.hash(value);
    }
}
