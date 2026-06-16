package sdc.taskmanagement.common.security;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class JwtPropertiesTest {

    @Test
    void shouldCreateDefaultValues() {
        JwtProperties props = new JwtProperties();
        assertThat(props.getAccess()).isNull();
        assertThat(props.getRefresh()).isNull();
    }

    @Test
    void shouldSetAndGetAccess() {
        JwtProperties props = new JwtProperties();
        JwtProperties.Access access = new JwtProperties.Access();
        access.setSecret("my-secret-key-which-is-long-enough-for-hs256-algorithm");
        access.setExpiresIn(3600);

        props.setAccess(access);

        assertThat(props.getAccess()).isSameAs(access);
        assertThat(props.getAccess().getSecret()).isEqualTo("my-secret-key-which-is-long-enough-for-hs256-algorithm");
        assertThat(props.getAccess().getExpiresIn()).isEqualTo(3600);
    }

    @Test
    void shouldSetAndGetRefresh() {
        JwtProperties props = new JwtProperties();
        JwtProperties.Refresh refresh = new JwtProperties.Refresh();
        refresh.setExpiresIn(86400);

        props.setRefresh(refresh);

        assertThat(props.getRefresh()).isSameAs(refresh);
        assertThat(props.getRefresh().getExpiresIn()).isEqualTo(86400);
    }

    @Test
    void access_shouldHandleZeroExpiresIn() {
        JwtProperties.Access access = new JwtProperties.Access();
        access.setSecret("secret");
        access.setExpiresIn(0);

        assertThat(access.getExpiresIn()).isZero();
        assertThat(access.getSecret()).isEqualTo("secret");
    }

    @Test
    void access_setAndGetSecret() {
        JwtProperties.Access access = new JwtProperties.Access();
        access.setSecret("my-secret-key");
        assertThat(access.getSecret()).isEqualTo("my-secret-key");
    }

    @Test
    void refresh_setAndGetExpiresIn() {
        JwtProperties.Refresh refresh = new JwtProperties.Refresh();
        refresh.setExpiresIn(86400);
        assertThat(refresh.getExpiresIn()).isEqualTo(86400);
    }

    @Test
    void access_shouldHandleNegativeExpiresIn() {
        JwtProperties.Access access = new JwtProperties.Access();
        access.setSecret("secret");
        access.setExpiresIn(-1);
        assertThat(access.getExpiresIn()).isEqualTo(-1);
    }

    @Test
    void properties_setNullAccess_shouldNotThrow() {
        JwtProperties props = new JwtProperties();
        props.setAccess(null);
        assertThat(props.getAccess()).isNull();
    }

    @Test
    void properties_setNullRefresh_shouldNotThrow() {
        JwtProperties props = new JwtProperties();
        props.setRefresh(null);
        assertThat(props.getRefresh()).isNull();
    }
}
