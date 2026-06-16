package sdc.taskmanagement.common.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.DefaultSecurityFilterChain;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SecurityConfigTest {

    @Mock
    private JwtService jwtService;

    private SecurityConfig securityConfig;

    @BeforeEach
    void setUp() {
        AuthorizationProperties authProps = new AuthorizationProperties();
        AuthorizationProperties.Rule rule = new AuthorizationProperties.Rule();
        rule.setPath("/api/v1/public/**");
        rule.setRoles(List.of());
        authProps.setRules(List.of(rule));

        securityConfig = new SecurityConfig(jwtService, authProps);
    }

    @Test
    void accessDeniedHandler_shouldReturnAccessDeniedHandlerImpl() {
        AccessDeniedHandler handler = securityConfig.accessDeniedHandler();

        assertThat(handler).isInstanceOf(AccessDeniedHandlerImpl.class);
    }

    @Test
    void corsConfigurationSource_shouldReturnConfiguration() {
        var source = securityConfig.corsConfigurationSource();

        assertThat(source)
                .isNotNull()
                .isInstanceOf(org.springframework.web.cors.UrlBasedCorsConfigurationSource.class);

        // Create a MockHttpServletRequest to test CORS resolution
        MockHttpServletRequest mockRequest = new MockHttpServletRequest();
        mockRequest.setRequestURI("/api/v1/test");
        mockRequest.setMethod("GET");

        var config = source.getCorsConfiguration(mockRequest);
        assertThat(config).isNotNull();
        assertThat(config.getAllowedOrigins()).containsExactly("http://localhost:5173");
        assertThat(config.getAllowedMethods()).containsExactly("GET", "POST", "PUT", "DELETE", "OPTIONS");
        assertThat(config.getAllowedHeaders()).containsExactly("*");
        assertThat(config.getAllowCredentials()).isFalse();
    }

    @Test
    void passwordEncoder_shouldReturnBCryptPasswordEncoder() {
        PasswordEncoder encoder = securityConfig.passwordEncoder();

        assertThat(encoder).isInstanceOf(BCryptPasswordEncoder.class);
        assertThat(encoder.encode("test")).isNotEqualTo("test");
    }

    @Test
    void passwordEncoder_shouldMatchCorrectly() {
        PasswordEncoder encoder = securityConfig.passwordEncoder();

        String encoded = encoder.encode("password123");
        assertThat(encoder.matches("password123", encoded)).isTrue();
        assertThat(encoder.matches("wrong", encoded)).isFalse();
    }

    @Test
    void authenticationEntryPoint_shouldWriteUnauthorizedResponse() throws Exception {
        AuthenticationEntryPoint entryPoint = securityConfig.authenticationEntryPoint();

        HttpServletRequest request = mock(HttpServletRequest.class);
        HttpServletResponse response = mock(HttpServletResponse.class);
        when(request.getRequestURI()).thenReturn("/api/v1/protected");

        StringWriter stringWriter = new StringWriter();
        PrintWriter writer = new PrintWriter(stringWriter);
        when(response.getWriter()).thenReturn(writer);

        entryPoint.commence(request, response, null);

        verify(response).setStatus(401);
        verify(response).setContentType("application/json");

        String json = stringWriter.toString();
        ObjectMapper mapper = new ObjectMapper();
        var node = mapper.readTree(json);

        assertThat(node.get("code").asText()).isEqualTo("COMMON_401_UNAUTHORIZED");
        assertThat(node.get("message").asText()).isEqualTo("Unauthorized");
        assertThat(node.get("path").asText()).isEqualTo("/api/v1/protected");
        assertThat(node.get("timestamp")).isNotNull();
    }

    @Test
    void authenticationEntryPoint_withDifferentPath_shouldReflectPath() throws Exception {
        AuthenticationEntryPoint entryPoint = securityConfig.authenticationEntryPoint();

        HttpServletRequest request = mock(HttpServletRequest.class);
        HttpServletResponse response = mock(HttpServletResponse.class);
        when(request.getRequestURI()).thenReturn("/api/v1/admin");

        StringWriter stringWriter = new StringWriter();
        PrintWriter writer = new PrintWriter(stringWriter);
        when(response.getWriter()).thenReturn(writer);

        entryPoint.commence(request, response, null);

        String json = stringWriter.toString();
        assertThat(json).contains("/api/v1/admin");
    }

    @Test
    void filterChain_withPublicAndRoleRules_shouldBuildSuccessfully() throws Exception {
        // Setup authProps with mixed rules
        AuthorizationProperties.Rule publicRule = new AuthorizationProperties.Rule();
        publicRule.setPath("/api/v1/public/**");
        publicRule.setRoles(List.of());

        AuthorizationProperties.Rule adminRule = new AuthorizationProperties.Rule();
        adminRule.setPath("/api/v1/admin/**");
        adminRule.setRoles(List.of("ADMIN"));

        AuthorizationProperties.Rule multiRoleRule = new AuthorizationProperties.Rule();
        multiRoleRule.setPath("/api/v1/manager/**");
        multiRoleRule.setRoles(List.of("ADMIN", "PROJECT_MANAGER"));

        AuthorizationProperties authProps = new AuthorizationProperties();
        authProps.setRules(List.of(publicRule, adminRule, multiRoleRule));
        SecurityConfig config = new SecurityConfig(jwtService, authProps);

        HttpSecurity http = mock(HttpSecurity.class, RETURNS_SELF);
        SecurityFilterChain expectedChain = mock(DefaultSecurityFilterChain.class);
        when(http.build()).thenAnswer(invocation -> expectedChain);

        SecurityFilterChain chain = config.filterChain(http);

        assertThat(chain).isSameAs(expectedChain);
        verify(http).authorizeHttpRequests(any());
        // JwtAuthenticationFilter is added before UsernamePasswordAuthenticationFilter
        ArgumentCaptor<JwtAuthenticationFilter> filterCaptor = ArgumentCaptor.forClass(JwtAuthenticationFilter.class);
        verify(http).addFilterBefore(filterCaptor.capture(), eq(UsernamePasswordAuthenticationFilter.class));
        assertThat(filterCaptor.getValue()).isNotNull();
    }

    @Test
    void filterChain_withEmptyRules_shouldStillBuild() throws Exception {
        AuthorizationProperties authProps = new AuthorizationProperties();
        authProps.setRules(List.of());
        SecurityConfig config = new SecurityConfig(jwtService, authProps);

        HttpSecurity http = mock(HttpSecurity.class, RETURNS_SELF);
        SecurityFilterChain expectedChain = mock(DefaultSecurityFilterChain.class);
        when(http.build()).thenAnswer(invocation -> expectedChain);

        SecurityFilterChain chain = config.filterChain(http);

        assertThat(chain).isSameAs(expectedChain);
        verify(http).authorizeHttpRequests(any());
    }

    @Test
    void filterChain_shouldDisableCsrfAndConfigureCors() throws Exception {
        HttpSecurity http = mock(HttpSecurity.class, RETURNS_SELF);
        SecurityFilterChain expectedChain = mock(DefaultSecurityFilterChain.class);
        when(http.build()).thenAnswer(invocation -> expectedChain);

        securityConfig.filterChain(http);

        verify(http).csrf(any());
        verify(http).cors(any());
    }

    @Test
    void filterChain_shouldConfigureExceptionHandling() throws Exception {
        HttpSecurity http = mock(HttpSecurity.class, RETURNS_SELF);
        SecurityFilterChain expectedChain = mock(DefaultSecurityFilterChain.class);
        when(http.build()).thenAnswer(invocation -> expectedChain);

        securityConfig.filterChain(http);

        verify(http).exceptionHandling(any());
    }

    @Test
    void filterChain_shouldAddJwtAuthenticationFilter() throws Exception {
        HttpSecurity http = mock(HttpSecurity.class, RETURNS_SELF);
        SecurityFilterChain expectedChain = mock(DefaultSecurityFilterChain.class);
        when(http.build()).thenAnswer(invocation -> expectedChain);

        securityConfig.filterChain(http);

        verify(http).addFilterBefore(any(JwtAuthenticationFilter.class), eq(UsernamePasswordAuthenticationFilter.class));
    }

    @Test
    void filterChain_withRoleRule_shouldCallHasAnyRole() throws Exception {
        AuthorizationProperties.Rule roleRule = new AuthorizationProperties.Rule();
        roleRule.setPath("/api/v1/admin/**");
        roleRule.setRoles(List.of("ADMIN"));

        AuthorizationProperties authProps = new AuthorizationProperties();
        authProps.setRules(List.of(roleRule));
        SecurityConfig config = new SecurityConfig(jwtService, authProps);

        HttpSecurity http = mock(HttpSecurity.class, RETURNS_SELF);
        SecurityFilterChain expectedChain = mock(DefaultSecurityFilterChain.class);
        when(http.build()).thenAnswer(invocation -> expectedChain);

        config.filterChain(http);

        verify(http).authorizeHttpRequests(any());
    }

    @Test
    void filterChain_withNullAuthPropsRules_shouldHandleGracefully() throws Exception {
        AuthorizationProperties authProps = new AuthorizationProperties();
        authProps.setRules(null);
        SecurityConfig config = new SecurityConfig(jwtService, authProps);

        HttpSecurity http = mock(HttpSecurity.class, RETURNS_SELF);
        SecurityFilterChain expectedChain = mock(DefaultSecurityFilterChain.class);
        when(http.build()).thenAnswer(invocation -> expectedChain);

        SecurityFilterChain chain = config.filterChain(http);

        assertThat(chain).isSameAs(expectedChain);
    }
}
