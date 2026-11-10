package airplane.components;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NavigationSystemTest {
    @Test
    void givenDestinationOnly_whenNavigationSystemIsCreated_thenRouteIsAvailable() {
        NavigationSystem navigationSystem = new NavigationSystem("Destination");

        assertTrue(navigationSystem.isRouteAvailable());
        assertEquals("Destination", navigationSystem.getDestination());
    }

    @Test
    void givenUnavailableRoute_whenRouteAvailabilityChanges_thenDestinationIsPreserved() {
        NavigationSystem navigationSystem = new NavigationSystem("Destination", false);

        navigationSystem.setRouteAvailable(true);

        assertTrue(navigationSystem.isRouteAvailable());
        assertEquals("Destination", navigationSystem.getDestination());

        navigationSystem.setRouteAvailable(false);

        assertFalse(navigationSystem.isRouteAvailable());
        assertEquals("Destination", navigationSystem.getDestination());
    }

    @ParameterizedTest(name = "rejects destination {0}")
    @NullAndEmptySource
    @ValueSource(strings = {" \t"})
    void givenBlankDestination_whenNavigationSystemIsCreated_thenInputIsRejected(
            String destination) {
        assertThrows(IllegalArgumentException.class, () -> new NavigationSystem(destination));
    }
}
