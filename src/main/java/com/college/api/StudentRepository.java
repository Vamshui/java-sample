package com.college.api;

import java.util.List;
import java.util.Optional;

public interface StudentRepository {
    List<Student> findAll();

    Student create(Student student);

    Optional<Student> update(long id, Student student);

    boolean delete(long id);
}
