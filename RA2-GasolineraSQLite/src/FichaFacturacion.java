import java.util.Objects;

/**
 * Ficha de configuración de facturación de una estación.
 * El servicio de soporte identifica la ficha por codigoConfiguracion.
 * Cada estación tiene exactamente una ficha y cada ficha pertenece a una sola
 * estación; ambos datos se insertan juntos en una transacción de alta.
 */
public class FichaFacturacion {

    private final String codigoConfiguracion;
    private final String codigoGasolinera;
    private String serieTickets;
    private int siguienteNumero;
    private String textoPieJustificante;

    /**
     * Crea una ficha de facturación.
     *
     * @param codigoConfiguracion   código único de la ficha, usado por soporte
     * @param codigoGasolinera      estación a la que pertenece la ficha
     * @param serieTickets          serie de los tickets emitidos
     * @param siguienteNumero       próximo número de ticket a utilizar
     * @param textoPieJustificante  texto del pie de los justificantes
     */
    public FichaFacturacion(String codigoConfiguracion, String codigoGasolinera,
                            String serieTickets, int siguienteNumero,
                            String textoPieJustificante) {

        // Estos dos códigos son la identidad de la ficha y de su relación.
        this.codigoConfiguracion = Objects.requireNonNull(codigoConfiguracion, "El código de configuración es obligatorio");
        if (codigoConfiguracion.isBlank()) {
            throw new IllegalArgumentException("El código de configuración no puede estar vacío");
        }
        this.codigoGasolinera = Objects.requireNonNull(codigoGasolinera, "El código de gasolinera es obligatorio");
        if (codigoGasolinera.isBlank()) {
            throw new IllegalArgumentException("El código de gasolinera no puede estar vacío");
        }

        this.serieTickets = Objects.requireNonNull(serieTickets, "La serie de tickets es obligatoria");
        this.textoPieJustificante = Objects.requireNonNull(textoPieJustificante, "El texto del pie es obligatorio");
        setSiguienteNumero(siguienteNumero);
    }

    /** Devuelve el código buscado por el servicio de soporte. */
    public String getCodigoConfiguracion() {
        return codigoConfiguracion;
    }

    public String getCodigoGasolinera() {
        return codigoGasolinera;
    }

    public String getSerieTickets() {
        return serieTickets;
    }

    public void setSerieTickets(String serieTickets) {
        this.serieTickets = serieTickets;
    }

    public int getSiguienteNumero() {
        return siguienteNumero;
    }

    /** El siguiente ticket siempre debe ser un número positivo. */
    public void setSiguienteNumero(int siguienteNumero) {
        if (siguienteNumero <= 0) {
            throw new IllegalArgumentException("El siguiente número debe ser mayor que 0");
        }
        this.siguienteNumero = siguienteNumero;
    }

    public String getTextoPieJustificante() {
        return textoPieJustificante;
    }

    public void setTextoPieJustificante(String textoPieJustificante) {
        this.textoPieJustificante = textoPieJustificante;
    }

    /** Dos fichas son iguales si coinciden en su código de configuración. */
    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof FichaFacturacion that)) {
            return false;
        }
        return codigoConfiguracion.equals(that.codigoConfiguracion);
    }

    @Override
    public int hashCode() {
        return Objects.hash(codigoConfiguracion);
    }

    @Override
    public String toString() {
        return "{\"codigoConfiguracion\": \"" + codigoConfiguracion + "\"" +
                ",\"codigoGasolinera\": \"" + codigoGasolinera + "\"" +
                ",\"serieTickets\": \"" + serieTickets + "\"" +
                ",\"siguienteNumero\": " + siguienteNumero +
                ",\"textoPieJustificante\": \"" + textoPieJustificante + "\"}";
    }
}
