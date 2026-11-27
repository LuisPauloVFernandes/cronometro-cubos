package pt.cubos.cronometro.model;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Listas de sugestões do catálogo, inspiradas na classificação do museu do TwistyPuzzles e
 * traduzidas: <b>Secção</b> (forma, em dois níveis) e <b>Mecanismo</b> (como o puzzle funciona).
 * O mecanismo também diz que cronómetro/scramble usar, quando existe.
 */
public final class Catalog {

    private Catalog() {
    }

    /** Separador entre os dois níveis da secção. */
    public static final String SEP = " › ";

    /** Secções (grupo › subsecção). */
    public static final List<String> SECTIONS = List.of(
            "NxNxN › 2x2x2", "NxNxN › 3x3x3", "NxNxN › 3x3x3 (imagem)", "NxNxN › 4x4x4", "NxNxN › 5x5x5",
            "NxNxN › 6x6x6 e maiores",
            "Seis faces › Cubo (mantém a forma)", "Seis faces › Cubo (muda de forma)", "Seis faces › Romboedro",
            "Seis faces › Cuboide", "Seis faces › Outro",
            "Oito faces › Octaedro", "Oito faces › Prisma hexagonal", "Oito faces › Outro",
            "Doze faces › Dodecaedro", "Doze faces › Dodecaedro rómbico", "Doze faces › Outro",
            "Outras N faces › Quatro", "Outras N faces › Cinco", "Outras N faces › Sete", "Outras N faces › Dez",
            "Outras N faces › Catorze", "Outras N faces › Vinte", "Outras N faces › Trinta", "Outras N faces › Outro",
            "Outras formas › Disco", "Outras formas › Esfera", "Outras formas › Cilindro",
            "Outras formas › Formas convexas redondas", "Outras formas › Estrela", "Outras formas › Cabeças e objetos",
            "Outras formas › Outra",
            "Peças móveis › Buraco móvel", "Peças móveis › Berlindes", "Peças móveis › Peças deslizantes",
            "Outros puzzles › Siameses e fundidos", "Outros puzzles › Dobráveis", "Outros puzzles › Eletrónicos",
            "Outros puzzles › Combinação de padrões", "Outros puzzles › Outros mecanismos");

    /** Mecanismos com cronómetro (scramble próprio) e a categoria do cronómetro correspondente. */
    private static final Map<String, Puzzle> TIMED = new LinkedHashMap<>();

    static {
        TIMED.put("2x2x2", Puzzle.CUBE_2);
        TIMED.put("3x3x3", Puzzle.CUBE_3);
        TIMED.put("4x4x4", Puzzle.CUBE_4);
        TIMED.put("5x5x5", Puzzle.CUBE_5);
        TIMED.put("6x6x6", Puzzle.CUBE_6);
        TIMED.put("7x7x7", Puzzle.CUBE_7);
        TIMED.put("Pyraminx", Puzzle.PYRAMINX);
        TIMED.put("Skewb", Puzzle.SKEWB);
        TIMED.put("Megaminx", Puzzle.MEGAMINX);
        TIMED.put("Square-1", Puzzle.SQUARE_1);
        TIMED.put("Rubik's Clock", Puzzle.CLOCK);
        TIMED.put("FTO", Puzzle.FTO); // Face Turning Octahedron (octaedro de faces giratórias)
    }

    /** Outros mecanismos frequentes (ainda sem cronómetro próprio). */
    private static final List<String> OTHERS = List.of(
            "1x3x3 (Floppy)", "2x2x3", "2x2x4", "2x3x3", "3x3x2", "3x3x4", "3x3x5", "8x8x8", "9x9x9",
            "Master Skewb", "Dino Cube", "Helicopter Cube", "Curvy Copter", "Gigaminx", "Kilominx",
            "Pyraminx Crystal", "Pyraminx (ordem superior)", "Gear Cube", "Void Cube", "Bermuda Cube",
            "Cross Cube", "Crazy 3x3x3", "Rubik's Snake", "Rubik's Magic", "Prisma (3 camadas)", "Desconhecido");

    /** Todos os mecanismos sugeridos: primeiro os que têm cronómetro. */
    public static List<String> mechanisms() {
        java.util.ArrayList<String> out = new java.util.ArrayList<>(TIMED.keySet());
        out.addAll(OTHERS);
        return out;
    }

    /** Categoria do cronómetro para um mecanismo, ou null se ainda não houver cronómetro para ele. */
    public static Puzzle timerFor(String mechanism) {
        if (mechanism == null) {
            return null;
        }
        for (Map.Entry<String, Puzzle> e : TIMED.entrySet()) {
            if (e.getKey().equalsIgnoreCase(mechanism.trim())) {
                return e.getValue();
            }
        }
        return null;
    }

    /** Mecanismo correspondente a uma categoria do cronómetro (para converter fichas antigas). */
    public static String mechanismOf(Puzzle p) {
        Puzzle cat = p.cubeCategory();
        for (Map.Entry<String, Puzzle> e : TIMED.entrySet()) {
            if (e.getValue() == cat) {
                return e.getKey();
            }
        }
        return cat.label();
    }

    /** Secção sugerida para uma categoria do cronómetro (pode ser mudada na ficha). */
    public static String sectionOf(Puzzle p) {
        return switch (p.cubeCategory()) {
            case CUBE_2 -> "NxNxN › 2x2x2";
            case CUBE_3 -> "NxNxN › 3x3x3";
            case CUBE_4 -> "NxNxN › 4x4x4";
            case CUBE_5 -> "NxNxN › 5x5x5";
            case CUBE_6, CUBE_7 -> "NxNxN › 6x6x6 e maiores";
            case PYRAMINX -> "Outras N faces › Quatro";
            case SKEWB -> "Seis faces › Cubo (mantém a forma)";
            case SQUARE_1 -> "Seis faces › Cubo (muda de forma)";
            case MEGAMINX -> "Doze faces › Dodecaedro";
            case FTO -> "Oito faces › Octaedro";
            default -> "Outros puzzles › Outros mecanismos";
        };
    }

    /** Grupo (primeiro nível) de uma secção. */
    public static String group(String section) {
        int i = section.indexOf(SEP);
        return i < 0 ? section : section.substring(0, i);
    }
}
