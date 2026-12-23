# fra-service

Quarkus REST service for `fra-platform`.

This module implements the FRA multibrand usage-and-locations API.

## API

`POST /fra/api/v1/brands/usage-and-locations` (`BrandController`) validates the request body, queries
NAC through Tyk, maps the returned IMSI history into the FRA XML request, and invokes the Oracle
stored function. A successful request returns HTTP 204 with `{}`. An empty NAC array is valid and
still results in an FRA invocation with no `IMSIList` elements.

The xAPI headers are validated by the platform headers extension. `xAPI-transactionID` is
additionally required (and is not generated) through `quarkus.odido.headers.validation.required`;
it is forwarded unchanged to NAC. Any non-zero FRA result code is returned as HTTP 422 with the FRA
text; FRA database timeouts and technical failures map to HTTP 504 and 500.

## FRA database access

`fra-platform-common` provides the Oracle stored-function repository used by services in this
platform. Configure `FRA_JDBC_URL`, `FRA_DB_USERNAME`, and `FRA_DB_PASSWORD` through the runtime
environment; do not commit database credentials. The stored function defaults to
`BENLFR01.PKG_XML_INTERFACE.F_RECEIVE_MESSAGE`, and its statement timeout defaults to 180 seconds.
The repository sends and receives CLOB XML and logs request metadata only, not payloads.

The FRA call has side effects and must not be retried automatically after a timeout.

## Tyk/NAC configuration

Configure `NAC_TYK_BASE_URL` as the NAC backend base URL through Tyk. The `tyk.backends.nac.*`
settings configure the shared Tyk client, including timeouts and response-body logging. The NAC path
is configured in `ApiConstants`; confirm that it matches the deployed gateway route.
The Tyk client service adds structured outbound/inbound logging, response masking, and bounded
resilience. NAC requests use OAuth2 client credentials; the token provider caches the token and adds
it as a bearer authorization header. The shared token endpoint is configured by
`fra.auth.token.url` and defaults to the Portal Tyk token URL; override it with `FRA_AUTH_TOKEN_URL`.

NAC Tyk calls use the named `nac` TLS configuration in every profile. The truststore and client
The CA truststore is at `src/main/resources/certs/odido-internal-truststore.p12`; override its path
with `NAC_TYK_TRUST_STORE_FILE` if needed. The client keystore contains a private key and must be
provided as an external file through `NAC_TYK_KEY_STORE_FILE`; do not package or commit it. Set
`NAC_TYK_TRUST_STORE_PASSWORD` and `NAC_TYK_KEY_STORE_PASSWORD` in the runtime environment or secret
store. Trust validation and HTTPS hostname verification remain enabled.

NAC credentials and scope are configured separately under `fra.nac.auth.*` using
`NAC_AUTH_CLIENT_ID`, `NAC_AUTH_CLIENT_SECRET`, and `NAC_AUTH_SCOPE`.
`NAC_AUTH_CLIENT_ID` and `NAC_AUTH_CLIENT_SECRET` are read from the runtime environment and
must not be committed to source. For local development, export them in the shell or use an ignored
`.env` file/direnv. For deployed environments, follow the Portal pattern: keep environment-specific
values in AWS and inject them into the workload through Kubernetes ExternalSecrets. This repository
defines the environment-variable contract; the deployment/secret-store mapping must be provisioned
in the deployment environment.

## Package layout

- `client` — outbound REST clients and client models
- `config` and `constants` — service configuration and constants
- `exception` — service-specific exceptions and exception mappers
- `repository` — database access
- `v1.controller` — REST resources
- `client.model.request` and `client.model.response` — backend (NAC) request and response models
- `v1.dto.request` and `v1.dto.response` — API models
- `v1.mapper` and `v1.mapper.impl` — FRA request/response mapper contract and implementation
- `v1.service` — orchestration logic
- `v1.validator` — API and business validation

Run the complete monorepo build from the repository root:

```powershell
.\apps\fra-service\mvnw.cmd clean verify
```
