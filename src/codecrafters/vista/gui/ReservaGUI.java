package codecrafters.vista.gui;

import codecrafters.controlador.Controlador;
import codecrafters.modelo.Cliente;
import codecrafters.modelo.Habitacion;
import codecrafters.modelo.Hotel;
import codecrafters.modelo.Reserva;

import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.stream.Collectors;

import javafx.beans.property.SimpleStringProperty;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.util.StringConverter;

public class ReservaGUI extends VBox {

    private final Controlador controlador;

    // Componentes del formulario de creación.
    private final ComboBox<Cliente> cliente = new ComboBox<>();
    private final ComboBox<Hotel> hotel = new ComboBox<>();
    private final ComboBox<Habitacion> habitacion = new ComboBox<>();
    private final DatePicker entrada = new DatePicker();
    private final DatePicker salida = new DatePicker();
    private final Spinner<Integer> personas = new Spinner<>(1, 100, 1);
    private final Label importe = new Label("Importe total: —");
    private final Label disponibilidad = new Label();
    private final Button crear = new Button("Crear reserva");

    // Componentes independientes para consultar reservas.
    private final ComboBox<Cliente> filtroCliente = new ComboBox<>();
    private final ComboBox<Hotel> filtroHotel = new ComboBox<>();
    private final TableView<Reserva> tabla = new TableView<>();
    private final Label resultados = new Label();
    private final Button cancelar = new Button("Cancelar reserva");
    private final TabPane pestanas = new TabPane();
    private final Tab consulta = new Tab("Consultar reservas");
    private Supplier<List<Reserva>> consultaActual;
    private final DateTimeFormatter formatoFecha
            = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    public ReservaGUI(Controlador controlador) {
        this.controlador = controlador;
        this.consultaActual = controlador::listarReservas;

        setSpacing(12);
        setPadding(new Insets(25, 35, 25, 35));
        getStyleClass().add("contenido-principal");

        Label titulo = new Label("Gestión de reservas");
        titulo.getStyleClass().add("titulo-pagina");
        Label descripcion = new Label(
                "Crea, consulta y cancela las reservas del sistema.");
        descripcion.getStyleClass().add("descripcion-pagina");
        descripcion.setWrapText(true);

        configurarSelectores();
        Tab formulario = new Tab("Crear reserva", crearFormulario());
        consulta.setContent(crearConsultas());
        pestanas.getTabs().addAll(formulario, consulta);
        pestanas.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        consulta.setOnSelectionChanged(e -> {
            if (consulta.isSelected()) {
                ejecutarConsulta(consultaActual);
            }
        });

        VBox.setVgrow(pestanas, Priority.ALWAYS);
        getChildren().addAll(titulo, descripcion, pestanas);
        cargarDatos();
    }

    // Los desplegables conservan los objetos originales del modelo.
    private <T> void configurarCombo(ComboBox<T> combo, String texto,
            Function<T, String> mostrar) {
        combo.setPromptText(texto);
        combo.setMaxWidth(Double.MAX_VALUE);
        combo.setPrefWidth(280);
        combo.setConverter(new StringConverter<T>() {
            @Override
            public String toString(T objeto) {
                return objeto == null ? "" : mostrar.apply(objeto);
            }

            @Override
            public T fromString(String texto) {
                return null;
            }
        });
    }

    private String nombreCliente(Cliente c) {
        return c.getNombre() + " " + c.getApellido()
                + " (ID: " + c.getIdPersona() + ")";
    }

    private String nombreHotel(Hotel h) {
        return h.getNombre() + " - " + h.getCiudad();
    }

    private void configurarSelectores() {
        configurarCombo(cliente, "Selecciona un cliente", this::nombreCliente);
        configurarCombo(filtroCliente, "Selecciona un cliente", this::nombreCliente);
        configurarCombo(hotel, "Selecciona un hotel", this::nombreHotel);
        configurarCombo(filtroHotel, "Selecciona un hotel", this::nombreHotel);
        configurarCombo(habitacion, "Busca habitaciones disponibles", h
                -> "N.º " + h.getNumero() + " - " + h.getCategoria()
                + " - " + h.getCapacidad() + " personas - "
                + dinero(h.getPrecioNoche()) + "/noche");

        entrada.setEditable(false);
        salida.setEditable(false);
        personas.setEditable(false);
        habitacion.setDisable(true);
        crear.setDisable(true);

        // Si cambia la búsqueda, la habitación anterior deja de ser válida.
        hotel.valueProperty().addListener((o, a, n) -> limpiarDisponibilidad());
        entrada.valueProperty().addListener((o, a, n) -> limpiarDisponibilidad());
        salida.valueProperty().addListener((o, a, n) -> limpiarDisponibilidad());
        personas.valueProperty().addListener((o, a, n) -> limpiarDisponibilidad());
        habitacion.valueProperty().addListener((o, a, n) -> actualizarImporte());
        cliente.valueProperty().addListener((o, a, n) -> actualizarImporte());
    }

