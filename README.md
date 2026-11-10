# Airplane Simulator

1. A new aircraft starts in `GROUNDED` state.
2. `prepareForTakeoff()` checks that the engine is operational, enough fuel is
   available, and a route is available. On success, the state becomes `READY`.
3. `takeOff()` starts the engine, retracts the landing gear, and changes the
   state to `IN_FLIGHT`.
4. `cruise(amount)` consumes fuel. If the engine is no longer operational, the
   aircraft makes an emergency landing. A fuel-consumption failure also causes
   an emergency landing and is reported as a `FlightException`.
5. `land()` and `emergencyLand()` deploy the landing gear, stop the engine,
   and change the state to `LANDED`.

An invalid lifecycle operation (for example, calling `takeOff()` before
preparation) throws `FlightException`.

- `FlightException` is an unchecked exception.
- `IllegalArgumentException` is used for invalid numeric input.
- `Engine.fail()` can simulate an engine failure during a flight.
- `NavigationSystem.setRouteAvailable(...)` can change route availability.
- Mockito and JUnit 5 dependencies are already configured with test scope in `pom.xml`.

## Run the tests

Use Maven with JDK 17 or 21 from the project root.

```sh
mvn clean test
```

Each test starts with a fresh fixture. Test names state the starting condition,
action, and expected result. Parameterized tests exercise the status matrix and
input boundaries as separate cases.

| Behavior | Test suite |
| --- | --- |
| Preflight decisions, takeoff and landing command order, and injected component faults | [AircraftTest](src/test/java/airplane/AircraftTest.java) |
| All 19 forbidden commands across the five flight statuses | [AircraftStateTransitionTest](src/test/java/airplane/AircraftStateTransitionTest.java) |
| Two flights on one aircraft, fuel and route changes, and emergency recovery with real components | [AircraftFlightLifecycleTest](src/test/java/airplane/AircraftFlightLifecycleTest.java) |
| Required aircraft dependencies | [AircraftConstructorTest](src/test/java/airplane/AircraftConstructorTest.java) |
| Fuel boundaries, engine health, gear position, and navigation inputs | [Component tests](src/test/java/airplane/components) |

| Mockito API | Role in the tests |
| --- | --- |
| `mock()` | Supplies fresh engine, fuel system, landing gear, and navigation doubles for the aircraft unit tests. |
| `when()` and `thenReturn()` | Stub component responses to set up conditions such as insufficient fuel. |
| `thenThrow()` | Simulates a failed navigation lookup and lets the test check that the aircraft stays grounded. |
| `verify()` and `times()` | Check commands and call counts, such as rechecking all preflight conditions after landing. |
| `any(Double.class)` | Matches any amount passed to `consumeFuel(double)`. The typed matcher supplies a zero value that Java can unbox. |
| `doNothing()` | Lets the first void fuel-consumption call succeed before `doThrow()` makes the next one fail. |
| `reset()` | Clears the engine's stubs and invocation history within the engine-failure scenario. The same injected engine then reports a failure during cruise. |
