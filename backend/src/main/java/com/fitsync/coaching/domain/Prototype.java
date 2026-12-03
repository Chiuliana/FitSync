package com.fitsync.coaching.domain;

/**
 * <b>Prototype pattern</b> (pattern 2; specification, section 8): an object that can make an independent copy of
 * itself. The caller gets a new object of the same kind without knowing how it is put together, and changing the
 * copy never changes the original.
 *
 * @param <T> the kind of object copied
 */
public interface Prototype<T> {

    /** A copy that shares nothing that can change with this object. */
    T deepCopy();
}
