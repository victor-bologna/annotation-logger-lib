# Annotation Logger

A Kotlin library for Spring Boot applications. The `@Loggable` annotation logs method entry and completion for methods intercepted by Spring AOP, selected parameters, an optional return value, execution time, and exceptions.

## Requirements

- JDK 21
- The Gradle Wrapper included in this repository
- A Kotlin Spring Boot consumer application with Spring AOP

The aspect intercepts calls to methods on Spring-managed beans that pass through a proxy. Self-invocation within the same instance bypasses the proxy. Kotlin methods are final by default; an advised method must be `open` in the bytecode (or be overridden from an interface). Enabling `kotlin-spring` opens members of Spring-annotated classes, but does not necessarily open a method inherited from an unannotated base class. Private methods are not intercepted. The library detects final `@Loggable` methods on CGLIB proxies and fails bean creation with an actionable message.

## Build and test

On Windows:

```powershell
.\gradlew.bat clean test
.\gradlew.bat jar
```

The JAR is created at `build\libs\annotation-logger-1.0-SNAPSHOT.jar`.

## Publish locally

```powershell
.\gradlew.bat publishToMavenLocal
```

The current coordinates are `com.bologna:annotation-logger:1.0-SNAPSHOT`. The artifact is published to the Maven Local repository on the machine that ran the command; this does not publish it to GitHub or share it with other developers. See [PUBLISHING_AND_USAGE.md](PUBLISHING_AND_USAGE.md) for the full guide.

## Use in a consumer application

In the consumer's Groovy `build.gradle`, configure Maven Local and add the dependency:

```groovy
repositories {
    mavenLocal()
    mavenCentral()
}

dependencies {
    implementation 'com.bologna:annotation-logger:1.0-SNAPSHOT'
}
```

Then refresh Gradle dependencies and annotate public methods on Spring beans:

```kotlin
@Service
class OrderService {
    @Loggable(
        logLevel = "INFO",
        parameters = ["orderId"],
        showResult = false
    )
    fun process(orderId: String): String = "processed"
}
```

`logLevel` accepts `TRACE`, `DEBUG`, `INFO`, `WARN`, or `ERROR`. `parameters` selects parameter names; use `"ALL"` to log all parameters. An empty list logs no parameters. `showResult` controls whether the return value is included in the log; it does not prevent the method from executing.

Spring Boot discovers the library's auto-configuration automatically. The consumer must still be a running Spring Boot application and configure an SLF4J backend as needed.

## GitHub distribution

A GitHub repository hosts source code, but does not automatically publish a Maven dependency. To let other projects resolve the artifact through Gradle, publish it to a Maven repository such as GitHub Packages (which requires authentication) or Maven Central.
