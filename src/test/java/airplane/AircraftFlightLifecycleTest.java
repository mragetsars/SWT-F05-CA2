package airplane;

import airplane.components.Engine;
import airplane.components.FuelSystem;
import airplane.components.LandingGear;
import airplane.components.NavigationSystem;
import airplane.exceptions.FlightException;
import airplane.models.FlightStatus;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

class AircraftFlightLifecycleTest {
    @Test
    void givenOneAircraft_whenTwoFlightsLeaveFuelBelowMinimum_thenThirdDepartureIsRejected() {
        FlightFixture flight = flightWithFuel(100.0, 40.0);
        assertOnGround(flight, FlightStatus.GROUNDED, 100.0);

        flight.aircraft().prepareForTakeoff();
        assertOnGround(flight, FlightStatus.READY, 100.0);
        flight.aircraft().takeOff();
        assertAirborne(flight, 100.0);

        flight.aircraft().cruise(35.0);
        flight.aircraft().cruise(25.0);
        assertAirborne(flight, 40.0);
        flight.aircraft().land();
        assertOnGround(flight, FlightStatus.LANDED, 40.0);

        flight.aircraft().prepareForTakeoff();
        assertOnGround(flight, FlightStatus.READY, 40.0);
        flight.aircraft().takeOff();
        assertAirborne(flight, 40.0);
        flight.aircraft().cruise(10.0);
        flight.aircraft().cruise(5.0);
        assertAirborne(flight, 25.0);
        flight.aircraft().land();

        assertThrows(FlightException.class, flight.aircraft()::prepareForTakeoff);
        assertOnGround(flight, FlightStatus.LANDED, 25.0);
    }

    @Test
    void givenRealEngineFailureAfterCruising_whenAircraftContinues_thenItLandsWithoutMoreFuel() {
        FlightFixture flight = inFlightWithFuel(100.0, 40.0);
        flight.aircraft().cruise(10.0);
        flight.engine().fail();

        flight.aircraft().cruise(5.0);

        assertOnGround(flight, FlightStatus.LANDED, 90.0);
        assertFalse(flight.engine().isOperational());
    }

    @Test
    void givenEmptyTank_whenAircraftCruisesAgain_thenItMakesAnEmergencyLanding() {
        FlightFixture flight = inFlightWithFuel(100.0, 40.0);
        flight.aircraft().cruise(100.0);
        assertAirborne(flight, 0.0);

        FlightException thrown = assertThrows(FlightException.class,
                () -> flight.aircraft().cruise(1.0));

        assertInstanceOf(IllegalStateException.class, thrown.getCause());
        assertOnGround(flight, FlightStatus.LANDED, 0.0);
    }

    @Test
    void givenEngineFailsAfterPreparation_whenTakeoffIsAttempted_thenFlightIsAborted() {
        FlightFixture flight = flightWithFuel(100.0, 40.0);
        flight.aircraft().prepareForTakeoff();
        flight.engine().fail();

        FlightException thrown = assertThrows(FlightException.class,
                flight.aircraft()::takeOff);

        assertInstanceOf(IllegalStateException.class, thrown.getCause());
        assertOnGround(flight, FlightStatus.ABORTED, 100.0);
        assertFalse(flight.engine().isOperational());
    }

    @Test
    void givenEngineFailsAfterNormalLanding_whenDepartureIsPrepared_thenItStaysLanded() {
        FlightFixture flight = inFlightWithFuel(100.0, 40.0);
        flight.aircraft().land();
        flight.engine().fail();

        assertThrows(FlightException.class, flight.aircraft()::prepareForTakeoff);

        assertOnGround(flight, FlightStatus.LANDED, 100.0);
        assertFalse(flight.engine().isOperational());
    }

    @Test
    void givenFuelDropsBelowTakeoffReserve_whenAircraftLands_thenItCannotDepartAgain() {
        FlightFixture flight = inFlightWithFuel(100.0, 40.0);
        flight.aircraft().cruise(75.0);
        flight.aircraft().land();

        assertThrows(FlightException.class, flight.aircraft()::prepareForTakeoff);

        assertOnGround(flight, FlightStatus.LANDED, 25.0);
    }

    @Test
    void givenRouteClosesInFlight_whenAircraftLands_thenNextPreparationIsRejected() {
        FlightFixture flight = inFlightWithFuel(100.0, 40.0);
        flight.navigationSystem().setRouteAvailable(false);

        flight.aircraft().land();
        assertThrows(FlightException.class, flight.aircraft()::prepareForTakeoff);

        assertOnGround(flight, FlightStatus.LANDED, 100.0);
        assertFalse(flight.navigationSystem().isRouteAvailable());
    }

    @Test
    void givenRouteReopens_whenPreparationIsRetried_thenAircraftBecomesReady() {
        FlightFixture flight = flightWithFuel(100.0, 40.0);
        flight.navigationSystem().setRouteAvailable(false);

        assertThrows(FlightException.class, flight.aircraft()::prepareForTakeoff);
        flight.navigationSystem().setRouteAvailable(true);
        flight.aircraft().prepareForTakeoff();

        assertOnGround(flight, FlightStatus.READY, 100.0);
    }

    @Test
    void givenFuelFailureCausesEmergencyLanding_whenFuelReserveIsSufficient_thenAircraftCanFlyAgain() {
        FlightFixture flight = inFlightWithFuel(40.0, 40.0);

        FlightException thrown = assertThrows(FlightException.class,
                () -> flight.aircraft().cruise(41.0));

        assertInstanceOf(IllegalStateException.class, thrown.getCause());
        assertOnGround(flight, FlightStatus.LANDED, 40.0);
        flight.aircraft().prepareForTakeoff();
        flight.aircraft().takeOff();
        flight.aircraft().cruise(1.0);
        flight.aircraft().land();

        assertOnGround(flight, FlightStatus.LANDED, 39.0);
    }

