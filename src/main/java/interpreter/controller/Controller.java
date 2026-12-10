package interpreter.controller;

import interpreter.exceptions.MyException;
import interpreter.exceptions.StatementException;
import interpreter.model.PrgState;
import interpreter.repository.IRepository;

import java.util.List;

public class Controller {
    private final IRepository repo;
    private boolean displayFlag;

    public Controller(IRepository repo) {
        this(repo, false);
    }

    public Controller(IRepository repo, boolean displayFlag) {
        this.repo = repo;
        this.displayFlag = displayFlag;
    }

    public IRepository getRepo() {
        return repo;
    }

    public boolean isDisplayFlag() {
        return displayFlag;
    }

    public void setDisplayFlag(boolean displayFlag) {
        this.displayFlag = displayFlag;
    }

    public void allStep() throws MyException {
        List<PrgState> prgList = repo.getPrgList();
        if (prgList.isEmpty()) {
            throw new StatementException("repository has no program state");
        }
        PrgState prg = prgList.get(0); // still one thread, until the scheduler (step 6)
        logAndDisplay(prg);
        while (prg.isNotCompleted()) {
            prg.oneStep();
            logAndDisplay(prg); // before the garbage collection
            collectGarbage(prg);
            logAndDisplay(prg); // after the garbage collection
        }
    }

    // writes the state to the log file and, if displayFlag is set, to the console
    private void logAndDisplay(PrgState state) throws MyException {
        repo.logPrgStateExec(state);
        display(state);
    }

    private void collectGarbage(PrgState state) {
        var heap = state.getHeap();
        heap.setContent(GarbageCollector.safeGarbageCollector(
                GarbageCollector.getAddrFromSymTable(state.getSymTable().toMap().values()),
                heap.getContent()));
    }

    public void display(PrgState state) {
        if (displayFlag && state != null) {
            System.out.println(state);
        }
    }
}
