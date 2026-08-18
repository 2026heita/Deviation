package deviation.util;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 安全返回工具类 - 确保所有Engine返回值都不为null
 */
public class SafeReturn {
    
    /**
     * 返回安全的空List（绝不为null）
     */
    public static <T> List<T> emptyList() {
        return Collections.emptyList();
    }
    
    /**
     * 返回安全的空Map（绝不为null）
     */
    public static <K, V> Map<K, V> emptyMap() {
        return Collections.emptyMap();
    }
    
    /**
     * 返回安全的字符串（绝不为null）
     */
    public static String safeString(String value) {
        return value != null ? value : "unknown";
    }
    
    /**
     * 返回安全的字符串（绝不为null，带默认值）
     */
    public static String safeString(String value, String defaultValue) {
        return value != null ? value : defaultValue;
    }
    
    /**
     * 返回安全的List（绝不为null）
     */
    public static <T> List<T> safeList(List<T> list) {
        return list != null ? list : Collections.emptyList();
    }
    
    /**
     * 返回安全的Map（绝不为null）
     */
    public static <K, V> Map<K, V> safeMap(Map<K, V> map) {
        return map != null ? map : Collections.emptyMap();
    }
}
