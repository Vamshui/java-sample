package com.college.api;

import java.util.List;

/** Demo records loaded when the store is empty. */
final class SampleData {
    private SampleData() {
    }

    static List<Student> students() {
        return List.of(
                new Student(0, "Ravi Kumar", "CSE2024001", "Computer Science", 2, "ravi.kumar@university.edu", "9876543210", 8.7, "Active"),
                new Student(0, "Sneha Reddy", "ECE2023014", "Electronics", 3, "sneha.reddy@university.edu", "9876501234", 9.1, "Active"),
                new Student(0, "Arjun Varma", "MEC2025007", "Mechanical", 1, "arjun.varma@university.edu", "9123456780", 7.9, "Active"),
                new Student(0, "Priya Sharma", "CSE2022031", "Computer Science", 4, "priya.sharma@university.edu", "9988776655", 9.4, "Active"),
                new Student(0, "Karthik Naidu", "CIV2023009", "Civil", 3, "karthik.naidu@university.edu", "9090909090", 7.2, "Active"),
                new Student(0, "Ananya Rao", "EEE2024022", "Electrical", 2, "ananya.rao@university.edu", "9012345678", 8.3, "Active"),
                new Student(0, "Mohammed Faizan", "CSE2021045", "Computer Science", 4, "faizan@university.edu", "9345678901", 8.0, "Graduated"),
                new Student(0, "Divya Lakshmi", "ECE2024003", "Electronics", 2, "divya.lakshmi@university.edu", "9456123780", 8.9, "Active"),
                new Student(0, "Suresh Babu", "MEC2023018", "Mechanical", 3, "suresh.babu@university.edu", "9567890123", 6.8, "On Leave"),
                new Student(0, "Lavanya Iyer", "CSE2025012", "Computer Science", 1, "lavanya.iyer@university.edu", "9678901234", 8.5, "Active"),
                new Student(0, "Harsha Vardhan", "CIV2022027", "Civil", 4, "harsha.vardhan@university.edu", "9789012345", 7.6, "Active"),
                new Student(0, "Pooja Menon", "EEE2025005", "Electrical", 1, "pooja.menon@university.edu", "9890123456", 8.1, "Active"));
    }
}
