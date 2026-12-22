package com.himagar.repository;

import com.himagar.exception.StorageException;

import java.util.List;

/**
 * Where data is kept (a file, a database...). The service only knows this
 * interface, not the real storage, so the storage can change without touching it.
 *
 * GENERICS: T is a type parameter. Repository<StoredCrop> works with crop lots;
 * the same interface could be reused as Repository<Farmer> later.
 */
public interface Repository<T> {

    /** Replaces everything saved with this list. */
    void saveAll(List<T> items) throws StorageException;

    /** Reads everything back. Lines that cannot be read are skipped and counted. */
    LoadResult<T> loadAll() throws StorageException;

    /** GENERIC CLASS nested inside the interface: items + number of skipped lines. */
    final class LoadResult<T> {
        private final List<T> items;
        private final int skipped;

        public LoadResult(List<T> items, int skipped) {
            this.items = items;
            this.skipped = skipped;
        }

        public List<T> getItems() { return items; }
        public int getSkipped()   { return skipped; }
    }
}
