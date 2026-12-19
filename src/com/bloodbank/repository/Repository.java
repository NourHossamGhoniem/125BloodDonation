package com.bloodbank.repository;

/**
 * Repository
 * Owner: Nour (shared generic interface)
 */
public interface Repository<T, ID> {

    void save(T entity);
    java.util.Optional<T> findById(ID id);
    java.util.List<T> findAll();
    void delete(ID id);
}
