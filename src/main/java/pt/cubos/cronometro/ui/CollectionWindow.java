package pt.cubos.cronometro.ui;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;

import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.stage.Stage;
import javafx.stage.Window;
import pt.cubos.cronometro.model.Catalog;
import pt.cubos.cronometro.model.Cube;
import pt.cubos.cronometro.model.Puzzle;
import pt.cubos.cronometro.model.Solve;
import pt.cubos.cronometro.model.TimeFormat;
import pt.cubos.cronometro.stats.Stats;
import pt.cubos.cronometro.storage.CollectionStore;
import pt.cubos.cronometro.storage.SolveStore;

/**
 * Catálogo da coleção: Nome do cubo | Secção | Mecanismo | Inventor | Ano, mais os tempos de cada
 * cubo. As colunas ordenam-se clicando no cabeçalho (por exemplo, por inventor ou por ano).
 */
public final class CollectionWindow {

    /**
     * Linha da tabela: o cubo e as estatísticas dos seus solves. {@code bestDate} é o momento do melhor
     * solve (epoch millis), ou 0 se ainda não houver.
     */
    public record Row(Cube cube, int solves, long best, long bestDate, long mean) {
    }

    private static final java.time.format.DateTimeFormatter DAY =
            java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy").withZone(java.time.ZoneId.systemDefault());

    private static final String ALL = "Todas as secções";

    private final Stage stage = new Stage();
    private final CollectionStore collection;
    private final SolveStore solves;
    private final Runnable onChanged;
    private final Consumer<Cube> onUse;
    private final ObservableList<Row> rows = FXCollections.observableArrayList();
    private final FilteredList<Row> filtered = new FilteredList<>(rows);
    private final TableView<Row> table = new TableView<>();
    private final TextField search = new TextField();
    private final ComboBox<String> sectionFilter = new ComboBox<>();
    private final Label summary = new Label();

