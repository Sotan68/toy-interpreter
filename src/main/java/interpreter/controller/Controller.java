package interpreter.controller;

import interpreter.exceptions.MyException;
import interpreter.exceptions.StatementException;
import interpreter.model.PrgState;
import interpreter.model.adt.IHeap;
import interpreter.repository.IRepository;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.stream.Collectors;

public class Controller {
    private final IRepository repo;
    private boolean displayFlag;
    private ExecutorService executor;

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

    // keeps only the threads that still have statements to execute
    List<PrgState> removeCompletedPrg(List<PrgState> inPrgList) {
        return inPrgList.stream()
                .filter(PrgState::isNotCompleted)
                .collect(Collectors.toList()); // a mutable list
    }

    // one step of every thread, in parallel
    void oneStepForAllPrg(List<PrgState> prgList) throws MyException, InterruptedException {
        for (PrgState prg : prgList) {
            logAndDisplay(prg); // before the step
        }

        List<Callable<Optional<PrgState>>> callList = prgList.stream()
                .map(p -> (Callable<Optional<PrgState>>) p::oneStep)
                .toList();

        List<PrgState> newPrgList = new ArrayList<>();
        for (Future<Optional<PrgState>> future : executor.invokeAll(callList)) {
            try {
                future.get().ifPresent(newPrgList::add); // a new thread (from fork)?
            } catch (ExecutionException e) { // a statement failed in a worker thread
                if (e.getCause() instanceof MyException me) {
                    throw me;
                }
                throw new MyException("unexpected error: " + e.getCause());
            }
        }
        prgList.addAll(newPrgList); // the new threads run from the next round

        for (PrgState prg : prgList) {
            logAndDisplay(prg); // after the step
        }
        repo.setPrgList(prgList);
    }

    public void allStep() throws MyException, InterruptedException {
        if (repo.getPrgList().isEmpty()) {
            throw new StatementException("repository has no program state");
        }
        executor = Executors.newFixedThreadPool(2);
        try {
            List<PrgState> prgList = removeCompletedPrg(repo.getPrgList());
            while (!prgList.isEmpty()) {
                collectGarbage(prgList);
                oneStepForAllPrg(prgList);
                prgList = removeCompletedPrg(repo.getPrgList());
            }
        } finally {
            executor.shutdownNow(); // also after an error
        }
    }

    // called between two rounds, when no worker thread is running;
    // package-private so that it can be tested
    void collectGarbage(List<PrgState> prgList) {
        Set<Integer> roots = GarbageCollector.getAddrFromSymTable(prgList.stream()
                .flatMap(p -> p.getSymTable().toMap().values().stream())
                .toList()); // the values of ALL SymTables
        IHeap heap = prgList.get(0).getHeap(); // shared by all threads
        heap.setContent(GarbageCollector.safeGarbageCollector(roots, heap.getContent()));
    }

    // writes the state to the log file and, if displayFlag is set, to the console
    private void logAndDisplay(PrgState state) throws MyException {
        repo.logPrgStateExec(state);
        display(state);
    }

    public void display(PrgState state) {
        if (displayFlag && state != null) {
            System.out.println(state);
        }
    }
}
