package com.swapience.repository;

import com.swapience.util.CsvUtil;
import com.swapience.util.Validation;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * A store that keeps objects in memory and writes them to one comma separated file.
 *
 * <p>Reads are served from a {@link ConcurrentHashMap}, which is what lets the escrow
 * worker read sessions while the interface thread writes one. Saving writes to a
 * temporary file first and then moves it over the real one, so a crash halfway through
 * leaves the previous file whole rather than half a file that cannot be read.</p>
 *
 * @param <T> the kind of object stored
 */
public abstract class CsvRepository<T> implements Repository<T> {

    /** Logger for this class. */
    private static final Logger LOG = Logger.getLogger(CsvRepository.class.getName());

    /** The objects, by identifier. */
    private final Map<Long, T> items = new ConcurrentHashMap<>();

    /** The file this store reads and writes. */
    private final Path file;

    /**
     * Creates a store over one file.
     *
     * @param directory the folder holding the data files
     * @param fileName  the file name, for example {@code users.csv}
     */
    protected CsvRepository(final String directory, final String fileName) {
        this.file = Path.of(Validation.requireText(directory, "Data directory"),
                Validation.requireText(fileName, "File name"));
    }

    /**
     * Returns the identifier of an object.
     *
     * @param item the object
     * @return its identifier
     */
    protected abstract long idOf(T item);

    /**
     * Returns the first line of the file, naming the columns.
     *
     * @return the header line
     */
    protected abstract String header();

    /**
     * Turns an object into its columns.
     *
     * @param item the object
     * @return the column values, in the order the header names them
     */
    protected abstract List<String> toRow(T item);

    /**
     * Builds an object from its columns.
     *
     * @param row the column values
     * @return the object
     */
    protected abstract T fromRow(List<String> row);

    @Override
    public T save(final T item) {
        Validation.requireNotNull(item, "Item");
        items.put(idOf(item), item);
        return item;
    }

    @Override
    public Optional<T> findById(final long id) {
        return Optional.ofNullable(items.get(id));
    }

    @Override
    public List<T> findAll() {
        return new ArrayList<>(items.values());
    }

    @Override
    public boolean deleteById(final long id) {
        return items.remove(id) != null;
    }

    @Override
    public int count() {
        return items.size();
    }

    /**
     * Returns the file this store reads and writes.
     *
     * @return the path
     */
    public Path getFile() {
        return file;
    }

    /**
     * Reads the file into memory.
     *
     * <p>A missing file is not an error: the first run of the application has no data
     * yet, and an empty store is the right starting point.</p>
     *
     * @throws IOException when the file exists but cannot be read
     */
    public void load() throws IOException {
        items.clear();
        if (!Files.exists(file)) {
            LOG.log(Level.INFO, "No file at {0} yet, starting with an empty {1}.",
                    new Object[]{file, getClass().getSimpleName()});
            return;
        }
        final List<String> lines = Files.readAllLines(file, StandardCharsets.UTF_8);
        for (int i = 1; i < lines.size(); i++) {
            final String line = lines.get(i);
            if (line.trim().isEmpty()) {
                continue;
            }
            try {
                final T item = fromRow(CsvUtil.split(line));
                items.put(idOf(item), item);
            } catch (final RuntimeException e) {
                // One damaged row must not stop the application from opening. Report it
                // and carry on, so the rest of the data is still usable.
                LOG.log(Level.WARNING, "Skipping line " + (i + 1) + " of " + file + ".", e);
            }
        }
        LOG.log(Level.INFO, "Loaded {0} rows from {1}.",
                new Object[]{items.size(), file});
    }

    /**
     * Writes memory back to the file.
     *
     * @throws IOException when the file cannot be written
     */
    public void flush() throws IOException {
        final Path directory = file.getParent();
        if (directory != null) {
            Files.createDirectories(directory);
        }
        final List<String> lines = new ArrayList<>(items.size() + 1);
        lines.add(header());
        for (final T item : items.values()) {
            lines.add(CsvUtil.join(toRow(item)));
        }
        final Path temporary = file.resolveSibling(file.getFileName() + ".tmp");
        Files.write(temporary, lines, StandardCharsets.UTF_8);
        Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING);
    }
}
