package EntitiesCreator.Classes;

public class OpResult<T> {

    public enum Type {
        SUCCESS,
        FAILURE,
        SQL_ERROR,
        CONFIG_CREATED,
        EX_ERROR,
        EXITED
    }

    //<editor-fold desc="Variaveis" defaultstate="collapsed">
    private Type type;
    private T value;
    private Exception error;
    //</editor-fold>

    //<editor-fold desc="Construtores" defaultstate="collapsed">
    /**
     * Construtor.
     */
    public OpResult() {
        this.type = null;
        this.value = null;
        this.error = null;
    }

    /**
     * Construtor.
     *
     * @param type Tipo de resultado.
     */
    public OpResult(Type type) {
        super();
        this.type = type;
    }

    /**
     * Construtor.
     *
     * @param type Tipo de resultado.
     * @param value Objeto/Valor.
     */
    public OpResult(Type type, T value) {
        super();
        this.type = type;
        this.value = value;
    }

    /**
     * Construtor.
     *
     * @param type Tipo de resultado.
     * @param error Exception
     */
    public OpResult(Type type, Exception error) {
        super();
        this.type = type;
        this.error = error;
    }
    //</editor-fold>

    //<editor-fold desc="Getters" defaultstate="collapsed">
    /**
     * Obter o tipo de resultado.
     *
     * @return TypeResult
     */
    public Type getType() {
        return type;
    }

    /**
     * Obter o valor do resultado.
     *
     * @return Objeto de Tipo.
     */
    public T getValue() {
        return value;
    }

    /**
     * Obter o erro do resultado.
     *
     * @return Exception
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
