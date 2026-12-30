package io.github.syncro.cubecatcher;

import org.unigine.*;
import org.unigine.math.*;

import java.io.File;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

/**
 * A small game: catch the falling gold cubes with the platform, avoid the red ones. A missed gold cube or a caught red one
 * costs a life. Left/Right or A/D move, R or Space restarts, Esc quits.
 *
 * <p>With {@code -Dautoplay=true} the platform plays by itself; {@code -Dseconds=N} quits after N seconds.
 */
public final class CubeCatcher {
    public static void main(String[] args) {
        Path data = Path.of(System.getProperty("unigine.data"));
        String world = System.getProperty("world", firstWorld(data));
        Path tmp = Path.of(System.getProperty("java.io.tmpdir"), "cube-catcher");
        tmp.toFile().mkdirs();
        Engine.Options options = Engine.options()
                .dataPath(data)
                .windowTitle("Cube Catcher - unigine-java")
                .log(tmp.resolve("log.txt"))
                .arg("-main_window_size", 1280, 720)
                .arg("-microprofile_enabled", 0)
                .console("config_autosave 0");
        for (String a : args) options.arg(a);

        try (Engine engine = Engine.init(options)) {
            engine.main(new SystemLogic() {
                @Override public void init() { World.loadWorld(world); }
            }, new CatcherWorld());
        }
    }

    /** The template world of a new project is named after the project. */
    private static String firstWorld(Path data) {
        String[] worlds = data.toFile().list((dir, name) -> name.endsWith(".world") && new File(dir, name).isFile());
        if (worlds == null || worlds.length == 0) throw new IllegalStateException("No .world file in " + data);
        Arrays.sort(worlds);
        return worlds[0].substring(0, worlds[0].length() - ".world".length());
    }

    /** One falling cube. */
    private record Cube(SceneObject node, BodyRigid body, boolean gold) {}

    private static final class CatcherWorld extends WorldLogic {
        private static final double HALF_FIELD = 6, FLOOR = 1, CATCH = 0.95;
        private static final Vec4f GOLD = new Vec4f(1, 0.65f, 0.05f, 1), RED = new Vec4f(0.85f, 0.03f, 0.03f, 1);

        private final boolean autoplay = Boolean.getBoolean("autoplay");
        private final int seconds = Integer.getInteger("seconds", 0);
        private final Random random = new Random();
        private final List<Cube> cubes = new ArrayList<>();
        private SceneObject platform;
        private WidgetLabel hud, banner;
        private double x, spawnIn, clock;
        private int score, lives, best, frames;

        @Override public void init() {
            // By default the engine pauses while its window is not focused.
            if (autoplay) Engine.get().setBackgroundUpdate(EngineApi.BACKGROUND_UPDATE.BACKGROUND_UPDATE_RENDER_NON_MINIMIZED);

            platform = box(new Vec3f(2.4f, 1.2f, 0.3f), new Vec4f(0.05f, 0.3f, 0.9f, 1));

            // Keep the ground and the light of the default world, hide the rest.
            for (String name : List.of("template_buildings", "glass", "dynamic_content")) {
                Node node = World.getNodeByName(name);
                if (node != null) node.setEnabled(false);
            }

            PlayerDummy camera = PlayerDummy.create();
            camera.setWorldPosition(new Vec3d(0, -15, 6));
            camera.worldLookAt(new Vec3d(0, 0, 5));
            Game.setPlayer(camera);

            EngineWindowViewport window = WindowManager.getMainWindow();
            hud = label(window, 32, Gui.ALIGN_LEFT | Gui.ALIGN_TOP | Gui.ALIGN_OVERLAP);
            hud.setPosition(24, 16);
            banner = label(window, 48, Gui.ALIGN_CENTER | Gui.ALIGN_OVERLAP);
            banner.setTextAlign(Gui.ALIGN_CENTER);
            restart();
        }

        private static WidgetLabel label(EngineWindowViewport window, int size, int align) {
            WidgetLabel l = WidgetLabel.create(window.getSelfGui());
            l.setFontSize(size);
            l.setFontOutline(1);
            window.addChild(l, align);
            return l;
        }