    private void cargarDatos() {
        try {
            List<Cliente> clientes = controlador.listarClientes();
            List<Hotel> hoteles = controlador.listarHoteles();
            cliente.getItems().setAll(clientes);
            filtroCliente.getItems().setAll(clientes);
            hotel.getItems().setAll(hoteles);
            filtroHotel.getItems().setAll(hoteles);
        } catch (RuntimeException e) {
            mostrarError("No se han podido cargar clientes y hoteles: " + e.getMessage());
        }
    }

    // Construcción de la pestaña de creación con el CSS común.
    private Node crearFormulario() {
        Button buscar = boton("Buscar habitaciones disponibles", true,
                this::buscarDisponibles);
        crear.getStyleClass().add("boton-principal");
        crear.setOnAction(e -> crearReserva());
        importe.getStyleClass().add("titulo-tarjeta");
        disponibilidad.setWrapText(true);
        disponibilidad.visibleProperty().bind(
                disponibilidad.textProperty().isNotEmpty());

        disponibilidad.managedProperty().bind(
                disponibilidad.visibleProperty());
        disponibilidad.getStyleClass().add("descripcion-pagina");

        GridPane campos = new GridPane();
        campos.setHgap(20);
        campos.setVgap(8);
        ColumnConstraints columna = new ColumnConstraints();
        columna.setPercentWidth(50);
        columna.setHgrow(Priority.ALWAYS);
        ColumnConstraints segunda = new ColumnConstraints();
        segunda.setPercentWidth(50);
        segunda.setHgrow(Priority.ALWAYS);
        campos.getColumnConstraints().addAll(columna, segunda);
        campos.add(campo("Cliente", cliente), 0, 0);
        campos.add(campo("Hotel", hotel), 1, 0);
        campos.add(campo("Fecha de entrada", entrada), 0, 1);
        campos.add(campo("Fecha de salida", salida), 1, 1);
        campos.add(campo("Número de personas", personas), 0, 2);
        VBox zonaBusqueda = new VBox(buscar);
        zonaBusqueda.setAlignment(Pos.BOTTOM_LEFT);

        campos.add(zonaBusqueda, 1, 2);

        // Distribución del importe y del botón de confirmación.
        Region espacio = new Region();
        HBox.setHgrow(espacio, Priority.ALWAYS);

        HBox pieFormulario = new HBox(15, importe, espacio, crear);
        pieFormulario.setAlignment(Pos.CENTER_LEFT);

        // Organización compacta del formulario de reservas.
        VBox contenido = new VBox(10, campos, disponibilidad,
                campo("Habitación disponible", habitacion),
                new Separator(), pieFormulario);

        contenido.setPadding(new Insets(15));

        contenido.getStyleClass().add("tarjeta");

        // Permite usar el formulario incluso con una ventana pequeña.
        ScrollPane scroll = new ScrollPane(contenido);
        scroll.setFitToWidth(true);
        return scroll;
    }

    private VBox campo(String nombre, Node componente) {
        return new VBox(5, new Label(nombre), componente);
    }

    private Button boton(String texto, boolean principal, Runnable accion) {
        Button boton = new Button(texto);
        boton.getStyleClass().add(principal ? "boton-principal" : "boton-secundario");
        boton.setOnAction(e -> accion.run());
        return boton;
    }

    private boolean fechasValidas() {
        return entrada.getValue() != null && salida.getValue() != null
                && entrada.getValue().isBefore(salida.getValue());
    }

    private boolean validarBusqueda() {
        if (hotel.getValue() == null) {
            mostrarError("Debes seleccionar un hotel.");
            return false;
        }
        if (!fechasValidas()) {
            mostrarError("Indica fechas válidas. La salida debe ser posterior a la entrada.");
            return false;
        }
        return true;
    }

    private void limpiarDisponibilidad() {
        habitacion.getSelectionModel().clearSelection();
        habitacion.setValue(null);
        habitacion.getItems().clear();
        habitacion.setDisable(true);
        disponibilidad.setText("");
        actualizarImporte();
    }

