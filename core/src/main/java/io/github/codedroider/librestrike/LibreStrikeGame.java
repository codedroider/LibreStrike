package io.github.codedroider.librestrike;

import com.badlogic.gdx.ApplicationListener;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.PerspectiveCamera;
import com.badlogic.gdx.graphics.g3d.Environment;
import com.badlogic.gdx.graphics.g3d.Model;
import com.badlogic.gdx.graphics.g3d.ModelBatch;
import com.badlogic.gdx.graphics.g3d.ModelInstance;
import com.badlogic.gdx.graphics.g3d.attributes.ColorAttribute;
import com.badlogic.gdx.graphics.g3d.environment.DirectionalLight;
import com.badlogic.gdx.graphics.g3d.utils.ModelBuilder;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.Array;

import net.mgsx.gltf.loaders.glb.GLBLoader;
import net.mgsx.gltf.scene3d.scene.Scene;
import net.mgsx.gltf.scene3d.scene.SceneAsset;
import net.mgsx.gltf.scene3d.scene.SceneManager;

public class LibreStrikeGame implements ApplicationListener {
    private enum State {
        MENU,
        PLAYING
    }

    private static final class MapEntry {
        final String file;
        final String name;
        final String mode;

        MapEntry(String file, String name, String mode) {
            this.file = file;
            this.name = name;
            this.mode = mode;
        }
    }

    private static final class Bot {
        final Vector3 position = new Vector3();
        float health = 100f;
        float respawnTime;
        float shootTime;
        float phase;
    }

    private State state = State.MENU;
    private final MapEntry[] maps = {
        new MapEntry("assault.glb", "Assault", "CLASSIC 5V5"),
        new MapEntry("dust2.glb", "Dust 2", "DEFUSE"),
        new MapEntry("mirage2x2.glb", "Mirage 2x2", "ALLIES 2V2"),
        new MapEntry("sakura.glb", "Sakura", "DEFUSE"),
        new MapEntry("sandyards.glb", "Sandyards", "TEAM DEATHMATCH"),
        new MapEntry("trainingoutside.glb", "Training Outside", "PRACTICE")
    };

    private PerspectiveCamera camera;
    private SpriteBatch batch;
    private ShapeRenderer shapes;
    private BitmapFont font;
    private ModelBatch modelBatch;
    private Environment environment;
    private ModelBuilder modelBuilder;
    private Model groundModel;
    private Model botModel;
    private ModelInstance ground;
    private final Array<Bot> bots = new Array<Bot>(false, 8);
    private final Array<ModelInstance> botInstances = new Array<ModelInstance>(false, 8);
    private SceneAsset sceneAsset;
    private Scene scene;
    private SceneManager sceneManager;

    private final Vector3 movement = new Vector3();
    private final Vector3 forward = new Vector3();
    private final Vector3 right = new Vector3();
    private final Vector3 rayStart = new Vector3();
    private final Vector3 rayEnd = new Vector3();
    private final Vector3 closest = new Vector3();
    private final Vector3 direction = new Vector3();
    private float yaw = 0f;
    private float pitch = 0f;
    private float verticalVelocity;
    private float groundHeight = 0f;
    private float fireCooldown;
    private float reloadCooldown;
    private boolean reloading;
    private int ammo = 30;
    private int reserve = 120;
    private int kills;
    private int deaths;
    private MapEntry selectedMap;
    private boolean wasFirePressed;
    private boolean mouseCaptured;

