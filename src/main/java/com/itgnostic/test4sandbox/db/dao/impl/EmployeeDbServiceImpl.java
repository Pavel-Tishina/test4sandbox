package com.itgnostic.test4sandbox.db.dao.impl;

import com.itgnostic.test4sandbox.db.dao.EmployeeDbService;
import com.itgnostic.test4sandbox.db.entity.EmployeeEntity;
import org.hibernate.SessionFactory;

import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;

/**
 * Hibernate based DAO.
 * <p>
 * Every operation runs in its own short-lived {@link org.hibernate.Session}: a Session is not thread-safe,
 * and this DAO is shared by all concurrent HTTP requests. Returned entities are therefore detached.
 */
public class EmployeeDbServiceImpl implements EmployeeDbService {
    private static final String ENTITY_NAME = EmployeeEntity.class.getName();

    private final SessionFactory sessionFactory;

    public EmployeeDbServiceImpl(SessionFactory sessionFactory) {
        this.sessionFactory = sessionFactory;
    }

    @Override
    public Long add(EmployeeEntity e) {
        if (e.getId() != null)
            return null;

        sessionFactory.inTransaction(session -> session.persist(e));
        return e.getId();
    }

    @Override
    public EmployeeEntity get(long id) {
        return sessionFactory.fromSession(session -> session.find(EmployeeEntity.class, id));
    }

    @Override
    public List<EmployeeEntity> get(long page, long limit) {
        return sessionFactory.fromSession(session ->
                session.createSelectionQuery("FROM " + ENTITY_NAME + " e ORDER BY e.id", EmployeeEntity.class)
                        .setFirstResult((int) (page * limit))
                        .setMaxResults((int) limit)
                        .list());
    }

    @Override
    public List<EmployeeEntity> getPossibleSupervisors(Long subId) {
        return sessionFactory.fromSession(session ->
                session.createSelectionQuery("FROM " + ENTITY_NAME + " e ORDER BY e.id", EmployeeEntity.class)
                        .list());
    }

    @Override
    public List<EmployeeEntity> getList(Collection<Long> ids) {
        return sessionFactory.fromSession(session ->
                session.createSelectionQuery("FROM " + ENTITY_NAME + " e WHERE e.id IN :ids ORDER BY e.id", EmployeeEntity.class)
                        .setParameter("ids", ids)
                        .list());
    }

    @Override
    public EmployeeEntity modify(EmployeeEntity e) {
        if (e == null || e.getId() == null)
            return null;

        return sessionFactory.fromTransaction(session -> {
            EmployeeEntity existed = session.find(EmployeeEntity.class, e.getId());
            if (existed == null || existed.equals(e) || !existed.getCreated().equals(e.getCreated()))
                return null;

            if (!Objects.equals(existed.getSupervisor(), e.getSupervisor()))
                existed.setSupervisor(e.getSupervisor());

            if (!Objects.equals(existed.getPosition(), e.getPosition()))
                existed.setPosition(e.getPosition());

            if (!Objects.equals(existed.getFirstName(), e.getFirstName()))
                existed.setFirstName(e.getFirstName());

            if (!Objects.equals(existed.getLastName(), e.getLastName()))
                existed.setLastName(e.getLastName());

            if (!Objects.equals(existed.getSubordinates(), e.getSubordinates()))
                existed.setSubordinates(e.getSubordinates() == null
                        ? new HashSet<>() : new HashSet<>(e.getSubordinates()));

            return existed; // changes are flushed when the transaction commits
        });
    }

    @Override
    public Boolean del(EmployeeEntity e) {
        if (e.getId() == null)
            return null;

        return sessionFactory.fromTransaction(session -> {
            EmployeeEntity existed = session.find(EmployeeEntity.class, e.getId());
            if (existed == null)
                return false;

            session.remove(existed);
            return true;
        });
    }

    @Override
    public Long getTotal() {
        return sessionFactory.fromSession(session ->
                session.createSelectionQuery("SELECT count(e) FROM " + ENTITY_NAME + " e", Long.class)
                        .getSingleResult());
    }
}
