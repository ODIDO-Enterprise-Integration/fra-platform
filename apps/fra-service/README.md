# fra-service

Quarkus REST service for `fra-platform`.

This module is a starter skeleton. It contains the module layout, shared platform dependencies,
runtime configuration, and an application startup test; feature logic will be added separately.

## Package layout

- `client` — outbound REST clients and client models
- `config` and `constants` — service configuration and constants
- `exception` — service-specific exceptions and exception mappers
- `v1.controller` — REST resources
- `v1.dto.request`, `v1.dto.response`, and `v1.dto.backend` — API and backend models
- `v1.mapper` — mapping logic
- `v1.service` — orchestration logic
- `v1.validator` — API and business validation

Run the complete monorepo build from the repository root:

```powershell
.\apps\fra-service\mvnw.cmd clean verify
```