    @Test
    void givenClosedRouteDuringFlight_whenFuelFailureTriggersEmergencyLanding_thenLandingSucceeds() {
        FlightFixture flight = inFlightWithFuel(40.0, 40.0);
        flight.navigationSystem().setRouteAvailable(false);

        FlightException thrown = assertThrows(FlightException.class,
                () -> flight.aircraft().cruise(41.0));

        assertInstanceOf(IllegalStateException.class, thrown.getCause());
        assertThrows(FlightException.class, flight.aircraft()::prepareForTakeoff);
        assertOnGround(flight, FlightStatus.LANDED, 40.0);
        assertFalse(flight.navigationSystem().isRouteAvailable());
    }

    @Test
    void givenFuelWasConsumedBeforeTheComponentFailed_whenEmergencyLandingCompletes_thenConsumedFuelRemainsRecorded() {
        FuelSystem fuelSystem = spy(new FuelSystem(40.0, 40.0));
        FlightFixture flight = createFlight(new Engine(), fuelSystem);
        flight.aircraft().prepareForTakeoff();
        flight.aircraft().takeOff();
        IllegalStateException failure = new IllegalStateException("Consumption was interrupted");
        doAnswer(invocation -> {
            invocation.callRealMethod();
            throw failure;
        }).when(fuelSystem).consumeFuel(5.0);

        FlightException thrown = assertThrows(FlightException.class,
                () -> flight.aircraft().cruise(5.0));

        assertSame(failure, thrown.getCause());
        assertThrows(FlightException.class, flight.aircraft()::prepareForTakeoff);
        assertOnGround(flight, FlightStatus.LANDED, 35.0);
    }

    @Test
    void givenEngineFailureTriggersEmergencyLanding_whenDepartureIsPrepared_thenAircraftStaysLanded() {
        FlightFixture flight = inFlightWithFuel(40.0, 40.0);
        flight.engine().fail();

        flight.aircraft().cruise(1.0);

        assertThrows(FlightException.class, flight.aircraft()::prepareForTakeoff);
        assertOnGround(flight, FlightStatus.LANDED, 40.0);
        assertFalse(flight.engine().isOperational());
    }

    @Test
    void givenEngineStopFailsAfterGearDeploys_whenLandingIsRetried_thenAircraftLands() {
        Engine engine = spy(new Engine());
        FlightFixture flight = createFlight(engine, new FuelSystem(100.0, 40.0));
        flight.aircraft().prepareForTakeoff();
        flight.aircraft().takeOff();
        assertAirborne(flight, 100.0);
        IllegalStateException failure = new IllegalStateException("Temporary engine stop fault");
        doThrow(failure).doCallRealMethod().when(engine).stop();

        IllegalStateException thrown = assertThrows(IllegalStateException.class,
                flight.aircraft()::land);

        assertSame(failure, thrown);
        assertEquals(FlightStatus.IN_FLIGHT, flight.aircraft().getStatus());
        assertTrue(flight.landingGear().isDeployed(), "gear deployed before the stop fault");
        assertTrue(engine.isRunning(), "engine running after the failed stop");

        flight.aircraft().emergencyLand();

        assertOnGround(flight, FlightStatus.LANDED, 100.0);
        verify(engine, times(2)).stop();
    }

    private static FlightFixture flightWithFuel(double initialFuel, double minimumTakeoffFuel) {
        return createFlight(new Engine(), new FuelSystem(initialFuel, minimumTakeoffFuel));
    }

    private static FlightFixture inFlightWithFuel(double initialFuel, double minimumTakeoffFuel) {
        FlightFixture flight = flightWithFuel(initialFuel, minimumTakeoffFuel);
        flight.aircraft().prepareForTakeoff();
        flight.aircraft().takeOff();
        return flight;
    }

    private static FlightFixture createFlight(Engine engine, FuelSystem fuelSystem) {
        LandingGear landingGear = new LandingGear();
        NavigationSystem navigationSystem = new NavigationSystem("Destination");
        Aircraft aircraft = new Aircraft(engine, fuelSystem, landingGear, navigationSystem);
        return new FlightFixture(aircraft, engine, fuelSystem, landingGear, navigationSystem);
    }

    private static void assertOnGround(
            FlightFixture flight, FlightStatus expectedStatus, double expectedFuel) {
        assertEquals(expectedStatus, flight.aircraft().getStatus(), "aircraft status");
        assertEquals(expectedFuel, flight.fuelSystem().getRemainingFuel(), "remaining fuel");
        assertFalse(flight.engine().isRunning(), "engine running");
        assertTrue(flight.landingGear().isDeployed(), "gear deployed");
    }

    private static void assertAirborne(FlightFixture flight, double expectedFuel) {
        assertEquals(FlightStatus.IN_FLIGHT, flight.aircraft().getStatus(), "aircraft status");
        assertEquals(expectedFuel, flight.fuelSystem().getRemainingFuel(), "remaining fuel");
        assertTrue(flight.engine().isRunning(), "engine running");
        assertFalse(flight.landingGear().isDeployed(), "gear deployed");
    }

    private record FlightFixture(
            Aircraft aircraft,
            Engine engine,
            FuelSystem fuelSystem,
            LandingGear landingGear,
            NavigationSystem navigationSystem) {
    }
}
