package interpreter.repository;

import interpreter.exceptions.MyException;
import interpreter.exceptions.StatementException;
import interpreter.model.PrgState;

import java.io.BufferedWriter;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.List;

public class Repository implements IRepository {
    private List<PrgState> prgList; // one program state per thread
    private final String logFilePath;

    public Repository() {
        this(null, "");
    }

    public Repository(String logFilePath) {
        this(null, logFilePath);
    }

    public Repository(PrgState state) {
        this(state, "");
    }

    public Repository(PrgState state, String logFilePath) {
        this.prgList = new ArrayList<>();
        if (state != null) {
            this.prgList.add(state); // only the main program; the others come from fork
        }
        this.logFilePath = logFilePath != null ? logFilePath : "";
    }

    // copies, so the controller and the repository never change the same list object
    @Override
    public List<PrgState> getPrgList() {
        return new ArrayList<>(prgList);
    }

    @Override
    public void setPrgList(List<PrgState> prgList) {
        this.prgList = new ArrayList<>(prgList);
    }

    public String getLogFilePath() {
        return logFilePath;
    }

    @Override
    public void logPrgStateExec(PrgState state) throws MyException {
        if (logFilePath.isEmpty() || state == null) {
            return;
        }
        try (PrintWriter logFile = new PrintWriter(new BufferedWriter(new FileWriter(logFilePath, true)))) {
            logFile.println(state);
        } catch (IOException e) {
            throw new StatementException("could not write to log file: " + e.getMessage());
        }
    }
}
