package rlsms.service;

import rlsms.model.Identifiable;
import java.util.*;
import java.util.function.Predicate;

/** Generic CRUD store: HashMap for O(1) lookup and duplicate detection, ArrayList to keep insertion order. */
public class Repository<T extends Identifiable> {
    private final Map<String, T> index = new HashMap<>();
    private final List<T> ordered = new ArrayList<>();

    /** @return false if an item with the same ID already exists. */
    public synchronized boolean add(T item) {
        if (index.containsKey(item.getId())) return false;
        index.put(item.getId(), item);
        ordered.add(item);
        return true;
    }

    public synchronized void addAll(Collection<? extends T> items) {
        for (T t : items) add(t);
    }

    public synchronized T get(String id) { return index.get(id); }
    public synchronized boolean contains(String id) { return index.containsKey(id); }
    public synchronized int size() { return ordered.size(); }

    public synchronized boolean update(T item) {
        if (!index.containsKey(item.getId())) return false;
        index.put(item.getId(), item);
        ordered.replaceAll(t -> t.getId().equals(item.getId()) ? item : t);
        return true;
    }

    public synchronized boolean remove(String id) {
        if (index.remove(id) == null) return false;
        Iterator<T> it = ordered.iterator();
        while (it.hasNext()) {
            if (it.next().getId().equals(id)) { it.remove(); break; }
        }
        return true;
    }

    /** Snapshot copy in insertion order. */
    public synchronized List<T> findAll() { return new ArrayList<>(ordered); }

    /** Iterator-based filtering. */
    public synchronized List<T> filter(Predicate<? super T> predicate) {
        List<T> result = new ArrayList<>();
        Iterator<T> it = ordered.iterator();
        while (it.hasNext()) {
            T t = it.next();
            if (predicate.test(t)) result.add(t);
        }
        return result;
    }

    public synchronized void clear() { index.clear(); ordered.clear(); }
}
