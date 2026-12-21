# fra-platform

Quarkus monorepo for FRA services.

## Structure

- `apps/fra-service` — FRA REST service
- `libs/common` — shared code for FRA modules

## Build and test

Requires Java 25 and access to the internal Odido Maven artifacts.

From the repository root, run:

```powershell
.\apps\fra-service\mvnw.cmd clean verify
```

The Maven wrapper is pinned to Maven 3.9.12, matching the portal platform wrapper.
