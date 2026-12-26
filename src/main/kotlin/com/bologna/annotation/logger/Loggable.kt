package com.bologna.annotation.logger

import com.bologna.annotation.logger.enums.LogLevel

/**
 * Annotation to log method execution time and parameters.
 *
 * @property logLevel Define log level for method execution. Default if DEBUG. Possible values are: TRACE, DEBUG, INFO, WARN, ERROR.
 * @property showResult Show result is a flag to indicate if log should return the result of the method.
 * @property parameters Method parameters to log, if empty, no parameters will be logged. If you want to log all parameters, use the special value "ALL".
 */
@Target(AnnotationTarget.FUNCTION)
@Retention(AnnotationRetention.RUNTIME)
annotation class Loggable(
    val logLevel: LogLevel = LogLevel.DEBUG,
    val showResult: Boolean = true,
    val parameters: Array<String> = [],
)
