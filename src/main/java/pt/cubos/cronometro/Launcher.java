package pt.cubos.cronometro;

/** Ponto de entrada que não estende Application, útil para correr a partir de um JAR. */
public final class Launcher {
    private Launcher() {
    }

    public static void main(String[] args) {
        CronometroApp.main(args);
    }
}
