---
description: "Use when running EONGW unit tests, analyzing test results, or debugging test failures. Includes test commands and common issues."
argument-hint: "Test type: all, channel, signature, callback, or specific test class name"
agent: "agent"
---

# EONGW Unit Test Runner

Run EONGW unit tests and analyze results.

## Test Commands

**Run all tests with coverage**:
```bash
mvn clean test
```

**Run specific test class**:
```bash
mvn test -Dtest=EongwChannelTest
```

**Run tests with detailed output**:
```bash
mvn test -X
```

**Generate code coverage report**:
```bash
mvn clean test jacoco:report
mvn verify
```

## Test Classes Available

- **EongwChannelTest** - Channel operations, connection flows, error handling
- **SignatureVerifierTest** - Signature generation and verification
- **CallbackUrlManagerTest** - Callback URL registration and validation

## Common Test Issues & Solutions

| Issue | Solution |
|-------|----------|
| "No tests found" | Ensure you're in project root. Check test class names match `*Test.java` |
| Import errors in tests | Run `mvn clean compile` first to resolve classpath |
| Authentication failures | Tests use mock credentials; check FODFIN account setup docs |
| Callback validation failures | Verify URL format (HTTPS, ≤200 chars, system name ≤24 chars) |
| Signature mismatch | Ensure secret matches, test uses SHA-256 with both secret and content |

## Test Analytics

After running tests, analyze:

1. **Coverage**: Which classes need more tests?
2. **Failures**: Which test suites are failing and why?
3. **Performance**: Which tests are slowest?
4. **Patterns**: Are there similar failures across test classes?

## Debugging Failed Tests

```java
// Add debug output to tests
@Test
void debugTest() {
    System.out.println("Test input: " + input);
    System.out.println("Expected: " + expected);
    System.out.println("Actual: " + actual);
    assertEquals(expected, actual);
}
```

Or use `logger.debug()` in implementation classes and run with DEBUG logging enabled.
