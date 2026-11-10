package airplane;

import airplane.components.Engine;
import airplane.components.FuelSystem;
import airplane.components.LandingGear;
import airplane.components.NavigationSystem;
import airplane.exceptions.FlightException;
import airplane.models.FlightStatus;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verifyNoInteractions;

class AircraftStateTransitionTest {
    @ParameterizedTest(name = "{0}")
    @MethodSource("prohibitedCommands")
    void givenFlightStatus_whenCommandIsForbidden_thenItIsRejectedWithoutSideEffects(
            RejectedCommand testCase) {
        FlightFixture fixture = testCase.fixtureFactory().get();
        FlightSnapshot before = fixture.snapshot();
        assertEquals(testCase.startingStatus(), before.status(), "fixture status");
        clearInvocations(fixture.engine(), fixture.fuelSystem(),
                fixture.landingGear(), fixture.navigationSystem());

        assertThrows(FlightException.class,
                () -> testCase.operation().accept(fixture.aircraft()), testCase::toString);

        verifyNoInteractions(fixture.engine(), fixture.fuelSystem(),
                fixture.landingGear(), fixture.navigationSystem());
        assertEquals(before, fixture.snapshot(), testCase::toString);
    }

    private static Stream<RejectedCommand> prohibitedCommands() {
        return Stream.of(
                new RejectedCommand(FlightStatus.GROUNDED, "takeOff",
                        AircraftStateTransitionTest::groundedFixture,
                        Aircraft::takeOff),
                new RejectedCommand(FlightStatus.GROUNDED, "cruise",
                        AircraftStateTransitionTest::groundedFixture,
                        aircraft -> aircraft.cruise(1.0)),
                new RejectedCommand(FlightStatus.GROUNDED, "land",
                        AircraftStateTransitionTest::groundedFixture,
                        Aircraft::land),
                new RejectedCommand(FlightStatus.GROUNDED, "emergencyLand",
                        AircraftStateTransitionTest::groundedFixture,
                        Aircraft::emergencyLand),

                new RejectedCommand(FlightStatus.READY, "prepareForTakeoff",
                        AircraftStateTransitionTest::readyFixture,
                        Aircraft::prepareForTakeoff),
                new RejectedCommand(FlightStatus.READY, "cruise",
                        AircraftStateTransitionTest::readyFixture,
                        aircraft -> aircraft.cruise(1.0)),
                new RejectedCommand(FlightStatus.READY, "land",
                        AircraftStateTransitionTest::readyFixture,
                        Aircraft::land),
                new RejectedCommand(FlightStatus.READY, "emergencyLand",
                        AircraftStateTransitionTest::readyFixture,
                        Aircraft::emergencyLand),

                new RejectedCommand(FlightStatus.IN_FLIGHT, "prepareForTakeoff",
                        AircraftStateTransitionTest::inFlightFixture,
                        Aircraft::prepareForTakeoff),
                new RejectedCommand(FlightStatus.IN_FLIGHT, "takeOff",
                        AircraftStateTransitionTest::inFlightFixture,
                        Aircraft::takeOff),

                new RejectedCommand(FlightStatus.LANDED, "takeOff",
                        AircraftStateTransitionTest::landedFixture,
                        Aircraft::takeOff),
                new RejectedCommand(FlightStatus.LANDED, "cruise",
                        AircraftStateTransitionTest::landedFixture,
                        aircraft -> aircraft.cruise(1.0)),
                new RejectedCommand(FlightStatus.LANDED, "land",
                        AircraftStateTransitionTest::landedFixture,
                        Aircraft::land),
                new RejectedCommand(FlightStatus.LANDED, "emergencyLand",
                        AircraftStateTransitionTest::landedFixture,
                        Aircraft::emergencyLand),

                new RejectedCommand(FlightStatus.ABORTED, "prepareForTakeoff",
                        AircraftStateTransitionTest::abortedFixture,
                        Aircraft::prepareForTakeoff),
                new RejectedCommand(FlightStatus.ABORTED, "takeOff",
                        AircraftStateTransitionTest::abortedFixture,
                        Aircraft::takeOff),
                new RejectedCommand(FlightStatus.ABORTED, "cruise",
                        AircraftStateTransitionTest::abortedFixture,
                        aircraft -> aircraft.cruise(1.0)),
                new RejectedCommand(FlightStatus.ABORTED, "land",
                        AircraftStateTransitionTest::abortedFixture,
                        Aircraft::land),
                new RejectedCommand(FlightStatus.ABORTED, "emergencyLand",
                        AircraftStateTransitionTest::abortedFixture,
                        Aircraft::emergencyLand));
    }

    private static FlightFixture groundedFixture() {
        Engine engine = spy(new Engine());
        FuelSystem fuelSystem = spy(new FuelSystem(100.0, 40.0));
        LandingGear landingGear = spy(new LandingGear());
        NavigationSystem navigationSystem = spy(new NavigationSystem("Destination"));
        Aircraft aircraft = new Aircraft(engine, fuelSystem, landingGear, navigationSystem);
        return new FlightFixture(aircraft, engine, fuelSystem, landingGear, navigationSystem);
    }

    private static FlightFixture readyFixture() {
        FlightFixture fixture = groundedFixture();
        fixture.aircraft().prepareForTakeoff();
        return fixture;
    }

    private static FlightFixture inFlightFixture() {
        FlightFixture fixture = readyFixture();
        fixture.aircraft().takeOff();
        return fixture;
    }

    private static FlightFixture landedFixture() {
        FlightFixture fixture = inFlightFixture();
        fixture.aircraft().land();
        return fixture;
    }

    private static FlightFixture abortedFixture() {
        FlightFixture fixture = readyFixture();
        fixture.engine().fail();
        assertThrows(FlightException.class, fixture.aircraft()::takeOff);
        return fixture;
    }

    private record RejectedCommand(
            FlightStatus startingStatus,
            String commandName,
            Supplier<FlightFixture> fixtureFactory,
            Consumer<Aircraft> operation) {
        @Override
        public String toString() {
            return commandName + " is rejected while " + startingStatus;
        }
    }

    private record FlightFixture(
            Aircraft aircraft,
            Engine engine,
            FuelSystem fuelSystem,
            LandingGear landingGear,
            NavigationSystem navigationSystem) {
        private FlightSnapshot snapshot() {
            return new FlightSnapshot(
                    aircraft.getStatus(),
                    engine.isOperational(),
                    engine.isRunning(),
                    fuelSystem.getRemainingFuel(),
                    landingGear.isDeployed(),
                    navigationSystem.isRouteAvailable());
        }
    }

    private record FlightSnapshot(
            FlightStatus status,
            boolean engineOperational,
            boolean engineRunning,
            double remainingFuel,
            boolean landingGearDeployed,
            boolean routeAvailable) {
    }
}
