package interpreter.model;

import interpreter.exceptions.ADTException;
import interpreter.exceptions.MyException;
import interpreter.exceptions.StatementException;
import interpreter.model.adt.IDictionary;
import interpreter.model.adt.IHeap;
import interpreter.model.adt.IList;
import interpreter.model.adt.IStack;
import interpreter.model.adt.MyDictionary;
import interpreter.model.adt.MyHeap;
import interpreter.model.adt.MyList;
import interpreter.model.adt.MyStack;
import interpreter.model.exp.ValueExp;
import interpreter.model.stmt.AssignStmt;
import interpreter.model.stmt.IStmt;
import interpreter.model.stmt.NopStmt;
import interpreter.model.stmt.VarDeclStmt;
import interpreter.model.type.IntType;
import interpreter.model.value.IValue;
import interpreter.model.value.IntValue;
import interpreter.model.value.StringValue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.BufferedReader;

import static org.junit.jupiter.api.Assertions.*;

class PrgStateTest {
    private IStack<IStmt> exeStack;
    private IDictionary<String, IValue> symTable;
    private IList<IValue> out;
    private IDictionary<StringValue, BufferedReader> fileTable;
    private IStmt program;

    @BeforeEach
    void setUp() {
        exeStack = new MyStack<>();
        symTable = new MyDictionary<>();
        out = new MyList<>();
        fileTable = new MyDictionary<>();
        program = new NopStmt();
    }

    @Test
    void constructorPushesProgramOntoExeStack() throws ADTException {
        PrgState state = new PrgState(exeStack, symTable, out, fileTable, program);

        assertFalse(state.getExeStack().isEmpty());
        assertSame(program, state.getExeStack().pop());
        assertTrue(state.getExeStack().isEmpty());
    }

    @Test
    void constructorWithNullProgramLeavesExeStackEmpty() {
        PrgState state = new PrgState(exeStack, symTable, out, fileTable, null);

        assertTrue(state.getExeStack().isEmpty());
        assertNull(state.getOriginalProgram());
    }

    @Test
    void ofFactoryMethodCreatesInitializedState() throws ADTException {
        PrgState state = PrgState.of(program);

        assertNotNull(state.getExeStack());
        assertNotNull(state.getSymTable());
        assertNotNull(state.getOut());
        assertNotNull(state.getFileTable());
        assertSame(program, state.getExeStack().pop());
        assertTrue(state.getExeStack().isEmpty());
    }

    @Test
    void gettersAndSettersWorkCorrectly() {
        PrgState state = new PrgState(exeStack, symTable, out, fileTable, program);

        IStack<IStmt> newStack = new MyStack<>();
        IDictionary<String, IValue> newSymTable = new MyDictionary<>();
        IList<IValue> newOut = new MyList<>();
        IDictionary<StringValue, BufferedReader> newFileTable = new MyDictionary<>();

        state.setExeStack(newStack);
        state.setSymTable(newSymTable);
        state.setOut(newOut);
        state.setFileTable(newFileTable);

        assertSame(newStack, state.getExeStack());
        assertSame(newSymTable, state.getSymTable());
        assertSame(newOut, state.getOut());
        assertSame(newFileTable, state.getFileTable());
        assertSame(program, state.getOriginalProgram());
    }

    @Test
    void toStringIncludesAllComponents() {
        symTable.put("x", new IntValue(10));
        out.add(new IntValue(20));
        PrgState state = new PrgState(exeStack, symTable, out, fileTable, program);

        String repr = state.toString();
        assertTrue(repr.contains("ExeStack: {nop}"));
        assertTrue(repr.contains("SymTable: {x -> 10}"));
        assertTrue(repr.contains("Out: {20}"));
        assertTrue(repr.contains("FileTable: {}"));
    }

    @Test
    void ofFactoryMethodCreatesEmptyHeap() {
        PrgState state = PrgState.of(program);

        assertNotNull(state.getHeap());
        assertTrue(state.getHeap().getContent().isEmpty());
    }

    @Test
    void constructorStoresTheGivenHeap() {
        IHeap heap = new MyHeap();
        PrgState state = new PrgState(exeStack, symTable, out, fileTable, heap, program);

        assertSame(heap, state.getHeap());
    }

    @Test
    void toStringListsHeapAfterFileTable() {
        PrgState state = PrgState.of(program);
        state.getHeap().allocate(new IntValue(20));

        assertTrue(state.toString().endsWith("FileTable: {}\nHeap:\n1 --> 20\n"));
    }

    // ---------- A5 step 2: id, isNotCompleted, oneStep ----------

    @Test
    void idsAreDistinct() {
        PrgState first = PrgState.of(program);
        PrgState second = PrgState.of(program);

        assertNotEquals(first.getId(), second.getId());
    }

    @Test
    void toStringStartsWithId() {
        PrgState state = PrgState.of(program);

        assertTrue(state.toString().startsWith("Id: " + state.getId() + "\n"));
    }

    @Test
    void isNotCompletedDependsOnExeStack() throws MyException {
        PrgState state = PrgState.of(program);
        assertTrue(state.isNotCompleted());

        state.oneStep(); // executes the nop
        assertFalse(state.isNotCompleted());
    }

    @Test
    void oneStepOnEmptyStackThrows() {
        PrgState state = PrgState.of(null);

        var ex = assertThrows(StatementException.class, state::oneStep);
        assertEquals("program state stack is empty", ex.getMessage());
    }

    @Test
    void oneStepExecutesTopStatement() throws MyException {
        PrgState state = PrgState.of(new VarDeclStmt("x", new IntType()));

        var result = state.oneStep();

        assertTrue(result.isEmpty()); // no new thread
        assertFalse(state.isNotCompleted());
        assertEquals(new IntValue(0), state.getSymTable().lookup("x"));
    }

    @Test
    void oneStepExecutesSequentiallyUntilEmpty() throws MyException {
        PrgState state = PrgState.of(null);
        state.getExeStack().push(new AssignStmt("x", new ValueExp(new IntValue(10))));
        state.getExeStack().push(new VarDeclStmt("x", new IntType()));

        state.oneStep();
        assertEquals(new IntValue(0), state.getSymTable().lookup("x"));

        state.oneStep();
        assertEquals(new IntValue(10), state.getSymTable().lookup("x"));

        assertThrows(StatementException.class, state::oneStep);
    }
}
