package net.mnio.springbooter.bootstrap.config;

import net.mnio.springbooter.AbstractUnitTest;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.TestPropertySource;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@TestPropertySource(properties = "application.accessControlAllowedOrigins=https://one.example,https://two.example")
public class CorsUnitTest extends AbstractUnitTest {

    @Test
    public void allowsConfiguredOrigins() throws Exception {
        mvc.perform(get("/hello/world").header("Origin", "https://two.example"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "https://two.example"));
    }

    @Test
    public void allowsPreflightWithoutSession() throws Exception {
        mvc.perform(options("/users/me")
                        .header("Origin", "https://one.example")
                        .header("Access-Control-Request-Method", "PUT")
                        .header("Access-Control-Request-Headers", "x-session-token,content-type"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "https://one.example"));
    }

    @Test
    public void rejectsOtherOrigins() throws Exception {
        mvc.perform(get("/hello/world").header("Origin", "https://evil.example"))
                .andExpect(status().isForbidden())
                .andExpect(header().doesNotExist("Access-Control-Allow-Origin"));
    }
}
