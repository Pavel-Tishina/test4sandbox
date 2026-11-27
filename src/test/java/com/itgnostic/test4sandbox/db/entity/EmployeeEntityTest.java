package com.itgnostic.test4sandbox.db.entity;

import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

@TestMethodOrder(MethodOrderer.MethodName.class)
class EmployeeEntityTest {
    private static final EmployeeEntity e1 = new EmployeeEntity();
    private static final EmployeeEntity e2 = new EmployeeEntity();

    // test draft-entities
    @Test
    void t0_testConstructor() throws InterruptedException {
        // created in one time draft-entities
        assertEquals(e1, e2);

        Thread.sleep(1); // Wait 0,001 sec

        EmployeeEntity laterE = new EmployeeEntity();
        assertNotEquals(e1, laterE);
    }

    @Test
    void t1_equalsTest() {
        assertEquals(e1, e2);

        e2.setPosition("");
        assertNotEquals(e1, e2);
    }
}
