package bg.softuni.invoice;

import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.mockStatic;

class SimpleInvoicingTest {

    @Test
    void mainPassesArgumentsToSpringApplication() {
        String[] args = {"--spring.profiles.active=test", "--server.port=0"};

        try (MockedStatic<SpringApplication> springApplication = mockStatic(SpringApplication.class)) {
            SimpleInvoicing.main(args);

            springApplication.verify(() -> SpringApplication.run(SimpleInvoicing.class, args));
            springApplication.verifyNoMoreInteractions();
        }
    }

    @Test
    void applicationEnablesSpringBootAndScheduling() {
        assertNotNull(SimpleInvoicing.class.getAnnotation(SpringBootApplication.class));
        assertNotNull(SimpleInvoicing.class.getAnnotation(EnableScheduling.class));
    }
}
