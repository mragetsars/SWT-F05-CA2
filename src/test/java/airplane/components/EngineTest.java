package airplane.components;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EngineTest {
    @Test
    void givenOperationalEngine_whenStartedStoppedAndRestarted_thenRunningStateIsAccurate() {
        Engine engine = new Engine();

        assertTrue(engine.isOperational());
        assertFalse(engine.isRunning());
        engine.start();
        assertTrue(engine.isRunning());

        engine.stop();

        assertFalse(engine.isRunning());
        assertTrue(engine.isOperational());
        engine.start();
        assertTrue(engine.isRunning());
    }

    @Test
    void givenInoperableEngine_whenStarted_thenItRemainsStopped() {
        Engine engine = new Engine(false);

        assertThrows(IllegalStateException.class, engine::start);

        assertFalse(engine.isOperational());
        assertFalse(engine.isRunning());
    }

    @Test
    void givenRunningEngine_whenItFails_thenItCannotBeRestarted() {
        Engine engine = new Engine();
        engine.start();

        engine.fail();

        assertFalse(engine.isOperational());
        assertFalse(engine.isRunning());
        assertThrows(IllegalStateException.class, engine::start);
        assertFalse(engine.isRunning());
    }
}
