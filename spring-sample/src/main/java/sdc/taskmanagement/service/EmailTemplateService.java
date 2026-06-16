package sdc.taskmanagement.service;

import java.util.Map;

import sdc.taskmanagement.dto.template.EmailTemplateRenderResult;
import sdc.taskmanagement.entity.EmailTemplate;
import sdc.taskmanagement.enums.EmailType;

/**
 * Service contract for resolving and rendering notification templates.
 * @version 1.0
 * @author Thanh
 */
public interface EmailTemplateService {

    /**
     * <PRE>
     * 1.Function name:
     *    resolveAndRender
     *
     * 2.The outline:
     *         Resolve template source and render HTML body.
     *
     * 3.Function explanation:
     *         Resolve active DB template first, fallback to file template, then render with payload variables.
     *
     * 4.Remark:
     *         None
     *
     * </PRE>
     * @param emailType email type
     * @param templateName template name
     * @param variables render variables
     * @return render result with subject/content/version
     */
    EmailTemplateRenderResult resolveAndRender(EmailType emailType, String templateName, Map<String, Object> variables);

    /**
     * <PRE>
     * 1.Function name:
     *    getTemplateOld
     *
     * 2.The outline:
     *         Resolve the legacy email template snapshot.
     *
     * 3.Function explanation:
     *         - Query the active database template by email type.
     *         - Fallback to the classpath template when the database template is missing or empty.
     *         - Return the resolved template snapshot without rendering it.
     *
     * 4.Remark:
     *         This keeps the existing DB plus resource fallback flow available as a separate mode.
     *
     * </PRE>
     * @param emailType email type
     * @param templateName template name
     * @return resolved template snapshot
     */
    EmailTemplate getTemplateOld(EmailType emailType, String templateName);

    /**
     * <PRE>
     * 1.Function name:
     *    getTemplateWithCache
     *
     * 2.The outline:
     *         Resolve an email template snapshot using the in-memory cache.
     *
     * 3.Function explanation:
     *         - Check the cache by email type.
     *         - On cache miss, resolve the active database template.
     *         - Fallback to the classpath template when the database template is missing or empty.
     *         - Return the resolved template snapshot.
     *
     * 4.Remark:
     *         The cache entry is keyed by the logical email type name.
     *
     * </PRE>
     * @param emailType email type name
     * @return resolved template snapshot
     */
    EmailTemplate getTemplateWithCache(String emailType);

    /**
     * <PRE>
     * 1.Function name:
     *    invalidateTemplateCache
     *
     * 2.The outline:
     *         Remove one cached template entry.
     *
     * 3.Function explanation:
     *         Evict the cache entry by email type so a later lookup reloads the latest template.
     *
     * 4.Remark:
     *         Intended for template update flows.
     *
     * </PRE>
     * @param emailType email type to evict
     */
    void invalidateTemplateCache(EmailType emailType);
}

