import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Agrupa todos los datos necesarios para dar de alta una estación completa.
 * No se persiste como entidad: es la unidad de trabajo que el repositorio
 * inserta en una sola transacción, de modo que no queden altas incompletas.
 */
public class AltaEstacion {

    private final Gasolinera gasolinera;
    private final FichaFacturacion ficha;
    private final List<Surtidor> surtidores;
    private final DatosFiscales datosFiscalesNuevos;
    private final String codigoDatosFiscalesExistente;

    /**
     * Crea y valida un alta completa antes de acceder a la base de datos.
     *
     * @param gasolinera                 estación a dar de alta
     * @param ficha                      ficha de facturación de esa estación
     * @param surtidores                 al menos un surtidor asignado a la estación
     * @param datosFiscalesNuevos        datos fiscales a crear, o null
     * @param codigoDatosFiscalesExistente código de datos fiscales ya existentes, o null
     */
    public AltaEstacion(Gasolinera gasolinera, FichaFacturacion ficha, List<Surtidor> surtidores,
                        DatosFiscales datosFiscalesNuevos, String codigoDatosFiscalesExistente) {

        this.gasolinera = Objects.requireNonNull(gasolinera, "La gasolinera es obligatoria");
        this.ficha = Objects.requireNonNull(ficha, "La ficha de facturación es obligatoria");

        if (surtidores == null || surtidores.isEmpty()) {
            throw new IllegalArgumentException("Una estación debe tener al menos un surtidor");
        }

        // Todas las piezas del alta deben apuntar a la misma estación.
        String codigoEstacion = gasolinera.getCodigoInterno();
        if (!ficha.getCodigoGasolinera().equals(codigoEstacion)) {
            throw new IllegalArgumentException("La ficha no pertenece a la estación del alta");
        }

        Set<Integer> numerosVistos = new HashSet<>();
        Set<String> equiposVistos = new HashSet<>();

        for (Surtidor surtidor : surtidores) {
            Objects.requireNonNull(surtidor, "La lista de surtidores no puede contener nulos");
            if (!surtidor.getCodigoGasolinera().equals(codigoEstacion)) {
                throw new IllegalArgumentException("Un surtidor no pertenece a la estación del alta");
            }
            // El número visible se repite en otras estaciones, pero no dentro de esta.
            if (!numerosVistos.add(surtidor.getNumeroVisible())) {
                throw new IllegalArgumentException("El número visible está repetido dentro de la estación");
            }
            if (!equiposVistos.add(surtidor.getCodigoEquipo())) {
                throw new IllegalArgumentException("El código de equipo está repetido en el alta");
            }
        }

        if (datosFiscalesNuevos != null && codigoDatosFiscalesExistente != null) {
            throw new IllegalArgumentException("No se pueden crear y seleccionar datos fiscales a la vez");
        }

        // Si se asocian datos fiscales, la estación debe apuntar al mismo código
        // para que la clave foránea quede coherente dentro de la transacción.
        String codigoFiscalEsperado = datosFiscalesNuevos != null
                ? datosFiscalesNuevos.getCodigoFiscal()
                : codigoDatosFiscalesExistente;
        if (codigoFiscalEsperado != null
                && !codigoFiscalEsperado.equals(gasolinera.getCodigoDatosFiscales())) {
            throw new IllegalArgumentException("La estación debe apuntar a los datos fiscales del alta");
        }

        this.surtidores = List.copyOf(surtidores);
        this.datosFiscalesNuevos = datosFiscalesNuevos;
        this.codigoDatosFiscalesExistente = codigoDatosFiscalesExistente;
    }

    public Gasolinera getGasolinera() {
        return gasolinera;
    }

    public FichaFacturacion getFicha() {
        return ficha;
    }

    public List<Surtidor> getSurtidores() {
        return surtidores;
    }

    /** Devuelve los datos fiscales a crear, o null si se reutilizan otros. */
    public DatosFiscales getDatosFiscalesNuevos() {
        return datosFiscalesNuevos;
    }

    /** Devuelve el código fiscal existente a asociar, o null si no se asocia ninguno. */
    public String getCodigoDatosFiscalesExistente() {
        return codigoDatosFiscalesExistente;
    }
}
