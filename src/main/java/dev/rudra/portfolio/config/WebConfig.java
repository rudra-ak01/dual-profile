package dev.rudra.portfolio.config;

import dev.rudra.portfolio.entity.IdentityType;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.convert.converter.Converter;
import org.springframework.format.FormatterRegistry;
import org.springframework.lang.NonNull;
import org.springframework.web.filter.ShallowEtagHeaderFilter;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.util.Arrays;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    /**
     * Lets admin URLs use readable identity slugs ({@code /admin/content/java})
     * while still accepting enum names. Unknown values fail conversion (400).
     */
    @Override
    public void addFormatters(@NonNull FormatterRegistry registry) {
        registry.addConverter(new Converter<String, IdentityType>() {
            @Override
            public IdentityType convert(@NonNull String source) {
                String value = source.trim();
                return Arrays.stream(IdentityType.values())
                        .filter(t -> t.getAssetKey().equalsIgnoreCase(value) || t.name().equalsIgnoreCase(value))
                        .findFirst()
                        .orElseThrow(() -> new IllegalArgumentException("Unknown identity"));
            }
        });
    }

    /** ETags let the terminal revalidate public JSON cheaply. */
    @Bean
    FilterRegistrationBean<ShallowEtagHeaderFilter> publicApiEtagFilter() {
        FilterRegistrationBean<ShallowEtagHeaderFilter> bean = new FilterRegistrationBean<>(new ShallowEtagHeaderFilter());
        bean.addUrlPatterns("/api/public/*");
        bean.setName("publicApiEtagFilter");
        return bean;
    }
}
