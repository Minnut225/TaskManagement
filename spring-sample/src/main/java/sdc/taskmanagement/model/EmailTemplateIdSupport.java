package sdc.taskmanagement.model;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

import sdc.taskmanagement.enums.EmailType;

/**
 * Support methods for deterministic email template identifiers.
 * @version 1.0
 * @author Thanh
 */
public final class EmailTemplateIdSupport {

    private static final String TEMPLATE_NAMESPACE = "email-template:";

    private EmailTemplateIdSupport() {
    }

    /**
     * <PRE>
     * 1.Function name:
     *    resolveDeterministicId
     *
     * 2.The outline:
     *         Build stable UUID from email type.
     *
     * 3.Function explanation:
     *         Prefix type name with module namespace and generate name-based UUID.
     *
     * 4.Remark:
     *         Same email type always maps to the same UUID.
     *
     * </PRE>
     * @param emailType email type key
     * @return deterministic template id
     */
    public static UUID resolveDeterministicId(EmailType emailType) {
        String source = TEMPLATE_NAMESPACE + emailType.name();
        return UUID.nameUUIDFromBytes(source.getBytes(StandardCharsets.UTF_8));
    }
}

