package interpreter.model.adt;

import interpreter.exceptions.ADTException;

import java.util.ArrayList;
import java.util.List;

// all methods are synchronized: Out is shared by all threads
public class MyList<T> implements IList<T> {
    private final List<T> list = new ArrayList<>();

    @Override
    public synchronized void add(T v) {
        list.add(v);
    }

    @Override
    public synchronized T get(int index) throws ADTException {
        if (index < 0 || index >= list.size()) {
            throw new ADTException("index " + index + " out of bounds for list of size " + list.size());
        }
        return list.get(index);
    }

    @Override
    public synchronized int size() {
        return list.size();
    }

    @Override
    public synchronized List<T> getList() {
        return List.copyOf(list); // a read-only copy
    }

    @Override
    public synchronized String toString() {
        StringBuilder sb = new StringBuilder("{");
        boolean first = true;
        for (T item : list) {
            if (!first) {
                sb.append(", ");
            }
            sb.append(item);
            first = false;
        }
        sb.append("}");
        return sb.toString();
    }
}
