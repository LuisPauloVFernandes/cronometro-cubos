package pt.cubos.cronometro.model;

import java.util.Arrays;
import java.util.List;
import java.util.Set;

/**
 * Modos de treino: scrambles que só baralham uma parte do puzzle (ex.: só a última camada).
 * {@link #OFFICIAL} é o scramble normal da WCA. Cada modo tem as suas sessões e estatísticas.
 */
public enum TrainingMode {
    OFFICIAL("Oficial (WCA)", "", "Scramble normal de estado aleatório"),

    EASY_CROSS("Cruz fácil", "cruz", "Cruz resolúvel em 2 a 4 movimentos; o resto aleatório", Puzzle.CUBE_3, Puzzle.CUBE_3_OH),
    F2L("F2L (cruz feita)", "f2l", "Cruz resolvida; o resto aleatório", Puzzle.CUBE_3, Puzzle.CUBE_3_OH),
    LSLL("Último par + LL", "lsll", "F2L feito menos o par da frente-direita; última camada aleatória",
            Puzzle.CUBE_3, Puzzle.CUBE_3_OH),
    LL("Última camada (OLL + PLL)", "ll", "F2L feito; última camada aleatória", Puzzle.CUBE_3, Puzzle.CUBE_3_OH),
    ZBLL("ZBLL / COLL", "zbll", "F2L feito e arestas da última camada orientadas", Puzzle.CUBE_3, Puzzle.CUBE_3_OH),
    OLL_CORNERS("OCLL", "ocll", "Última camada com arestas orientadas e esquinas por orientar; tudo permutado",
            Puzzle.CUBE_3, Puzzle.CUBE_3_OH),
    PLL("PLL", "pll", "Última camada orientada; só falta permutar", Puzzle.CUBE_3, Puzzle.CUBE_3_OH),
    CLL("Esquinas da LL", "cll", "Só as esquinas da última camada baralhadas", Puzzle.CUBE_3, Puzzle.CUBE_3_OH),
    ELL("Arestas da LL", "ell", "Só as arestas da última camada baralhadas", Puzzle.CUBE_3, Puzzle.CUBE_3_OH),
    CORNERS_ONLY("Só esquinas", "esquinas", "Arestas resolvidas; esquinas aleatórias (treino de BLD)",
            Puzzle.CUBE_3, Puzzle.CUBE_3_BLD),
    EDGES_ONLY("Só arestas", "arestas", "Esquinas resolvidas; arestas aleatórias (treino de BLD)",
            Puzzle.CUBE_3, Puzzle.CUBE_3_BLD),
    RU("<R, U>", "ru", "Só movimentos R e U (25 movimentos aleatórios)", Puzzle.CUBE_3, Puzzle.CUBE_3_OH, Puzzle.CUBE_2),
    LU("<L, U>", "lu", "Só movimentos L e U (25 movimentos aleatórios)", Puzzle.CUBE_3, Puzzle.CUBE_3_OH),
    RUF("<R, U, F>", "ruf", "Só movimentos R, U e F (25 movimentos aleatórios)", Puzzle.CUBE_3),

    CUBE_SHAPE("Forma de cubo", "forma", "Já em forma de cubo; só falta resolver as peças", Puzzle.SQUARE_1),

    FTO_MOVES("Movimentos aleatórios", "movs", "30 movimentos aleatórios, como o tipo \"random move\" do csTimer", Puzzle.FTO);

    private final String label;
    private final String code;
    private final String description;
    private final Set<Puzzle> puzzles;

    TrainingMode(String label, String code, String description, Puzzle... puzzles) {
        this.label = label;
        this.code = code;
        this.description = description;
        this.puzzles = puzzles.length == 0 ? Set.of(Puzzle.values()) : Set.of(puzzles);
    }

    public String label() {
        return label;
    }

    /** Código guardado no ficheiro de tempos ("" para o oficial). */
    public String code() {
        return code;
    }

    public String description() {
        return description;
    }

    public boolean appliesTo(Puzzle puzzle) {
        return puzzles.contains(puzzle);
    }

    /** Modos disponíveis para um puzzle (o oficial é sempre o primeiro). */
    public static List<TrainingMode> forPuzzle(Puzzle puzzle) {
        return Arrays.stream(values()).filter(m -> m.appliesTo(puzzle)).toList();
    }

    public static TrainingMode fromCode(String code) {
        for (TrainingMode m : values()) {
            if (m.code.equals(code)) {
                return m;
            }
        }
        return OFFICIAL;
    }

    @Override
    public String toString() {
        return label;
    }
}
