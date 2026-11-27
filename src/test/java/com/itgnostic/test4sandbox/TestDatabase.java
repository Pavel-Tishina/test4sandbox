package com.itgnostic.test4sandbox;

import com.itgnostic.test4sandbox.db.entity.EmployeeEntity;
import org.hibernate.SessionFactory;
import org.hibernate.cfg.Configuration;

import java.util.UUID;

/** A throw-away in-memory H2 database with the employee table, for tests. */
public final class TestDatabase {
    private TestDatabase() {}

    public static SessionFactory createSessionFactory() {
        return new Configuration()
                .addAnnotatedClass(EmployeeEntity.class)
                .setProperty("hibernate.connection.url", "jdbc:h2:mem:" + UUID.randomUUID() + ";DB_CLOSE_DELAY=-1")
                .setProperty("hibernate.connection.username", "sa")
                .setProperty("hibernate.connection.password", "")
                .setProperty("hibernate.hbm2ddl.auto", "create-drop")
                .buildSessionFactory();
    }
}
