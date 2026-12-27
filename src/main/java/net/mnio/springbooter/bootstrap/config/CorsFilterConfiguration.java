package net.mnio.springbooter.bootstrap.config;

import net.mnio.springbooter.bootstrap.filter.AuthFilter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.web.filter.CorsFilter;

import java.time.Duration;
import java.util.List;

@Configuration
public class CorsFilterConfiguration {

    /**
     * Has to be applied before {@link AuthFilter}, as preflight requests are sent without session.
     */
    @Bean
    public FilterRegistrationBean<CorsFilter> corsFilter(@Value("${application.accessControlAllowedOrigins}") final List<String> allowedOrigins) {
        final CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOrigins(allowedOrigins);
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE"));
        config.setAllowedHeaders(List.of("content-type", "accept", "x-requested-with", AuthFilter.HEADER_NAME_SESSION_TOKEN));
        config.setExposedHeaders(List.of(AuthFilter.HEADER_NAME_SESSION_TOKEN));
        config.setMaxAge(Duration.ofHours(1));

        final UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);

        final FilterRegistrationBean<CorsFilter> registration = new FilterRegistrationBean<>(new CorsFilter(source));
        registration.setOrder(1);
        return registration;
    }
}