    @Override
    public void create() {
        camera = new PerspectiveCamera(67f, Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
        camera.near = 0.05f;
        camera.far = 500f;
        camera.position.set(0f, 1.7f, 8f);
        camera.lookAt(0f, 1.4f, 0f);
        camera.update();

        batch = new SpriteBatch();
        shapes = new ShapeRenderer();
        font = new BitmapFont();
        font.setColor(Color.WHITE);
        font.getData().setScale(1.25f);
        modelBatch = new ModelBatch();

        environment = new Environment();
        environment.set(new ColorAttribute(ColorAttribute.AmbientLight, 0.75f, 0.75f, 0.75f, 1f));
        environment.add(new DirectionalLight().set(1f, 1f, 1f, -0.5f, -1f, -0.4f));

        modelBuilder = new ModelBuilder();
        groundModel = modelBuilder.createBox(
            40f, 0.1f, 40f,
            new com.badlogic.gdx.graphics.g3d.Material(ColorAttribute.createDiffuse(new Color(0.22f, 0.30f, 0.24f, 1f))),
            com.badlogic.gdx.graphics.VertexAttributes.Usage.Position
                | com.badlogic.gdx.graphics.VertexAttributes.Usage.Normal
        );
        botModel = modelBuilder.createBox(
            0.9f, 1.8f, 0.9f,
            new com.badlogic.gdx.graphics.g3d.Material(ColorAttribute.createDiffuse(new Color(0.85f, 0.18f, 0.12f, 1f))),
            com.badlogic.gdx.graphics.VertexAttributes.Usage.Position
                | com.badlogic.gdx.graphics.VertexAttributes.Usage.Normal
        );
        ground = new ModelInstance(groundModel);
        ground.transform.setToTranslation(0f, -0.5f, 0f);

        Gdx.input.setCursorCatched(false);
    }

    @Override
    public void resize(int width, int height) {
        camera.viewportWidth = width;
        camera.viewportHeight = height;
        camera.update();
    }

    @Override
    public void render() {
        float dt = Math.min(Gdx.graphics.getDeltaTime(), 0.05f);
        if (state == State.MENU) {
            renderMenu();
            handleMenu(dt);
        } else {
            updateGame(dt);
            renderGame();
        }
    }

    private void handleMenu(float dt) {
        if (Gdx.input.isKeyJustPressed(Input.Keys.ENTER) && selectedMap == null) {
            selectedMap = maps[0];
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) {
            selectedMap = null;
        }

        if (Gdx.input.justTouched()) {
            int tx = Gdx.input.getX();
            int ty = Gdx.graphics.getHeight() - Gdx.input.getY();
            float w = Gdx.graphics.getWidth();
            float h = Gdx.graphics.getHeight();
            int columns = w < 900f ? 1 : 2;
            float cardW = w < 900f ? w - 80f : w * 0.38f;
            float cardH = h < 600f ? 56f : 72f;
            float startX = w < 900f ? 40f : w * 0.12f;
            float startY = h - 140f;

            for (int i = 0; i < maps.length; i++) {
                int col = i % columns;
                int row = i / columns;
                float x = startX + col * (cardW + 20f);
                float y = startY - row * (cardH + 12f);
                if (tx >= x && tx <= x + cardW && ty >= y - cardH && ty <= y) {
                    startMatch(maps[i]);
                    break;
                }
            }
        }
    }

    private void renderMenu() {
        Gdx.gl.glClearColor(0.035f, 0.055f, 0.08f, 1f);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT | GL20.GL_DEPTH_BUFFER_BIT);

        float w = Gdx.graphics.getWidth();
        float h = Gdx.graphics.getHeight();
        batch.begin();
        font.getData().setScale(2.5f);
        font.draw(batch, "LIBRESTRIKE", 40f, h - 35f);
        font.getData().setScale(1f);
        font.setColor(new Color(0.72f, 0.78f, 0.86f, 1f));
        font.draw(batch, "SELECT MAP AND MODE", 42f, h - 78f);
        font.setColor(Color.WHITE);
        batch.end();

        int columns = w < 900f ? 1 : 2;
        float cardW = w < 900f ? w - 80f : w * 0.38f;
        float cardH = h < 600f ? 56f : 72f;
        float startX = w < 900f ? 40f : w * 0.12f;
        float startY = h - 140f;
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        for (int i = 0; i < maps.length; i++) {
            int col = i % columns;
            int row = i / columns;
            float x = startX + col * (cardW + 20f);
            float y = startY - row * (cardH + 12f) - cardH;
            shapes.setColor(0.11f, 0.16f, 0.22f, 1f);
            shapes.rect(x, y, cardW, cardH);
            shapes.setColor(0.20f, 0.55f, 0.42f, 1f);
            shapes.rect(x, y, 5f, cardH);
        }
        shapes.end();

        batch.begin();
        font.getData().setScale(1.35f);
        for (int i = 0; i < maps.length; i++) {
            int col = i % columns;
            int row = i / columns;
            float x = startX + col * (cardW + 20f);
            float y = startY - row * (cardH + 12f);
            font.draw(batch, maps[i].name, x + 20f, y - 18f);
            font.getData().setScale(0.75f);
            font.setColor(new Color(0.62f, 0.72f, 0.78f, 1f));
            font.draw(batch, maps[i].mode, x + 20f, y - 42f);
            font.setColor(Color.WHITE);
            font.getData().setScale(1.35f);
        }
        font.getData().setScale(1f);
        batch.end();
    }

