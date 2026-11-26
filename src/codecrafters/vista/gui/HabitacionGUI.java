package codecrafters.vista.gui;

import codecrafters.controlador.Controlador;
import codecrafters.modelo.Habitacion;
import codecrafters.modelo.Hotel;

import java.time.LocalDate;
import java.util.List;
import java.util.function.Supplier;

import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.util.StringConverter;

public class HabitacionGUI extends VBox {

    private final Controlador controlador;

    private final TableView<Habitacion> tabla = new TableView<>();

    private final ComboBox<Hotel> comboHotel = new ComboBox<>();

    private final DatePicker fechaEntrada = new DatePicker();
    private final DatePicker fechaSalida = new DatePicker();

    private final Spinner<Integer> capacidad
            = new Spinner<>(1, 100, 1);

    private final Label resultados = new Label();

    public HabitacionGUI(Controlador controlador) {

        this.controlador = controlador;

        setSpacing(20);
        setPadding(new Insets(35));
        getStyleClass().add("contenido-principal");

        // Cabecera de la pantalla.
        Label titulo = new Label("Gestión de habitaciones");
        titulo.getStyleClass().add("titulo-pagina");

        Label descripcion = new Label(
                "Consulta las habitaciones, su capacidad y disponibilidad.");

        descripcion.getStyleClass().add("descripcion-pagina");
        descripcion.setWrapText(true);

        configurarSelectorHotel();

        // Componentes del formulario de búsqueda.
        fechaEntrada.setPromptText("Fecha de entrada");
        fechaSalida.setPromptText("Fecha de salida");

        capacidad.setPrefWidth(100);
        capacidad.setEditable(false);

        VBox campoHotel = new VBox(
                5, new Label("Hotel"), comboHotel);

        VBox campoCapacidad = new VBox(
                5, new Label("Número de personas"), capacidad);

        VBox campoEntrada = new VBox(
                5, new Label("Fecha de entrada"), fechaEntrada);

        VBox campoSalida = new VBox(
                5, new Label("Fecha de salida"), fechaSalida);

        HBox filaHotel = new HBox(
                20, campoHotel, campoCapacidad);

        HBox filaFechas = new HBox(
                20, campoEntrada, campoSalida);

        HBox.setHgrow(campoHotel, Priority.ALWAYS);

        comboHotel.setMaxWidth(Double.MAX_VALUE);

        // Botones asociados a las operaciones del controlador.
        Button listar = new Button("Listar habitaciones");
        listar.getStyleClass().add("boton-principal");
        listar.setOnAction(evento -> listarHabitaciones());

        Button filtrar = new Button("Filtrar por capacidad");
        filtrar.getStyleClass().add("boton-secundario");
        filtrar.setOnAction(evento -> filtrarHabitaciones());

        Button disponibles = new Button("Consultar disponibilidad");
        disponibles.getStyleClass().add("boton-principal");
        disponibles.setOnAction(evento -> consultarDisponibilidad());

        FlowPane botones = new FlowPane(
                10, 10, listar, filtrar, disponibles);

        botones.setAlignment(Pos.CENTER_LEFT);

        VBox formulario = new VBox(
                15, filaHotel, filaFechas, botones);

        formulario.setPadding(new Insets(20));
        formulario.getStyleClass().add("tarjeta");

        // Configuración y distribución de la tabla.
        configurarTabla();

        VBox.setVgrow(tabla, Priority.ALWAYS);

        getChildren().addAll(
                titulo,
                descripcion,
                formulario,
                tabla,
                resultados
        );

        cargarHoteles();
    }

    // Muestra el nombre y la ciudad del hotel en el desplegable.
    private void configurarSelectorHotel() {

        comboHotel.setPromptText("Selecciona un hotel");

        comboHotel.setConverter(new StringConverter<Hotel>() {

            @Override
            public String toString(Hotel hotel) {

                if (hotel == null) {
                    return "";
                }

                return hotel.getNombre()
                        + " - " + hotel.getCiudad();
            }

            @Override
            public Hotel fromString(String texto) {
                return null;
            }
        });

        // Evita mostrar resultados de un hotel anterior.
        comboHotel.setOnAction(evento -> {
            tabla.getItems().clear();
            resultados.setText("");
        });
    }

    // Recupera los hoteles mediante el controlador.
    private void cargarHoteles() {

        try {

            comboHotel.getItems().setAll(
                    controlador.listarHoteles());

        } catch (RuntimeException e) {

            mostrarError(
                    "No se han podido cargar los hoteles.");
        }
    }

