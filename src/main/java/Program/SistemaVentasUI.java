import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.*;
import java.util.ArrayList;
import java.util.List;

public class SistemaVentasUI extends JFrame {

    private List<Producto> inventario = new ArrayList<>();
    private GestionVentas gestionVentas;
    private Usuario usuarioActual;

    private JTextField txtBusqueda, txtCliente, txtRuc, txtCantidadVenta, txtDescuentoVenta, txtMontoPagado;
    private JLabel lblProdSelec, lblPrecioSelec, lblSubtotal, lblImpuesto, lblTotal, lblCambio;
    private JCheckBox chkIncluyeIva;
    private JRadioButton rbCancelado, rbPendiente;
    private JTable tablaVentas, tablaInventario, tablaHistorial, tablaUsuarios;
    private DefaultTableModel modeloVentas, modeloInventario, modeloHistorial, modeloUsuarios;
    private Producto productoSeleccionadoActual = null;

    private JTextField txtCodInv, txtNomInv, txtPrecioInv, txtStockInv;

    // Variables para el Autocompletado
    private JPopupMenu popupSugerencias;
    private boolean isSelecting = false;
    private int indexSugerencia = -1;

    public SistemaVentasUI(Usuario user, GestionVentas gestion) {
        this.usuarioActual = user;
        this.gestionVentas = gestion;
        cargarInventarioLocal();

        setTitle("Sistema de Ventas - Pro Edition | Usuario: " + user.getUsername());
        setSize(1150, 750);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());
        getContentPane().setBackground(new Color(240, 248, 255));

        // --- BARRA SUPERIOR ---
        JPanel pnlHeader = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        pnlHeader.setBackground(new Color(70, 130, 180));
        JLabel lblUser = new JLabel("👤 Usuario: " + user.getUsername() + " | Rol: " + user.getRol() + "  ");
        lblUser.setForeground(Color.WHITE);
        lblUser.setFont(new Font("Segoe UI", Font.BOLD, 14));

        JButton btnLogout = new JButton("🚪 Cerrar Sesión");
        btnLogout.setBackground(new Color(220, 20, 60));
        btnLogout.setForeground(Color.WHITE);
        btnLogout.addActionListener(e -> { dispose(); main(null); });

        pnlHeader.add(lblUser); pnlHeader.add(btnLogout);
        add(pnlHeader, BorderLayout.NORTH);

        // --- PESTAÑAS ---
        JTabbedPane pestañas = new JTabbedPane();
        pestañas.setFont(new Font("Segoe UI", Font.BOLD, 14));

        pestañas.addTab("🛒 Ventas", crearPanelVentas());
        pestañas.addTab("📁 Historial", crearPanelHistorial());
        pestañas.addTab("📦 Inventario", crearPanelInventario());
        if (user.getRol().equals("ADMIN")) { pestañas.addTab("👥 Usuarios", crearPanelUsuarios()); }
        add(pestañas, BorderLayout.CENTER);

