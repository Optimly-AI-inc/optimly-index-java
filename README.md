# optimly (Java)

Client for the public [Optimly Brand Index](https://optimly.ai).
Maven coordinates `ai.optimly:optimly`.

Status: **MVP**. The index reads are anonymous HTTP `GET`s; BrandComm is the one
write surface, and its token is the only credential.

Contract: [llms.txt](https://optimly.ai/llms.txt) (the canonical description
of the public surface) and [public-data](https://optimly.ai/docs/public-data).

## Install

```xml
<dependency>
  <groupId>ai.optimly</groupId>
  <artifactId>optimly</artifactId>
  <version>0.0.1</version>
</dependency>
```

## Functions

```java
import ai.optimly.BrandIndexClient;

BrandIndexClient.getLlmsTxt();                      // the site contract
BrandIndexClient.query("stripe");                  // text search over published sections
BrandIndexClient.queryByUUID(brandId);             // identity lookup by UUID
BrandIndexClient.queryBySlug("stripe");            // identity lookup by slug
BrandIndexClient.getBrandJson("stripe");           // Brand Profile (or disambiguation) JSON
BrandIndexClient.getBrandLlmsTxt("stripe");        // per-brand markdown twin
BrandIndexClient.getBrandcommLlmsTxt();            // BrandComm instructions
BrandIndexClient.createBrandcomm(brandId, "Hi");   // start a conversation -> token
BrandIndexClient.getBrandcomm(token);              // read a thread
BrandIndexClient.postBrandcomm(token, "Reply", true);  // reply / close
```

## Parity

This repo is one of five clients:
[Python](https://github.com/Optimly-AI-inc/optimly-index-python) ·
[TypeScript](https://github.com/Optimly-AI-inc/optimly-index-typescript) ·
[Go](https://github.com/Optimly-AI-inc/goptimly) ·
[Rust](https://github.com/Optimly-AI-inc/optimly-index-rust) ·
[Java](https://github.com/Optimly-AI-inc/optimly-index-java).
**A change to one must be applied to all five** — same function set, arguments,
and request shape.

## Development

The host needs Docker and nothing else — no JDK, no Maven, no `~/.m2`:

```sh
make check     # compile and run the tests in the image
make test      # tests only
make shell     # interactive shell in the image
```

Java 25 (current LTS) is pinned in two places that must agree: the base image
and `maven.compiler.release` in `pom.xml`.
