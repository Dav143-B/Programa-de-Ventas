import java.io.Serializable;

public class DetalleVenta implements Serializable {
    private static final long serialVersionUID = 2L;
    private Producto producto;
    private int cantidad;
    private double descuentoPorcentaje;

    public DetalleVenta(Producto producto, int cantidad, double descuentoPorcentaje) {
        this.producto = producto; this.cantidad = cantidad; this.descuentoPorcentaje = descuentoPorcentaje;
    }

    public Producto getProducto() { return producto; }
    public int getCantidad() { return cantidad; }
    public double getDescuentoPorcentaje() { return descuentoPorcentaje; }

    // --- NUEVOS SETTERS PARA PODER EDITAR EN LA TABLA ---
    public void setCantidad(int cantidad) { this.cantidad = cantidad; }
    public void setDescuentoPorcentaje(double descuentoPorcentaje) { this.descuentoPorcentaje = descuentoPorcentaje; }
    // ----------------------------------------------------

    public double getMontoDescontado() {
        return (producto.getPrecio() * cantidad) * (descuentoPorcentaje / 100.0);
    }

    public double getImporte() {
        return (producto.getPrecio() * cantidad) - getMontoDescontado();
    }
}