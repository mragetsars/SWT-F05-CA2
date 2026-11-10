package airplane;

import airplane.components.Engine;
import airplane.components.FuelSystem;
import airplane.components.LandingGear;
import airplane.components.NavigationSystem;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertThrows;

class AircraftConstructorTest {
    @Test
    void givenNullEngine_whenAircraftIsCreated_thenDependencyIsRejected() {
        assertThrows(NullPointerException.class,
                () -> new Aircraft(null, fuelSystem(), new LandingGear(), navigationSystem()));
    }

    @Test
    void givenNullFuelSystem_whenAircraftIsCreated_thenDependencyIsRejected() {
        assertThrows(NullPointerException.class,
                () -> new Aircraft(new Engine(), null, new LandingGear(), navigationSystem()));
    }

    @Test
    void givenNullLandingGear_whenAircraftIsCreated_thenDependencyIsRejected() {
        assertThrows(NullPointerException.class,
                () -> new Aircraft(new Engine(), fuelSystem(), null, navigationSystem()));
    }

    @Test
    void givenNullNavigationSystem_whenAircraftIsCreated_thenDependencyIsRejected() {
        assertThrows(NullPointerException.class,
                () -> new Aircraft(new Engine(), fuelSystem(), new LandingGear(), null));
    }

    private static FuelSystem fuelSystem() {
        return new FuelSystem(100.0, 40.0);
    }

    private static NavigationSystem navigationSystem() {
        return new NavigationSystem("Destination");
    }
}
