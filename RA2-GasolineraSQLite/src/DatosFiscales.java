import java.util.Objects;

/**
 * Datos fiscales de la empresa. Pueden ser compartidos por varias gasolineras.
 * No se confunden con la ficha de facturación, que solo configura la emisión
 * de documentos de una estación concreta.
 */
public class DatosFiscales {

    private final String codigoFiscal;
    private String razonSocial;
    private String cif;
    private String direccionFiscal;

    /**
     * Crea unos datos fiscales validando los campos obligatorios.
     *
     * @param codigoFiscal    identificador interno y único
     * @param razonSocial     razón social de la empresa
     * @param cif             CIF, único en la base de datos
     * @param direccionFiscal dirección a efectos fiscales
     */
    public DatosFiscales(String codigoFiscal, String razonSocial, String cif, String direccionFiscal) {

        // El código fiscal es la clave de la entidad, por eso es inmutable.
        this.codigoFiscal = Objects.requireNonNull(codigoFiscal, "El código fiscal es obligatorio");
        if (codigoFiscal.isBlank()) {
            throw new IllegalArgumentException("El código fiscal no puede estar vacío");
        }

        this.razonSocial = Objects.requireNonNull(razonSocial, "La razón social es obligatoria");
        this.cif = Objects.requireNonNull(cif, "El CIF es obligatorio");
        this.direccionFiscal = Objects.requireNonNull(direccionFiscal, "La dirección fiscal es obligatoria");
    }

    /** Devuelve el código fiscal; no tiene setter porque es inmutable. */
    public String getCodigoFiscal() {
        return codigoFiscal;
    }

    public String getRazonSocial() {
        return razonSocial;
    }

    public void setRazonSocial(String razonSocial) {
        this.razonSocial = razonSocial;
    }

    public String getCif() {
        return cif;
    }

    public void setCif(String cif) {
        this.cif = cif;
    }

    public String getDireccionFiscal() {
        return direccionFiscal;
    }

    public void setDireccionFiscal(String direccionFiscal) {
        this.direccionFiscal = direccionFiscal;
    }

    /** Dos registros son iguales si coinciden en el código fiscal. */
    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof DatosFiscales that)) {
            return false;
        }
        return codigoFiscal.equals(that.codigoFiscal);
    }

    @Override
    public int hashCode() {
        return Objects.hash(codigoFiscal);
    }

    @Override
    public String toString() {
        return "{\"codigoFiscal\": \"" + codigoFiscal + "\"" +
                ",\"razonSocial\": \"" + razonSocial + "\"" +
                ",\"cif\": \"" + cif + "\"" +
                ",\"direccionFiscal\": \"" + direccionFiscal + "\"}";
    }
}