    // La disponibilidad y la capacidad se consultan mediante el controlador.
    private void buscarDisponibles() {
        limpiarDisponibilidad();
        if (!validarBusqueda()) {
            return;
        }
        try {
            List<Habitacion> libres = controlador.buscarHabitacionesDisponibles(
                    hotel.getValue(), entrada.getValue(), salida.getValue(), personas.getValue());
            habitacion.getItems().setAll(libres);
            habitacion.setDisable(libres.isEmpty());
            disponibilidad.setText(libres.isEmpty()
                    ? "No hay habitaciones disponibles para los datos indicados."
                    : "Habitaciones disponibles: " + libres.size());
        } catch (RuntimeException e) {
            mostrarError("Error al consultar disponibilidad: " + e.getMessage());
        }
    }

    // Se reutiliza la entidad Reserva para construir y calcular el importe.
    private Reserva prepararReserva() {
        Reserva reserva = new Reserva(0, entrada.getValue(), salida.getValue(),
                personas.getValue(), "Confirmada");
        reserva.setCliente(cliente.getValue());
        Habitacion seleccionada = habitacion.getValue();
        reserva.agregarLineaReserva(seleccionada, seleccionada.getPrecioNoche());
        return reserva;
    }

    private void actualizarImporte() {
        boolean valida = habitacion.getValue() != null && fechasValidas();
        crear.setDisable(!valida || cliente.getValue() == null);
        importe.setText(valida ? "Importe total: " + dinero(prepararReserva().calcularImporte())
                : "Importe total: —");
    }

    private void crearReserva() {
        if (!validarBusqueda()) {
            return;
        }
        if (cliente.getValue() == null || habitacion.getValue() == null) {
            mostrarError("Selecciona un cliente y una habitación disponible.");
            return;
        }
        if (habitacion.getValue().getCapacidad() < personas.getValue()) {
            mostrarError("La habitación no tiene capacidad suficiente.");
            return;
        }
        Reserva reserva;
        try {
            reserva = prepararReserva();
            if (!confirmar("Confirmar reserva", "¿Crear la reserva por "
                    + dinero(reserva.calcularImporte()) + "?")) {
                return;
            }
            // El DAO vuelve a validar la disponibilidad dentro de la transacción.
            controlador.agregarReserva(reserva);
        } catch (RuntimeException e) {
            limpiarDisponibilidad();
            mostrarError("No se ha podido crear la reserva: " + e.getMessage());
            return;
        }
        mostrarMensaje("Reserva creada", "Reserva registrada con ID "
                + reserva.getIdReserva() + ". Importe: " + dinero(reserva.getImporte()));
        limpiarDisponibilidad();
        consultaActual = controlador::listarReservas;
        pestanas.getSelectionModel().select(consulta);
    }

    // Pestaña independiente para listados, filtros y cancelación.
    private Node crearConsultas() {
        Button todos = boton("Mostrar todas", false, () -> {
            filtroCliente.getSelectionModel().clearSelection();
            filtroHotel.getSelectionModel().clearSelection();
            ejecutarConsulta(controlador::listarReservas);
        });
        Button porCliente = boton("Buscar por cliente", true, () -> {
            Cliente seleccionado = filtroCliente.getValue();
            if (seleccionado == null) {
                mostrarError("Debes seleccionar un cliente.");
                return;
            }
            filtroHotel.getSelectionModel().clearSelection();
            ejecutarConsulta(() -> controlador.buscarReservasPorCliente(seleccionado));
        });
        Button porHotel = boton("Buscar por hotel", true, () -> {
            Hotel seleccionado = filtroHotel.getValue();
            if (seleccionado == null) {
                mostrarError("Debes seleccionar un hotel.");
                return;
            }
            filtroCliente.getSelectionModel().clearSelection();
            ejecutarConsulta(() -> controlador.buscarReservasPorHotel(seleccionado));
        });
        HBox filaCliente = new HBox(10, filtroCliente, porCliente);
        HBox filaHotel = new HBox(10, filtroHotel, porHotel);
        HBox.setHgrow(filtroCliente, Priority.ALWAYS);
        HBox.setHgrow(filtroHotel, Priority.ALWAYS);
        VBox filtros = new VBox(8, new Label("Filtrar por cliente"), filaCliente,
                new Label("Filtrar por hotel"), filaHotel, todos);

        configurarTabla();
        cancelar.getStyleClass().add("boton-secundario");
        cancelar.setDisable(true);
        cancelar.setOnAction(e -> cancelarReserva());
        tabla.getSelectionModel().selectedItemProperty().addListener((o, a, n)
                -> cancelar.setDisable(n == null || "Cancelada".equalsIgnoreCase(n.getEstado())));
        Region espacio = new Region();
        HBox.setHgrow(espacio, Priority.ALWAYS);
        HBox pie = new HBox(10, resultados, espacio, cancelar);
        pie.setAlignment(Pos.CENTER_LEFT);
        VBox contenido = new VBox(12, filtros, tabla, pie);
        contenido.setPadding(new Insets(15));
        VBox.setVgrow(tabla, Priority.ALWAYS);
        return contenido;
    }

