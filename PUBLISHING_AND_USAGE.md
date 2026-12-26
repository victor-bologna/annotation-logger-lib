# Auto-configuration, publishing, and usage guide

This guide covers Spring Boot auto-configuration, building and publishing the JAR to Maven Local, and consuming the library from an application.

## 1. Auto-configure the aspect

The aspect should not depend on the consumer application's component scan. The library package may be outside the application's base package.

This project registers `LoggerAspect` through `AnnotationLoggerAutoConfiguration`, which creates the aspect bean. The following file registers the auto-configuration with Spring Boot:

`src/main/resources/META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports`

When the consumer starts its Spring Boot context, this configuration is discovered automatically. Therefore, the aspect does not need `@Component`, and the consumer does not need to import the configuration manually. The library and application must use compatible Spring Boot versions.

## 2. Artifact coordinates and name

`settings.gradle` names the project `annotation-logger`. The `build.gradle` uses that name as the `artifactId`, so the current JAR name and coordinates are:

- File: `annotation-logger-1.0-SNAPSHOT.jar`
- `groupId`: `com.bologna`
- `artifactId`: `annotation-logger`
- `version`: `1.0-SNAPSHOT`
- Gradle/Maven coordinates: `com.bologna:annotation-logger:1.0-SNAPSHOT`

The `artifactId` can match the project name. If the project name changes, update the dependency used by consumers as well.

## 3. Build and publish locally

Run these commands from the repository root on Windows:

```powershell
.\gradlew.bat clean test
.\gradlew.bat jar
.\gradlew.bat publishToMavenLocal
```

The JAR is created under `build\libs`. `publishToMavenLocal` also publishes the POM and metadata to the current user's Maven Local repository, normally under `%USERPROFILE%\.m2\repository\com\bologna\annotation-logger\1.0-SNAPSHOT`.

Maven Local is useful for development and validation on the same machine; it does not share the artifact with other environments.

## 4. Add it to the consumer application

The consumer must be a Spring Boot application. In its Groovy `build.gradle`, add Maven Local and the dependency:

```groovy
repositories {
    mavenLocal()
    mavenCentral()
}

dependencies {
    implementation 'com.bologna:annotation-logger:1.0-SNAPSHOT'
}
```

Refresh Gradle dependencies. If the Kotlin consumer does not already enable proxies for Spring components, apply the `org.jetbrains.kotlin.plugin.spring` plugin using the same Kotlin version as the consumer's Kotlin plugin. Annotated methods must be interceptable methods on Spring beans; self-invocations do not pass through the proxy.

Kotlin methods are final by default. A method annotated in an abstract base class must be declared `open` (or be an interface override) so the Spring CGLIB proxy can intercept it. The `kotlin-spring` plugin opens members of Spring-annotated classes, but a concrete `@Service` subclass does not automatically make a final method declared by an unannotated base class overridable.

Without this, CGLIB cannot override the final method, so the call bypasses the advice and can execute directly against the proxy object, whose inherited constructor properties may be uninitialized. This library now detects final `@Loggable` methods on CGLIB proxies during bean creation and reports that the method must be `open`, rather than allowing a later `NullPointerException`.

Then use `@Loggable` on a method. `logLevel` accepts `TRACE`, `DEBUG`, `INFO`, `WARN`, and `ERROR`; `parameters` selects parameters to log and `"ALL"` selects all of them; `showResult` controls whether the return value is included in the log.

## 5. GitHub source code versus an installable artifact

Pushing the source code to a GitHub repository does not publish the JAR as a Maven dependency. To distribute the artifact to other projects, configure publishing to GitHub Packages (which requires authentication to consume) or Maven Central. Until then, each machine consuming the library must have the artifact published to Maven Local.
