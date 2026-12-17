package com.college.api;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentSkipListMap;
import java.util.concurrent.atomic.AtomicLong;

/** Used when DATABASE_URL is not set, so the API can run without Postgres. */
public class InMemoryStudentRepository implements StudentRepository {
    private final Map<Long, Student> store = new ConcurrentSkipListMap<>();
    private final AtomicLong ids = new AtomicLong();

    public InMemoryStudentRepository() {
        SampleData.students().forEach(this::create);
    }

    @Override
    public List<Student> findAll() {
        return new ArrayList<>(store.values());
    }

    @Override
    public synchronized Student create(Student s) {
        checkRollNo(s.rollNo(), 0);
        Student saved = s.withId(ids.incrementAndGet());
        store.put(saved.id(), saved);
        return saved;
    }

    @Override
    public synchronized Optional<Student> update(long id, Student s) {
        if (!store.containsKey(id)) {
            return Optional.empty();
        }
        checkRollNo(s.rollNo(), id);
        Student updated = s.withId(id);
        store.put(id, updated);
        return Optional.of(updated);
    }

    @Override
    public boolean delete(long id) {
        return store.remove(id) != null;
    }

    private void checkRollNo(String rollNo, long ownId) {
        boolean taken = store.values().stream()
                .anyMatch(x -> x.id() != ownId && x.rollNo().equalsIgnoreCase(rollNo));
        if (taken) {
            throw new ConflictException("Roll number " + rollNo + " already exists");
        }
    }
}
