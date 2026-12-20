package com.bloodbank.repository;


public interface Repository<T, ID> {

    void save(T entity);
    java.util.Optional<T> findById(ID id);
    java.util.List<T> findAll();
    void delete(ID id);
}
