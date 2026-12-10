package interpreter.model.adt;

import interpreter.exceptions.ADTException;

import java.util.HashMap;
import java.util.Map;

// all methods are synchronized: the FileTable is shared by all threads
public class MyDictionary<K, V> implements IDictionary<K, V> {
    private final Map<K, V> map = new HashMap<>();

    @Override
    public synchronized boolean isDefined(K key) {
        return map.containsKey(key);
    }

    @Override
    public synchronized V lookup(K key) throws ADTException {
        if (!map.containsKey(key)) {
            throw new ADTException("key " + key + " is not defined in dictionary");
        }
        return map.get(key);
    }

    @Override
    public synchronized void put(K key, V value) {
        map.put(key, value);
    }

    @Override
    public synchronized void update(K key, V value) throws ADTException {
        if (!map.containsKey(key)) {
            throw new ADTException("key " + key + " is not defined in dictionary to update");
        }
        map.put(key, value);
    }

    @Override
    public synchronized void remove(K key) throws ADTException {
        if (!map.containsKey(key)) {
            throw new ADTException("key " + key + " is not defined in dictionary to remove");
        }
        map.remove(key);
    }

    @Override
    public synchronized Map<K, V> toMap() {
        return Map.copyOf(map); // a read-only copy, safe to use while other threads change the map
    }

    @Override
    public synchronized Map<K, V> getContent() {
        return toMap();
    }

    @Override
    public synchronized IDictionary<K, V> copy() {
        MyDictionary<K, V> result = new MyDictionary<>();
        result.map.putAll(map); // the values are immutable, so sharing them is fine
        return result;
    }

    @Override
    public synchronized String toString() {
        StringBuilder sb = new StringBuilder("{");
        boolean first = true;
        for (Map.Entry<K, V> entry : map.entrySet()) {
            if (!first) {
                sb.append(", ");
            }
            sb.append(entry.getKey()).append(" -> ").append(entry.getValue());
            first = false;
        }
        sb.append("}");
        return sb.toString();
    }
}
