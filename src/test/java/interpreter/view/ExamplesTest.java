package interpreter.view;

import interpreter.controller.Controller;
import interpreter.exceptions.MyException;
import interpreter.model.PrgState;
import interpreter.model.exp.RelationalExp;
import interpreter.model.exp.RelOp;
import interpreter.model.exp.ValueExp;
import interpreter.model.exp.VarExp;
import interpreter.model.stmt.*;
import interpreter.model.type.IntType;
import interpreter.model.type.RefType;
import interpreter.model.type.StringType;
import interpreter.model.value.IntValue;
import interpreter.model.value.RefValue;
import interpreter.model.value.StringValue;
import interpreter.repository.Repository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import static interpreter.view.Examples.EX5;
import static org.junit.jupiter.api.Assertions.*;

class ExamplesTest {


    // Ex4 helpe

    /** Builds the Ex4 program using the given absolute file path string. */
    private static IStmt ex4WithPath(String filePath) {
        return new CompStmt(
                new VarDeclStmt("fname", new StringType()),
                new CompStmt(
                        new VarDeclStmt("r", new IntType()),
                        new CompStmt(
                                new AssignStmt("fname", new ValueExp(new StringValue(filePath))),
                                new CompStmt(
                                        new OpenRFileStmt(new VarExp("fname")),
                                        new CompStmt(
                                                new ReadFileStmt(new VarExp("fname"), "r"),
                                                new CompStmt(
                                                        new PrintStmt(new VarExp("r")),
                                                        new CompStmt(
                                                                new ReadFileStmt(new VarExp("fname"), "r"),
                                                                new CompStmt(
                                                                        new PrintStmt(new VarExp("r")),
                                                                        new CloseRFileStmt(new VarExp("fname"))
                                                                )
                                                        )
                                                )
                                        )
                                )
                        )
                )
        );
    }



    // Ex4 — file with 15 and 50


    @Test
    void ex4PrintsFifteenAndFifty(@TempDir Path tmpDir) throws MyException, IOException, InterruptedException {
        Path testIn = tmpDir.resolve("test.in");
        Files.writeString(testIn, "15\n50\n");

        List<?> out = run(ex4WithPath(testIn.toString())).getOut().getList();
        assertEquals(2, out.size());
        assertEquals(new IntValue(15), out.get(0));
        assertEquals(new IntValue(50), out.get(1));
    }


    // Ex4 — empty file → 0, 0

    @Test
    void ex4PrintsZeroZeroForEmptyFile(@TempDir Path tmpDir) throws MyException, IOException, InterruptedException {
        Path testIn = tmpDir.resolve("test.in");
        Files.writeString(testIn, "");

        List<?> out = run(ex4WithPath(testIn.toString())).getOut().getList();
        assertEquals(2, out.size());
        assertEquals(new IntValue(0), out.get(0));
        assertEquals(new IntValue(0), out.get(1));
    }


    // Ex5 — prints 5


    @Test
    void ex5PrintsFive() throws MyException, InterruptedException {
        List<?> out = run(EX5).getOut().getList();
        assertEquals(1, out.size());
        assertEquals(new IntValue(5), out.get(0));
    }


    // Ex5 — else branch: value >= 8 prints 0


    @Test
    void ex5PrintsZeroWhenConditionFalse() throws MyException, InterruptedException {
        // int v; v = 10; if (v < 8) then print(v) else print(0)  → prints 0
        IStmt prg = new CompStmt(
                new VarDeclStmt("v", new IntType()),
                new CompStmt(
                        new AssignStmt("v", new ValueExp(new IntValue(10))),
                        new IfStmt(
                                new RelationalExp(RelOp.LESS, new VarExp("v"), new ValueExp(new IntValue(8))),
                                new PrintStmt(new VarExp("v")),
                                new PrintStmt(new ValueExp(new IntValue(0)))
                        )
                )
        );

        List<?> out = run(prg).getOut().getList();
        assertEquals(1, out.size());
        assertEquals(new IntValue(0), out.get(0));
    }

    // Ex6–Ex10 — expected results from the A4 sheet, section 1.4

    // runs the program and returns the main program state
    private static PrgState run(IStmt program) throws MyException, InterruptedException {
        PrgState state = PrgState.of(program);
        new Controller(new Repository(state)).allStep();
        return state;
    }

    @Test
    void ex6PrintsTheReferencesAndFillsTheHeap() throws MyException, InterruptedException {
        PrgState state = run(Examples.EX6);

        assertEquals("{(1, int), (2, Ref(int))}", state.getOut().toString());
        assertEquals(new RefValue(1, new IntType()), state.getSymTable().lookup("v"));
        assertEquals(new RefValue(2, new RefType(new IntType())), state.getSymTable().lookup("a"));
        assertEquals(Map.of(1, new IntValue(20), 2, new RefValue(1, new IntType())),
                state.getHeap().getContent());
    }

    @Test
    void ex7ReadsThroughTheHeap() throws MyException, InterruptedException {
        assertEquals("{20, 25}", run(Examples.EX7).getOut().toString());
    }

    @Test
    void ex8WritesTheHeap() throws MyException, InterruptedException {
        PrgState state = run(Examples.EX8);

        assertEquals("{20, 35}", state.getOut().toString());
        assertEquals(Map.of(1, new IntValue(30)), state.getHeap().getContent());
    }

    @Test
    void ex9PrintsTwentyWithTheSafeGarbageCollector() throws MyException, InterruptedException {
        assertEquals("{20}", run(Examples.EX9).getOut().toString());
    }

    @Test
    void ex10CountsDownToZero() throws MyException, InterruptedException {
        assertEquals("{4, 3, 2, 1, 0}", run(Examples.EX10).getOut().toString());
    }

    @Test
    void ex11RunsTwoThreads() throws MyException, InterruptedException {
        PrgState main = run(Examples.EX11);

        // Out {10, 30, 32, 30} - the order may change from one run to the next
        List<Integer> out = new ArrayList<>();
        for (Object v : main.getOut().getList()) {
            out.add(((IntValue) v).val());
        }
        Collections.sort(out);
        assertEquals(List.of(10, 30, 30, 32), out);

        // main thread: v -> 10, a -> (1, int); the child changed only its own copy of v
        assertEquals(new IntValue(10), main.getSymTable().lookup("v"));
        assertEquals(new RefValue(1, new IntType()), main.getSymTable().lookup("a"));
        assertEquals(Map.of(1, new IntValue(30)), main.getHeap().getContent());
    }
}
