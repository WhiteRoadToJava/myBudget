package com.mybudget.server.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;


@Configuration
public class WebConfig implements WebMvcConfigurer {

    private final SubscriptionInterceptor subscriptionInterceptor;

    public WebConfig(SubscriptionInterceptor subscriptionInterceptor) {
        this.subscriptionInterceptor = subscriptionInterceptor;
    }

    // read-only mode after the subscription ends; profile and password stay editable
    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(subscriptionInterceptor)
                .addPathPatterns("/api/user/**")
                // leaving must always be possible, also after the subscription ended
                .excludePathPatterns("/api/user/delete-account")
                // a worker reads (and later writes to) his own work without a subscription
                .excludePathPatterns("/api/user/update-user", "/api/user/subscription/**", "/api/user/work/**");
    }
}
