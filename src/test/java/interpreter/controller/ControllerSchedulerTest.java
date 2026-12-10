package interpreter.controller;

import interpreter.exceptions.ExpressionException;
import interpreter.exceptions.MyException;
import interpreter.model.PrgState;
import interpreter.model.exp.ArithExp;
import interpreter.model.exp.ArithOp;
import interpreter.model.exp.ValueExp;
import interpreter.model.exp.VarExp;
import interpreter.model.stmt.AssignStmt;
import interpreter.model.stmt.CompStmt;
import interpreter.model.stmt.ForkStmt;
import interpreter.model.stmt.IStmt;
import interpreter.model.stmt.NopStmt;
import interpreter.model.stmt.PrintStmt;
import interpreter.model.stmt.VarDeclStmt;
import interpreter.model.type.IntType;
import interpreter.model.value.IntValue;
import interpreter.model.value.RefValue;
import interpreter.repository.Repository;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class ControllerSchedulerTest {

    @Test
    void removeCompletedPrgKeepsOnlyTheRunningStates() {
        PrgState running = PrgState.of(new NopStmt());
        PrgState completed = PrgState.of(null); // empty ExeStack
        Controller controller = new Controller(new Repository(running));

        List<PrgState> result = controller.removeCompletedPrg(new ArrayList<>(List.of(running, completed)));

        assertEquals(List.of(running), result);
    }

    @Test
    void forkedThreadIsExecutedToo() throws MyException, InterruptedException {
        // int v; v = 1; fork(v = 2; print(v)); print(v)
        IStmt program = new CompStmt(
                new VarDeclStmt("v", new IntType()),
                new CompStmt(
                        new AssignStmt("v", new ValueExp(new IntValue(1))),
                        new CompStmt(
                                new ForkStmt(new CompStmt(
                                        new AssignStmt("v", new ValueExp(new IntValue(2))),
                                        new PrintStmt(new VarExp("v")))),
                                new PrintStmt(new VarExp("v"))
                        )
                )
        );
        PrgState state = PrgState.of(program);

        new Controller(new Repository(state)).allStep();

        // both threads printed; the order of the two values is not fixed
        assertEquals(2, state.getOut().size());
        assertTrue(state.getOut().getList().contains(new IntValue(1)));
        assertTrue(state.getOut().getList().contains(new IntValue(2)));
        assertEquals(new IntValue(1), state.getSymTable().lookup("v")); // parent not changed
    }

    @Test
    void allThreadsCompletedAtTheEnd() throws MyException, InterruptedException {
        PrgState state = PrgState.of(new ForkStmt(new ForkStmt(new NopStmt())));
        Repository repo = new Repository(state);

        new Controller(repo).allStep();

        assertTrue(repo.getPrgList().stream().noneMatch(PrgState::isNotCompleted));
    }

    @Test
    void errorInAThreadIsReportedWithItsOwnType() {
        // int x; fork(x = 5 / 0)
        IStmt program = new CompStmt(
                new VarDeclStmt("x", new IntType()),
                new ForkStmt(new AssignStmt("x", new ArithExp(ArithOp.DIV,
                        new ValueExp(new IntValue(5)), new ValueExp(new IntValue(0)))))
        );
        Controller controller = new Controller(new Repository(PrgState.of(program)));

        var ex = assertThrows(ExpressionException.class, controller::allStep);
        assertEquals("division by zero", ex.getMessage());
    }

    @Test
    void garbageCollectorKeepsALocationReachableOnlyFromAChild() throws MyException {
        PrgState parent = PrgState.of(null);
        PrgState child = new ForkStmt(new NopStmt()).execute(parent).orElseThrow();
        int a1 = parent.getHeap().allocate(new IntValue(7)); // referenced only by the child
        parent.getHeap().allocate(new IntValue(9));          // referenced by nobody
        child.getSymTable().put("a", new RefValue(a1, new IntType()));

        Controller controller = new Controller(new Repository(parent));
        controller.collectGarbage(new ArrayList<>(List.of(parent, child)));

        assertEquals(Set.of(a1), parent.getHeap().getContent().keySet());
        assertEquals(Map.of(a1, new IntValue(7)), child.getHeap().getContent());
    }
}
