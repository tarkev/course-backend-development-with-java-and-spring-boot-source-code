# Backend Engineering with Java & Spring Boot: source code

Source code for the Tarkev course
[*Backend Engineering with Java & Spring Boot*](https://tarkev.com/o/tarkev/courses/backend-engineering-with-java-and-spring-boot?lang=en).

The course builds one application, an order management backend, and each folder holds the complete
application as it stands after that module. Modules 1 and 2 cover requirements and design, so the
code starts at module 3.

| After module | Project |
| --- | --- |
| 3. Building the Spring Boot Application | [`code/module-03`](code/module-03) |
| 4. Domain Modeling | [`code/module-04`](code/module-04) |
| 5. Building REST APIs | [`code/module-05`](code/module-05) |
| 6. Persistence with PostgreSQL | [`code/module-06`](code/module-06) |
| 7. Implementing Business Workflows | [`code/module-07`](code/module-07) |
| 8. Authentication and Authorization | [`code/module-08`](code/module-08) |
| 9. Working with External Services | [`code/module-09`](code/module-09) |
| 10. Backend Testing in Practice | [`code/module-10`](code/module-10) |
| 11. Production Observability | [`code/module-11`](code/module-11) |
| 12. Shipping Software | [`code/module-12`](code/module-12) |
| 13. Handling a Production Incident | [`code/module-13`](code/module-13) |
| 14. Handling a Production Change Request | [`code/module-14`](code/module-14) |

## Run a project

You need JDK 21, and Docker from module 6 on. Each project includes the Gradle wrapper, so you don't
need to install Gradle. Every project's own README lists its commands. For example, after module 7:

```bash
cd code/module-07
docker compose up -d --wait
./gradlew bootRun --args='--spring.profiles.active=local'
```

The projects use the same ports, so run `docker compose down` in one folder before you start another.

The passwords in these projects, such as `local-only`, are for running on your own machine. Never use
them anywhere else.
