package com.bologna.annotation.logger

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.context.ApplicationContext
import org.springframework.boot.SpringBootConfiguration
import org.springframework.boot.autoconfigure.EnableAutoConfiguration
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.system.CapturedOutput
import org.springframework.boot.test.system.OutputCaptureExtension
import org.springframework.context.annotation.Import
import org.springframework.aop.support.AopUtils

@SpringBootTest(
    classes = [LoggerAspectTestApplication::class],
    properties = [
        "spring.aop.proxy-target-class=true",
        "logging.level.com.bologna.annotation.logger.LoggerAspect=INFO"
    ]
)
@ExtendWith(OutputCaptureExtension::class)
class LoggerAspectIntegrationTest {
    @Autowired
    lateinit var applicationContext: ApplicationContext

    @Autowired
    lateinit var service: TestLoggingService

    @Test
    fun `auto-configuration registers the aspect and proxies the consumer bean`() {
        assertTrue(applicationContext.containsBean("loggerAspect"))
        assertTrue(AopUtils.isAopProxy(service), applicationContext.beanDefinitionNames.joinToString())
    }

    @Test
    fun `logs start and end while preserving the original return`(output: CapturedOutput) {
        val result = service.process("order-42")

        assertEquals("processed:order-42", result)
        assertTrue(output.all.contains("s=Start"), output.all)
        assertTrue(output.all.contains("selectedArguments={orderId=order-42}"), output.all)
        assertTrue(output.all.contains("s=End"), output.all)
    }

    @Test
    fun `does not log the return value when showResult is false`(output: CapturedOutput) {
        val result = service.processWithoutResult()

        assertEquals("sensitive-result", result)
        assertTrue(output.all.contains("s=End"), output.all)
        assertFalse(output.all.contains("result=sensitive-result"), output.all)
    }

    @Test
    fun `logs error then end and rethrows the original exception`(output: CapturedOutput) {
        val exception = assertThrows(IllegalStateException::class.java) {
            service.fail()
        }

        assertEquals("simulated failure", exception.message)
        val logs = output.all
        val startIndex = logs.indexOf("s=Start")
        val errorIndex = logs.indexOf("s=Error")
        val endIndex = logs.indexOf("s=End")

        assertTrue(startIndex >= 0, logs)
        assertTrue(errorIndex > startIndex, logs)
        assertTrue(endIndex > errorIndex, logs)
    }
}

@SpringBootConfiguration
@EnableAutoConfiguration
@Import(TestLoggingServiceImpl::class)
class LoggerAspectTestApplication

interface TestLoggingService {
    fun process(orderId: String): String
    fun processWithoutResult(): String
    fun fail(): String
}

open class TestLoggingServiceImpl : TestLoggingService {
    @Loggable(logLevel = LogLevel.INFO, parameters = ["orderId"])
    override fun process(orderId: String): String = "processed:$orderId"

    @Loggable(logLevel = LogLevel.WARN, showResult = false)
    override fun processWithoutResult(): String = "sensitive-result"

    @Loggable(logLevel = LogLevel.INFO)
    override fun fail(): String = throw IllegalStateException("simulated failure")
}
