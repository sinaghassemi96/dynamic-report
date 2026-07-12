# dynamic-report

A metadata-driven reporting engine for Spring Boot: define reports as rows in a
couple of database tables, then query and export them over generic REST
endpoints — no per-report code. It ships as a **pluggable library** you drop
into any Spring Boot application; your own JPA entities become reportable
without the library ever referencing them.

## Modules

| Module | What it is |
| --- | --- |
| `dynamic-report-core` | The library. Auto-configured engine, REST endpoints, CSV export, schema changelogs. No `main`, no DB driver. |
| `dynamic-report-example` | A runnable demo wiring the library against sample `Customer` / `Invoice` / `Product` entities. |

## What you get

- `GET /report` — run a report (columns, filters, sorts, paging) → JSON page.
- `GET /metadata` — list the defined reports (for building a picker UI).
- `POST /report/export` → `GET /report/export/{id}/status` → `GET /report/export/{id}/download`
  — start an async CSV export, poll it, download the file. Large result sets are
  streamed in batches so memory stays bounded.
- Optional STOMP websocket pushing export progress to `/topic/exports/{jobId}`.

The interactive report returns one row per root entity (a to-many column comes
back as a nested list). The CSV export **flattens** instead: a to-many column
produces one CSV line per child, with the parent's columns repeated.

## Plugging it into your app

1. **Depend on the library** (and, since Spring Boot 4 split them out, a
   Liquibase runner + your JDBC driver):

   ```xml
   <dependency>
       <groupId>com.sinasys</groupId>
       <artifactId>dynamic-report-core</artifactId>
       <version>1.0-SNAPSHOT</version>
   </dependency>
   <dependency>
       <groupId>org.springframework.boot</groupId>
       <artifactId>spring-boot-liquibase</artifactId>
   </dependency>
   <!-- plus your DB driver, e.g. org.postgresql:postgresql -->
   ```

2. **Include the library's entities and repositories in your JPA scan**, next to
   your own, via the `DynamicReportPackages` marker. This is the only wiring
   required — the engine, endpoints and (opt-in) websocket auto-configure:

   ```java
   @SpringBootApplication
   @EntityScan(basePackageClasses = {DynamicReportPackages.class, MyEntity.class})
   @EnableJpaRepositories(basePackageClasses = {DynamicReportPackages.class, MyRepository.class})
   public class MyApplication { ... }
   ```

   > Keep your application's base package out of `com.sinasys.core` (any normal
   > project package is fine) so scans don't overlap the library's components.

3. **Run the library's schema.** Include its changelog from your Liquibase
   master:

   ```yaml
   databaseChangeLog:
     - include:
         file: db/changelog/dynamic-report/db.changelog-dynamic-report.yaml
   ```

4. **Define a report** by inserting metadata rows (see the seed SQL in the
   verification section of the example, or `mt_metadata` / `mt_metadata_column`).

That's it — `GET /report` now serves your report.

## Configuration

```yaml
dynamic-report:
  export:
    directory: exports        # where generated CSVs are written
  web:
    enabled: true             # expose the REST controllers (default true)
  websocket:
    enabled: false            # push export progress over STOMP (default false;
                              # also add spring-boot-starter-websocket to use it)
```

## Metadata model

- **`mt_metadata`** — one row per report: `report_name` (unique) → `entity_name`
  (the JPA entity name of the report's root, e.g. `Customer`).
- **`mt_metadata_column`** — one row per selectable/filterable column:
  - `report_name` ties it to a report.
  - `logical_name` is what clients pass in `columns` / `filters` / `sorts`.
  - `path` is the full dotted path from the root entity to the field
    (`firstName`, `customer.lastName`, `invoices.invoiceNumber`). More than one
    segment means the leading segments are joined; `join_type` (`INNER`/`LEFT`)
    controls how.
  - `data_type`, `filterable`, `sortable`, `exportable`, `visible` describe the
    column.

## Building

```bash
mvn clean package          # builds the library jar and the example app
```

Run the example against a Postgres reachable at `localhost:5432/reporting`
(see `dynamic-report-example/src/main/resources/application.yml`).