        private static SceneObject box(Vec3f size, Vec4f color) {
            SceneObject box = Primitives.createBox(size);
            Material material = Materials.findManualMaterial("Unigine::mesh_base").inherit();
            material.setParameterFloat4("albedo_color", color);
            box.setMaterial(material, "*");
            return box;
        }

        /** The window centres a widget when it is added, so it is added again for each text. */
        private void showBanner(String text) {
            EngineWindowViewport window = WindowManager.getMainWindow();
            window.removeChild(banner);
            banner.setText(text);
            window.addChild(banner, Gui.ALIGN_CENTER | Gui.ALIGN_OVERLAP);
        }

        private void restart() {
            cubes.forEach(c -> c.node.deleteLater());
            cubes.clear();
            score = 0;
            lives = 3;
            x = 0;
            spawnIn = 0.5;
            showBanner("");
        }

        private void spawn() {
            boolean gold = random.nextInt(4) != 0;
            SceneObject node = box(new Vec3f(0.7f, 0.7f, 0.7f), gold ? GOLD : RED);
            node.setWorldPosition(new Vec3d((random.nextDouble() * 2 - 1) * (HALF_FIELD - 0.5), 0, 11));
            BodyRigid body = BodyRigid.create(node);
            ShapeBox shape = ShapeBox.create(body, new Vec3f(0.7f, 0.7f, 0.7f));
            shape.setCollisionMask(0);                 // cubes only fall and spin, catching is done below
            body.setLinearVelocity(new Vec3f(0, 0, -Math.min(6, score * 0.2f)));
            body.setAngularVelocity(new Vec3f(random.nextFloat() * 4 - 2, random.nextFloat() * 4 - 2, random.nextFloat() * 4 - 2));
            cubes.add(new Cube(node, body, gold));
        }

        @Override public void update() {
            float dt = Game.getIFps();
            clock += dt;
            frames++;
            if (Input.isKeyDown(Input.KEY.KEY_ESC) || seconds > 0 && clock > seconds) {
                System.out.println("Cube Catcher: score " + score + ", best " + Math.max(best, score) + ", lives " + lives
                        + ", " + Math.round(frames / clock) + " fps");
                Engine.get().quit();
                return;
            }
            if (lives == 0) {
                if (Input.isKeyDown(Input.KEY.KEY_R) || Input.isKeyDown(Input.KEY.KEY_SPACE)) restart();
                return;
            }

            x = Math.clamp(x + direction() * 11 * dt, -HALF_FIELD, HALF_FIELD);
            platform.setWorldPosition(new Vec3d(x, 0, FLOOR));

            if ((spawnIn -= dt) <= 0) {
                spawn();
                spawnIn = Math.max(0.45, 1.3 - score * 0.03);
            }
            for (Iterator<Cube> i = cubes.iterator(); i.hasNext(); ) {
                Cube c = i.next();
                Vec3d p = c.node.getWorldPosition();
                boolean caught = p.z() < FLOOR + 0.5 && p.z() > FLOOR - 0.6 && Math.abs(p.x() - x) < 1.2 + 0.35 * CATCH;
                if (!caught && p.z() > FLOOR - 0.6) continue;
                if (caught && c.gold) score++;
                else if (caught || c.gold) lives--;
                c.node.deleteLater();
                i.remove();
                if (lives == 0) {
                    best = Math.max(best, score);
                    showBanner("Game over: " + score + "\nPress R to play again");
                    break;
                }
            }
            hud.setText("Score " + score + "    Lives " + lives + "    Best " + best);
        }

        /** -1, 0 or 1. */
        private double direction() {
            if (autoplay) return autopilot();
            boolean left = Input.isKeyPressed(Input.KEY.KEY_LEFT) || Input.isKeyPressed(Input.KEY.KEY_A);
            boolean right = Input.isKeyPressed(Input.KEY.KEY_RIGHT) || Input.isKeyPressed(Input.KEY.KEY_D);
            return (right ? 1 : 0) - (left ? 1 : 0);
        }

        private double autopilot() {
            Cube lowest = null;
            for (Cube c : cubes)
                if (c.gold && (lowest == null || c.node.getWorldPosition().z() < lowest.node.getWorldPosition().z())) lowest = c;
            double d = lowest == null ? 0 : lowest.node.getWorldPosition().x() - x;
            return Math.abs(d) < 0.2 ? 0 : Math.signum(d);
        }
    }
}