    private void startMatch(MapEntry map) {
        selectedMap = map;
        disposeMatch();
        camera.position.set(0f, 1.7f, 8f);
        camera.direction.set(0f, 0f, -1f);
        camera.up.set(Vector3.Y);
        camera.update();
        yaw = 0f;
        pitch = 0f;
        ammo = 30;
        reserve = 120;
        kills = 0;
        deaths = 0;
        createBots();
        try {
            sceneAsset = new GLBLoader().load(Gdx.files.internal("maps/" + map.file));
            scene = new Scene(sceneAsset.scene);
            sceneManager = new SceneManager();
            sceneManager.addScene(scene);
            sceneManager.setCamera(camera);
            sceneManager.environment.set(new ColorAttribute(ColorAttribute.AmbientLight, 0.9f, 0.9f, 0.9f, 1f));
        } catch (Exception exception) {
            Gdx.app.error("LibreStrike", "Could not load map: " + map.file, exception);
            sceneAsset = null;
            scene = null;
            sceneManager = null;
        }
        Gdx.input.setCursorCatched(true);
        state = State.PLAYING;
    }

    private void createBots() {
        bots.clear();
        botInstances.clear();
        for (int i = 0; i < 6; i++) {
            Bot bot = new Bot();
            bot.position.set(
                MathUtils.random(-12f, 12f),
                0.4f,
                MathUtils.random(-16f, -4f)
            );
            bot.phase = MathUtils.random(0f, MathUtils.PI2);
            bots.add(bot);
            botInstances.add(new ModelInstance(botModel));
        }
    }

    private void disposeMatch() {
        if (sceneManager != null) {
            sceneManager.dispose();
            sceneManager = null;
        }
        if (sceneAsset != null) {
            sceneAsset.dispose();
            sceneAsset = null;
        }
        scene = null;
    }

    private void updateGame(float dt) {
        if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) {
            Gdx.input.setCursorCatched(false);
            mouseCaptured = false;
            state = State.MENU;
            disposeMatch();
            return;
        }

        if (Gdx.app.getType() == com.badlogic.gdx.Application.ApplicationType.Desktop
            && Gdx.input.isButtonJustPressed(Input.Buttons.LEFT)) {
            Gdx.input.setCursorCatched(true);
            mouseCaptured = true;
        }