    private TableColumn<Reserva, String> columna(String titulo,
            Function<Reserva, String> valor) {
        TableColumn<Reserva, String> columna = new TableColumn<>(titulo);
        columna.setCellValueFactory(d -> new SimpleStringProperty(valor.apply(d.getValue())));
        return columna;
    }

    private void configurarTabla() {
        tabla.getColumns().add(columna("ID", r -> String.valueOf(r.getIdReserva())));
        tabla.getColumns().add(columna("Cliente", r -> nombreCliente(r.getCliente())));
        tabla.getColumns().add(columna("Entrada", r -> r.getFechaEntrada().format(formatoFecha)));
        tabla.getColumns().add(columna("Salida", r -> r.getFechaSalida().format(formatoFecha)));
        tabla.getColumns().add(columna("Hab.", r -> r.getLineasReserva().stream()
                .filter(l -> l.getHabitacion() != null)
                .map(l -> String.valueOf(l.getHabitacion().getNumero()))
                .collect(Collectors.joining(", "))));
        tabla.getColumns().add(columna("Personas", r -> String.valueOf(r.getNumeroPersonas())));
        tabla.getColumns().add(columna("Estado", Reserva::getEstado));
        tabla.getColumns().add(columna("Importe", r -> dinero(r.getImporte())));
        tabla.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        tabla.setPlaceholder(new Label("No hay reservas para mostrar."));
        tabla.setPrefHeight(350);
        tabla.setMinHeight(120);
    }

    // Conserva la última consulta para actualizarla después de cancelar.
    private void ejecutarConsulta(Supplier<List<Reserva>> accion) {
        consultaActual = accion;
        try {
            List<Reserva> reservas = accion.get();
            tabla.getSelectionModel().clearSelection();
            tabla.getItems().setAll(reservas);
            resultados.setText("Reservas encontradas: " + reservas.size());
        } catch (RuntimeException e) {
            tabla.getItems().clear();
            resultados.setText("");
            mostrarError("No se han podido consultar las reservas: " + e.getMessage());
        }
    }

    private void cancelarReserva() {
        Reserva seleccionada = tabla.getSelectionModel().getSelectedItem();
        if (seleccionada == null || "Cancelada".equalsIgnoreCase(seleccionada.getEstado())) {
            return;
        }
        if (!confirmar("Cancelar reserva", "¿Cancelar la reserva "
                + seleccionada.getIdReserva() + "?")) {
            return;
        }
        try {
            boolean cancelada = controlador.cancelarReserva(seleccionada.getIdReserva());
            if (cancelada) {
                mostrarMensaje("Reserva cancelada", "El estado se ha actualizado correctamente.");
            } else {
                mostrarError("No se ha podido cancelar. Puede estar ya cancelada o no existir.");
            }
        } catch (RuntimeException e) {
            mostrarError("Error al cancelar la reserva: " + e.getMessage());
        }
        limpiarDisponibilidad();
        ejecutarConsulta(consultaActual);
    }

    private String dinero(double valor) {
        return String.format(java.util.Locale.forLanguageTag("es-ES"), "%.2f €", valor);
    }

    private boolean confirmar(String titulo, String mensaje) {
        Alert alerta = new Alert(Alert.AlertType.CONFIRMATION, mensaje,
                ButtonType.OK, ButtonType.CANCEL);
        alerta.setTitle(titulo);
        alerta.setHeaderText(null);
        return alerta.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK;
    }

    private void mostrarError(String mensaje) {
        mostrarAlerta(Alert.AlertType.ERROR, "Error", mensaje);
    }

    private void mostrarMensaje(String titulo, String mensaje) {
        mostrarAlerta(Alert.AlertType.INFORMATION, titulo, mensaje);
    }

    private void mostrarAlerta(Alert.AlertType tipo, String titulo, String mensaje) {
        Alert alerta = new Alert(tipo);
        alerta.setTitle(titulo);
        alerta.setHeaderText(null);
        alerta.setContentText(mensaje);
        alerta.showAndWait();
    }
}
