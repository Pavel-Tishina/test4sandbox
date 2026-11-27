package com.itgnostic.test4sandbox.db.entity;

import jakarta.persistence.*;

import java.util.Date;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

import static com.itgnostic.test4sandbox.common.Const.DB_TABLE_NAME;

@Entity
@Table(name = DB_TABLE_NAME)
public class EmployeeEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "FIRST_NAME", nullable = false)
    private String firstName;

    @Column(name = "LAST_NAME", nullable = false)
    private String lastName;

    @Column(name = "A_POSITION")
    private String position;

    @Column(name = "SUPERVISOR")
    private Long supervisor;

    @Column(name = "SUBORDINATES", nullable = false)
    private Set<Long> subordinates = new HashSet<>();

    @Column(name = "CREATED_DATE", nullable = false, updatable = false)
    private Date created = new Date();

    public EmployeeEntity() {}

    public Long getId() {
        return id;
    }

    public String getFirstName() {
        return firstName;
    }

    public void setFirstName(String firstName) {
        this.firstName = firstName;
    }

    public String getLastName() {
        return lastName;
    }

    public void setLastName(String lastName) {
        this.lastName = lastName;
    }

    public String getPosition() {
        return position;
    }

    public void setPosition(String position) {
        this.position = position;
    }

    public Long getSupervisor() {
        return supervisor;
    }

    public void setSupervisor(Long supervisor) {
        this.supervisor = supervisor;
    }

    public Set<Long> getSubordinates() {
        return subordinates;
    }

    public void setSubordinates(Set<Long> subordinates) {
        this.subordinates = subordinates;
    }

    public Date getCreated() {
        return created;
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof EmployeeEntity e
                && Objects.equals(e.getId(), id)
                && Objects.equals(e.getSupervisor(), supervisor)
                && Objects.equals(e.getCreated(), created)
                && Objects.equals(e.getFirstName(), firstName)
                && Objects.equals(e.getLastName(), lastName)
                && Objects.equals(e.getPosition(), position)
                && Objects.equals(e.getSubordinates(), subordinates);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, supervisor, created, firstName, lastName, position, subordinates);
    }

    @Override
    public EmployeeEntity clone() {
        EmployeeEntity cloneE = new EmployeeEntity();
        cloneE.id = id;
        cloneE.created = created;
        cloneE.lastName = lastName;
        cloneE.position = position;
        cloneE.firstName = firstName;
        cloneE.supervisor = supervisor;
        cloneE.subordinates = subordinates;

        return cloneE;
    }
}
