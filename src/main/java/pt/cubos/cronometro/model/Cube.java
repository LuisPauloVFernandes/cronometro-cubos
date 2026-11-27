package pt.cubos.cronometro.model;

/**
 * Um cubo da coleção pessoal (campos inspirados no museu do TwistyPuzzles).
 *
 * @param id        identificador interno (não muda quando se edita a ficha)
 * @param name      nome do cubo (ex.: "GAN 356 M")
 * @param section   secção, em dois níveis (ex.: "NxNxN › 3x3x3", "Seis faces › Cuboide")
 * @param mechanism mecanismo (ex.: "3x3x3", "Megaminx", "2x2x4"); dá o cronómetro quando existe
 * @param inventor  inventor (texto livre, pode ficar vazio)
 * @param year      ano (texto livre, normalmente 4 algarismos; pode ficar vazio)
 */
public record Cube(String id, String name, String section, String mechanism, String inventor, String year) {

    public Cube {
        name = clean(name);
        section = clean(section);
        mechanism = clean(mechanism);
        inventor = clean(inventor);
        year = clean(year);
    }

    private static String clean(String s) {
        return s == null ? "" : s.trim();
    }

    /** Categoria do cronómetro deste cubo (pelo mecanismo), ou null se ainda não houver. */
    public Puzzle timerPuzzle() {
        return Catalog.timerFor(mechanism);
    }

    /** Ano como número (para ordenar); 0 se não for um número. */
    public int yearNumber() {
        try {
            return Integer.parseInt(year.replaceAll("\\D", ""));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    @Override
    public String toString() {
        return name;
    }
}
