package pt.cubos.cronometro.storage;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import pt.cubos.cronometro.model.Catalog;
import pt.cubos.cronometro.model.Cube;
import pt.cubos.cronometro.model.Puzzle;

/**
 * Catálogo da coleção pessoal, num ficheiro de texto separado por tabulações:
 * id, nome, secção, mecanismo, inventor, ano.
 *
 * <p>Também lê o formato antigo (id, nome, categoria, inventor, ano): a categoria do cronómetro
 * passa a mecanismo, e a secção é sugerida a partir dela.
 */
public final class CollectionStore {

    private static final String HEADER = "id\tnome\tseccao\tmecanismo\tinventor\tano";

    private final Path file;
    private final List<Cube> cubes = new ArrayList<>();

    public CollectionStore(Path file) {
        this.file = file;
    }

    /** Lê o ficheiro (se existir). Devolve quantas linhas foram ignoradas por estarem inválidas. */
    public int load() throws IOException {
        cubes.clear();
        if (!Files.exists(file)) {
            return 0;
        }
        int skipped = 0;
        boolean old = false;
        for (String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
            if (line.startsWith("id\t")) {
                old = line.contains("\tcategoria\t");
                continue;
            }
            if (line.isBlank()) {
                continue;
            }
            String[] f = line.split("\t", -1);
            try {
                if (old) {
                    Puzzle p = Puzzle.valueOf(f[2]);
                    cubes.add(new Cube(f[0], f[1], Catalog.sectionOf(p), Catalog.mechanismOf(p), get(f, 3), get(f, 4)));
                } else {
                    cubes.add(new Cube(f[0], f[1], get(f, 2), get(f, 3), get(f, 4), get(f, 5)));
                }
            } catch (RuntimeException e) {
                skipped++;
            }
        }
        return skipped;
    }

    private static String get(String[] f, int i) {
        return f.length > i ? f[i] : "";
    }

    public void save() throws IOException {
        Files.createDirectories(file.toAbsolutePath().getParent());
        Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
        try (BufferedWriter w = Files.newBufferedWriter(tmp, StandardCharsets.UTF_8)) {
            w.write(HEADER);
            w.newLine();
            for (Cube c : cubes) {
                w.write(c.id() + '\t' + clean(c.name()) + '\t' + clean(c.section()) + '\t' + clean(c.mechanism()) + '\t'
                        + clean(c.inventor()) + '\t' + clean(c.year()));
                w.newLine();
            }
        }
        Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
    }

    private static String clean(String s) {
        return s.replace('\t', ' ').replace('\n', ' ').replace('\r', ' ');
    }

    /** Todos os cubos, por secção e nome. */
    public List<Cube> all() {
        return cubes.stream()
                .sorted(Comparator.comparing((Cube c) -> sectionOrder(c.section()))
                        .thenComparing(c -> c.section().toLowerCase())
                        .thenComparing(c -> c.name().toLowerCase()))
                .toList();
    }

    /** Ordem das secções conhecidas (as escritas à mão ficam no fim). */
    public static int sectionOrder(String section) {
        int i = Catalog.SECTIONS.indexOf(section);
        return i < 0 ? Catalog.SECTIONS.size() : i;
    }

    /** Cubos que se cronometram numa categoria do cronómetro (pelo mecanismo), por nome. */
    public List<Cube> forTimer(Puzzle category) {
        Puzzle cat = category.cubeCategory();
        return cubes.stream().filter(c -> c.timerPuzzle() == cat)
                .sorted(Comparator.comparing(c -> c.name().toLowerCase())).toList();
    }

    public Optional<Cube> find(String id) {
        return cubes.stream().filter(c -> c.id().equals(id)).findFirst();
    }

    /** Cria um cubo novo (com um identificador novo) e devolve-o. */
    public Cube add(String name, String section, String mechanism, String inventor, String year) {
        Cube c = new Cube(UUID.randomUUID().toString().substring(0, 8), name, section, mechanism, inventor, year);
        cubes.add(c);
        return c;
    }

    /** Substitui a ficha com o mesmo id. */
    public void update(Cube c) {
        for (int i = 0; i < cubes.size(); i++) {
            if (cubes.get(i).id().equals(c.id())) {
                cubes.set(i, c);
                return;
            }
        }
    }

    public void remove(Cube c) {
        cubes.removeIf(x -> x.id().equals(c.id()));
    }

    /** Valores já usados num campo (para sugerir ao escrever), juntando as sugestões dadas. */
    private List<String> used(java.util.function.Function<Cube, String> field, List<String> suggestions) {
        List<String> out = new ArrayList<>(suggestions);
        cubes.stream().map(field).filter(s -> !s.isEmpty() && !out.contains(s)).sorted(String.CASE_INSENSITIVE_ORDER)
                .forEach(out::add);
        return out;
    }

    public List<String> inventors() {
        return used(Cube::inventor, List.of()).stream().sorted(String.CASE_INSENSITIVE_ORDER).toList();
    }

    public List<String> sections() {
        return used(Cube::section, Catalog.SECTIONS);
    }

    public List<String> mechanisms() {
        return used(Cube::mechanism, Catalog.mechanisms());
    }
}
