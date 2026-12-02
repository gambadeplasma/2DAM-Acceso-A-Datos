/**
 * Estados de servicio de un surtidor.
 * Cambiar de estado nunca implica dar de baja el equipo: sigue perteneciendo
 * a la misma estación aunque esté averiado o en mantenimiento.
 */
public enum EstadoSurtidor {
    OPERATIVO,
    AVERIADO,
    MANTENIMIENTO
}
