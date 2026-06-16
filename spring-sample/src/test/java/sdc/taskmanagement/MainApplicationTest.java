package sdc.taskmanagement;

import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.test.context.SpringBootTest;

/**
 * <PRE>
 * 1.Function name:
 *    contextLoads
 *
 * 2.The outline:
 *         Tests that the Spring Boot application context loads successfully.
 *         This verifies that all beans, configurations, and auto-configuration
 *         are correctly set up and the application can start without errors.
 *
 * 3.Function explanation:
 *         The test method annotated with @SpringBootTest starts the full
 *         application context and asserts that it initializes without
 *         throwing any exceptions. This is a basic sanity check for the
 *         application configuration.
 *
 * 4.Remark:
 *         None
 *
 * </PRE>
 * @version 1.0
 * @author Thanh
 */
@SpringBootTest(properties = {
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.url=jdbc:h2:mem:testdb;DB_CLOSE_DELAY=-1;MODE=PostgreSQL",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.jpa.database-platform=org.hibernate.dialect.H2Dialect",
        "spring.jpa.hibernate.ddl-auto=update",
        "spring.jpa.show-sql=false",
        "spring.config.import=",
        "app.jwt.access.secret=test-secret-key-not-valid-for-production-123456789",
        "app.jwt.access.expires-in=3600000",
        "app.jwt.refresh.secret=test-secret-key-not-valid-for-production-987654321",
        "app.jwt.refresh.expires-in=86400000"
})
class MainApplicationTest {

    @Test
    void contextLoads() {
        // Verifies that the Spring application context loads successfully
    }

    /**
     * <PRE>
     * 1.Function name:
     *    mainMethod_callsSpringApplicationRun
     *
     * 2.The outline:
     *         Verifies that the main method delegates to
     *         SpringApplication.run() with the correct application class
     *         and arguments.
     *
     * 3.Function explanation:
     *         Uses Mockito.mockStatic to intercept the SpringApplication.run
     *         call and verify it is invoked with MainApplication.class and
     *         the provided arguments.
     *
     * 4.Remark:
     *         None
     *
     * </PRE>
     */
    @Test
    void mainMethod_callsSpringApplicationRun() {
        try (MockedStatic<SpringApplication> mocked = Mockito.mockStatic(SpringApplication.class)) {
            String[] args = {"--test=value"};
            MainApplication.main(args);
            mocked.verify(() -> SpringApplication.run(MainApplication.class, args));
        }
    }
}
