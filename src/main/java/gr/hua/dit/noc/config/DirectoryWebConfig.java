package gr.hua.dit.noc.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class DirectoryWebConfig implements WebMvcConfigurer {

    private final DirectoryRateLimit rateLimit;

    public DirectoryWebConfig(DirectoryRateLimit rateLimit) {
        this.rateLimit = rateLimit;
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(this.rateLimit).addPathPatterns("/api/v1/lookups/**");
    }
}
