package com.bologna.annotation.logger

import com.bologna.annotation.logger.autoconfigure.AnnotationLoggerAutoConfiguration
import com.bologna.annotation.logger.autoconfigure.LoggableMethodValidationPostProcessor
import com.bologna.annotation.logger.enums.LogLevel
import org.aopalliance.intercept.MethodInterceptor
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.springframework.aop.framework.ProxyFactory
import org.springframework.aop.support.AopUtils
import org.springframework.boot.autoconfigure.AutoConfigurations
import org.springframework.boot.autoconfigure.aop.AopAutoConfiguration
import org.springframework.boot.test.context.runner.ApplicationContextRunner

class LoggableMethodValidationPostProcessorTest {
    @Test
    fun `rejects final loggable methods on CGLIB proxies with an actionable message`() {
        val factory = ProxyFactory(FinalLoggableMethodBean(TestDependency()))
        factory.isProxyTargetClass = true
        factory.addAdvice(MethodInterceptor { invocation -> invocation.proceed() })
        val proxy = factory.proxy

        assertTrue(AopUtils.isCglibProxy(proxy))

        val exception =
            assertThrows(IllegalStateException::class.java) {
                LoggableMethodValidationPostProcessor()
                    .postProcessAfterInitialization(proxy, "finalLoggableMethodBean")
            }

        assertTrue(exception.message!!.contains("declare the method open in Kotlin"))
    }

    @Test
    fun `auto-configuration rejects a final loggable method before it is invoked`() {
        ApplicationContextRunner()
            .withConfiguration(
                AutoConfigurations.of(
                    AopAutoConfiguration::class.java,
                    AnnotationLoggerAutoConfiguration::class.java,
                ),
            ).withPropertyValues("spring.aop.proxy-target-class=true")
            .withBean(
                FinalLoggableMethodBean::class.java,
                { FinalLoggableMethodBean(TestDependency()) },
            ).run { context ->
                val failure =
                    context.startupFailure
                        ?: throw AssertionError("Expected context startup to fail")
                val messages =
                    generateSequence(failure) { it.cause }
                        .mapNotNull { it.message }
                        .joinToString(" ")
                assertTrue(messages.contains("declare the method open in Kotlin"), messages)
            }
    }
}

class TestDependency {
    fun value(): String = "value"
}

open class FinalLoggableMethodBean(
    private val dependency: TestDependency,
) {
    @Loggable(logLevel = LogLevel.INFO)
    fun execute(): String = dependency.value()
}
