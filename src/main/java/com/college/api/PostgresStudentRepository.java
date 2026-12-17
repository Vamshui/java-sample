package com.college.api;

import java.math.BigDecimal;
import java.net.URI;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class PostgresStudentRepository implements StudentRepository {
    private static final String UNIQUE_VIOLATION = "23505";

    private final String url;
    private final String user;
    private final String password;

    /** Accepts jdbc:postgresql://host:port/db or postgres://user:pass@host:port/db. */
    public PostgresStudentRepository(String databaseUrl) {
        String u = System.getenv("DB_USER");
        String p = System.getenv("DB_PASSWORD");
        if (databaseUrl.startsWith("postgres://") || databaseUrl.startsWith("postgresql://")) {
            URI uri = URI.create(databaseUrl);
            if (uri.getUserInfo() != null) {
                String[] parts = uri.getUserInfo().split(":", 2);
                u = parts[0];
                p = parts.length > 1 ? parts[1] : p;
            }
            databaseUrl = "jdbc:postgresql://" + uri.getHost() + (uri.getPort() > 0 ? ":" + uri.getPort() : "")
                    + uri.getPath() + (uri.getQuery() != null ? "?" + uri.getQuery() : "");
        }
        this.url = databaseUrl;
        this.user = u;
        this.password = p;
        init();
        seedIfEmpty();
    }

    private Connection connect() throws SQLException {
        return user == null ? DriverManager.getConnection(url) : DriverManager.getConnection(url, user, password);
    }

    private void init() {
        // The db container may still be starting, so retry for a while.
        for (int attempt = 1; ; attempt++) {
            try (Connection c = connect(); Statement st = c.createStatement()) {
                st.execute("""
                        CREATE TABLE IF NOT EXISTS students (
                          id BIGSERIAL PRIMARY KEY,
                          name TEXT NOT NULL,
                          roll_no TEXT NOT NULL,
                          department TEXT NOT NULL,
                          year INT NOT NULL,
                          email TEXT NOT NULL
                        )""");
                st.execute("ALTER TABLE students ADD COLUMN IF NOT EXISTS phone TEXT NOT NULL DEFAULT ''");
                st.execute("ALTER TABLE students ADD COLUMN IF NOT EXISTS cgpa NUMERIC(4,2) NOT NULL DEFAULT 0");
                st.execute("ALTER TABLE students ADD COLUMN IF NOT EXISTS status TEXT NOT NULL DEFAULT 'Active'");
                st.execute("CREATE UNIQUE INDEX IF NOT EXISTS students_roll_no_uq ON students (lower(roll_no))");
                return;
            } catch (SQLException e) {
                if (attempt >= 30) {
                    throw new IllegalStateException("Cannot connect to database: " + e.getMessage(), e);
                }
                System.out.println("Waiting for database (" + attempt + "): " + e.getMessage());
                try {
                    Thread.sleep(2000);
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                    throw new IllegalStateException(ie);
                }
            }
        }
    }

    private void seedIfEmpty() {
        if (findAll().isEmpty()) {
            SampleData.students().forEach(this::create);
        }
    }

    private static Student map(ResultSet rs) throws SQLException {
        return new Student(rs.getLong("id"), rs.getString("name"), rs.getString("roll_no"),
                rs.getString("department"), rs.getInt("year"), rs.getString("email"),
                rs.getString("phone"), rs.getDouble("cgpa"), rs.getString("status"));
    }

    @Override
    public List<Student> findAll() {
        try (Connection c = connect(); Statement st = c.createStatement();
             ResultSet rs = st.executeQuery("SELECT * FROM students ORDER BY id")) {
            List<Student> list = new ArrayList<>();
            while (rs.next()) {
                list.add(map(rs));
            }
            return list;
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
    }

    @Override
    public Student create(Student s) {
        String sql = "INSERT INTO students (name, roll_no, department, year, email, phone, cgpa, status) "
                + "VALUES (?,?,?,?,?,?,?,?) RETURNING *";
        try (Connection c = connect(); PreparedStatement ps = c.prepareStatement(sql)) {
            bind(ps, s);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return map(rs);
            }
        } catch (SQLException e) {
            throw translate(e, s);
        }
    }

    @Override
    public Optional<Student> update(long id, Student s) {
        String sql = "UPDATE students SET name=?, roll_no=?, department=?, year=?, email=?, phone=?, cgpa=?, status=? "
                + "WHERE id=? RETURNING *";
        try (Connection c = connect(); PreparedStatement ps = c.prepareStatement(sql)) {
            bind(ps, s);
            ps.setLong(9, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw translate(e, s);
        }
    }

    @Override
    public boolean delete(long id) {
        try (Connection c = connect(); PreparedStatement ps = c.prepareStatement("DELETE FROM students WHERE id=?")) {
            ps.setLong(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new IllegalStateException(e);
        }
    }

    private static RuntimeException translate(SQLException e, Student s) {
        if (UNIQUE_VIOLATION.equals(e.getSQLState())) {
            return new ConflictException("Roll number " + s.rollNo() + " already exists");
        }
        return new IllegalStateException(e);
    }

    private static void bind(PreparedStatement ps, Student s) throws SQLException {
        ps.setString(1, s.name());
        ps.setString(2, s.rollNo());
        ps.setString(3, s.department());
        ps.setInt(4, s.year());
        ps.setString(5, s.email());
        ps.setString(6, s.phone());
        ps.setBigDecimal(7, BigDecimal.valueOf(s.cgpa()));
        ps.setString(8, s.status());
    }
}