        addWindowListener(new WindowAdapter() {
            @Override public void windowClosing(WindowEvent e) { guardarInventarioLocal(); }
        });
    }

    private void guardarInventarioLocal() {
        try (ObjectOutputStream oos = new ObjectOutputStream(new FileOutputStream("inventario.dat"))) { oos.writeObject(inventario); } catch (Exception e) {}
    }

    @SuppressWarnings("unchecked")
    private void cargarInventarioLocal() {
        File archivo = new File("inventario.dat");
        if (archivo.exists()) {
            try (ObjectInputStream ois = new ObjectInputStream(new FileInputStream(archivo))) { inventario = (List<Producto>) ois.readObject(); } catch (Exception e) {}
        }
    }

    // ==========================================
    // PANEL VENTAS
    // ==========================================
    private JPanel crearPanelVentas() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        JPanel pnlArriba = new JPanel(new GridLayout(3, 1, 5, 5));
        pnlArriba.setBorder(BorderFactory.createTitledBorder("Datos de Operación"));

        JPanel pnlCliente = new JPanel(new FlowLayout(FlowLayout.LEFT));
        pnlCliente.add(new JLabel("Cliente:")); txtCliente = new JTextField(15); pnlCliente.add(txtCliente);
        pnlCliente.add(new JLabel("RUC/ID:")); txtRuc = new JTextField(10); pnlCliente.add(txtRuc);

        chkIncluyeIva = new JCheckBox("Incluye IVA (16%)", true);
        rbCancelado = new JRadioButton("Cancelado", true); rbPendiente = new JRadioButton("Pendiente");
        ButtonGroup bgEstado = new ButtonGroup(); bgEstado.add(rbCancelado); bgEstado.add(rbPendiente);
        pnlCliente.add(chkIncluyeIva); pnlCliente.add(rbCancelado); pnlCliente.add(rbPendiente);
        pnlArriba.add(pnlCliente);

        // --- MOTOR DE AUTOCOMPLETADO POR TECLADO ---
        JPanel pnlBuscador = new JPanel(new FlowLayout(FlowLayout.LEFT));
        pnlBuscador.add(new JLabel("Buscar Producto:"));
        txtBusqueda = new JTextField(15);
        popupSugerencias = new JPopupMenu();
        popupSugerencias.setFocusable(false);

        txtBusqueda.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { mostrarSugerencias(); }
            public void removeUpdate(DocumentEvent e) { mostrarSugerencias(); }
            public void changedUpdate(DocumentEvent e) { mostrarSugerencias(); }
        });

        txtBusqueda.addKeyListener(new KeyAdapter() {
            public void keyPressed(KeyEvent e) {
                if (popupSugerencias.isVisible() && popupSugerencias.getComponentCount() > 0) {
                    if (e.getKeyCode() == KeyEvent.VK_DOWN) {
                        indexSugerencia++;
                        if (indexSugerencia >= popupSugerencias.getComponentCount()) indexSugerencia = 0;
                        resaltarSugerencia(indexSugerencia);
                        e.consume();
                    } else if (e.getKeyCode() == KeyEvent.VK_UP) {
                        indexSugerencia--;
                        if (indexSugerencia < 0) indexSugerencia = popupSugerencias.getComponentCount() - 1;
                        resaltarSugerencia(indexSugerencia);
                        e.consume();
                    } else if (e.getKeyCode() == KeyEvent.VK_ENTER) {
                        if (indexSugerencia >= 0 && indexSugerencia < popupSugerencias.getComponentCount()) {
                            ((JMenuItem) popupSugerencias.getComponent(indexSugerencia)).doClick();
                        } else {
                            ((JMenuItem) popupSugerencias.getComponent(0)).doClick();
                        }
                        e.consume();
                    } else if (e.getKeyCode() == KeyEvent.VK_ESCAPE) {
                        popupSugerencias.setVisible(false);
                    }
                }
            }
        });

        JButton btnBuscar = new JButton("🔍 Buscar");
        pnlBuscador.add(txtBusqueda); pnlBuscador.add(btnBuscar);
        lblProdSelec = new JLabel("Producto: [Ninguno]"); lblPrecioSelec = new JLabel("Precio: $0.00");
        lblProdSelec.setForeground(Color.BLUE);
        pnlBuscador.add(Box.createHorizontalStrut(20)); pnlBuscador.add(lblProdSelec); pnlBuscador.add(Box.createHorizontalStrut(10)); pnlBuscador.add(lblPrecioSelec);
        pnlArriba.add(pnlBuscador);

        JPanel pnlCant = new JPanel(new FlowLayout(FlowLayout.LEFT));
        pnlCant.add(new JLabel("Cantidad:")); txtCantidadVenta = new JTextField("1", 5); pnlCant.add(txtCantidadVenta);
        pnlCant.add(new JLabel("Descuento (%):")); txtDescuentoVenta = new JTextField("0", 5); pnlCant.add(txtDescuentoVenta);
        JButton btnAgregarCarrito = new JButton("➕ Agregar");
        pnlCant.add(btnAgregarCarrito);
        pnlArriba.add(pnlCant);

        panel.add(pnlArriba, BorderLayout.NORTH);

        String[] colsVentas = {"Código", "Producto", "Cantidad", "Precio U.", "Desc.(%)", "Importe"};
        modeloVentas = new DefaultTableModel(colsVentas, 0) { @Override public boolean isCellEditable(int r, int c) { return c == 2 || c == 4; } };

        modeloVentas.addTableModelListener(e -> {
            if (e.getType() == javax.swing.event.TableModelEvent.UPDATE) {
                int row = e.getFirstRow(); int col = e.getColumn();
                if (col == 2 || col == 4) {
                    DetalleVenta det = gestionVentas.getCarrito().get(row);
                    Producto prod = det.getProducto();
                    try {
                        if (col == 2) {
                            int viejaCant = det.getCantidad();
                            int nuevaCant = Integer.parseInt(modeloVentas.getValueAt(row, 2).toString());
                            if (nuevaCant <= 0) throw new NumberFormatException();
                            int difStock = nuevaCant - viejaCant;
                            if (difStock > 0 && prod.getStock() < difStock) {
                                JOptionPane.showMessageDialog(this, "Stock insuficiente.");
                                SwingUtilities.invokeLater(() -> modeloVentas.setValueAt(viejaCant, row, 2)); return;
                            }
                            prod.reducirStock(difStock); det.setCantidad(nuevaCant);
                        }
                        if (col == 4) {
                            double nuevoDesc = Double.parseDouble(modeloVentas.getValueAt(row, 4).toString().replace("%", ""));
                            if(nuevoDesc < 0 || nuevoDesc > 100) throw new NumberFormatException();
                            det.setDescuentoPorcentaje(nuevoDesc);
                            SwingUtilities.invokeLater(() -> modeloVentas.setValueAt(String.format("%.2f", nuevoDesc) + "%", row, 4));
                        }
                        SwingUtilities.invokeLater(() -> {
                            modeloVentas.setValueAt(String.format("%.2f", det.getImporte()), row, 5);
                            actualizarTotales(); if(modeloInventario != null) actualizarTablaInventario();
                        });
                    } catch (Exception ex) {
                        JOptionPane.showMessageDialog(this, "Número inválido.");
                        SwingUtilities.invokeLater(() -> {
                            modeloVentas.setValueAt(det.getCantidad(), row, 2); modeloVentas.setValueAt(String.format("%.2f", det.getDescuentoPorcentaje()) + "%", row, 4);
                        });
                    }
                }
            }
        });

        tablaVentas = new JTable(modeloVentas);
        panel.add(new JScrollPane(tablaVentas), BorderLayout.CENTER);

        JPanel pnlAbajo = new JPanel(new BorderLayout());
        JPanel pnlTotales = new JPanel(new GridLayout(2, 1));

        JPanel pnlPagos = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        pnlPagos.add(new JLabel("Monto Pagado: $")); txtMontoPagado = new JTextField("0.0", 8); pnlPagos.add(txtMontoPagado);
        lblCambio = new JLabel(" Cambio: $0.00"); lblCambio.setFont(new Font("Segoe UI", Font.BOLD, 14)); lblCambio.setForeground(Color.GREEN.darker());
        pnlPagos.add(lblCambio);

        JPanel pnlCifras = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        lblSubtotal = new JLabel("Subtotal: $0.00"); lblImpuesto = new JLabel("IVA: $0.00"); lblTotal = new JLabel("TOTAL: $0.00");
        lblTotal.setFont(new Font("Segoe UI", Font.BOLD, 20)); lblTotal.setForeground(Color.RED);
        pnlCifras.add(lblSubtotal); pnlCifras.add(Box.createHorizontalStrut(15));
        pnlCifras.add(lblImpuesto); pnlCifras.add(Box.createHorizontalStrut(15)); pnlCifras.add(lblTotal);

        pnlTotales.add(pnlPagos); pnlTotales.add(pnlCifras);

        JPanel pnlBotonesAccion = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton btnLimpiar = new JButton("🗑️ Limpiar Factura"); btnLimpiar.setBackground(new Color(255, 69, 0)); btnLimpiar.setForeground(Color.WHITE);
        JButton btnGuardarVenta = new JButton("💾 Guardar Factura"); btnGuardarVenta.setBackground(new Color(34, 139, 34)); btnGuardarVenta.setForeground(Color.WHITE);
        pnlBotonesAccion.add(btnLimpiar); pnlBotonesAccion.add(btnGuardarVenta);

        pnlAbajo.add(pnlTotales, BorderLayout.CENTER); pnlAbajo.add(pnlBotonesAccion, BorderLayout.SOUTH);
        panel.add(pnlAbajo, BorderLayout.SOUTH);

        // Eventos
        btnLimpiar.addActionListener(e -> {
            if(gestionVentas.getCarrito().isEmpty()) return;
            if(JOptionPane.showConfirmDialog(this, "¿Limpiar factura? El stock se devolverá.", "Confirmar", JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION) {
                for(DetalleVenta d : gestionVentas.getCarrito()) { d.getProducto().setStock(d.getProducto().getStock() + d.getCantidad()); }
                gestionVentas.limpiarCarrito(); modeloVentas.setRowCount(0); actualizarTotales(); txtMontoPagado.setText("0.0"); txtCliente.setText(""); txtRuc.setText(""); txtBusqueda.setText("");
                lblProdSelec.setText("Producto: [Ninguno]"); lblPrecioSelec.setText("Precio: $0.00");
                if(modeloInventario != null) actualizarTablaInventario();
            }
        });

        rbCancelado.addActionListener(e -> { txtMontoPagado.setEditable(true); txtMontoPagado.setText(""); txtMontoPagado.requestFocus(); calcularCambio(); });
        rbPendiente.addActionListener(e -> { txtMontoPagado.setText("0.0"); txtMontoPagado.setEditable(false); calcularCambio(); });
        chkIncluyeIva.addActionListener(e -> actualizarTotales());

        txtMontoPagado.getDocument().addDocumentListener(new DocumentListener() {
            public void changedUpdate(DocumentEvent e) { calcularCambio(); } public void removeUpdate(DocumentEvent e) { calcularCambio(); } public void insertUpdate(DocumentEvent e) { calcularCambio(); }
        });

        btnBuscar.addActionListener(e -> {
            String q = txtBusqueda.getText().trim().toLowerCase();
            productoSeleccionadoActual = inventario.stream().filter(p -> p.getCodigo().toLowerCase().equals(q) || p.getNombre().toLowerCase().contains(q)).findFirst().orElse(null);
            if(productoSeleccionadoActual != null) {
                lblProdSelec.setText("Producto: " + productoSeleccionadoActual.getNombre()); lblPrecioSelec.setText(String.format("Precio: $%.2f", productoSeleccionadoActual.getPrecio())); popupSugerencias.setVisible(false);
            } else { JOptionPane.showMessageDialog(this, "Producto no encontrado."); }
        });

        txtCantidadVenta.addActionListener(e -> btnAgregarCarrito.doClick());

        btnAgregarCarrito.addActionListener(e -> {
            if(productoSeleccionadoActual == null) return;
            try {
                int cant = Integer.parseInt(txtCantidadVenta.getText()); double descPorcentaje = Double.parseDouble(txtDescuentoVenta.getText());
                if(cant <= 0 || cant > productoSeleccionadoActual.getStock()) { JOptionPane.showMessageDialog(this, "Cantidad inválida o sin stock."); return; }

                DetalleVenta det = new DetalleVenta(productoSeleccionadoActual, cant, descPorcentaje);
                gestionVentas.agregarAlCarrito(det); productoSeleccionadoActual.reducirStock(cant);
                if(modeloInventario != null) actualizarTablaInventario();

                modeloVentas.addRow(new Object[]{det.getProducto().getCodigo(), det.getProducto().getNombre(), det.getCantidad(), String.format("%.2f", det.getProducto().getPrecio()), String.format("%.2f", det.getDescuentoPorcentaje()) + "%", String.format("%.2f", det.getImporte())});
                actualizarTotales(); productoSeleccionadoActual = null; lblProdSelec.setText("Producto: [Ninguno]"); lblPrecioSelec.setText("Precio: $0.00");
                isSelecting = true; txtBusqueda.setText(""); isSelecting = false;
                txtCantidadVenta.setText("1"); txtDescuentoVenta.setText("0"); txtBusqueda.requestFocus();
            } catch (Exception ex) { JOptionPane.showMessageDialog(this, "Datos inválidos."); }
        });

        btnGuardarVenta.addActionListener(e -> {
            if(gestionVentas.getCarrito().isEmpty()) return;
            try {
                double total = gestionVentas.calcularTotal(chkIncluyeIva.isSelected());
                double pagado = 0.0; double cambio = 0.0; String estado = "Pendiente de Pago";

                if (rbCancelado.isSelected()) {
                    estado = "Cancelado";
                    pagado = Double.parseDouble(txtMontoPagado.getText().trim().isEmpty() ? "0" : txtMontoPagado.getText().trim());
                    if (pagado < total) { JOptionPane.showMessageDialog(this, "El monto pagado es menor al total.", "Error", JOptionPane.ERROR_MESSAGE); return; }
                    cambio = pagado - total;
                }

                gestionVentas.procesarVenta(txtCliente.getText(), txtRuc.getText(), chkIncluyeIva.isSelected(), estado, pagado, cambio);
                JOptionPane.showMessageDialog(this, "Venta guardada.");
                gestionVentas.limpiarCarrito(); modeloVentas.setRowCount(0); actualizarTotales(); txtMontoPagado.setText("0.0"); txtCliente.setText(""); txtRuc.setText(""); actualizarTablaHistorial();
            } catch(Exception ex) { JOptionPane.showMessageDialog(this, "Verifique montos."); }
        });

        return panel;
    }

    // Funciones visuales del Autocompletado Reparado
    private void mostrarSugerencias() {
        if(isSelecting) return;
        String texto = txtBusqueda.getText().trim().toLowerCase();

        popupSugerencias.setVisible(false); // Esconde para refrescar
        popupSugerencias.removeAll(); // Limpia los datos anteriores
        indexSugerencia = -1;

        if (texto.isEmpty()) return;

        boolean hay = false;
        for (Producto p : inventario) {
            if (p.getNombre().toLowerCase().contains(texto)) {
                JMenuItem item = new JMenuItem(p.getNombre() + " (Stock: " + p.getStock() + ")");

                item.addActionListener(ev -> {
                    isSelecting = true;
                    txtBusqueda.setText(p.getNombre());
                    isSelecting = false;
                    productoSeleccionadoActual = p;
                    lblProdSelec.setText("Producto: " + p.getNombre());
                    lblPrecioSelec.setText(String.format("Precio: $%.2f", p.getPrecio()));
                    popupSugerencias.setVisible(false);
                    txtCantidadVenta.requestFocus();
                    txtCantidadVenta.selectAll();
                });

                item.addKeyListener(new KeyAdapter() {
                    public void keyPressed(KeyEvent ev) {
                        if (ev.getKeyCode() == KeyEvent.VK_ENTER) { item.doClick(); }
                    }
                });

                popupSugerencias.add(item);
                hay = true;
            }
        }

        if (hay) {
            popupSugerencias.pack(); // ESTA LÍNEA ES MAGIA: Re-empaqueta visualmente el cuadro para borrar "Fantasmas"
            popupSugerencias.show(txtBusqueda, 0, txtBusqueda.getHeight());
            txtBusqueda.requestFocus();
        }
    }

    private void resaltarSugerencia(int index) {
        for (int i = 0; i < popupSugerencias.getComponentCount(); i++) {
            Component c = popupSugerencias.getComponent(i);
            if (c instanceof JMenuItem) {
                ((JMenuItem) c).setArmed(i == index);
            }
        }
    }

    private void actualizarTotales() {
        boolean iva = chkIncluyeIva.isSelected();
        lblSubtotal.setText(String.format("Subtotal Neto: $%.2f", gestionVentas.calcularImporteNeto()));
        lblImpuesto.setText(String.format("IVA: $%.2f", gestionVentas.calcularImpuesto(iva)));
        lblTotal.setText(String.format("TOTAL: $%.2f", gestionVentas.calcularTotal(iva)));
        calcularCambio();
    }

    private void calcularCambio() {
        if (rbPendiente.isSelected()) { lblCambio.setText(" Cambio: $0.00"); return; }
        try {
            String texto = txtMontoPagado.getText().trim();
            if (texto.isEmpty()) texto = "0";
            double pagado = Double.parseDouble(texto);
            double total = gestionVentas.calcularTotal(chkIncluyeIva.isSelected());
            double cambio = pagado - total;
            lblCambio.setText(String.format(" Cambio: $%.2f", Math.max(cambio, 0)));
        } catch (Exception e) { lblCambio.setText(" Cambio: $0.00"); }
    }

    // ==========================================
    // PANEL HISTORIAL (Con formato decimal reparado)
    // ==========================================
    private JPanel crearPanelHistorial() {
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        String[] cols = {"No. Factura", "Fecha", "Cliente", "Estado", "IVA", "Total"};
        modeloHistorial = new DefaultTableModel(cols, 0) { @Override public boolean isCellEditable(int r, int c) { return false; } };
        tablaHistorial = new JTable(modeloHistorial);
        actualizarTablaHistorial();
        panel.add(new JScrollPane(tablaHistorial), BorderLayout.CENTER);

        JPanel pnlBotones = new JPanel(new FlowLayout(FlowLayout.CENTER, 15, 5));
        JButton btnVerDetalles = new JButton("👁️ Ver Detalles de Factura");
        btnVerDetalles.setBackground(new Color(65, 105, 225)); btnVerDetalles.setForeground(Color.WHITE);
        pnlBotones.add(btnVerDetalles);

        if (usuarioActual.getRol().equals("ADMIN")) {
            JButton btnEditarAdmin = new JButton("✏️ Editar Factura (Admin)");
            JButton btnAnular = new JButton("❌ Anular Venta");
            pnlBotones.add(btnEditarAdmin); pnlBotones.add(btnAnular);

            btnEditarAdmin.addActionListener(e -> {
                int fila = tablaHistorial.getSelectedRow();
                if(fila >= 0) {
                    Factura f = gestionVentas.getHistorialVentas().get(fila);
                    JPanel pnlEdit = new JPanel(new GridLayout(5, 2, 5, 5));

                    pnlEdit.add(new JLabel("Total a Pagar:"));
                    JLabel lblTotalEdit = new JLabel(); lblTotalEdit.setFont(new Font("Arial", Font.BOLD, 14)); lblTotalEdit.setForeground(Color.RED); pnlEdit.add(lblTotalEdit);

                    pnlEdit.add(new JLabel("Estado:"));
                    JComboBox<String> cbEstado = new JComboBox<>(new String[]{"Cancelado", "Pendiente de Pago"});
                    cbEstado.setSelectedItem(f.getEstado()); pnlEdit.add(cbEstado);

                    pnlEdit.add(new JLabel("Incluye IVA:"));
                    JCheckBox chkIva = new JCheckBox(); chkIva.setSelected(f.isIncluyeIva()); pnlEdit.add(chkIva);

                    pnlEdit.add(new JLabel("Monto Pagado:"));
                    JTextField txtPago = new JTextField(String.format("%.2f", f.getMontoPagado()));
                    if(f.getEstado().equals("Pendiente de Pago")) { txtPago.setEditable(false); txtPago.setText("0.00"); }
                    pnlEdit.add(txtPago);

                    pnlEdit.add(new JLabel("Cambio Calculado:"));
                    JLabel lblCambioEdit = new JLabel(String.format("%.2f", f.getCambio())); lblCambioEdit.setForeground(Color.BLUE); pnlEdit.add(lblCambioEdit);

                    Runnable updateMath = () -> {
                        try {
                            double impNeto = f.getSubtotal() - f.getDescuentoTotal();
                            double ivaCalc = chkIva.isSelected() ? impNeto * 0.16 : 0.0;
                            double tot = impNeto + ivaCalc;
                            lblTotalEdit.setText(String.format("$%.2f", tot));

                            if (cbEstado.getSelectedItem().equals("Pendiente de Pago")) { lblCambioEdit.setText("0.00"); }
                            else {
                                double pagado = Double.parseDouble(txtPago.getText().trim().isEmpty() ? "0" : txtPago.getText().trim());
                                lblCambioEdit.setText(String.format("%.2f", Math.max(pagado - tot, 0)));
                            }
                        } catch (Exception ex) { lblCambioEdit.setText("0.00"); }
                    };

                    cbEstado.addActionListener(ev -> {
                        if (cbEstado.getSelectedItem().equals("Pendiente de Pago")) { txtPago.setText("0.00"); txtPago.setEditable(false); }
                        else { txtPago.setEditable(true); txtPago.setText(""); txtPago.requestFocus(); }
                        updateMath.run();
                    });

                    chkIva.addActionListener(ev -> updateMath.run());
                    txtPago.getDocument().addDocumentListener(new DocumentListener() {
                        public void changedUpdate(DocumentEvent ev) { updateMath.run(); } public void removeUpdate(DocumentEvent ev) { updateMath.run(); } public void insertUpdate(DocumentEvent ev) { updateMath.run(); }
                    });
                    updateMath.run();

                    if (JOptionPane.showConfirmDialog(this, pnlEdit, "Edición Admin - Factura " + f.getNumero(), JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION) {
                        try {
                            double finalPago = 0.0; double finalCambio = 0.0;
                            double impNeto = f.getSubtotal() - f.getDescuentoTotal(); double ivaCalc = chkIva.isSelected() ? impNeto * 0.16 : 0.0; double tot = impNeto + ivaCalc;

                            if (cbEstado.getSelectedItem().equals("Cancelado")) {
                                finalPago = Double.parseDouble(txtPago.getText().trim().isEmpty() ? "0" : txtPago.getText().trim());
                                if (finalPago < tot) { JOptionPane.showMessageDialog(this, "⚠️ El monto pagado es menor al Total.", "Error", JOptionPane.ERROR_MESSAGE); return; }
                                finalCambio = Math.max(finalPago - tot, 0);
                            }
                            gestionVentas.modificarFacturaAdmin(f, chkIva.isSelected(), cbEstado.getSelectedItem().toString(), finalPago, finalCambio);
                            actualizarTablaHistorial(); JOptionPane.showMessageDialog(this, "✅ Factura actualizada.");
                        } catch(Exception ex) { JOptionPane.showMessageDialog(this, "Monto inválido."); }
                    }
                } else { JOptionPane.showMessageDialog(this, "Seleccione una factura."); }
            });

            btnAnular.addActionListener(e -> {
                int fila = tablaHistorial.getSelectedRow();
                if(fila >= 0) {
                    Factura f = gestionVentas.getHistorialVentas().get(fila);
                    for (DetalleVenta d : f.getDetalles()) {
                        for (Producto p : inventario) {
                            if (p.getCodigo().equals(d.getProducto().getCodigo())) { p.setStock(p.getStock() + d.getCantidad()); break; }
                        }
                    }
                    gestionVentas.eliminarFactura(f); actualizarTablaHistorial(); if(modeloInventario != null) actualizarTablaInventario(); guardarInventarioLocal();
                } else { JOptionPane.showMessageDialog(this, "Seleccione una factura."); }
            });
        }

        panel.add(pnlBotones, BorderLayout.SOUTH);

        btnVerDetalles.addActionListener(e -> {
            int fila = tablaHistorial.getSelectedRow();
            if(fila >= 0) { mostrarDetalleFactura(gestionVentas.getHistorialVentas().get(fila)); }
            else { JOptionPane.showMessageDialog(this, "Seleccione una factura."); }
        });

        return panel;
    }

    private void actualizarTablaHistorial() {
        modeloHistorial.setRowCount(0);
        for(Factura f : gestionVentas.getHistorialVentas()) {
            modeloHistorial.addRow(new Object[]{ f.getNumero(), f.getFecha(), f.getCliente(), f.getEstado(), f.isIncluyeIva() ? "Sí" : "No", String.format("$%.2f", f.getTotal()) });
        }
    }

    private void mostrarDetalleFactura(Factura f) {
        JDialog dialog = new JDialog(this, "Detalle de Venta - " + f.getNumero(), true);
        dialog.setSize(950, 550); dialog.setLocationRelativeTo(this); dialog.setLayout(new BorderLayout(5, 5));

        JPanel pnlTop = new JPanel(new GridLayout(2, 4, 10, 10)); pnlTop.setBorder(BorderFactory.createTitledBorder("Información General"));
        pnlTop.add(new JLabel("Doc: " + f.getNumero())); pnlTop.add(new JLabel("Fecha: " + f.getFecha()));
        pnlTop.add(new JLabel("Cliente: " + f.getCliente())); pnlTop.add(new JLabel("RUC: " + f.getRuc()));

        // FORMATO DECIMAL CORREGIDO PARA PAGO Y CAMBIO AQUÍ:
        pnlTop.add(new JLabel(String.format("Pagado: $%.2f", f.getMontoPagado())));
        pnlTop.add(new JLabel(String.format("Cambio: $%.2f", f.getCambio())));
        dialog.add(pnlTop, BorderLayout.NORTH);

        String[] cols = {"Producto", "Cantidad", "Precio", "Desc.(%)", "Importe"};
        DefaultTableModel modelDetalle = new DefaultTableModel(cols, 0);
        for(DetalleVenta d : f.getDetalles()) {
            modelDetalle.addRow(new Object[]{ d.getProducto().getNombre(), d.getCantidad(), String.format("%.2f", d.getProducto().getPrecio()), String.format("%.2f", d.getDescuentoPorcentaje())+"%", String.format("%.2f", d.getImporte()) });
        }
        dialog.add(new JScrollPane(new JTable(modelDetalle)), BorderLayout.CENTER);

        JPanel pnlBottom = new JPanel(new BorderLayout(5,5));

        JPanel pnlHerramientas = new JPanel(new GridLayout(2, 1, 5, 5));
        pnlHerramientas.setBorder(BorderFactory.createTitledBorder("Herramientas"));
        JButton btnImp = new JButton("Imprimir (PDF)"); btnImp.setBackground(new Color(0, 120, 215)); btnImp.setForeground(Color.WHITE);
        JButton btnCalc = new JButton("Calculadora"); btnCalc.setBackground(new Color(0, 120, 215)); btnCalc.setForeground(Color.WHITE);
        pnlHerramientas.add(btnImp);
        pnlHerramientas.add(btnCalc);

        JPanel pnlCentro = new JPanel(new GridLayout(1, 3));

        JPanel pnlEstado = new JPanel(new GridLayout(2,1)); pnlEstado.setBorder(BorderFactory.createTitledBorder("Estado"));
        JRadioButton rbC = new JRadioButton("Cancelado"); JRadioButton rbP = new JRadioButton("Pendiente de Pago");
        if(f.getEstado().equals("Cancelado")) rbC.setSelected(true); else rbP.setSelected(true); rbC.setEnabled(false); rbP.setEnabled(false); pnlEstado.add(rbC); pnlEstado.add(rbP);

        JPanel pnlIva = new JPanel(new GridLayout(2,1)); pnlIva.setBorder(BorderFactory.createTitledBorder("Incluye IVA"));
        JRadioButton rbIvaSi = new JRadioButton("Incluye IGV"); JRadioButton rbIvaNo = new JRadioButton("No Incluye IGV");
        if(f.isIncluyeIva()) rbIvaSi.setSelected(true); else rbIvaNo.setSelected(true); rbIvaSi.setEnabled(false); rbIvaNo.setEnabled(false); pnlIva.add(rbIvaSi); pnlIva.add(rbIvaNo);

        JPanel pnlItems = new JPanel(new FlowLayout()); pnlItems.setBorder(BorderFactory.createTitledBorder("Detalles"));
        pnlItems.add(new JLabel("Items: ")); JTextField txtItems = new JTextField(String.valueOf(f.getDetalles().size()), 5); txtItems.setEditable(false); pnlItems.add(txtItems);

        pnlCentro.add(pnlEstado); pnlCentro.add(pnlIva); pnlCentro.add(pnlItems);

        JPanel pnlTotalesBox = new JPanel(new GridLayout(4, 2, 5, 5)); pnlTotalesBox.setBorder(BorderFactory.createLineBorder(Color.GRAY));
        pnlTotalesBox.add(new JLabel(" SubTotal:")); pnlTotalesBox.add(new JLabel(String.format("%.2f", f.getSubtotal())));
        pnlTotalesBox.add(new JLabel(" Descuento:")); pnlTotalesBox.add(new JLabel(String.format("-%.2f", f.getDescuentoTotal())));
        pnlTotalesBox.add(new JLabel(" IVA/IGV:")); pnlTotalesBox.add(new JLabel(String.format("%.2f", f.getIva())));
        JLabel lblT = new JLabel(" Total:"); lblT.setFont(new Font("Arial", Font.BOLD, 14)); JLabel lblTVal = new JLabel(String.format("%.2f", f.getTotal())); lblTVal.setFont(new Font("Arial", Font.BOLD, 14));
        pnlTotalesBox.add(lblT); pnlTotalesBox.add(lblTVal);

        pnlBottom.add(pnlHerramientas, BorderLayout.WEST);
        pnlBottom.add(pnlCentro, BorderLayout.CENTER);
        pnlBottom.add(pnlTotalesBox, BorderLayout.EAST);
        dialog.add(pnlBottom, BorderLayout.SOUTH);

        btnImp.addActionListener(e -> { gestionVentas.generarPDF(f); JOptionPane.showMessageDialog(dialog, "PDF Generado."); });
        btnCalc.addActionListener(e -> { try { Runtime.getRuntime().exec("calc"); } catch(Exception ex) {} });

        dialog.setVisible(true);
    }

    // ==========================================
    // PANEL INVENTARIO
    // ==========================================
    private JPanel crearPanelInventario() {
        JPanel panel = new JPanel(new BorderLayout(10,10));
        JPanel pnlForm = new JPanel(new GridLayout(2, 4, 5, 5));
        pnlForm.add(new JLabel("Cod:")); txtCodInv = new JTextField(); pnlForm.add(txtCodInv);
        pnlForm.add(new JLabel("Nom:")); txtNomInv = new JTextField(); pnlForm.add(txtNomInv);
        pnlForm.add(new JLabel("Precio:")); txtPrecioInv = new JTextField(); pnlForm.add(txtPrecioInv);
        pnlForm.add(new JLabel("Stock:")); txtStockInv = new JTextField(); pnlForm.add(txtStockInv);
        panel.add(pnlForm, BorderLayout.NORTH);

        String[] cols = {"Código", "Nombre", "Precio", "Stock"};
        modeloInventario = new DefaultTableModel(cols, 0);
        tablaInventario = new JTable(modeloInventario);
        actualizarTablaInventario();
        panel.add(new JScrollPane(tablaInventario), BorderLayout.CENTER);

        if (!usuarioActual.getRol().equals("ADMIN")) {
            txtCodInv.setEditable(false); txtNomInv.setEditable(false); txtPrecioInv.setEditable(false); txtStockInv.setEditable(false);
        } else {
            JPanel pnlBotones = new JPanel();
            JButton btnNuevoInv = new JButton("📄 Nuevo / Limpiar"); JButton btnAgregar = new JButton("💾 Guardar/Actualizar"); JButton btnEliminar = new JButton("🗑️ Eliminar");
            pnlBotones.add(btnNuevoInv); pnlBotones.add(btnAgregar); pnlBotones.add(btnEliminar); panel.add(pnlBotones, BorderLayout.SOUTH);

            btnNuevoInv.addActionListener(e -> { txtCodInv.setText(""); txtNomInv.setText(""); txtPrecioInv.setText(""); txtStockInv.setText(""); tablaInventario.clearSelection(); txtCodInv.requestFocus(); });
            btnAgregar.addActionListener(e -> {
                try {
                    Producto p = inventario.stream().filter(x -> x.getCodigo().equals(txtCodInv.getText())).findFirst().orElse(null);
                    if(p!=null) { p.setNombre(txtNomInv.getText()); p.setPrecio(Double.parseDouble(txtPrecioInv.getText())); p.setStock(Integer.parseInt(txtStockInv.getText())); }
                    else { inventario.add(new Producto(txtCodInv.getText(), txtNomInv.getText(), Double.parseDouble(txtPrecioInv.getText()), Integer.parseInt(txtStockInv.getText()))); }
                    actualizarTablaInventario(); guardarInventarioLocal();
                } catch (Exception ex){}
            });
            btnEliminar.addActionListener(e -> { int fila = tablaInventario.getSelectedRow(); if(fila>=0){ inventario.remove(fila); actualizarTablaInventario(); guardarInventarioLocal(); } });
            tablaInventario.getSelectionModel().addListSelectionListener(e -> { int fila = tablaInventario.getSelectedRow(); if(fila>=0){ txtCodInv.setText(modeloInventario.getValueAt(fila,0).toString()); txtNomInv.setText(modeloInventario.getValueAt(fila,1).toString()); txtPrecioInv.setText(modeloInventario.getValueAt(fila,2).toString()); txtStockInv.setText(modeloInventario.getValueAt(fila,3).toString()); } });
        }
        return panel;
    }

    private void actualizarTablaInventario() { modeloInventario.setRowCount(0); for(Producto p : inventario) { modeloInventario.addRow(new Object[]{p.getCodigo(), p.getNombre(), String.format("%.2f", p.getPrecio()), p.getStock()}); } }

    // ==========================================
    // PANEL USUARIOS
    // ==========================================
    private JPanel crearPanelUsuarios() {
        JPanel panel = new JPanel(new BorderLayout(10,10));
        JPanel pnlForm = new JPanel(new GridLayout(2, 3, 10, 5));
        JTextField txtUser = new JTextField(); JTextField txtPass = new JTextField(); JComboBox<String> cbRol = new JComboBox<>(new String[]{"VENDEDOR", "ADMIN"});
        pnlForm.add(new JLabel("Usuario:")); pnlForm.add(new JLabel("Password:")); pnlForm.add(new JLabel("Rol:"));
        pnlForm.add(txtUser); pnlForm.add(txtPass); pnlForm.add(cbRol); panel.add(pnlForm, BorderLayout.NORTH);

        String[] cols = {"Username", "Password", "Rol"}; modeloUsuarios = new DefaultTableModel(cols, 0); tablaUsuarios = new JTable(modeloUsuarios); actualizarTablaUsuarios(); panel.add(new JScrollPane(tablaUsuarios), BorderLayout.CENTER);

        JPanel pnlBotones = new JPanel(); JButton btnAgregarU = new JButton("Guardar Nuevo"); JButton btnEditarU = new JButton("✏️ Editar Usuario"); JButton btnEliminarU = new JButton("Eliminar");
        pnlBotones.add(btnAgregarU); pnlBotones.add(btnEditarU); pnlBotones.add(btnEliminarU); panel.add(pnlBotones, BorderLayout.SOUTH);

        btnAgregarU.addActionListener(e -> {
            if(!txtUser.getText().isEmpty() && !txtPass.getText().isEmpty()) {
                if(gestionVentas.getListaUsuarios().stream().anyMatch(u -> u.getUsername().equals(txtUser.getText()))) { JOptionPane.showMessageDialog(this, "El usuario ya existe."); return; }
                gestionVentas.getListaUsuarios().add(new Usuario(txtUser.getText(), txtPass.getText(), cbRol.getSelectedItem().toString())); gestionVentas.guardarUsuarios(); actualizarTablaUsuarios(); txtUser.setText(""); txtPass.setText("");
            }
        });
        btnEditarU.addActionListener(e -> {
            int fila = tablaUsuarios.getSelectedRow();
            if(fila >= 0) {
                Usuario u = gestionVentas.getListaUsuarios().get(fila);
                if(u.getUsername().equals("admin")) { JOptionPane.showMessageDialog(this, "El admin maestro no se puede editar aquí."); return; }
                JPanel pnlEditU = new JPanel(new GridLayout(2, 2, 5, 5)); pnlEditU.add(new JLabel("Nueva Contraseña:")); JTextField txtPassEdit = new JTextField(u.getPassword()); pnlEditU.add(txtPassEdit); pnlEditU.add(new JLabel("Rol:")); JComboBox<String> cbRolEdit = new JComboBox<>(new String[]{"VENDEDOR", "ADMIN"}); cbRolEdit.setSelectedItem(u.getRol()); pnlEditU.add(cbRolEdit);
                if(JOptionPane.showConfirmDialog(this, pnlEditU, "Editando a: " + u.getUsername(), JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION) { u.setPassword(txtPassEdit.getText()); u.setRol(cbRolEdit.getSelectedItem().toString()); gestionVentas.guardarUsuarios(); actualizarTablaUsuarios(); }
            } else { JOptionPane.showMessageDialog(this, "Seleccione un usuario."); }
        });
        btnEliminarU.addActionListener(e -> {
            int fila = tablaUsuarios.getSelectedRow();
            if(fila>=0){ String user = modeloUsuarios.getValueAt(fila, 0).toString(); if(user.equals("admin") || user.equals(usuarioActual.getUsername())) { JOptionPane.showMessageDialog(this, "No puedes borrarte a ti mismo ni al admin principal."); return; } gestionVentas.getListaUsuarios().remove(fila); gestionVentas.guardarUsuarios(); actualizarTablaUsuarios(); }
        });
        return panel;
    }

    private void actualizarTablaUsuarios() { modeloUsuarios.setRowCount(0); for(Usuario u : gestionVentas.getListaUsuarios()) { modeloUsuarios.addRow(new Object[]{u.getUsername(), u.getPassword(), u.getRol()}); } }

    public static void main(String[] args) {
        try { for (UIManager.LookAndFeelInfo info : UIManager.getInstalledLookAndFeels()) { if ("Nimbus".equals(info.getName())) { UIManager.setLookAndFeel(info.getClassName()); break; } } } catch (Exception e) {}
        GestionVentas gestor = new GestionVentas();
        JPanel pnlLogin = new JPanel(new GridLayout(2, 2, 5, 5)); JTextField txtUser = new JTextField(); JPasswordField txtPass = new JPasswordField(); pnlLogin.add(new JLabel("Usuario:")); pnlLogin.add(txtUser); pnlLogin.add(new JLabel("Contraseña:")); pnlLogin.add(txtPass);
        if (JOptionPane.showConfirmDialog(null, pnlLogin, "🔑 Acceso al Sistema", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) == JOptionPane.OK_OPTION) {
            Usuario authUser = gestor.autenticar(txtUser.getText(), new String(txtPass.getPassword()));
            if (authUser != null) { SwingUtilities.invokeLater(() -> new SistemaVentasUI(authUser, gestor).setVisible(true)); }
            else { JOptionPane.showMessageDialog(null, "Credenciales incorrectas.", "Error", JOptionPane.ERROR_MESSAGE); System.exit(0); }
        } else { System.exit(0); }
    }
}