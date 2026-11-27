package pt.cubos.cronometro.ui;

import java.util.List;

import javafx.animation.Interpolator;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.Timeline;
import javafx.scene.Group;
import javafx.scene.paint.Color;
import javafx.scene.paint.PhongMaterial;
import javafx.scene.shape.Cylinder;
import javafx.scene.shape.Sphere;
import javafx.scene.transform.Rotate;
import javafx.scene.transform.Translate;
import javafx.util.Duration;
import pt.cubos.cronometro.puzzle.Clock;

/**
 * Rubik's Clock em 3D: corpo em disco, 9 mostradores de cada lado, pinos e as 4 rodas nos cantos.
 * As cores são as do desenho 2D (frente azul escura com mostradores claros, verso ao contrário).
 *
 * <p>Coordenadas (y para cima, frente em +z): o mostrador i (linha i/3, coluna i%3, visto do seu
 * lado) fica em x = ±(coluna − 1)·passo, y = (1 − linha)·passo; no verso o x troca de sinal, porque
 * é visto de trás. Rodar uma roda no sentido horário visto de frente roda os ponteiros da frente
 * desse grupo e os das esquinas de trás (a mesma engrenagem) pelo mesmo ângulo no espaço:
 * −30°·horas em torno de +z.
 */
public final class ClockView3D extends View3D {

    private static final double STEP = 0.78;   // distância entre mostradores
    private static final double BODY_R = 1.42;
    private static final double HALF = 0.17;   // meia espessura do corpo
    private static final double DIAL_R = 0.27;
    private static final double SCALE = 0.95;
    private static final int[] CORNERS = {0, 2, 6, 8};

    private static PhongMaterial mat(String web) {
        PhongMaterial m = new PhongMaterial(Color.web(web));
        m.setSpecularColor(Color.gray(0.15));
        return m;
    }

    private final PhongMaterial frontBody = mat("#1d4fa3");
    private final PhongMaterial backBody = mat("#9cc3ff");
    private final PhongMaterial rim = mat("#163a7a");
    private final PhongMaterial frontDial = mat("#e8eefc");
    private final PhongMaterial backDial = mat("#16336b");
    private final PhongMaterial red = mat("#ff4d4d");
    private final PhongMaterial pin = mat("#d6d9df");
    private final PhongMaterial wheel = mat("#c3c9d4");

    private Clock state;
    private final Group[] frontHands = new Group[9];
    private final Group[] backHands = new Group[9];
    private final Group[] pins = new Group[4]; // UL, UR, DL, DR (vistos de frente)
    private Group body;
    private Timeline animation;

    public ClockView3D(double width, double height) {
        super(width, height);
        setDefaultView(25, 14);
    }

    public void show(Clock c) {
        stopAnimation();
        state = c.copy();
        build(null);
    }

    public void clear() {
        stopAnimation();
        model.getChildren().clear();
        state = null;
    }

    @Override
    public boolean isAnimating() {
        return animation != null;
    }

    @Override
    public void stopAnimation() {
        if (animation != null) {
            animation.stop();
            animation = null;
            build(null);
        }
    }

    /** Anima o scramble a partir do relógio resolvido (todos os mostradores às 12). */
    public void animate(String scramble, Runnable onDone) {
        animateFrom(new Clock(), scramble, onDone);
    }

    /** Anima os movimentos a partir do estado indicado. */
    public void animateFrom(Clock from, String scramble, Runnable onDone) {
        show(from);
        step(Clock.tokens(scramble), 0, onDone);
    }

    private void step(List<String> tokens, int i, Runnable onDone) {
        if (i >= tokens.size()) {
            animation = null;
            build(null);
            if (onDone != null) {
                onDone.run();
            }
            return;
        }
        String token = tokens.get(i);
        Clock.Move mv = Clock.parse(token);
        Timeline t = new Timeline();
        if (mv == null) { // y2: vira o relógio
            build(null);
            Rotate r = new Rotate(0, Rotate.Y_AXIS);
            body.getTransforms().add(r);
            t.getKeyFrames().add(new KeyFrame(ms(450),
                    new KeyValue(r.angleProperty(), 180, Interpolator.EASE_BOTH)));
        } else {
            build(mv.pins()); // com os pinos do movimento levantados
            double degrees = -30.0 * mv.amount();
            boolean[] turning = new boolean[9];
            for (int d : Clock.turningDials(mv.pins())) {
                turning[d] = true;
            }
            for (int d = 0; d < 9; d++) {
                if (turning[d]) {
                    addTurn(t, frontHands[d], degrees, mv.amount());
                }
            }
            for (int c : CORNERS) {
                if (turning[c]) {
                    int mirror = c + 2 - 2 * (c % 3); // a mesma esquina, vista de trás
                    addTurn(t, backHands[mirror], degrees, mv.amount());
                }
            }
        }
        animation = t;
        t.setOnFinished(e -> {
            state.apply(token);
            build(null);
            step(tokens, i + 1, onDone);
        });
        if (t.getKeyFrames().isEmpty()) {
            t.getKeyFrames().add(new KeyFrame(Duration.millis(1)));
        }
        t.play();
    }

    private static void addTurn(Timeline t, Group hand, double degrees, int amount) {
        Rotate r = new Rotate(0, Rotate.Z_AXIS);
        hand.getTransforms().add(r);
        t.getKeyFrames().add(new KeyFrame(ms(160 + 45 * Math.abs(amount)),
                new KeyValue(r.angleProperty(), degrees, Interpolator.EASE_BOTH)));
    }

    // ------------------------------------------------------------ geometria

