package com.bologna.annotation.logger

import com.bologna.annotation.logger.enums.LogLevel
import com.bologna.annotation.logger.enums.LogStatus
import org.aspectj.lang.ProceedingJoinPoint
import org.aspectj.lang.annotation.Around
import org.aspectj.lang.annotation.Aspect
import org.aspectj.lang.reflect.MethodSignature
import org.slf4j.LoggerFactory
import org.springframework.aop.support.AopUtils
import org.springframework.core.annotation.AnnotatedElementUtils

@Aspect
class LoggerAspect {
    private val logger = LoggerFactory.getLogger(LoggerAspect::class.java)

    @Around("@annotation(com.bologna.annotation.logger.Loggable)")
    fun logMethodExecutionTime(joinPoint: ProceedingJoinPoint): Any? {
        val signature = joinPoint.signature as MethodSignature
        val method = AopUtils.getMostSpecificMethod(signature.method, joinPoint.target.javaClass)

        val loggableAnnotation =
            AnnotatedElementUtils.findMergedAnnotation(method, Loggable::class.java)
                ?: error("@Loggable not found on method ${method.name}")

        val argumentsByName =
            method.parameters
                .mapIndexed { index, parameter ->
                    parameter.name to joinPoint.args[index]
                }.toMap()
        val selectedArguments =
            if (loggableAnnotation.parameters.contains("ALL")) {
                argumentsByName
            } else {
                argumentsByName.filterKeys { it in loggableAnnotation.parameters }
            }

        val logMessageStart =
            buildLogMessage(
                className = joinPoint.target.javaClass.simpleName,
                methodName = method.name,
                status = LogStatus.START,
                selectedArguments = selectedArguments,
            )

        var result: Any? = null
        logMessage(loggableAnnotation.logLevel, logMessageStart)
        val startTime = System.nanoTime()

        try {
            result = joinPoint.proceed()
            return result
        } catch (throwable: Throwable) {
            val logMessageError =
                buildLogMessage(
                    className = joinPoint.target.javaClass.simpleName,
                    methodName = method.name,
                    status = LogStatus.ERROR,
                    selectedArguments = selectedArguments,
                    result = throwable,
                )

            logMessage(LogLevel.ERROR, logMessageError)

            throw throwable
        } finally {
            val endTime = System.nanoTime()
            val logMessageEnd =
                buildLogMessage(
                    className = joinPoint.target.javaClass.simpleName,
                    methodName = method.name,
                    status = LogStatus.END,
                    selectedArguments = selectedArguments,
                    result = if (loggableAnnotation.showResult) result else null,
                    executionTime = endTime - startTime,
                )

            logMessage(loggableAnnotation.logLevel, logMessageEnd)
        }
    }

    private fun buildLogMessage(
        className: String,
        methodName: String,
        status: LogStatus,
        selectedArguments: Map<String, Any?>,
        result: Any? = null,
        executionTime: Long? = null,
    ): String {
        val messageBuilder = StringBuilder()
        messageBuilder.append("c=$className m=$methodName s=${status.lowerCaseValue}")
        if (selectedArguments.isNotEmpty()) {
            messageBuilder.append(" selectedArguments=$selectedArguments")
        }
        result?.let {
            messageBuilder.append(" result=$it")
        }
        executionTime?.let {
            messageBuilder.append(" executionTime=${it}ns")
        }
        return messageBuilder.toString()
    }

    private fun logMessage(
        logLevel: LogLevel,
        message: String,
    ) {
        when (logLevel) {
            LogLevel.TRACE -> logger.trace(message)
            LogLevel.DEBUG -> logger.debug(message)
            LogLevel.INFO -> logger.info(message)
            LogLevel.WARN -> logger.warn(message)
            LogLevel.ERROR -> logger.error(message)
        }
    }
}
