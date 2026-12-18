# optimly (Java)

Read-only client for the public [Optimly Brand Index](https://optimly.ai).
Maven coordinates `ai.optimly:optimly`.

Status: **scaffold**. The HTTP client lands next; today the type only exposes
`BASE_URL` and `hello()` so the build is exercisable.

## Development

The host needs Docker and nothing else — no JDK, no Maven, no `~/.m2`:

```sh
make check     # compile and run the tests in the image
make test      # tests only
make shell     # interactive shell in the image
```

Java 25 (current LTS) is pinned in two places that must agree: the base image
and `maven.compiler.release` in `pom.xml`.
