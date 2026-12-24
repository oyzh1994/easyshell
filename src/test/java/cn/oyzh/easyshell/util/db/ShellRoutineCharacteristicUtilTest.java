package cn.oyzh.easyshell.util.db;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * 存储例程特征映射测试。
 *
 * @author oyzh
 * @since 2026-12-09
 */
public class ShellRoutineCharacteristicUtilTest {

    @Test
    public void itemsOnlyContainRoundTrippableCharacteristics() {
        assertFalse(ShellRoutineCharacteristicUtil.ITEMS.contains("LANGUAGE SQL"));
        assertFalse(ShellRoutineCharacteristicUtil.ITEMS.contains("SQL SECURITY DEFINER"));
        assertFalse(ShellRoutineCharacteristicUtil.ITEMS.contains("SQL SECURITY INVOKER"));
        assertTrue(ShellRoutineCharacteristicUtil.ITEMS.contains("CONTAINS SQL"));
        assertTrue(ShellRoutineCharacteristicUtil.ITEMS.contains("DETERMINISTIC NO SQL"));
    }

    @Test
    public void metadataMapsDataAccessAndDeterministic() {
        assertEquals("CONTAINS SQL", ShellRoutineCharacteristicUtil.fromMetadata("CONTAINS SQL", "NO"));
        assertEquals("NO SQL", ShellRoutineCharacteristicUtil.fromMetadata("NO SQL", "no"));
        assertEquals("DETERMINISTIC READS SQL DATA",
                ShellRoutineCharacteristicUtil.fromMetadata("READS SQL DATA", "YES"));
        assertEquals("DETERMINISTIC MODIFIES SQL DATA",
                ShellRoutineCharacteristicUtil.fromMetadata("modifies sql data", "yes"));
        assertEquals("CONTAINS SQL",
                ShellRoutineCharacteristicUtil.fromMetadata("CONTAINS_SQL", "NO"));
        assertEquals("DETERMINISTIC MODIFIES SQL DATA",
                ShellRoutineCharacteristicUtil.fromMetadata("MODIFIES_SQL_DATA", "YES"));
    }

    @Test
    public void blankDataAccessFallsBackToDefault() {
        assertEquals("CONTAINS SQL", ShellRoutineCharacteristicUtil.fromMetadata(null, "NO"));
        assertEquals("DETERMINISTIC CONTAINS SQL", ShellRoutineCharacteristicUtil.fromMetadata("  ", "YES"));
    }
}