    /** Centro do mostrador i visto do lado indicado (coordenadas do puzzle, antes da escala). */
    static double[] dialCenter(int i, boolean front) {
        double x = (i % 3 - 1) * STEP;
        double y = (1 - i / 3) * STEP;
        return new double[] {front ? x : -x, y, front ? HALF : -HALF};
    }

    /** Direção do ponteiro para o valor v (horas), vista no espaço: {dx, dy}. */
    static double[] handDirection(int v, boolean front) {
        double a = Math.toRadians(30 * v);
        return new double[] {front ? Math.sin(a) : -Math.sin(a), Math.cos(a)};
    }

    private void build(String raisedPins) {
        model.getChildren().clear();
        if (state == null) {
            return;
        }
        body = new Group();
        Group scaled = new Group(body);
        scaled.getTransforms().add(new javafx.scene.transform.Scale(SCALE, SCALE, SCALE));
        model.getChildren().add(scaled);

        // Corpo: disco com a borda escura e as duas faces coloridas.
        body.getChildren().add(alongZ(new Cylinder(BODY_R, 2 * HALF), rim, 0, 0, 0));
        body.getChildren().add(alongZ(new Cylinder(BODY_R * 0.97, 0.01), frontBody, 0, 0, HALF + 0.003));
        body.getChildren().add(alongZ(new Cylinder(BODY_R * 0.97, 0.01), backBody, 0, 0, -HALF - 0.003));

        // Rodas nos cantos (sobressaem do disco).
        for (int c : CORNERS) {
            double[] p = dialCenter(c, true);
            double k = 1.22;
            body.getChildren().add(alongZ(new Cylinder(0.30, 2 * HALF * 0.6), wheel, p[0] * k, p[1] * k, 0)); // só a borda fica de fora
        }

        for (int side = 0; side < 2; side++) {
            boolean front = side == 0;
            double sz = front ? 1 : -1;
            for (int i = 0; i < 9; i++) {
                double[] c = dialCenter(i, front);
                int v = front ? state.front(i) : state.back(i);
                body.getChildren().add(alongZ(new Cylinder(DIAL_R, 0.04), front ? frontDial : backDial,
                        c[0], c[1], c[2] + sz * 0.02));
                // Marca das 12 horas (vermelha quando o ponteiro lá está, como no desenho 2D).
                Sphere mark = new Sphere(0.035);
                mark.setMaterial(v == 0 ? red : (front ? frontDial : backDial));
                mark.getTransforms().add(new Translate(c[0], c[1] + DIAL_R + 0.07, c[2] + sz * 0.01));
                body.getChildren().add(mark);

                Group hand = hand(front, v);
                hand.getTransforms().add(0, new Translate(c[0], c[1], c[2] + sz * 0.055));
                (front ? frontHands : backHands)[i] = hand;
                body.getChildren().add(hand);
            }
        }

        // Pinos (só na frente, entre os mostradores); levantados durante o movimento que os usa.
        String[] names = {"UL", "UR", "DL", "DR"};
        for (int k = 0; k < 4; k++) {
            double x = (k % 2 == 0 ? -0.5 : 0.5) * STEP;
            double y = (k < 2 ? 0.5 : -0.5) * STEP;
            boolean up = raisedPins != null && pinRaised(raisedPins, names[k]);
            double h = up ? 0.22 : 0.05;
            Group g = new Group(alongZ(new Cylinder(0.075, h), pin, x, y, HALF + h / 2));
            pins[k] = g;
            body.getChildren().add(g);
        }
    }

    private static boolean pinRaised(String move, String pinName) {
        return switch (move) {
            case "ALL" -> true;
            case "U" -> pinName.startsWith("U");
            case "D" -> pinName.startsWith("D");
            case "L" -> pinName.endsWith("L");
            case "R" -> pinName.endsWith("R");
            default -> move.equals(pinName);
        };
    }

    /**
     * Ponteiro centrado na origem (o mostrador), a apontar para o valor v. Fica num grupo próprio
     * para poder rodar em torno do centro do mostrador.
     */
    private Group hand(boolean front, int v) {
        double len = DIAL_R * 0.86;
        double w = 0.055;
        // Ponteiro afilado (largo junto ao eixo, em ponta no fim), virado para fora desse lado.
        List<pt.cubos.cronometro.puzzle.Vec3> tri = new java.util.ArrayList<>(List.of(
                new pt.cubos.cronometro.puzzle.Vec3(-w, -0.05, 0),
                new pt.cubos.cronometro.puzzle.Vec3(w, -0.05, 0),
                new pt.cubos.cronometro.puzzle.Vec3(0, len, 0)));
        if (!front) {
            java.util.Collections.reverse(tri); // anti-horário visto de trás
        }
        javafx.scene.shape.MeshView needle = mesh(tri, 1);
        needle.setMaterial(front ? backDial : frontDial);
        Cylinder hub = alongZ(new Cylinder(0.03, 0.02), front ? backDial : frontDial, 0, 0, 0);
        Group inner = new Group(needle, hub);
        // +y roda para +x (horário visto de frente) com ângulo negativo em torno de +z.
        double deg = front ? -30.0 * v : 30.0 * v;
        inner.getTransforms().add(0, new Rotate(deg, Rotate.Z_AXIS));
        return new Group(inner);
    }

    /** Cilindro com o eixo ao longo de z, centrado em (x, y, z). */
    private static Cylinder alongZ(Cylinder c, PhongMaterial m, double x, double y, double z) {
        c.setMaterial(m);
        c.getTransforms().addAll(new Translate(x, y, z), new Rotate(90, Rotate.X_AXIS));
        return c;
    }
}
