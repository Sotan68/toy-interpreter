package interpreter.controller;

import interpreter.model.PrgState;
import interpreter.repository.IRepository;
import interpreter.repository.Repository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ControllerOneStepTest {
    private PrgState state;
    private IRepository repo;
    private Controller controller;

    @BeforeEach
    void setUp() {
        state = PrgState.of(null);
        repo = new Repository(state);
        controller = new Controller(repo, false);
    }

    @Test
    void displayFlagGettersAndSettersWork() {
        assertFalse(controller.isDisplayFlag());
        controller.setDisplayFlag(true);
        assertTrue(controller.isDisplayFlag());
        assertSame(repo, controller.getRepo());
    }
}

