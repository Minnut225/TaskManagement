package sdc.taskmanagement.config;

import com.sendgrid.SendGrid;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SendGridConfigTest {

    @Mock
    private SendGridProperties sendGridProperties;

    @Test
    void sendGrid_shouldCreateBeanWithApiKey() {
        when(sendGridProperties.getApiKey()).thenReturn("test-api-key");

        SendGridConfig config = new SendGridConfig();
        SendGrid sendGrid = config.sendGrid(sendGridProperties);

        assertThat(sendGrid).isNotNull();
    }

    @Test
    void sendGrid_shouldHandleEmptyApiKey() {
        when(sendGridProperties.getApiKey()).thenReturn("");

        SendGridConfig config = new SendGridConfig();
        SendGrid sendGrid = config.sendGrid(sendGridProperties);

        assertThat(sendGrid).isNotNull();
    }
}
