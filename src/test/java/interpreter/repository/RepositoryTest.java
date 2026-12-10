package interpreter.repository;

import interpreter.model.PrgState;
import interpreter.model.stmt.NopStmt;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class RepositoryTest {
    private PrgState state1;
    private PrgState state2;

    @BeforeEach
    void setUp() {
        state1 = PrgState.of(new NopStmt());
        state2 = PrgState.of(new NopStmt());
    }

    @Test
    void constructorPutsOnlyTheMainProgram() {
        IRepository repo = new Repository(state1);
        List<PrgState> list = repo.getPrgList();

        assertEquals(1, list.size());
        assertSame(state1, list.get(0));
    }

    @Test
    void emptyRepositoryHasEmptyList() {
        IRepository repo = new Repository();
        assertTrue(repo.getPrgList().isEmpty());
    }

    @Test
    void setPrgListReplacesTheList() {
        IRepository repo = new Repository(state1);
        List<PrgState> newList = new ArrayList<>();
        newList.add(state1);
        newList.add(state2);

        repo.setPrgList(newList);

        assertEquals(2, repo.getPrgList().size());
        assertSame(state2, repo.getPrgList().get(1));
    }

    @Test
    void getPrgListReturnsACopy() {
        IRepository repo = new Repository(state1);

        repo.getPrgList().add(state2); // changes only the copy

        assertEquals(1, repo.getPrgList().size());
    }

    @Test
    void setPrgListKeepsACopy() {
        IRepository repo = new Repository();
        List<PrgState> list = new ArrayList<>();
        list.add(state1);

        repo.setPrgList(list);
        list.add(state2); // the repository does not see this

        assertEquals(1, repo.getPrgList().size());
    }

    @Test
    void logFilePathConstructorsWork() {
        Repository repoWithLog = new Repository(state1, "log.txt");
        assertEquals("log.txt", repoWithLog.getLogFilePath());
        assertSame(state1, repoWithLog.getPrgList().get(0));

        Repository repoPathOnly = new Repository("log2.txt");
        assertEquals("log2.txt", repoPathOnly.getLogFilePath());
        assertTrue(repoPathOnly.getPrgList().isEmpty());
    }
}
