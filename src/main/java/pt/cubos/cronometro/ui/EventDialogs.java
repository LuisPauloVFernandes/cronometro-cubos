package pt.cubos.cronometro.ui;

import java.util.Optional;

import javafx.event.ActionEvent;
import javafx.geometry.Insets;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.Spinner;
import javafx.scene.control.TextArea;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;
import javafx.stage.Window;

import pt.cubos.cronometro.model.Penalty;
import pt.cubos.cronometro.model.Solve;
import pt.cubos.cronometro.model.TimeFormat;
import pt.cubos.cronometro.puzzle.FewestMoves;

/** Diálogos para registar o resultado das modalidades sem tempo simples: FMC e Multi-cegas. */
public final class EventDialogs {

    private static final ButtonType GUARDAR = new ButtonType("Guardar", ButtonBar.ButtonData.OK_DONE);
    private static final ButtonType DNF = new ButtonType("DNF", ButtonBar.ButtonData.OTHER);

    private EventDialogs() {
    }

    /** Resultado do FMC: movimentos, penalização (DNF se a solução não resolver) e a solução escrita. */
    public record FmcResult(int moves, Penalty penalty, String solution) {
    }

    /**
     * Pede a solução do FMC e verifica-a com o scramble. Mostra a contagem de movimentos enquanto se
     * escreve. Uma solução que não resolve o cubo (ou com mais de 80 movimentos) fica DNF, como na WCA.
     */
    public static Optional<FmcResult> fewestMoves(Window owner, String scramble, long usedMillis, String css) {
        Dialog<ButtonType> d = new Dialog<>();
        d.initOwner(owner);
        d.setTitle("3x3x3 Menos movimentos");
        d.setHeaderText("Escreva a solução (tempo usado: " + TimeFormat.seconds(usedMillis) + ")\n"
                + "Faces e largas contam 1 movimento (R, U', F2, Rw...); rotações x, y, z contam 0.");
        Label scr = new Label("Scramble: " + scramble);
        scr.setWrapText(true);
        scr.setMaxWidth(520);
        TextArea area = new TextArea();
        area.setPromptText("ex.: R U R' F2 ...");
        area.setWrapText(true);
        area.setPrefRowCount(4);
        area.setPrefWidth(520);
        Label status = new Label("0 movimentos");
        status.getStyleClass().add("hint");
        Runnable update = () -> {
            String text = area.getText();
            if (text.isBlank()) {
                status.setText("0 movimentos");
                return;
            }
            FewestMoves.Check c = FewestMoves.check(scramble, text);
            if (c.error() != null) {
                status.setText(c.error() + " (as voltas do meio M, E e S não são permitidas)");
            } else if (!c.solves()) {
                status.setText(c.moves() + " movimentos  ·  ✗ não resolve o cubo (fica DNF)");
            } else if (c.moves() > FewestMoves.MAX_MOVES) {
                status.setText(c.moves() + " movimentos  ·  mais de " + FewestMoves.MAX_MOVES + " (fica DNF)");
            } else {
                status.setText(c.moves() + " movimentos  ·  ✓ resolve o cubo");
            }
            if (c.error() == null) {
                status.setText(status.getText() + "\n" + pt.cubos.cronometro.puzzle.Alg.counts(
                        pt.cubos.cronometro.puzzle.Alg.parse(text)));
            }
        };
        area.textProperty().addListener((o, a, b) -> update.run());
        javafx.scene.control.Button simplify = new javafx.scene.control.Button("Simplificar");
        simplify.setTooltip(new javafx.scene.control.Tooltip(
                "Expande comutadores e grupos, tira comentários e junta movimentos seguidos (R R → R2, R R' → nada)"));
        simplify.setOnAction(e -> {
            try {
                area.setText(pt.cubos.cronometro.puzzle.Alg.toString(
                        pt.cubos.cronometro.puzzle.Alg.simplify(pt.cubos.cronometro.puzzle.Alg.parse(area.getText()))));
            } catch (IllegalArgumentException ex) {
                status.setText(ex.getMessage());
            }
        });
        javafx.scene.control.Button inverse = new javafx.scene.control.Button("Copiar scramble inverso");
        inverse.setTooltip(new javafx.scene.control.Tooltip(
                "Para a técnica NISS: resolver o inverso do scramble e depois inverter a solução"));
        inverse.setOnAction(e -> {
            javafx.scene.input.ClipboardContent cc = new javafx.scene.input.ClipboardContent();
            cc.putString(pt.cubos.cronometro.puzzle.Alg.toString(
                    pt.cubos.cronometro.puzzle.Alg.invert(pt.cubos.cronometro.puzzle.Alg.parse(scramble))));
            javafx.scene.input.Clipboard.getSystemClipboard().setContent(cc);
            inverse.setText("Copiado!");
        });
        javafx.scene.layout.HBox tools = new javafx.scene.layout.HBox(8, simplify, inverse);
        VBox box = new VBox(10, scr, area, tools, status);
        box.setPadding(new Insets(10));
        d.getDialogPane().setContent(box);
        d.getDialogPane().getButtonTypes().setAll(GUARDAR, DNF, Buttons.CANCELAR);
        if (css != null) {
            d.getDialogPane().getStylesheets().add(css);
        }
        // Não deixa guardar com movimentos inválidos (o diálogo fica aberto).
        d.getDialogPane().lookupButton(GUARDAR).addEventFilter(ActionEvent.ACTION, e -> {
            if (area.getText().isBlank() || FewestMoves.check(scramble, area.getText()).error() != null) {
                e.consume();
                if (area.getText().isBlank()) {
                    status.setText("Escreva a solução, ou carregue em DNF.");
                }
            }
        });
        javafx.application.Platform.runLater(area::requestFocus);
        Optional<ButtonType> b = d.showAndWait();
        String text = area.getText().trim();
        if (b.isEmpty() || b.get() == Buttons.CANCELAR) {
            return Optional.empty();
        }
        if (b.get() == DNF) {
            int moves = text.isEmpty() ? 0 : Math.max(0, FewestMoves.check(scramble, text).moves());
            return Optional.of(new FmcResult(moves, Penalty.DNF, text));
        }
        FewestMoves.Check c = FewestMoves.check(scramble, text);
        return Optional.of(new FmcResult(c.moves(), c.valid() ? Penalty.NONE : Penalty.DNF, text));
    }

