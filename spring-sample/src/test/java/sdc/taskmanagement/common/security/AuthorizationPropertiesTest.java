package sdc.taskmanagement.common.security;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class AuthorizationPropertiesTest {

    @Test
    void shouldCreateEmptyRules() {
        AuthorizationProperties props = new AuthorizationProperties();
        assertThat(props.getRules()).isNull();
    }

    @Test
    void shouldSetAndGetRules() {
        AuthorizationProperties props = new AuthorizationProperties();

        AuthorizationProperties.Rule rule1 = new AuthorizationProperties.Rule();
        rule1.setPath("/api/v1/admin/**");
        rule1.setRoles(List.of("ADMIN"));

        AuthorizationProperties.Rule rule2 = new AuthorizationProperties.Rule();
        rule2.setPath("/api/v1/public/**");
        rule2.setRoles(List.of());

        props.setRules(List.of(rule1, rule2));

        assertThat(props.getRules()).hasSize(2);
        assertThat(props.getRules().get(0).getPath()).isEqualTo("/api/v1/admin/**");
        assertThat(props.getRules().get(0).getRoles()).containsExactly("ADMIN");
        assertThat(props.getRules().get(1).getPath()).isEqualTo("/api/v1/public/**");
        assertThat(props.getRules().get(1).getRoles()).isEmpty();
    }

    @Test
    void rule_shouldHandleNullRoles() {
        AuthorizationProperties.Rule rule = new AuthorizationProperties.Rule();
        rule.setPath("/test");
        rule.setRoles(null);

        assertThat(rule.getPath()).isEqualTo("/test");
        assertThat(rule.getRoles()).isNull();
    }

    @Test
    void rule_shouldHandleEmptyPath() {
        AuthorizationProperties.Rule rule = new AuthorizationProperties.Rule();
        rule.setPath("");
        rule.setRoles(List.of("USER"));

        assertThat(rule.getPath()).isEmpty();
        assertThat(rule.getRoles()).containsExactly("USER");
    }
}
