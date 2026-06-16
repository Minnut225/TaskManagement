package sdc.taskmanagement.model;

import org.springframework.stereotype.Component;

import sdc.taskmanagement.dto.template.EmailTemplateSearchData;
import sdc.taskmanagement.entity.EmailTemplate;

/**
 * Mapper responsible for converting email template entities to search DTOs.
 * @version 1.0
 * @author Thanh
 */
@Component
public class EmailTemplateMapper {

    /**
     * <PRE>
     * 1.Function name:
     *    mapSearchItem
     *
     * 2.The outline:
     *         Convert an email template entity to a search result item.
     *
     * 3.Function explanation:
     *         Copy the template snapshot fields into the API response contract.
     *
     * 4.Remark:
     *         None
     *
     * </PRE>
     * @param template email template entity
     * @return mapped search item
     */
    public EmailTemplateSearchData.Item mapSearchItem(EmailTemplate template) {
        return new EmailTemplateSearchData.Item(
                template.getTemplateId(),
                template.getVersion(),
                template.getEmailType(),
                template.getSubject(),
                template.getContent(),
                template.getIsActive(),
                template.getCreatedAt(),
                template.getUpdatedAt()
        );
    }
}