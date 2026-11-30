import java.text.SimpleDateFormat;
import java.util.Date;


public class Pago implements Comparable<Pago>{

    // El ID definitivo lo genera la base de datos con AUTOINCREMENT al insertar.
    private int ID;
    private int IDcliente;
    private Date fecha;
    private double importe;
    private double litros;
    private Combustible combustible;

    public Pago(int ID, int IDcliente, Date fecha, double importe, double litros, Combustible combustible) {
        this.ID = ID;
        this.IDcliente = IDcliente;
        this.fecha = fecha;
        this.importe = importe;
        this.litros = litros;
        this.combustible = combustible;
    }

    public int getID() {
        return ID;
    }

    /** Actualiza el ID con la clave generada por la base de datos. */
    public void setID(int ID) {
        this.ID = ID;
    }

    public int getIDcliente() {
        return IDcliente;
    }

    public void setIDcliente(int IDcliente) {
        this.IDcliente = IDcliente;
    }

    public Date getFecha() {
        return fecha;
    }

    public void setFecha(Date fecha) {
        this.fecha = fecha;
    }

    public double getImporte() {
        return importe;
    }

    public void setImporte(int importe) {
        this.importe = importe;
    }

    public double getLitros() {
        return litros;
    }

    public void setLitros(int litros) {
        this.litros = litros;
    }

    public Combustible getCombustible() {
        return combustible;
    }

    public void setCombustible(Combustible combustible) {
        this.combustible = combustible;
    }

    @Override
    public String toString() {
        SimpleDateFormat formateador = new SimpleDateFormat("dd/MM/yyyy");

        return "{\"id\": " + ID +
                ",\"idCliente\": " + IDcliente +
                ",\"fecha\": " + formateador.format(fecha) +
                ",\"importe\": " + importe +
                ",\"litros\": " + litros +
                ",\"combustible\": " + combustible.toString() +
                "}";
    }

    @Override
    public int compareTo(Pago p) {

        return p.getFecha().compareTo(fecha);
    }
}
