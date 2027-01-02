package cn.oyzh.easyshell.util.resp;

import cn.oyzh.common.util.StringUtil;

import java.util.ArrayList;
import java.util.List;

/**
 * RESP 向量工具类
 *
 * @author oyzh
 * @since 2027-01-02
 */
public class ShellRespVectorUtil {

    /**
     * 私有构造，禁止实例化
     */
    private ShellRespVectorUtil() {
    }

    /**
     * 解析向量文本，支持逗号、空格、换行分隔以及 JSON 数组写法
     *
     * @param text 文本
     * @return 向量，格式非法或者为空时返回 null
     */
    public static float[] parseVector(String text) {
        if (StringUtil.isBlank(text)) {
            return null;
        }
        String normalized = text.trim();
        if (normalized.startsWith("[")) {
            normalized = normalized.substring(1);
        }
        if (normalized.endsWith("]")) {
            normalized = normalized.substring(0, normalized.length() - 1);
        }
        normalized = normalized.trim();
        if (normalized.isEmpty()) {
            return null;
        }
        String[] parts = normalized.split("[,，\\s]+");
        List<Float> values = new ArrayList<>(parts.length);
        for (String part : parts) {
            if (part.isBlank()) {
                continue;
            }
            try {
                float value = Float.parseFloat(part.trim());
                if (!Float.isFinite(value)) {
                    return null;
                }
                values.add(value);
            } catch (NumberFormatException ex) {
                return null;
            }
        }
        if (values.isEmpty()) {
            return null;
        }
        float[] result = new float[values.size()];
        for (int i = 0; i < values.size(); i++) {
            result[i] = values.get(i);
        }
        return result;
    }

    /**
     * 格式化向量
     *
     * @param values 向量值
     * @return 向量文本
     */
    public static String formatVector(List<Double> values) {
        if (values == null || values.isEmpty()) {
            return "";
        }
        List<String> parts = new ArrayList<>(values.size());
        for (Double value : values) {
            parts.add(formatValue(value));
        }
        return String.join(", ", parts);
    }

    /**
     * 格式化向量
     *
     * @param values 向量值
     * @return 向量文本
     */
    public static String formatVector(float[] values) {
        if (values == null || values.length == 0) {
            return "";
        }
        List<String> parts = new ArrayList<>(values.length);
        for (float value : values) {
            parts.add(Float.toString(value));
        }
        return String.join(", ", parts);
    }

    /**
     * 格式化单值
     *
     * @param value 值
     * @return 文本
     */
    private static String formatValue(Double value) {
        if (value == null) {
            return "";
        }
        return Float.toString(value.floatValue());
    }
}
