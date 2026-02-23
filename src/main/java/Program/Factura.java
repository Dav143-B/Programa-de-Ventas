import java.io.Serializable;
import java.util.List;

public class Factura implements Serializable {
    private static final long serialVersionUID = 3L;
    private String numero;
    private String fecha;
    private String cliente;
    private String ruc;
    private List<DetalleVenta> detalles;
    private double subtotal;
    private double descuentoTotal;
    private double iva;
    private double total;
    private boolean incluyeIva;
    private String estado;
    private double montoPagado;
    private double cambio;

    public Factura(String numero, String fecha, String cliente, String ruc, List<DetalleVenta> detalles,
                   double subtotal, double descuentoTotal, double iva, double total,
                   boolean incluyeIva, String estado, double montoPagado, double cambio) {
        this.numero = numero; this.fecha = fecha; this.cliente = cliente; this.ruc = ruc;
        this.detalles = detalles; this.subtotal = subtotal; this.descuentoTotal = descuentoTotal;
        this.iva = iva; this.total = total; this.incluyeIva = incluyeIva;
        this.estado = estado; this.montoPagado = montoPagado; this.cambio = cambio;
    }

    public String getNumero() { return numero; }
    public String getFecha() { return fecha; }
    public String getCliente() { return cliente; }
    public void setCliente(String cliente) { this.cliente = cliente; }
    public String getRuc() { return ruc; }
    public void setRuc(String ruc) { this.ruc = ruc; }
    public List<DetalleVenta> getDetalles() { return detalles; }
    public double getSubtotal() { return subtotal; }
    public double getDescuentoTotal() { return descuentoTotal; }
    public double getIva() { return iva; }
    public double getTotal() { return total; }
    public boolean isIncluyeIva() { return incluyeIva; }
    public String getEstado() { return estado; }
    public double getMontoPagado() { return montoPagado; }
    public double getCambio() { return cambio; }

    public void setEstado(String estado) { this.estado = estado; }
    public void setIncluyeIva(boolean incluyeIva) { this.incluyeIva = incluyeIva; }
    public void setIva(double iva) { this.iva = iva; }
    public void setTotal(double total) { this.total = total; }

    // NUEVOS SETTERS
    public void setMontoPagado(double montoPagado) { this.montoPagado = montoPagado; }
    public void setCambio(double cambio) { this.cambio = cambio; }
}