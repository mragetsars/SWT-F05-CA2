package airplane;

import airplane.components.Engine;
import airplane.components.FuelSystem;
import airplane.components.LandingGear;
import airplane.components.NavigationSystem;
import airplane.exceptions.FlightException;
import airplane.models.FlightStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InOrder;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.stubbing.Answer;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AircraftTest {
    private Engine engine;
    private FuelSystem fuelSystem;
    private LandingGear landingGear;
    private NavigationSystem navigationSystem;
    private Aircraft aircraft;

    @BeforeEach
    void setUp() {
        engine = mock(Engine.class);
        fuelSystem = mock(FuelSystem.class);
        landingGear = mock(LandingGear.class);
        navigationSystem = mock(NavigationSystem.class);
        aircraft = new Aircraft(engine, fuelSystem, landingGear, navigationSystem);
    }

    @Nested
    class PreflightTests {
        @Test
        void givenHealthyGroundedAircraft_whenAllChecksPass_thenAircraftIsReady() {
            allowTakeoff();

            aircraft.prepareForTakeoff();

            assertEquals(FlightStatus.READY, aircraft.getStatus());
            verify(engine).isOperational();
            verify(fuelSystem).hasEnoughFuel();
            verify(navigationSystem).isRouteAvailable();
            verify(engine, never()).start();
            verify(landingGear, never()).retract();
        }

        @Test
        void givenGroundedAircraft_whenEngineIsInoperable_thenPreparationIsRejected() {
            when(engine.isOperational()).thenReturn(false);

            assertThrows(FlightException.class, aircraft::prepareForTakeoff);

            assertEquals(FlightStatus.GROUNDED, aircraft.getStatus());
            verifyNoInteractions(fuelSystem, navigationSystem, landingGear);
            verify(engine, never()).start();
        }

        @Test
        void givenGroundedAircraft_whenFuelIsInsufficient_thenPreparationIsRejected() {
            when(engine.isOperational()).thenReturn(true);
            when(fuelSystem.hasEnoughFuel()).thenReturn(false);

            assertThrows(FlightException.class, aircraft::prepareForTakeoff);

            assertEquals(FlightStatus.GROUNDED, aircraft.getStatus());
            verifyNoInteractions(navigationSystem, landingGear);
            verify(engine, never()).start();
        }

        @Test
        void givenGroundedAircraft_whenRouteIsUnavailable_thenPreparationIsRejected() {
            when(engine.isOperational()).thenReturn(true);
            when(fuelSystem.hasEnoughFuel()).thenReturn(true);
            when(navigationSystem.isRouteAvailable()).thenReturn(false);

            assertThrows(FlightException.class, aircraft::prepareForTakeoff);

            assertEquals(FlightStatus.GROUNDED, aircraft.getStatus());
            verify(engine, never()).start();
            verify(landingGear, never()).retract();
        }

        @Test
        void givenGroundedAircraft_whenEngineCheckFails_thenOriginalFailureIsPropagated() {
            IllegalStateException failure = new IllegalStateException("Engine check failed");
            when(engine.isOperational()).thenThrow(failure);

            assertSame(failure, assertThrows(IllegalStateException.class,
                    aircraft::prepareForTakeoff));

            assertEquals(FlightStatus.GROUNDED, aircraft.getStatus());
            verifyNoInteractions(fuelSystem, navigationSystem, landingGear);
            verify(engine, never()).start();
        }

        @Test
        void givenGroundedAircraft_whenFuelCheckFails_thenOriginalFailureIsPropagated() {
            IllegalStateException failure = new IllegalStateException("Fuel check failed");
            when(engine.isOperational()).thenReturn(true);
            when(fuelSystem.hasEnoughFuel()).thenThrow(failure);

            assertSame(failure, assertThrows(IllegalStateException.class,
                    aircraft::prepareForTakeoff));

            assertEquals(FlightStatus.GROUNDED, aircraft.getStatus());
            verifyNoInteractions(navigationSystem, landingGear);
            verify(engine, never()).start();
        }

        @Test
        void givenGroundedAircraft_whenRouteCheckFails_thenOriginalFailureIsPropagated() {
            IllegalStateException failure = new IllegalStateException("Route check failed");
            when(engine.isOperational()).thenReturn(true);
            when(fuelSystem.hasEnoughFuel()).thenReturn(true);
            when(navigationSystem.isRouteAvailable()).thenThrow(failure);

            assertSame(failure, assertThrows(IllegalStateException.class,
                    aircraft::prepareForTakeoff));

            assertEquals(FlightStatus.GROUNDED, aircraft.getStatus());
            verify(engine, never()).start();
            verify(landingGear, never()).retract();
        }

        @Test
        void givenLandedAircraft_whenPreparationIsRepeated_thenEveryCheckRunsAgain() {
            startFlight();
            aircraft.land();

            aircraft.prepareForTakeoff();

            assertEquals(FlightStatus.READY, aircraft.getStatus());
            verify(engine, times(2)).isOperational();
            verify(fuelSystem, times(2)).hasEnoughFuel();
            verify(navigationSystem, times(2)).isRouteAvailable();
        }
    }

    @Nested
    class TakeoffTests {
        @Test
        void givenReadyAircraft_whenTakeoffSucceeds_thenEngineStartsBeforeGearRetracts() {
            allowTakeoff();
            aircraft.prepareForTakeoff();
            List<FlightStatus> statusesDuringTakeoff = new ArrayList<>();
            doAnswer(recordStatusIn(statusesDuringTakeoff)).when(engine).start();
            doAnswer(recordStatusIn(statusesDuringTakeoff)).when(landingGear).retract();

            aircraft.takeOff();

            assertEquals(List.of(FlightStatus.READY, FlightStatus.READY), statusesDuringTakeoff,
                    "status during engine start and gear retraction");
            assertEquals(FlightStatus.IN_FLIGHT, aircraft.getStatus());
            InOrder takeoff = inOrder(engine, landingGear);
            takeoff.verify(engine).start();
            takeoff.verify(landingGear).retract();
        }

        @Test
        void givenReadyAircraft_whenEngineStartFails_thenTakeoffIsAborted() {
            allowTakeoff();
            aircraft.prepareForTakeoff();
            IllegalStateException failure = new IllegalStateException("Engine start failed");
            doThrow(failure).when(engine).start();

            FlightException thrown = assertThrows(FlightException.class, aircraft::takeOff);

            assertSame(failure, thrown.getCause());
            assertEquals(FlightStatus.ABORTED, aircraft.getStatus());
            verify(landingGear, never()).retract();
        }

        @Test
        void givenReadyAircraft_whenGearRetractionFails_thenTakeoffIsAborted() {
            allowTakeoff();
            aircraft.prepareForTakeoff();
            IllegalStateException failure = new IllegalStateException("Gear retraction failed");
            doThrow(failure).when(landingGear).retract();

            FlightException thrown = assertThrows(FlightException.class, aircraft::takeOff);

            assertSame(failure, thrown.getCause());
            assertEquals(FlightStatus.ABORTED, aircraft.getStatus());
            verify(engine).start();
        }
    }

    @Nested
    class CruiseTests {
        @Test
        void givenInFlightAircraft_whenCruisingTwice_thenEachAmountIsConsumedOnce() {
            startFlight();
            double firstAmount = 10.0;
            double secondAmount = 15.0;

            aircraft.cruise(firstAmount);
            aircraft.cruise(secondAmount);

            assertEquals(FlightStatus.IN_FLIGHT, aircraft.getStatus());
            InOrder consumption = inOrder(fuelSystem);
            consumption.verify(fuelSystem).consumeFuel(firstAmount);
            consumption.verify(fuelSystem).consumeFuel(secondAmount);
            verify(fuelSystem, times(2)).consumeFuel(any(Double.class));
            verify(landingGear, never()).deploy();
            verify(engine, never()).stop();
        }

        @ParameterizedTest(name = "rejects fuel amount {0}")
        @ValueSource(doubles = {0.0, -1.0})
        void givenInFlightAircraft_whenCruiseAmountIsNotPositive_thenInputIsRejected(
                double fuelAmount) {
            startFlight();

            assertThrows(IllegalArgumentException.class,
                    () -> aircraft.cruise(fuelAmount));

            assertEquals(FlightStatus.IN_FLIGHT, aircraft.getStatus());
            verify(fuelSystem, never()).consumeFuel(any(Double.class));
            verify(landingGear, never()).deploy();
            verify(engine, never()).stop();
        }

        @Test
        void givenInFlightAircraft_whenEngineFails_thenEmergencyLandingUsesNoFuel() {
            startFlight();
            reset(engine);
            when(engine.isOperational()).thenReturn(false);

            aircraft.cruise(10.0);

            assertEquals(FlightStatus.LANDED, aircraft.getStatus());
            verify(engine, times(1)).isOperational();
            verify(engine).stop();
            verify(landingGear).deploy();
            verify(fuelSystem, never()).consumeFuel(any(Double.class));
        }

        @Test
        void givenInFlightAircraft_whenFuelConsumptionFails_thenEmergencyLandingPreservesCause() {
            startFlight();
            double firstAmount = 10.0;
            double secondAmount = 15.0;
            IllegalStateException failure = new IllegalStateException("Fuel consumption failed");
            doNothing().doThrow(failure).when(fuelSystem).consumeFuel(any(Double.class));

            aircraft.cruise(firstAmount);

            assertEquals(FlightStatus.IN_FLIGHT, aircraft.getStatus());
            verify(fuelSystem).consumeFuel(firstAmount);
            verify(landingGear, never()).deploy();
            verify(engine, never()).stop();

            FlightException thrown = assertThrows(FlightException.class,
                    () -> aircraft.cruise(secondAmount));

            assertSame(failure, thrown.getCause());
            assertEquals(FlightStatus.LANDED, aircraft.getStatus());
            verify(fuelSystem).consumeFuel(secondAmount);
            verify(landingGear).deploy();
            verify(engine).stop();
        }

        @Test
        void givenReadyAircraft_whenCruiseHasInvalidAmount_thenLifecycleErrorTakesPrecedence() {
            allowTakeoff();
            aircraft.prepareForTakeoff();
            clearInvocations(engine, fuelSystem, landingGear, navigationSystem);

            assertThrows(FlightException.class, () -> aircraft.cruise(0.0));

            assertEquals(FlightStatus.READY, aircraft.getStatus());
            verifyNoInteractions(engine, fuelSystem, landingGear, navigationSystem);
        }

        @Test
        void givenInFlightAircraftWithFailedEngine_whenCruiseAmountIsZero_thenInputIsRejectedFirst() {
            startFlightWithFailingEngine();
            clearInvocations(engine, fuelSystem, landingGear, navigationSystem);

            assertThrows(IllegalArgumentException.class, () -> aircraft.cruise(0.0));

            assertEquals(FlightStatus.IN_FLIGHT, aircraft.getStatus());
            verifyNoInteractions(engine, fuelSystem, landingGear, navigationSystem);

            aircraft.cruise(1.0);

            assertLandedInOrder();
            verify(fuelSystem, never()).consumeFuel(any(Double.class));
        }

        @Test
        void givenFailedEngineAndTemporarilyFaultyGear_whenCruiseIsRetried_thenEmergencyLandingCompletes() {
            startFlightWithFailingEngine();
            IllegalStateException gearFailure =
                    new IllegalStateException("Gear deployment failed");
            doThrow(gearFailure).doNothing().when(landingGear).deploy();

            assertSame(gearFailure, assertThrows(IllegalStateException.class,
                    () -> aircraft.cruise(10.0)));
            assertEquals(FlightStatus.IN_FLIGHT, aircraft.getStatus());
            verify(fuelSystem, never()).consumeFuel(any(Double.class));

            aircraft.cruise(5.0);

            assertEquals(FlightStatus.LANDED, aircraft.getStatus());
            verify(fuelSystem, never()).consumeFuel(any(Double.class));
            verify(landingGear, times(2)).deploy();
            verify(engine, times(3)).isOperational();
            verify(engine).stop();
        }
    }

    @Nested
    class LandingTests {
        @Test
        void givenInFlightAircraft_whenLandSucceeds_thenGearDeploysBeforeEngineStops() {
            startFlight();
            List<FlightStatus> statusesDuringLanding = recordLandingStatuses();

            aircraft.land();

            assertEquals(List.of(FlightStatus.IN_FLIGHT, FlightStatus.IN_FLIGHT),
                    statusesDuringLanding, "status during gear deployment and engine stop");
            assertLandedInOrder();
        }

        @Test
        void givenInFlightAircraft_whenEmergencyLandSucceeds_thenGearDeploysBeforeEngineStops() {
            startFlight();
            List<FlightStatus> statusesDuringLanding = recordLandingStatuses();

            aircraft.emergencyLand();

            assertEquals(List.of(FlightStatus.IN_FLIGHT, FlightStatus.IN_FLIGHT),
                    statusesDuringLanding, "status during gear deployment and engine stop");
            assertLandedInOrder();
        }

        @Test
        void givenInFlightAircraft_whenNormalLandingCannotDeployGear_thenFailureIsPropagated() {
            startFlight();
            IllegalStateException failure = new IllegalStateException("Gear deployment failed");
            doThrow(failure).when(landingGear).deploy();

            assertDirectLandingFailure(failure, aircraft::land);
            verify(engine, never()).stop();
        }

        @Test
        void givenInFlightAircraft_whenNormalLandingCannotStopEngine_thenFailureIsPropagated() {
            startFlight();
            IllegalStateException failure = new IllegalStateException("Engine stop failed");
            doThrow(failure).when(engine).stop();

            assertDirectLandingFailure(failure, aircraft::land);
            InOrder landing = inOrder(landingGear, engine);
            landing.verify(landingGear).deploy();
            landing.verify(engine).stop();
        }

        @Test
        void givenInFlightAircraft_whenEmergencyLandingCannotDeployGear_thenFailureIsPropagated() {
            startFlight();
            IllegalStateException failure = new IllegalStateException("Gear deployment failed");
            doThrow(failure).when(landingGear).deploy();

            assertDirectLandingFailure(failure, aircraft::emergencyLand);
            verify(engine, never()).stop();
        }

        @Test
        void givenInFlightAircraft_whenEmergencyLandingCannotStopEngine_thenFailureIsPropagated() {
            startFlight();
            IllegalStateException failure = new IllegalStateException("Engine stop failed");
            doThrow(failure).when(engine).stop();

            assertDirectLandingFailure(failure, aircraft::emergencyLand);
            InOrder landing = inOrder(landingGear, engine);
            landing.verify(landingGear).deploy();
            landing.verify(engine).stop();
        }

        @Test
        void givenLandingGearThatRecovers_whenSecondLandingIsAttempted_thenAircraftLands() {
            startFlight();
            IllegalStateException failure = new IllegalStateException("Temporary gear fault");
            doThrow(failure).doNothing().when(landingGear).deploy();

            assertDirectLandingFailure(failure, aircraft::land);
            verify(landingGear).deploy();
            verify(engine, never()).stop();
            clearInvocations(landingGear, engine);

            aircraft.emergencyLand();

            assertLandedInOrder();
        }
    }

    private void allowTakeoff() {
        when(engine.isOperational()).thenReturn(true);
        when(fuelSystem.hasEnoughFuel()).thenReturn(true);
        when(navigationSystem.isRouteAvailable()).thenReturn(true);
    }

    private void startFlight() {
        allowTakeoff();
        aircraft.prepareForTakeoff();
        aircraft.takeOff();
    }

    private void startFlightWithFailingEngine() {
        when(engine.isOperational()).thenReturn(true, false);
        when(fuelSystem.hasEnoughFuel()).thenReturn(true);
        when(navigationSystem.isRouteAvailable()).thenReturn(true);
        aircraft.prepareForTakeoff();
        aircraft.takeOff();
    }

    private Answer<Void> recordStatusIn(List<FlightStatus> observedStatuses) {
        return invocation -> {
            observedStatuses.add(aircraft.getStatus());
            return null;
        };
    }

    private List<FlightStatus> recordLandingStatuses() {
        List<FlightStatus> observedStatuses = new ArrayList<>();
        doAnswer(recordStatusIn(observedStatuses)).when(landingGear).deploy();
        doAnswer(recordStatusIn(observedStatuses)).when(engine).stop();
        return observedStatuses;
    }

    private void assertDirectLandingFailure(IllegalStateException failure, Runnable landing) {
        assertSame(failure, assertThrows(IllegalStateException.class, landing::run));
        assertEquals(FlightStatus.IN_FLIGHT, aircraft.getStatus());
    }

    private void assertLandedInOrder() {
        assertEquals(FlightStatus.LANDED, aircraft.getStatus());
        InOrder landing = inOrder(landingGear, engine);
        landing.verify(landingGear).deploy();
        landing.verify(engine).stop();
    }
}