        updateDesktopLook();
        updateTouchLook();
        updateMovement(dt);
        updateBots(dt);
        updateShooting(dt);
        camera.update();
    }

    private void updateDesktopLook() {
        if (!Gdx.input.isCursorCatched()) {
            return;
        }
        yaw -= Gdx.input.getDeltaX() * 0.16f;
        pitch -= Gdx.input.getDeltaY() * 0.16f;
        pitch = MathUtils.clamp(pitch, -89f, 89f);
        camera.direction.set(0f, 0f, -1f).rotate(Vector3.Y, yaw).rotate(rightFromCamera(), pitch);
        camera.up.set(Vector3.Y);
    }

    private void updateTouchLook() {
        if (Gdx.app.getType() == com.badlogic.gdx.Application.ApplicationType.Desktop) {
            return;
        }
        int height = Gdx.graphics.getHeight();
        int width = Gdx.graphics.getWidth();
        for (int i = 0; i < 4; i++) {
            if (Gdx.input.isTouched(i)) {
                int x = Gdx.input.getX(i);
                int y = Gdx.input.getY(i);
                if (x > width * 0.5f) {
                    yaw -= Gdx.input.getDeltaX(i) * 0.22f;
                    pitch -= Gdx.input.getDeltaY(i) * 0.22f;
                    pitch = MathUtils.clamp(pitch, -89f, 89f);
                    camera.direction.set(0f, 0f, -1f)
                        .rotate(Vector3.Y, yaw)
                        .rotate(rightFromCamera(), pitch);
                    camera.up.set(Vector3.Y);
                }
            }
        }
    }

    private Vector3 rightFromCamera() {
        right.set(camera.direction).crs(Vector3.Y).nor();
        if (right.isZero()) {
            right.set(Vector3.X);
        }
        return right;
    }

    private void updateMovement(float dt) {
        forward.set(camera.direction);
        forward.y = 0f;
        forward.nor();
        right.set(forward).crs(Vector3.Y).nor();
        movement.setZero();

        if (Gdx.input.isKeyPressed(Input.Keys.W)) movement.add(forward);
        if (Gdx.input.isKeyPressed(Input.Keys.S)) movement.sub(forward);
        if (Gdx.input.isKeyPressed(Input.Keys.D)) movement.add(right);
        if (Gdx.input.isKeyPressed(Input.Keys.A) || Gdx.input.isKeyPressed(Input.Keys.Q)) movement.sub(right);

        if (Gdx.app.getType() != com.badlogic.gdx.Application.ApplicationType.Desktop) {
            int width = Gdx.graphics.getWidth();
            int height = Gdx.graphics.getHeight();
            float joystickX = width * 0.16f;
            float joystickY = height * 0.22f;
            for (int i = 0; i < 4; i++) {
                if (Gdx.input.isTouched(i)) {
                    float tx = Gdx.input.getX(i);
                    float ty = height - Gdx.input.getY(i);
                    if (tx < width * 0.5f) {
                        float dx = (tx - joystickX) / (width * 0.12f);
                        float dy = (ty - joystickY) / (height * 0.16f);
                        dx = MathUtils.clamp(dx, -1f, 1f);
                        dy = MathUtils.clamp(dy, -1f, 1f);
                        movement.add(forward.scl(dy)).add(right.scl(dx));
                    }
                    if (tx > width * 0.68f && ty > height * 0.08f && ty < height * 0.18f) {
                        if (ammo < 30 && reserve > 0 && reloadCooldown <= 0f) {
                            reloadCooldown = 1.25f;
                            fireCooldown = 1.25f;
                            reloading = true;
                        }
                    }
                    if (tx > width * 0.68f && ty > height * 0.62f) {
                        if (camera.position.y <= 1.701f) {
                            verticalVelocity = 5.2f;
                        }
                    }
                }
            }
        }
        movement.nor();

        if (Gdx.input.isKeyJustPressed(Input.Keys.SPACE) && camera.position.y <= 1.701f) {
            verticalVelocity = 5.2f;
        }

        camera.position.add(movement.scl(6f * dt));
        verticalVelocity -= 13f * dt;
        camera.position.y += verticalVelocity * dt;
        if (camera.position.y < 1.7f) {
            camera.position.y = 1.7f;
            verticalVelocity = 0f;
        }
        camera.position.x = MathUtils.clamp(camera.position.x, -19f, 19f);
        camera.position.z = MathUtils.clamp(camera.position.z, -19f, 19f);
        camera.update();
    }

    private void updateShooting(float dt) {
        fireCooldown -= dt;
        reloadCooldown -= dt;
        boolean touchFire = false;
        if (Gdx.app.getType() != com.badlogic.gdx.Application.ApplicationType.Desktop) {
            int height = Gdx.graphics.getHeight();
            int width = Gdx.graphics.getWidth();
            for (int i = 0; i < 4; i++) {
                if (Gdx.input.isTouched(i)) {
                    int x = Gdx.input.getX(i);
                    int y = height - Gdx.input.getY(i);
                    if (x > width * 0.72f && y > height * 0.18f && y < height * 0.48f) {
                        touchFire = true;
                    }
                }
            }
        }
        boolean firePressed = touchFire
            || (Gdx.input.isCursorCatched() && Gdx.input.isButtonPressed(Input.Buttons.LEFT));

        if (Gdx.input.isKeyJustPressed(Input.Keys.R) && ammo < 30 && reserve > 0) {
            reloadCooldown = 1.25f;
            fireCooldown = 1.25f;
            reloading = true;
        }
        if (reloading && reloadCooldown <= 0f) {
            int needed = 30 - ammo;
            int moved = Math.min(needed, reserve);
            ammo += moved;
            reserve -= moved;
            reloading = false;
        }

        if (firePressed && !wasFirePressed && fireCooldown <= 0f && reloadCooldown <= 0f) {
            shoot();
        }
        wasFirePressed = firePressed;
    }

    private void shoot() {
        if (ammo <= 0) {
            fireCooldown = 0.25f;
            return;
        }
        ammo--;
        fireCooldown = 0.12f;
        rayStart.set(camera.position);
        rayEnd.set(camera.direction).nor().scl(80f).add(rayStart);
        direction.set(rayEnd).sub(rayStart);
        float segmentLengthSquared = direction.len2();
        float best = 80f;
        Bot victim = null;
        for (int i = 0; i < bots.size; i++) {
            Bot bot = bots.items[i];
            if (bot.health <= 0f) continue;
            closest.set(bot.position).sub(rayStart);
            float projection = MathUtils.clamp(closest.dot(direction) / segmentLengthSquared, 0f, 1f);
            closest.set(rayStart).mulAdd(direction, projection);
            float distance = closest.dst(bot.position);
            if (distance < 0.65f) {
                float along = rayStart.dst2(bot.position);
                if (along < best * best) {
                    best = (float) Math.sqrt(along);
                    victim = bot;
                }
            }
        }
        if (victim != null) {
            victim.health -= 34f;
            if (victim.health <= 0f) {
                kills++;
                victim.respawnTime = 2.5f;
            }
        }
    }

    private void updateBots(float dt) {
        for (int i = 0; i < bots.size; i++) {
            Bot bot = bots.items[i];
            if (bot.health <= 0f) {
                bot.respawnTime -= dt;
                if (bot.respawnTime <= 0f) {
                    bot.health = 100f;
                    bot.position.set(
                        MathUtils.random(-12f, 12f),
                        0.4f,
                        MathUtils.random(-16f, -4f)
                    );
                }
                continue;
            }
            bot.phase += dt;
            direction.set(camera.position).sub(bot.position);
            direction.y = 0f;
            float distance = direction.len();
            direction.nor();
            if (distance > 3f) {
                bot.position.add(direction.scl(1.15f * dt));
            }
            bot.position.x += Math.cos(bot.phase * 1.7f) * 0.18f * dt;
            bot.position.z += Math.sin(bot.phase * 1.3f) * 0.18f * dt;
            bot.position.x = MathUtils.clamp(bot.position.x, -18f, 18f);
            bot.position.z = MathUtils.clamp(bot.position.z, -18f, 18f);
            bot.shootTime -= dt;
            if (distance < 14f && bot.shootTime <= 0f) {
                bot.shootTime = MathUtils.random(1.1f, 2.4f);
                if (MathUtils.randomBoolean(Math.max(0.18f, 0.48f - distance * 0.018f))) {
                    deaths++;
                    ammo = 30;
                    reserve = Math.min(reserve + 30, 120);
                    camera.position.set(0f, 1.7f, 8f);
                }
            }
            botInstances.items[i].transform.setToTranslation(bot.position);
        }
    }

    private void renderGame() {
        Gdx.gl.glClearColor(0.12f, 0.18f, 0.22f, 1f);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT | GL20.GL_DEPTH_BUFFER_BIT);
        if (sceneManager != null) {
            sceneManager.update(Gdx.graphics.getDeltaTime());
            sceneManager.render();
        } else {
            modelBatch.begin(camera);
            modelBatch.render(ground, environment);
            modelBatch.end();
        }

        modelBatch.begin(camera);
        for (int i = 0; i < botInstances.size; i++) {
            if (bots.items[i].health > 0f) {
                modelBatch.render(botInstances.items[i], environment);
            }
        }
        modelBatch.end();

        renderHud();
    }

    private void renderHud() {
        float w = Gdx.graphics.getWidth();
        float h = Gdx.graphics.getHeight();
        batch.begin();
        font.getData().setScale(1f);
        font.setColor(Color.WHITE);
        font.draw(batch, selectedMap.name + "  /  " + selectedMap.mode, 24f, h - 24f);
        font.draw(batch, "KILLS " + kills + "   DEATHS " + deaths, 24f, h - 48f);
        font.draw(batch, ammo + " / " + reserve, w - 150f, 58f);
        font.draw(batch, "R", w - 150f, 34f);
        batch.end();

        shapes.begin(ShapeRenderer.ShapeType.Filled);
        shapes.setColor(Color.WHITE);
        shapes.rect(w * 0.5f - 7f, h * 0.5f - 1f, 14f, 2f);
        shapes.rect(w * 0.5f - 1f, h * 0.5f - 7f, 2f, 14f);
        if (Gdx.app.getType() != com.badlogic.gdx.Application.ApplicationType.Desktop) {
            shapes.setColor(0.15f, 0.85f, 0.65f, 0.45f);
            shapes.circle(w * 0.16f, h * 0.22f, w * 0.055f);
            shapes.setColor(0.95f, 0.45f, 0.28f, 0.55f);
            shapes.circle(w * 0.82f, h * 0.28f, w * 0.055f);
            shapes.setColor(0.95f, 0.95f, 0.95f, 0.45f);
            shapes.rect(w * 0.68f, h * 0.08f, w * 0.10f, h * 0.055f);
        }
        shapes.end();
    }

    @Override
    public void pause() {
    }

    @Override
    public void resume() {
    }

    @Override
    public void dispose() {
        disposeMatch();
        if (groundModel != null) groundModel.dispose();
        if (botModel != null) botModel.dispose();
        if (modelBatch != null) modelBatch.dispose();
        if (batch != null) batch.dispose();
        if (shapes != null) shapes.dispose();
        if (font != null) font.dispose();
    }
}
