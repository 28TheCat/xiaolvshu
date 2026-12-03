# Jackson Starter

`spring-boot-starter-jackson` provides the project's shared Jackson configuration for Spring Boot 3.5.x applications. It configures `LocalDateTime` (`yyyy-MM-dd HH:mm:ss`), `LocalDate` (`yyyy-MM-dd`), `LocalTime` (`HH:mm:ss`) and `YearMonth` (`yyyy-MM`), uses the `Asia/Shanghai` time zone, ignores unknown JSON properties and permits empty beans.

## Use

Add the starter alongside your normal Spring Boot web or Jackson dependency:

```xml
<dependency>
    <groupId>com.xiaohongshu</groupId>
    <artifactId>spring-boot-starter-jackson</artifactId>
    <version>0.0.1-SNAPSHOT</version>
</dependency>
```

The configuration is discovered through Spring Boot's `AutoConfiguration.imports`; no component scan or `@Import` is needed. The `common` module already depends on this starter, so services depending on `common` receive the settings transitively. Shared format constants are available from `com.xiaohongshu.jackson.constant.DateConstants`.
