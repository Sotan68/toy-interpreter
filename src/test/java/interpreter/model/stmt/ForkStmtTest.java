package interpreter.model.stmt;

import interpreter.exceptions.MyException;
import interpreter.model.PrgState;
import interpreter.model.exp.ValueExp;
import interpreter.model.exp.VarExp;
import interpreter.model.type.IntType;
import interpreter.model.value.IntValue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class ForkStmtTest {
    private PrgState parent;

    @BeforeEach
    void setUp() throws MyException {
        parent = PrgState.of(null);
        new VarDeclStmt("v", new IntType()).execute(parent);
        new AssignStmt("v", new ValueExp(new IntValue(10))).execute(parent);
    }

    @Test
    void forkReturnsANewProgramState() throws MyException {
        Optional<PrgState> result = new ForkStmt(new NopStmt()).execute(parent);

        assertTrue(result.isPresent());
        assertNotSame(parent, result.get());
        assertNotEquals(parent.getId(), result.get().getId());
    }

    @Test
    void childExecutesTheForkedStatement() throws MyException {
        IStmt body = new PrintStmt(new VarExp("v"));
        PrgState child = new ForkStmt(body).execute(parent).get();

        assertSame(body, child.getExeStack().pop());
        assertTrue(child.getExeStack().isEmpty());
    }

    @Test
    void parentStackIsNotChanged() throws MyException {
        new ForkStmt(new NopStmt()).execute(parent);

        assertTrue(parent.getExeStack().isEmpty());
    }

    @Test
    void childSymTableIsACopy() throws MyException {
        PrgState child = new ForkStmt(new NopStmt()).execute(parent).get();

        assertNotSame(parent.getSymTable(), child.getSymTable());
        assertEquals(new IntValue(10), child.getSymTable().lookup("v"));

        // a change in one thread is not seen by the other
        child.getSymTable().update("v", new IntValue(32));
        assertEquals(new IntValue(10), parent.getSymTable().lookup("v"));
        assertEquals(new IntValue(32), child.getSymTable().lookup("v"));
    }

    @Test
    void heapOutAndFileTableAreShared() throws MyException {
        PrgState child = new ForkStmt(new NopStmt()).execute(parent).get();

        assertSame(parent.getHeap(), child.getHeap());
        assertSame(parent.getOut(), child.getOut());
        assertSame(parent.getFileTable(), child.getFileTable());
    }

    @Test
    void toStringFormatsCorrectly() {
        IStmt fork = new ForkStmt(new PrintStmt(new VarExp("v")));
        assertEquals("fork(print(v))", fork.toString());
    }
}
