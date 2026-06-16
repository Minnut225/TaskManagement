package sdc.taskmanagement.config;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import sdc.taskmanagement.enums.EmailType;
import sdc.taskmanagement.service.EmailTemplateService;

import org.springframework.context.event.EventListener;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.stereotype.Component;

/**
 * Startup listener that preloads email templates into the in-memory cache.
 *
 * @version 1.0
 * @author Thanh
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class EmailTemplateCacheWarmupListener {

    private final EmailTemplateService emailTemplateService;

    /**
     * <PRE>
     * 1.Function name:
     *    warmUpEmailTemplateCache
     *
     * 2.The outline:
     *         Preload the newest active template for each email type when the application becomes ready.
     *
     * 3.Function explanation:
     *         - Iterate through every supported email type.
     *         - Resolve the cache-backed template snapshot for each type.
     *         - Leave failure handling to Spring so startup fails if template resolution fails.
     *
     * 4.Remark:
     *         None
     *
     * </PRE>
     */
    @EventListener(ApplicationReadyEvent.class)
    public void warmUpEmailTemplateCache() {
        for (EmailType emailType : EmailType.values()) {
            emailTemplateService.getTemplateWithCache(emailType.name());
        }

        log.info("Email template cache warmed up for {} template types", EmailType.values().length);
    }
}