    /**
     * @param onChanged chamado depois de qualquer alteração (para gravar e atualizar a janela principal)
     * @param onUse     chamado com o cubo escolhido em "Usar no cronómetro"
     */
    public CollectionWindow(Window owner, String stylesheet, CollectionStore collection, SolveStore solves,
                            Runnable onChanged, Consumer<Cube> onUse) {
        this.collection = collection;
        this.solves = solves;
        this.onChanged = onChanged;
        this.onUse = onUse;
        stage.initOwner(owner);
        stage.setTitle("A minha coleção");

        search.setPromptText("Procurar nome, secção, mecanismo, inventor ou ano...");
        search.textProperty().addListener((o, a, b) -> applyFilter());
        sectionFilter.valueProperty().addListener((o, a, b) -> applyFilter());
        HBox.setHgrow(search, Priority.ALWAYS);
        HBox top = new HBox(10, search, sectionFilter);
        top.setAlignment(Pos.CENTER_LEFT);

        table.getColumns().add(column("Nome do cubo", 210, r -> r.cube().name()));
        TableColumn<Row, String> section = column("Secção", 230, r -> r.cube().section());
        section.setComparator((a, b) -> {
            int c = Integer.compare(CollectionStore.sectionOrder(a), CollectionStore.sectionOrder(b));
            return c != 0 ? c : a.compareToIgnoreCase(b);
        });
        table.getColumns().add(section);
        TableColumn<Row, String> mechanism = column("Mecanismo", 170, r -> r.cube().mechanism());
        mechanism.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String v, boolean empty) {
                super.updateItem(v, empty);
                setText(empty || v == null ? null : v);
                Row r = empty || getTableRow() == null ? null : getTableRow().getItem();
                setTooltip(r == null ? null : new javafx.scene.control.Tooltip(r.cube().timerPuzzle() == null
                        ? "Ainda sem cronómetro para este mecanismo"
                        : "Cronómetro: " + r.cube().timerPuzzle().label()));
            }
        });
        table.getColumns().add(mechanism);
        table.getColumns().add(column("Inventor", 160, r -> r.cube().inventor()));
        TableColumn<Row, String> year = column("Ano", 60, r -> r.cube().year());
        year.setComparator((a, b) -> Integer.compare(num(a), num(b)));
        table.getColumns().add(year);
        TableColumn<Row, Integer> count = new TableColumn<>("Solves");
        count.setPrefWidth(65);
        count.setCellValueFactory(c -> new ReadOnlyObjectWrapper<>(c.getValue().solves()));
        table.getColumns().add(count);
        table.getColumns().add(timeColumn("Melhor", Row::best));
        TableColumn<Row, Long> bestDate = new TableColumn<>("Data do melhor");
        bestDate.setPrefWidth(110);
        bestDate.setCellValueFactory(v -> new ReadOnlyObjectWrapper<>(v.getValue().bestDate()));
        bestDate.setComparator((a, b) -> Long.compare(a == 0 ? Long.MAX_VALUE : a, b == 0 ? Long.MAX_VALUE : b));
        bestDate.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(Long v, boolean empty) {
                super.updateItem(v, empty);
                setText(empty || v == null ? null : v == 0 ? "-" : DAY.format(java.time.Instant.ofEpochMilli(v)));
            }
        });
        table.getColumns().add(bestDate);
        table.getColumns().add(timeColumn("Média", Row::mean));
        table.setPlaceholder(new Label("Ainda não há cubos. Use \"Adicionar\" para criar o primeiro."));
        SortedList<Row> sorted = new SortedList<>(filtered);
        sorted.comparatorProperty().bind(table.comparatorProperty());
        table.setItems(sorted);
        table.setRowFactory(tv -> {
            TableRow<Row> row = new TableRow<>();
            row.setOnMouseClicked(e -> {
                if (e.getClickCount() == 2 && !row.isEmpty()) {
                    edit(row.getItem().cube());
                }
            });
            return row;
        });

        Button add = new Button("Adicionar...");
        add.setOnAction(e -> create(null));
        Button edit = new Button("Editar...");
        edit.setOnAction(e -> selected().ifPresent(this::edit));
        Button dup = new Button("Duplicar...");
        dup.setOnAction(e -> selected().ifPresent(this::create));
        Button del = new Button("Apagar");
        del.setOnAction(e -> selected().ifPresent(this::delete));
        Button use = new Button("Usar no cronómetro");
        use.setOnAction(e -> selected().ifPresent(this::use));
        summary.getStyleClass().add("hint");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox bottom = new HBox(8, add, edit, dup, del, spacer, summary, use);
        bottom.setAlignment(Pos.CENTER_LEFT);

        BorderPane root = new BorderPane(table);
        root.setTop(top);
        root.setBottom(bottom);
        BorderPane.setMargin(table, new Insets(10, 0, 10, 0));
        root.setPadding(new Insets(12));
        Scene scene = new Scene(root, 1230, 600);
        scene.getStylesheets().add(stylesheet);
        stage.setScene(scene);
    }

    private static int num(String year) {
        try {
            return Integer.parseInt(year.replaceAll("\\D", ""));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private static TableColumn<Row, String> column(String title, double width, java.util.function.Function<Row, String> f) {
        TableColumn<Row, String> c = new TableColumn<>(title);
        c.setPrefWidth(width);
        c.setCellValueFactory(v -> new ReadOnlyObjectWrapper<>(f.apply(v.getValue())));
        return c;
    }

    private static TableColumn<Row, Long> timeColumn(String title, java.util.function.ToLongFunction<Row> f) {
        TableColumn<Row, Long> c = new TableColumn<>(title);
        c.setPrefWidth(80);
        c.setCellValueFactory(v -> new ReadOnlyObjectWrapper<>(f.applyAsLong(v.getValue())));
        // Sem valor fica no fim ao ordenar.
        c.setComparator((a, b) -> Long.compare(a == TimeFormat.NO_VALUE ? Long.MAX_VALUE - 1 : a,
                b == TimeFormat.NO_VALUE ? Long.MAX_VALUE - 1 : b));
        c.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(Long v, boolean empty) {
                super.updateItem(v, empty);
                setText(empty || v == null ? null : TimeFormat.format(v));
            }
        });
        return c;
    }

    public void show() {
        refresh();
        stage.show();
        stage.toFront();
    }

    public boolean isShowing() {
        return stage.isShowing();
    }

    /** Recalcula as linhas (fichas e tempos) e as opções do filtro de secções. */
    public void refresh() {
        Cube sel = selected().orElse(null);
        List<Cube> all = collection.all();
        rows.setAll(all.stream().map(this::row).toList());
        // Filtro: os grupos (primeiro nível) e as secções completas que existem na coleção.
        Set<String> options = new LinkedHashSet<>();
        options.add(ALL);
        for (Cube c : all) {
            if (!c.section().isEmpty()) {
                options.add(Catalog.group(c.section()));
            }
        }
        for (Cube c : all) {
            if (c.section().contains(Catalog.SEP)) {
                options.add(c.section());
            }
        }
        String current = sectionFilter.getValue();
        sectionFilter.getItems().setAll(options);
        sectionFilter.setValue(current != null && options.contains(current) ? current : ALL);
        if (sel != null) {
            rows.stream().filter(r -> r.cube().id().equals(sel.id())).findFirst()
                    .ifPresent(r -> table.getSelectionModel().select(r));
        }
        applyFilter();
    }

    private Row row(Cube c) {
        List<Solve> list = solves.forCube(c.id());
        // O melhor e a média são tempos: o FMC (movimentos) e o Multi-cegas (pontos) ficam de fora.
        List<Solve> timed = list.stream()
                .filter(s -> !s.puzzle().isFewestMoves() && !s.puzzle().isMultiBlind()).toList();
        // Data do melhor: o primeiro solve que fez esse tempo (num empate conta o mais antigo).
        long date = timed.stream().filter(s -> !s.isDnf())
                .min(java.util.Comparator.comparingLong(Solve::effectiveMillis).thenComparingLong(Solve::timestamp))
                .map(Solve::timestamp).orElse(0L);
        return new Row(c, list.size(), Stats.best(timed), date, Stats.sessionMean(timed));
    }

    private void applyFilter() {
        String q = search.getText() == null ? "" : search.getText().trim().toLowerCase();
        String sec = sectionFilter.getValue();
        filtered.setPredicate(r -> {
            Cube c = r.cube();
            if (sec != null && !sec.equals(ALL) && !(c.section().equals(sec) || Catalog.group(c.section()).equals(sec))) {
                return false;
            }
            return q.isEmpty() || c.name().toLowerCase().contains(q) || c.inventor().toLowerCase().contains(q)
                    || c.year().contains(q) || c.section().toLowerCase().contains(q)
                    || c.mechanism().toLowerCase().contains(q);
        });
        long secs = filtered.stream().map(r -> r.cube().section()).filter(s -> !s.isEmpty()).distinct().count();
        long invs = filtered.stream().map(r -> r.cube().inventor()).filter(s -> !s.isEmpty()).distinct().count();
        summary.setText(filtered.size() + " cubos · " + secs + " secções · " + invs + " inventores");
    }

    private Optional<Cube> selected() {
        Row r = table.getSelectionModel().getSelectedItem();
        return Optional.ofNullable(r == null ? null : r.cube());
    }

    private void use(Cube c) {
        if (c.timerPuzzle() == null) {
            Alert a = new Alert(Alert.AlertType.INFORMATION, "O mecanismo \"" + c.mechanism()
                    + "\" ainda não tem cronómetro com scramble.");
            a.setHeaderText(null);
            a.initOwner(stage);
            a.showAndWait();
            return;
        }
        onUse.accept(c);
        stage.toBack();
    }

    /** Cria um cubo novo; com {@code base}, a ficha começa preenchida com os dados dele (duplicar). */
    private void create(Cube base) {
        Cube start = base != null
                ? new Cube("", base.name() + " (cópia)", base.section(), base.mechanism(), base.inventor(), base.year())
                : new Cube("", "", "NxNxN › 3x3x3", "3x3x3", "", "");
        dialog(base != null ? "Duplicar cubo" : "Novo cubo", start).ifPresent(c -> {
            collection.add(c.name(), c.section(), c.mechanism(), c.inventor(), c.year());
            onChanged.run();
            refresh();
        });
    }

    private void edit(Cube c) {
        dialog("Editar cubo", c).ifPresent(edited -> {
            collection.update(new Cube(c.id(), edited.name(), edited.section(), edited.mechanism(), edited.inventor(),
                    edited.year()));
            onChanged.run();
            refresh();
        });
    }

    private void delete(Cube c) {
        int n = solves.forCube(c.id()).size();
        Alert a = new Alert(Alert.AlertType.CONFIRMATION,
                "Apagar \"" + c.name() + "\" da coleção?" + (n > 0 ? "\nOs " + n + " tempos feitos com ele ficam guardados." : ""),
                Buttons.SIM, Buttons.NAO);
        a.setHeaderText(null);
        a.initOwner(stage);
        a.showAndWait().filter(b -> b == Buttons.SIM).ifPresent(b -> {
            collection.remove(c);
            onChanged.run();
            refresh();
        });
    }

    private static ComboBox<String> editable(List<String> items, String value, String prompt, double width) {
        ComboBox<String> box = new ComboBox<>(FXCollections.observableArrayList(items));
        box.setEditable(true);
        box.getEditor().setText(value);
        box.setPromptText(prompt);
        box.setPrefWidth(width);
        box.setVisibleRowCount(14);
        return box;
    }

    /** Ficha do cubo: Nome | Secção | Mecanismo | Inventor | Ano. */
    private Optional<Cube> dialog(String title, Cube start) {
        Dialog<Cube> d = new Dialog<>();
        d.initOwner(stage);
        d.setTitle(title);
        d.setHeaderText(null);
        ButtonType ok = new ButtonType("Guardar", ButtonBar.ButtonData.OK_DONE);
        d.getDialogPane().getButtonTypes().addAll(ok, Buttons.CANCELAR);
        d.getDialogPane().getStylesheets().addAll(stage.getScene().getStylesheets());

        TextField name = new TextField(start.name());
        name.setPromptText("ex.: GAN 356 M");
        name.setPrefColumnCount(28);
        ComboBox<String> section = editable(collection.sections(), start.section(), "ex.: NxNxN › 3x3x3", 320);
        ComboBox<String> mechanism = editable(collection.mechanisms(), start.mechanism(), "ex.: 3x3x3", 320);
        Label timer = new Label();
        timer.getStyleClass().add("hint");
        Runnable updateTimer = () -> {
            Puzzle p = Catalog.timerFor(mechanism.getEditor().getText());
            timer.setText(p == null ? "Sem cronómetro para este mecanismo" : "Cronómetro: " + p.label());
        };
        mechanism.getEditor().textProperty().addListener((o, a, b) -> updateTimer.run());
        mechanism.valueProperty().addListener((o, a, b) -> {
            if (b != null) {
                mechanism.getEditor().setText(b);
            }
        });
        section.valueProperty().addListener((o, a, b) -> {
            if (b != null) {
                section.getEditor().setText(b);
            }
        });
        updateTimer.run();
        ComboBox<String> inventor = editable(collection.inventors(), start.inventor(), "ex.: Ernő Rubik", 320);
        inventor.valueProperty().addListener((o, a, b) -> {
            if (b != null) {
                inventor.getEditor().setText(b);
            }
        });
        TextField year = new TextField(start.year());
        year.setPromptText("ex.: 1974");
        year.setPrefColumnCount(6);

        GridPane g = new GridPane();
        g.setHgap(10);
        g.setVgap(10);
        g.setPadding(new Insets(10));
        g.addRow(0, new Label("Nome do cubo"), name);
        g.addRow(1, new Label("Secção"), section);
        g.addRow(2, new Label("Mecanismo"), mechanism);
        g.add(timer, 1, 3);
        g.addRow(4, new Label("Inventor"), inventor);
        g.addRow(5, new Label("Ano"), year);
        GridPane.setHgrow(name, Priority.ALWAYS);
        d.getDialogPane().setContent(g);
        javafx.scene.Node okButton = d.getDialogPane().lookupButton(ok);
        okButton.disableProperty().bind(name.textProperty().map(String::isBlank));
        javafx.application.Platform.runLater(name::requestFocus);
        d.setResultConverter(b -> b == ok
                ? new Cube(start.id(), name.getText(), section.getEditor().getText(), mechanism.getEditor().getText(),
                        inventor.getEditor().getText(), year.getText())
                : null);
        return d.showAndWait();
    }
}
