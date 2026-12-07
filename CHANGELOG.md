# Change Log

All notable changes to this project are documented in this file.

## Releases

## Unreleased

- Added the xtras/call-history function to expose the history of mock invocations.
- Improved documentation.

## 0.13.0 - 2026-10-07

- Added `xtras/calls-ordered?` to validate whether mock functions were called in
  the specified order.

## 0.12.0 - 2026-09-16

- Added `xtras/reify-with` to produce objects implementing a protocol that can
  be conveniently configured with stubs and expectations.

## 0.11.0 - 2026-08-26

- Fixed race condition in `return-in-order` which could cause values to be
  returned repeatedly or out of order.
- Added `verifying-eventually` macro to facilitate the test of asynchronous
  flows: expectations are repeatedly verified up to the specified number of
  attempts, which separated by a specified interval.

## 0.10.0 - 2026-03-09

- Fixed `clj-test` macros so all `providing` and `verifying` forms in the same
  test body are applied.
- Both `providing` and `verifying` now fail at compile-time when bindings are
  malformed (instead of silently truncating trailing values).
- Fixed compile-time errors in `mfn/deftest` and `mfn/testing` in the presence
  of non-list body forms.
- Fixed non-deterministic behavior when multiple mocking rules are specified for
  the same function.

## 0.9.2 - 2026-02-22

- Fixed release to Clojars.

## 0.9.1 - 2026-02-21

- Fixed argument matching so collection-valued arguments are treated as single
  call arguments in `providing` and `verifying`.
- Fixed multiple matchers so type-mismatched values produce a non-match instead
  of causing exceptions.

## 0.9.0 - 2025-07-25

- Added support for matching a single matcher against all remaining call
  arguments.
- Added presence matchers: some, null.
- Improved documentation.

## 0.8.0 - 2025-07-07

- Added support for returning different return values at each mock invocation.

## 0.7.0 - 2025-04-25

- Added explicit support for mocks that invoke the original implementation.
- Added support for mocks that throw exceptions when invoked.

## 0.6.0 - 2025-04-14

- Added support for mocks that invoke functions instead of returning fixed
  values.
- Changed verify so that the evaluated body is returned it (as providing does).

## 0.5.0 - 2025-03-10

- Added support for mocking private functions.

## 0.4.0 - 2025-03-04

- Added collection matchers.
- Added boolean matchers.
- Added new numeric matcher: between.
- Added logical operators for matchers.
- Removed prefixes from matcher names.

## 0.3.0 - 2025-02-21

- Improved documentation formatting.
- Renamed `mockfn.macros` to `mockfn.plain`.
- Made matchers more readable and explicit in error messages.
- Added predicate matcher.

## 0.2.0 - 2025-02-18

- Added string matchers.
- Improved documentation.

## 0.1.0 - 2025-01-04

- Added function stubs.
- Added call verification.
- Added argument matchers.
- Added syntax sugar for `clojure.test`.