    // Define las columnas y los datos de cada habitación.
    private void configurarTabla() {

        TableColumn<Habitacion, Number> columnaId
                = new TableColumn<>("ID");

        columnaId.setCellValueFactory(dato
                -> new SimpleIntegerProperty(
                        dato.getValue().getIdHabitacion()));

        TableColumn<Habitacion, Number> columnaNumero
                = new TableColumn<>("Número");

        columnaNumero.setCellValueFactory(dato
                -> new SimpleIntegerProperty(
                        dato.getValue().getNumero()));

        TableColumn<Habitacion, String> columnaCategoria
                = new TableColumn<>("Categoría");

        columnaCategoria.setCellValueFactory(dato
                -> new SimpleStringProperty(
                        dato.getValue().getCategoria()));

        TableColumn<Habitacion, Number> columnaCapacidad
                = new TableColumn<>("Capacidad");

        columnaCapacidad.setCellValueFactory(dato
                -> new SimpleIntegerProperty(
                        dato.getValue().getCapacidad()));

        TableColumn<Habitacion, Number> columnaPrecio
                = new TableColumn<>("Precio/noche");

        columnaPrecio.setCellValueFactory(dato
                -> new javafx.beans.property.SimpleDoubleProperty(
                        dato.getValue().getPrecioNoche()));

        columnaPrecio.setCellFactory(columna -> new TableCell<>() {

            @Override
            protected void updateItem(Number precio, boolean empty) {

                super.updateItem(precio, empty);

                setText(empty || precio == null
                        ? null
                        : String.format("%.2f €", precio.doubleValue()));
            }
        });

        tabla.getColumns().add(columnaId);
        tabla.getColumns().add(columnaNumero);
        tabla.getColumns().add(columnaCategoria);
        tabla.getColumns().add(columnaCapacidad);
        tabla.getColumns().add(columnaPrecio);

        tabla.setColumnResizePolicy(
                TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);

        tabla.setPlaceholder(
                new Label("No hay habitaciones para mostrar."));

        tabla.setPrefHeight(400);
        tabla.setMinHeight(120);
    }

    // Comprueba que el usuario ha seleccionado un hotel.
    private boolean validarHotel() {

        if (comboHotel.getValue() == null) {

            mostrarError("Debes seleccionar un hotel.");

            return false;
        }

        return true;
    }

    // Lista todas las habitaciones del hotel seleccionado.
    private void listarHabitaciones() {

        if (!validarHotel()) {
            return;
        }

        ejecutarConsulta(()
                -> controlador.listarHabitacionesPorHotel(
                        comboHotel.getValue()));
    }

    // Filtra las habitaciones según su capacidad mínima.
    private void filtrarHabitaciones() {

        if (!validarHotel()) {
            return;
        }

        ejecutarConsulta(()
                -> controlador.filtrarHabitacionesPorCapacidad(
                        comboHotel.getValue(),
                        capacidad.getValue()));
    }

    // Consulta habitaciones libres durante las fechas indicadas.
    private void consultarDisponibilidad() {

        if (!validarHotel()) {
            return;
        }

        LocalDate entrada = fechaEntrada.getValue();
        LocalDate salida = fechaSalida.getValue();

        if (entrada == null || salida == null) {

            mostrarError(
                    "Debes indicar las fechas de entrada y salida.");

            return;
        }

        if (!entrada.isBefore(salida)) {

            mostrarError(
                    "La fecha de salida debe ser posterior "
                    + "a la fecha de entrada.");

            return;
        }

        ejecutarConsulta(()
                -> controlador.buscarHabitacionesDisponibles(
                        comboHotel.getValue(),
                        entrada,
                        salida,
                        capacidad.getValue()));
    }

    // Centraliza la ejecución de consultas y evita repetir código.
    private void ejecutarConsulta(
            Supplier<List<Habitacion>> consulta) {

        try {

            List<Habitacion> habitaciones = consulta.get();

            tabla.getItems().setAll(habitaciones);

            resultados.setText(
                    "Habitaciones encontradas: "
                    + habitaciones.size());

        } catch (RuntimeException e) {

            tabla.getItems().clear();
            resultados.setText("");

            mostrarError(
                    "No se ha podido realizar la consulta: "
                    + e.getMessage());
        }
    }

    // Muestra los mensajes de error mediante JavaFX.
    private void mostrarError(String mensaje) {

        Alert alerta = new Alert(Alert.AlertType.ERROR);

        alerta.setTitle("Error");
        alerta.setHeaderText(null);
        alerta.setContentText(mensaje);

        alerta.showAndWait();
    }
}
