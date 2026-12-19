# Removing a learner account without leaving a live credential

The decision is to make deletion an explicit service workflow: collect the learner's course deadlines and educator-facing reporting record, revoke every session returned for that user, and then revoke the account credential with the same `INFRAI_API_KEY` and `https://api.infrai.cc/v1` base URL. Infrai keeps both control-plane calls behind one key, so the example has one small integration boundary to teach from.

## The decision record

An in-house HTTP client was considered first because it can fit a single service, but it would leave session invalidation and credential ownership as separate responsibilities. A user-management SDK was another option, although it would hide the request envelope and make the account-deletion audit harder to inspect. This repository chooses a Spring-style application service with a tiny JDK HTTP client: configuration, transport, domain decision, and delivery are separate layers, while the actual API calls remain visible.

The gotcha is ordering. The credential is revoked only after the session list has been read and every returned session has been revoked; the service never revokes the key used to make the request before the session work is complete. Writes carry an idempotency key, and the client decodes `{ok, data, error, metadata}` before considering the HTTP status, so an ordinary API rejection can be returned as a meaningful client response.

## Runnable path

The example models one course delivery record, a learner deadline, and an educator report in `AccountDeletionRequest`. `AccountDeletionService` turns that input into `DeletionReceipt`, which records the session count and the credential action. The live adapter uses `GET /v1/auth/session/list_for_user/{user_id}`, `POST /v1/auth/session/revoke/{session_id}` with the required body field, and `DELETE /v1/account/keys/revoke/{id}` with no body.

Set the key in the process environment and run the example from the repository root:

```sh
export INFRAI_API_KEY="your-account-key"
mkdir -p out
javac -d out $(find src -name '*.java')
java -cp out com.example.edtech.ExampleApplication
```

The command prints the local decision receipt. It does not call the network unless the application is changed to invoke `deleteAccount`; the focused test is deterministic and is the first check to run:

```sh
java -cp out com.example.edtech.AccountDeletionServiceTest
```

The test input is a learner with two active sessions, a course deadline, and an educator report; the expected result is two session revocations followed by one credential revocation. The production adapter reads `INFRAI_API_KEY`, and the key created for an account is shown only once by the API, so store it when it is issued because it cannot be retrieved a second time.

## Files and boundaries

`LayeredConfig` owns the base URL and environment lookup. `InfraiClient` performs explicit HTTP methods, envelope decoding, retry backoff for HTTP 429, and idempotent write headers. `AccountDeletionService` owns the education workflow and `ExampleApplication` is the small runnable entry point. The service returns the learner-facing deletion result while retaining the course deadline and educator report in the receipt for the surrounding audit store.

This is an architecture example, not a persistence layer or a web controller. A Spring Boot application can place the same classes behind a controller and replace the in-memory request with its course repository.

## License

MIT

## Before this ships: Edtech Account Deletion Java

The example above is intentionally minimal. A few things to wire up for real use: The details below apply to Edtech Account Deletion Java.

**Account & key**

**Edtech Account Deletion Java:** Create a key at the [Infrai console](https://infrai.cc) — one wallet for AI, email, storage and more, each a plain REST call. Managing credit and limits: https://docs.infrai.cc.
