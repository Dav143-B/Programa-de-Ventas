import com.itextpdf.text.*;
import com.itextpdf.text.pdf.PdfPTable;
import com.itextpdf.text.pdf.PdfWriter;
import java.io.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class GestionVentas {
    private List<DetalleVenta> carrito = new ArrayList<>();
    private List<Factura> historialVentas = new ArrayList<>();
    private List<Usuario> listaUsuarios = new ArrayList<>();
    private int contadorFacturas = 1000;

    public GestionVentas() {
        cargarHistorial();
        cargarUsuarios();
    }

    private void cargarUsuarios() {
        File archivo = new File("usuarios.dat");
        if (archivo.exists()) {
            try (ObjectInputStream ois = new ObjectInputStream(new FileInputStream(archivo))) {
                listaUsuarios = (List<Usuario>) ois.readObject();
            } catch (Exception e) { e.printStackTrace(); }
        } else {
            listaUsuarios.add(new Usuario("admin", "admin123", "ADMIN"));
            guardarUsuarios();
        }
    }

    public void guardarUsuarios() {
        try (ObjectOutputStream oos = new ObjectOutputStream(new FileOutputStream("usuarios.dat"))) {
            oos.writeObject(listaUsuarios);
        } catch (Exception e) { e.printStackTrace(); }
    }

    public List<Usuario> getListaUsuarios() { return listaUsuarios; }

    public Usuario autenticar(String user, String pass) {
        return listaUsuarios.stream().filter(u -> u.getUsername().equals(user) && u.getPassword().equals(pass)).findFirst().orElse(null);
    }

    public void agregarAlCarrito(DetalleVenta detalle) { carrito.add(detalle); }
    public List<DetalleVenta> getCarrito() { return carrito; }
    public void limpiarCarrito() { carrito.clear(); }
    public List<Factura> getHistorialVentas() { return historialVentas; }

    public double calcularSubtotal() { return carrito.stream().mapToDouble(d -> d.getProducto().getPrecio() * d.getCantidad()).sum(); }
    public double calcularDescuentoTotal() { return carrito.stream().mapToDouble(DetalleVenta::getMontoDescontado).sum(); }
    public double calcularImporteNeto() { return carrito.stream().mapToDouble(DetalleVenta::getImporte).sum(); }
    public double calcularImpuesto(boolean incluyeIva) { return incluyeIva ? calcularImporteNeto() * 0.16 : 0.0; }
    public double calcularTotal(boolean incluyeIva) { return calcularImporteNeto() + calcularImpuesto(incluyeIva); }

    public Factura procesarVenta(String cliente, String ruc, boolean incluyeIva, String estado, double pagado, double cambio) {
        contadorFacturas++;
        String numFactura = "FAC-" + contadorFacturas;
        String fecha = LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss"));
        List<DetalleVenta> detallesGuardados = new ArrayList<>(carrito);
        Factura nuevaFactura = new Factura(numFactura, fecha, cliente, ruc, detallesGuardados,
                calcularSubtotal(), calcularDescuentoTotal(), calcularImpuesto(incluyeIva),
                calcularTotal(incluyeIva), incluyeIva, estado, pagado, cambio);
        historialVentas.add(nuevaFactura);
        guardarHistorial();
        return nuevaFactura;
    }

    // CAMBIO AQUI: Recibe pagado y cambio
    public void modificarFacturaAdmin(Factura f, boolean nuevoIva, String nuevoEstado, double pagado, double cambio) {
        f.setEstado(nuevoEstado);
        f.setIncluyeIva(nuevoIva);
        f.setMontoPagado(pagado);
        f.setCambio(cambio);

        double importeNetoFactura = f.getSubtotal() - f.getDescuentoTotal();
        double ivaCalculado = nuevoIva ? importeNetoFactura * 0.16 : 0.0;
        f.setIva(ivaCalculado);
        f.setTotal(importeNetoFactura + ivaCalculado);
        guardarHistorial();
    }

    public void eliminarFactura(Factura factura) {
        historialVentas.remove(factura);
        guardarHistorial();
    }

    private void guardarHistorial() {
        try (ObjectOutputStream oos = new ObjectOutputStream(new FileOutputStream("historial.dat"))) { oos.writeObject(historialVentas); } catch (Exception e) { e.printStackTrace(); }
    }

    @SuppressWarnings("unchecked")
    private void cargarHistorial() {
        File archivo = new File("historial.dat");
        if (archivo.exists()) {
            try (ObjectInputStream ois = new ObjectInputStream(new FileInputStream(archivo))) {
                historialVentas = (List<Factura>) ois.readObject();
                contadorFacturas = 1000 + historialVentas.size();
            } catch (Exception e) { System.out.println("No hay historial."); }
        }
    }

    public void generarPDF(Factura factura) {
        try {
            Document documento = new Document();
            PdfWriter.getInstance(documento, new FileOutputStream(factura.getNumero() + ".pdf"));
            documento.open();
            try {
                Image logo = Image.getInstance("logo.png"); logo.setAlignment(Image.RIGHT); logo.scaleToFit(120, 120);
                documento.add(logo); documento.add(new Paragraph(" "));
            } catch (Exception ex) {}

            Font fontTitulo = new Font(Font.FontFamily.HELVETICA, 18, Font.BOLD);
            documento.add(new Paragraph("FACTURA DE VENTA", fontTitulo));
            documento.add(new Paragraph("No. Factura: " + factura.getNumero()));
            documento.add(new Paragraph("Fecha: " + factura.getFecha()));
            documento.add(new Paragraph("Cliente: " + factura.getCliente() + " | RUC: " + factura.getRuc()));
            documento.add(new Paragraph("Estado: " + factura.getEstado()));
            documento.add(new Paragraph(" "));

            PdfPTable tabla = new PdfPTable(5);
            tabla.addCell("Producto"); tabla.addCell("Cant"); tabla.addCell("Precio"); tabla.addCell("Desc.(%)"); tabla.addCell("Importe");
            for (DetalleVenta d : factura.getDetalles()) {
                tabla.addCell(d.getProducto().getNombre());
                tabla.addCell(String.valueOf(d.getCantidad()));
                tabla.addCell(String.format("$%.2f", d.getProducto().getPrecio()));
                tabla.addCell(String.format("%.1f%%", d.getDescuentoPorcentaje()));
                tabla.addCell(String.format("$%.2f", d.getImporte()));
            }
            documento.add(tabla);

            documento.add(new Paragraph(" "));
            documento.add(new Paragraph(String.format("Subtotal: $%.2f", factura.getSubtotal())));
            if(factura.getDescuentoTotal() > 0) documento.add(new Paragraph(String.format("Descuento Total: -$%.2f", factura.getDescuentoTotal())));
            if(factura.isIncluyeIva()) documento.add(new Paragraph(String.format("IVA (16%%): $%.2f", factura.getIva())));

            Font fontTotal = new Font(Font.FontFamily.HELVETICA, 14, Font.BOLD);
            documento.add(new Paragraph(String.format("TOTAL A PAGAR: $%.2f", factura.getTotal()), fontTotal));
            documento.add(new Paragraph(String.format("Pagado: $%.2f | Cambio: $%.2f", factura.getMontoPagado(), factura.getCambio())));

            documento.close();
        } catch (Exception e) { e.printStackTrace(); }
    }
}