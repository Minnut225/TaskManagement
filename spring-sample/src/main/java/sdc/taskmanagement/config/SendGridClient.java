package sdc.taskmanagement.config;

import com.sendgrid.Method;
import com.sendgrid.Request;
import com.sendgrid.Response;
import com.sendgrid.SendGrid;
import com.sendgrid.helpers.mail.Mail;
import com.sendgrid.helpers.mail.objects.Content;
import com.sendgrid.helpers.mail.objects.Email;
import com.sendgrid.helpers.mail.objects.Personalization;
import lombok.RequiredArgsConstructor;
import sdc.taskmanagement.common.exception.BusinessException;
import sdc.taskmanagement.enums.EmailErrorCode;

import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.io.IOException;

/**
 * Dedicated client for SendGrid dynamic template sending.
 * @version 1.0
 * @author Thanh
 */
@Component
@RequiredArgsConstructor
public class SendGridClient {

    private final SendGrid sendGrid;
    private final SendGridProperties sendGridProperties;

    /**
     * <PRE>
     * 1.Function name:
     *    send
     *
     * 2.The outline:
     *         Send one rendered HTML email.
     *
     * 3.Function explanation:
     *         Build SendGrid request payload from rendered subject/content and execute provider API call.
     *
     * 4.Remark:
     *         Throws BusinessException when configuration is invalid or provider call fails.
     *
     * </PRE>
     * @param to recipient email
     * @param subject email subject
     * @param htmlContent rendered html content
     */
    public void send(String to, String subject, String htmlContent) {
        if (!StringUtils.hasText(sendGridProperties.getFromEmail())) {
            throw new BusinessException(EmailErrorCode.EMAIL_TEMPLATE_NOT_CONFIGURED);
        }

        Mail mail = new Mail();
        mail.setFrom(new Email(sendGridProperties.getFromEmail(), sendGridProperties.getFromName()));

        mail.setSubject(StringUtils.hasText(subject) ? subject : "System Notification");

        Content emailContent = new Content("text/html", htmlContent);
        mail.addContent(emailContent);

        Personalization personalization = new Personalization();
        personalization.addTo(new Email(to));

        mail.addPersonalization(personalization);

        Request request = new Request();
        request.setMethod(Method.POST);
        request.setEndpoint("mail/send");

        try {
            request.setBody(mail.build());
            Response response = sendGrid.api(request);
            if (response.getStatusCode() < 200 || response.getStatusCode() >= 300) {
                throw new BusinessException(EmailErrorCode.EMAIL_SEND_FAILED);
            }
        } catch (IOException ex) {
            throw new BusinessException(EmailErrorCode.EMAIL_SEND_FAILED, ex);
        }
    }
}

