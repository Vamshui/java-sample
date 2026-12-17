package com.college.api;

public record Student(long id, String name, String rollNo, String department, int year, String email,
                      String phone, double cgpa, String status) {

    public Student withId(long newId) {
        return new Student(newId, name, rollNo, department, year, email, phone, cgpa, status);
    }
}
