package com.bologna.annotation.logger.autoconfigure

import com.bologna.annotation.logger.LoggerAspect
import org.springframework.boot.autoconfigure.AutoConfiguration
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean
import org.springframework.context.annotation.Bean

@AutoConfiguration
@ConditionalOnClass(LoggerAspect::class)
class AnnotationLoggerAutoConfiguration {
    @Bean
    @ConditionalOnMissingBean
    fun loggerAspect(): LoggerAspect = LoggerAspect()

    @Bean
    @ConditionalOnMissingBean
    fun loggableMethodValidationPostProcessor(): LoggableMethodValidationPostProcessor =
        LoggableMethodValidationPostProcessor()
}
