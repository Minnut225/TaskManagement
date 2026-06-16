package sdc.taskmanagement.common.utils;

import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.Locale;
import java.util.Map;

/**
 * Generic resolver for converting short-code values to display labels.
 * @version 1.0
 * @author Thanh
 */
@Component
public class ShortCodeLabelResolver {

    private static final String TASK_STATUS = "TASK_STATUS";

    private static final Map<String, Map<String, String>> LABEL_DICTIONARY = Map.of(
            TASK_STATUS,
            Map.of(
                    "TODO", "To Do",
                    "IN_PROGRESS", "In Progress",
                    "DONE", "Done"
            )
    );

    /**
     * <PRE>
     * 1.Function name:
     *    resolveLabel
     *
     * 2.The outline:
     *         Resolve display label from dictionary key and short code.
     *
     * 3.Function explanation:
     *         - Normalize input short code.
     *         - Resolve from predefined dictionary when available.
     *         - Fallback to a generic title-case label.
     *
     * 4.Remark:
     *         Fallback allows safe usage for new short-code values.
     *
     * </PRE>
     * @param dictionaryKey dictionary group key
     * @param shortCode short code value
     * @return human-readable label
     */
    public String resolveLabel(String dictionaryKey, String shortCode) {
        if (!StringUtils.hasText(shortCode)) {
            return "";
        }

        String normalizedCode = shortCode.trim().toUpperCase(Locale.ROOT);
        String normalizedDictionary = dictionaryKey == null ? "" : dictionaryKey.trim().toUpperCase(Locale.ROOT);

        Map<String, String> dictionary = LABEL_DICTIONARY.get(normalizedDictionary);
        if (dictionary != null && dictionary.containsKey(normalizedCode)) {
            return dictionary.get(normalizedCode);
        }

        return toTitleCase(normalizedCode);
    }

    /**
     * <PRE>
     * 1.Function name:
     *    resolveTaskStatusLabel
     *
     * 2.The outline:
     *         Resolve task status label by status short code.
     *
     * 3.Function explanation:
     *         - Delegate to generic dictionary-based label resolver.
     *         - Use TASK_STATUS dictionary key.
     *
     * 4.Remark:
     *         Wrapper method improves readability at call sites.
     *
     * </PRE>
     * @param shortCode task status short code
     * @return task status label
     */
    public String resolveTaskStatusLabel(String shortCode) {
        return resolveLabel(TASK_STATUS, shortCode);
    }

    private String toTitleCase(String value) {
        String[] words = value.split("_");
        StringBuilder builder = new StringBuilder();
        for (String word : words) {
            if (word.isEmpty()) {
                continue;
            }
            if (!builder.isEmpty()) {
                builder.append(' ');
            }
            builder.append(word.charAt(0));
            if (word.length() > 1) {
                builder.append(word.substring(1).toLowerCase(Locale.ROOT));
            }
        }
        return builder.toString();
    }
}

