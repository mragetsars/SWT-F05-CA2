package airplane.components;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LandingGearTest {
    @Test
    void givenNewLandingGear_whenRetractedAndDeployed_thenPositionIsAccurate() {
        LandingGear landingGear = new LandingGear();

        assertTrue(landingGear.isDeployed());
        landingGear.retract();
        assertFalse(landingGear.isDeployed());

        landingGear.deploy();

        assertTrue(landingGear.isDeployed());
    }
}
