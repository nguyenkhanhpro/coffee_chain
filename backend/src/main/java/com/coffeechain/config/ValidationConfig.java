package com.coffeechain.config;

import org.springframework.context.MessageSource;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;

/** Cho Bean Validation (@NotBlank, @Size...) lay thong bao tu messages*.properties theo ngon ngu request. */
@Configuration
public class ValidationConfig {

    @Bean
    public LocalValidatorFactoryBean validator(@Qualifier("messageSource") MessageSource messageSource) {
        LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();
        validator.setValidationMessageSource(messageSource);
        return validator;
    }
}
