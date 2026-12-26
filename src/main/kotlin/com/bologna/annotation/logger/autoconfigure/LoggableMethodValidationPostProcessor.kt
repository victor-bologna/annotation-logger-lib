package com.bologna.annotation.logger.autoconfigure

import com.bologna.annotation.logger.Loggable
import org.springframework.aop.support.AopUtils
import org.springframework.beans.BeansException
import org.springframework.beans.factory.config.BeanPostProcessor
import org.springframework.core.annotation.AnnotatedElementUtils
import org.springframework.util.ReflectionUtils
import java.lang.reflect.Modifier

class LoggableMethodValidationPostProcessor : BeanPostProcessor {
    @Throws(BeansException::class)
    override fun postProcessAfterInitialization(
        bean: Any,
        beanName: String,
    ): Any {
        if (!AopUtils.isCglibProxy(bean)) {
            return bean
        }

        val targetClass = AopUtils.getTargetClass(bean)
        val finalLoggableMethod =
            ReflectionUtils
                .getAllDeclaredMethods(targetClass)
                .firstOrNull { method ->
                    !method.isBridge &&
                        !method.isSynthetic &&
                        Modifier.isFinal(method.modifiers) &&
                        AnnotatedElementUtils.findMergedAnnotation(method, Loggable::class.java) != null
                }

        if (finalLoggableMethod != null) {
            throw IllegalStateException(
                "Bean '$beanName' has final @Loggable method " +
                    "'${targetClass.name}.${finalLoggableMethod.name}'. " +
                    "CGLIB cannot intercept final methods; declare the method open in Kotlin.",
            )
        }

        return bean
    }
}
