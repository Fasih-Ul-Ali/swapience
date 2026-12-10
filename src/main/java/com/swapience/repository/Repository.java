package com.swapience.repository;

import java.util.List;
import java.util.Optional;

/**
 * What every store of one kind of object can do.
 *
 * <p>The services are written against this interface, so the comma separated files used
 * now could be replaced by the MySQL database in the design document without touching a
 * single service.</p>
 *
 * @param <T> the kind of object stored
 */
public interface Repository<T> {

    /**
     * Stores an object, replacing any earlier one with the same identifier.
     *
     * @param item the object to store, not null
     * @return the same object
     */
    T save(T item);

    /**
     * Finds one object by identifier.
     *
     * @param id the identifier
     * @return the object, or empty when nothing is stored under that identifier
     */
    Optional<T> findById(long id);

    /**
     * Returns every stored object.
     *
     * @return a copy of the contents, safe to iterate while the store changes
     */
    List<T> findAll();

    /**
     * Removes one object.
     *
     * @param id the identifier
     * @return true when something was removed
     */
    boolean deleteById(long id);

    /**
     * Returns how many objects are stored.
     *
     * @return the count
     */
    int count();
}