    /**
     * Pede quantos cubos ficaram resolvidos numa tentativa de Multi-cegas. Devolve "resolvidos/tentados".
     */
    public static Optional<String> multiBlind(Window owner, int attempted, long timeMillis, String css) {
        Dialog<ButtonType> d = new Dialog<>();
        d.initOwner(owner);
        d.setTitle("3x3x3 Multi-cegas");
        d.setHeaderText("Tempo: " + TimeFormat.seconds(timeMillis) + "\nQuantos cubos ficaram resolvidos?");
        Spinner<Integer> tried = new Spinner<>(2, 999, attempted);
        Spinner<Integer> solved = new Spinner<>(0, 999, attempted);
        tried.setEditable(true);
        solved.setEditable(true);
        Label points = new Label();
        points.getStyleClass().add("hint");
        Runnable update = () -> {
            Solve.MultiResult r = Solve.MultiResult.parse(solved.getValue() + "/" + tried.getValue());
            points.setText(r == null ? "Resolvidos não pode passar dos tentados"
                    : r.isDnf() ? "DNF (pontos: " + r.points() + "; são precisos 2 resolvidos e pontos ≥ 0)"
                    : "Pontos: " + r.points() + "  (resolvidos − não resolvidos)");
        };
        solved.valueProperty().addListener((o, a, b) -> update.run());
        tried.valueProperty().addListener((o, a, b) -> update.run());
        update.run();
        GridPane g = new GridPane();
        g.setHgap(10);
        g.setVgap(8);
        g.setPadding(new Insets(10));
        g.addRow(0, new Label("Resolvidos:"), solved);
        g.addRow(1, new Label("Tentados:"), tried);
        g.add(points, 0, 2, 2, 1);
        d.getDialogPane().setContent(g);
        d.getDialogPane().getButtonTypes().setAll(GUARDAR, Buttons.CANCELAR);
        if (css != null) {
            d.getDialogPane().getStylesheets().add(css);
        }
        d.getDialogPane().lookupButton(GUARDAR).addEventFilter(ActionEvent.ACTION, e -> {
            if (Solve.MultiResult.parse(solved.getValue() + "/" + tried.getValue()) == null) {
                e.consume();
            }
        });
        return d.showAndWait().filter(b -> b == GUARDAR).map(b -> solved.getValue() + "/" + tried.getValue());
    }
}
