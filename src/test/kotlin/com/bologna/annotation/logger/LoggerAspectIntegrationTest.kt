package com.bologna.annotation.logger

import com.bologna.annotation.logger.enums.LogLevel
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.springframework.aop.support.AopUtils
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.SpringBootConfiguration
import org.springframework.boot.autoconfigure.EnableAutoConfiguration
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.system.CapturedOutput
import org.springframework.boot.test.system.OutputCaptureExtension
import org.springframework.context.ApplicationContext
import org.springframework.context.annotation.Import
import org.springframework.stereotype.Service

@SpringBootTest(
    classes = [LoggerAspectTestApplication::class],
    properties = [
        "spring.aop.proxy-target-class=true",
        "logging.level.com.bologna.annotation.logger.LoggerAspect=INFO",
    ],
)
@ExtendWith(OutputCaptureExtension::class)
class LoggerAspectIntegrationTest {
    @Autowired
    lateinit var applicationContext: ApplicationContext

    @Autowired
    lateinit var service: TestLoggingService

    @Autowired
    lateinit var useCasesList: List<AbstractUseCase<*, *, *>>

    @Autowired
    lateinit var repository: FakeRepositoryImpl

    @Test
    fun `auto-configuration registers the aspect and proxies the consumer bean`() {
        assertTrue(applicationContext.containsBean("loggerAspect"))
        assertTrue(applicationContext.containsBean("loggableMethodValidationPostProcessor"))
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
        val exception =
            assertThrows(IllegalStateException::class.java) {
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

    @Test
    fun `inherited annotated method executes with its constructor-injected base dependency`(output: CapturedOutput) {
        val useCase = useCasesList.single()

        assertTrue(AopUtils.isAopProxy(useCase))
        assertEquals("contract-42", useCase.execute(42L))
        assertEquals(42L, repository.lastStepId)
        assertTrue(output.all.contains("s=Start"), output.all)
        assertTrue(output.all.contains("selectedArguments={stepId=42}"), output.all)
        assertTrue(output.all.contains("s=End"), output.all)
    }
}

@SpringBootConfiguration
@EnableAutoConfiguration
@Import(
    TestLoggingServiceImpl::class,
    ImplementedUseCase::class,
    FakeRepositoryImpl::class,
)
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

interface RepositoryImpl<Output> {
    fun findByStepId(stepId: Long): Output
}

class FakeRepositoryImpl : RepositoryImpl<String> {
    var lastStepId: Long? = null
        private set

    override fun findByStepId(stepId: Long): String {
        lastStepId = stepId
        return "contract-$stepId"
    }
}

abstract class AbstractUseCase<Input, AuxiliaryInfo, Output>(
    private val repositoryImpl: RepositoryImpl<Output>,
) {
    @Loggable(logLevel = LogLevel.INFO, parameters = ["stepId"])
    open fun execute(stepId: Long): Output = repositoryImpl.findByStepId(stepId)
}

@Service
open class ImplementedUseCase(
    repositoryImpl: RepositoryImpl<String>,
) : AbstractUseCase<Any, Any, String>(repositoryImpl)
