package EntitiesCreator.Classes;

/**
 * The outcome of an operation: a {@link Type}, plus a value or an exception.
 *
 * <p>Used for reading the config ({@code OpResult<Config>}) and for each database write
 * ({@code OpResult<EntityClass>}, whose value is the entity even when the write failed, so the report can list it).
 *
 * @param <T> the type of the value
 */
public class OpResult<T> {

    /** What happened. */
    public enum Type {
        /** The operation worked; the value holds the result. */
        SUCCESS,
        /** The operation failed (not used at the moment). */
        FAILURE,
        /** A database write failed and was rolled back; the value holds the entity. */
        SQL_ERROR,
        /** {@code config.xml} didn't exist; a sample was written and must be filled in. */
        CONFIG_CREATED,
        /** An exception was caught; the error holds it. */
        EX_ERROR,
        /** The operation was cancelled (not used at the moment). */
        EXITED
    }

    //<editor-fold desc="Variaveis" defaultstate="collapsed">
    private Type type;
    private T value;
    private Exception error;
    //</editor-fold>

    //<editor-fold desc="Construtores" defaultstate="collapsed">
    /**
     * Creates an empty result: no type, value or error.
     */
    public OpResult() {
        this.type = null;
        this.value = null;
        this.error = null;
    }

    /**
     * Creates a result with a type only.
     *
     * @param type the result type
     */
    public OpResult(Type type) {
        super();
        this.type = type;
    }

    /**
     * Creates a result with a type and a value.
     *
     * @param type  the result type
     * @param value the value
     */
    public OpResult(Type type, T value) {
        super();
        this.type = type;
        this.value = value;
    }

    /**
     * Creates a result with a type and the exception that caused it.
     *
     * @param type  the result type
     * @param error the exception
     */
    public OpResult(Type type, Exception error) {
        super();
        this.type = type;
        this.error = error;
    }
    //</editor-fold>

    //<editor-fold desc="Getters" defaultstate="collapsed">
    /**
     * @return the result type
     */
    public Type getType() {
        return type;
    }

    /**
     * @return the value, or {@code null} when there is none
     */
    public T getValue() {
        return value;
    }

    /**
     * @return the exception, or {@code null} when there is none
     */
    public Exception getError() {
        return error;
    }
    //</editor-fold>

    @Override
    public String toString() {
        return "OpResult{" + "type=" + type + ", value=" + value + ", error=" + error + '}';
    }


}
