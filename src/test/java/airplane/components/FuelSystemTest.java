package airplane.components;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FuelSystemTest {
    @ParameterizedTest(name = "fuel {0} with minimum {1} is sufficient: {2}")
    @CsvSource({"9.9, 10.0, false", "10.0, 10.0, true", "10.1, 10.0, true", "0.0, 0.0, true"})
    void givenInitialFuelAndMinimum_whenEnoughFuelIsChecked_thenBoundaryIsCorrect(
            double initialFuel, double minimumFuel, boolean enoughFuel) {
        FuelSystem fuelSystem = new FuelSystem(initialFuel, minimumFuel);

        assertEquals(enoughFuel, fuelSystem.hasEnoughFuel());
    }

    @Test
    void givenNegativeInitialFuel_whenFuelSystemIsCreated_thenInputIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new FuelSystem(-1.0, 0.0));
    }

    @Test
    void givenNegativeMinimumFuel_whenFuelSystemIsCreated_thenInputIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new FuelSystem(1.0, -1.0));
    }

    @Test
    void givenValidFuel_whenFuelIsConsumedInStages_thenBalanceAndTakeoffThresholdAreUpdated() {
        FuelSystem fuelSystem = new FuelSystem(10.0, 4.0);

        fuelSystem.consumeFuel(2.0);

        assertEquals(8.0, fuelSystem.getRemainingFuel());
        assertTrue(fuelSystem.hasEnoughFuel());

        fuelSystem.consumeFuel(5.0);

        assertEquals(3.0, fuelSystem.getRemainingFuel());
        assertFalse(fuelSystem.hasEnoughFuel());
    }

    @Test
    void givenPositiveFuelBalance_whenAllFuelIsConsumed_thenBalanceReachesZero() {
        FuelSystem fuelSystem = new FuelSystem(5.0, 0.0);

        fuelSystem.consumeFuel(5.0);

        assertEquals(0.0, fuelSystem.getRemainingFuel());
    }

    @Test
    void givenFuelAmountAboveBalance_whenFuelIsConsumed_thenBalanceIsPreserved() {
        FuelSystem fuelSystem = new FuelSystem(5.0, 1.0);

        assertThrows(IllegalStateException.class, () -> fuelSystem.consumeFuel(5.1));

        assertEquals(5.0, fuelSystem.getRemainingFuel());
        assertTrue(fuelSystem.hasEnoughFuel());
    }

    @Test
    void givenZeroFuelAmount_whenFuelIsConsumed_thenInputIsRejectedAndBalanceIsPreserved() {
        FuelSystem fuelSystem = new FuelSystem(5.0, 1.0);

        assertThrows(IllegalArgumentException.class, () -> fuelSystem.consumeFuel(0.0));

        assertEquals(5.0, fuelSystem.getRemainingFuel());
    }

    @Test
    void givenNegativeFuelAmount_whenFuelIsConsumed_thenInputIsRejectedAndBalanceIsPreserved() {
        FuelSystem fuelSystem = new FuelSystem(5.0, 1.0);

        assertThrows(IllegalArgumentException.class, () -> fuelSystem.consumeFuel(-1.0));

        assertEquals(5.0, fuelSystem.getRemainingFuel());
    }
}
