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
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.Array;

import net.mgsx.gltf.loaders.glb.GLBLoader;
import net.mgsx.gltf.scene3d.scene.Scene;
import net.mgsx.gltf.scene3d.scene.SceneAsset;
import net.mgsx.gltf.scene3d.scene.SceneManager;

public class LibreStrikeGame implements ApplicationListener {
    private static final float FONT_SCALE = 0.5f;

    private enum State {
        MENU,
        SETTINGS,
        ARSENAL,
        PLAYING
    }

    private enum Side {
        TERRORISTS("TERRORISTS"),
        COUNTER_TERRORISTS("COUNTER-TERRORISTS");

        final String label;

        Side(String label) {
            this.label = label;
        }

        Side other() {
            return this == TERRORISTS ? COUNTER_TERRORISTS : TERRORISTS;
        }
    }

    private enum Weapon {
        KNIFE("KNIFE", "knife.glb", 1, 0, 50, 0.6f, 0f, null),
        G22("G22", "g22.glb", 20, 120, 22, 0.19f, 1.3f, null),
        DEAGLE("DEAGLE", "deagle.glb", 7, 35, 55, 0.38f, 1.7f, null),
        UZI("UZI", "uzi.glb", 32, 128, 24, 0.075f, 1.5f, Side.TERRORISTS),
        P90("P90", "p90.glb", 50, 100, 24, 0.085f, 1.8f, null),
        FAMAS("FAMAS", "famas.glb", 25, 90, 29, 0.12f, 1.7f, Side.COUNTER_TERRORISTS),
        M4("M4", "m4.glb", 30, 90, 31, 0.105f, 1.8f, Side.COUNTER_TERRORISTS),
        AKR("AKR", "akr.glb", 30, 90, 34, 0.11f, 1.7f, Side.TERRORISTS),
        AWP("AWP", "awp.glb", 5, 30, 100, 1.15f, 2.8f, null),
        SM1014("SM1014", "sm1014.glb", 7, 32, 18, 0.7f, 2.2f, null),
        SPAS("SPAS-12", "spas.glb", 8, 32, 20, 0.65f, 2.0f, Side.COUNTER_TERRORISTS),
        MALLARD("MALLARD", "mallard.glb", 2, 24, 45, 0.55f, 2.2f, Side.TERRORISTS);

        final String label;
        final String modelFile;
        final int magazineSize;
        final int startingReserve;
        final int damage;
        final float fireInterval;
        final float reloadTime;
        final Side restrictedSide;

        Weapon(String label, String modelFile, int magazineSize, int startingReserve, int damage,
               float fireInterval, float reloadTime, Side restrictedSide) {
            this.label = label;
            this.modelFile = modelFile;
            this.magazineSize = magazineSize;
            this.startingReserve = startingReserve;
            this.damage = damage;
            this.fireInterval = fireInterval;
            this.reloadTime = reloadTime;
            this.restrictedSide = restrictedSide;
        }

        boolean availableTo(Side side) {
            return restrictedSide == null || restrictedSide == side;
        }
    }

    private enum Grenade {
        HE("HE", "he.glb", 100, 5f, 1),
        FLASH("FLASH", "flash.glb", 0, 7f, 2),
        SMOKE("SMOKE", "smoke.glb", 0, 6f, 1),
        MOLOTOV("MOLOTOV", "molotov.glb", 55, 4f, 1),
        INCENDIARY("INCENDIARY", "incendiary.glb", 55, 4f, 1);

        final String label;
        final String modelFile;
        final int damage;
        final float radius;
        final int startingCount;

        Grenade(String label, String modelFile, int damage, float radius, int startingCount) {
            this.label = label;
            this.modelFile = modelFile;
            this.damage = damage;
            this.radius = radius;
            this.startingCount = startingCount;
        }

        boolean availableTo(Side side) {
            if (this == MOLOTOV) return side == Side.TERRORISTS;
            if (this == INCENDIARY) return side == Side.COUNTER_TERRORISTS;
            return true;
        }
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
    private com.badlogic.gdx.Preferences preferences;

    private final Vector3 movement = new Vector3();
    private final Vector3 forward = new Vector3();
    private final Vector3 right = new Vector3();
    private final Vector3 rayStart = new Vector3();
    private final Vector3 rayEnd = new Vector3();
    private final Vector3 closest = new Vector3();
    private final Vector3 direction = new Vector3();
    private final Vector3 grenadePosition = new Vector3();
    private float yaw = 0f;
    private float pitch = 0f;
    private float verticalVelocity;
    private float fireCooldown;
    private float reloadCooldown;
    private float grenadeCooldown;
    private float grenadeEffectTime;
    private float smokeTime;
    private float flashTime;
    private float molotovTime;
    private float touchSensitivity = 0.22f;
    private float mouseSensitivity = 0.16f;
    private boolean reloading;
    private boolean grenadePending;
    private boolean highQuality = true;
    private boolean startupError;
    private String startupErrorMessage;
    private Weapon currentWeapon = Weapon.KNIFE;
    private Grenade currentGrenade = Grenade.HE;
    private Side side = Side.TERRORISTS;
    private MapEntry menuMap = maps[0];
    private final int[] grenadeInventory = new int[Grenade.values().length];
    private int ammo = currentWeapon.magazineSize;
    private int reserve = currentWeapon.startingReserve;
    private int kills;
    private int deaths;
    private MapEntry selectedMap;
    private boolean wasFirePressed;

    @Override
    public void create() {
        try {
            initializeGame();
        } catch (Exception exception) {
            startupError = true;
            startupErrorMessage = exception.getClass().getSimpleName() + ": " + exception.getMessage();
            Gdx.app.error("LibreStrike", "Game startup failed", exception);
        }
    }

    private void initializeGame() {
        preferences = Gdx.app.getPreferences("librestrike-settings");
        touchSensitivity = preferences.getFloat("touchSensitivity", touchSensitivity);
        mouseSensitivity = preferences.getFloat("mouseSensitivity", mouseSensitivity);
        highQuality = preferences.getBoolean("highQuality", highQuality);

        camera = new PerspectiveCamera(67f, Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
        camera.near = 0.05f;
        camera.far = 500f;
        camera.position.set(0f, 1.7f, 8f);
        camera.lookAt(0f, 1.4f, 0f);
        camera.update();

        batch = new SpriteBatch();
        shapes = new ShapeRenderer();
        FreeTypeFontGenerator fontGenerator = new FreeTypeFontGenerator(Gdx.files.internal("fonts/Roboto.ttf"));
        FreeTypeFontGenerator.FreeTypeFontParameter fontParameters =
            new FreeTypeFontGenerator.FreeTypeFontParameter();
        fontParameters.size = 30;
        fontParameters.minFilter = Texture.TextureFilter.Linear;
        fontParameters.magFilter = Texture.TextureFilter.Linear;
        font = fontGenerator.generateFont(fontParameters);
        fontGenerator.dispose();
        font.setColor(Color.WHITE);
        font.getData().setScale(1.25f * FONT_SCALE);
        modelBatch = new ModelBatch();

        environment = new Environment();
        float ambient = highQuality ? 0.78f : 0.52f;
        environment.set(new ColorAttribute(ColorAttribute.AmbientLight, ambient, ambient, ambient, 1f));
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

        if (Gdx.app.getType() == com.badlogic.gdx.Application.ApplicationType.Desktop) {
            Gdx.input.setCursorCatched(false);
        }
    }

    @Override
    public void resize(int width, int height) {
        if (camera != null) {
            camera.viewportWidth = width;
            camera.viewportHeight = height;
            camera.update();
        }
    }

    @Override
    public void render() {
        float dt = Math.min(Gdx.graphics.getDeltaTime(), 0.05f);
        if (startupError) {
            renderStartupError();
            return;
        }
        try {
            if (state == State.MENU) {
                renderMenu();
                handleMenu();
            } else if (state == State.SETTINGS) {
                renderSettings();
                handleSettings();
            } else if (state == State.ARSENAL) {
                renderArsenal();
                handleArsenal();
            } else {
                updateGame(dt);
                renderGame();
            }
        } catch (RuntimeException exception) {
            startupError = true;
            startupErrorMessage = exception.getClass().getSimpleName() + ": " + exception.getMessage();
            Gdx.app.error("LibreStrike", "Game frame failed", exception);
            renderStartupError();
        }
    }

    private void renderMenu() {
        Gdx.gl.glClearColor(0.035f, 0.055f, 0.08f, 1f);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT | GL20.GL_DEPTH_BUFFER_BIT);

        float w = Gdx.graphics.getWidth();
        float h = Gdx.graphics.getHeight();
        batch.begin();
        font.getData().setScale(2f * FONT_SCALE);
        font.draw(batch, "LIBRESTRIKE", 30f, h - 22f);
        font.getData().setScale(0.9f * FONT_SCALE);
        font.setColor(new Color(0.72f, 0.78f, 0.86f, 1f));
        font.draw(batch, "SELECT MAP  |  " + side.label, 32f, h - 56f);
        font.setColor(Color.WHITE);
        batch.end();

        int columns = w < 620f ? 1 : 2;
        float margin = 30f;
        float gap = 12f;
        float cardW = (w - margin * 2f - (columns - 1) * gap) / columns;
        float cardH = Math.min(64f, Math.max(48f, (h - 190f) / 4f));
        float startY = h - 86f;
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        for (int i = 0; i < maps.length; i++) {
            int col = i % columns;
            int row = i / columns;
            float x = margin + col * (cardW + gap);
            float y = startY - row * (cardH + 8f) - cardH;
            shapes.setColor(menuMap == maps[i] ? 0.15f : 0.10f, menuMap == maps[i] ? 0.31f : 0.15f,
                menuMap == maps[i] ? 0.25f : 0.21f, 1f);
            shapes.rect(x, y, cardW, cardH);
            shapes.setColor(menuMap == maps[i] ? 0.25f : 0.19f, 0.68f, 0.49f, 1f);
            shapes.rect(x, y, 4f, cardH);
        }
        shapes.end();

        batch.begin();
        font.getData().setScale(1.1f * FONT_SCALE);
        for (int i = 0; i < maps.length; i++) {
            int col = i % columns;
            int row = i / columns;
            float x = margin + col * (cardW + gap);
            float y = startY - row * (cardH + 8f);
            font.draw(batch, maps[i].name, x + 15f, y - 15f);
            font.getData().setScale(0.72f * FONT_SCALE);
            font.setColor(new Color(0.62f, 0.72f, 0.78f, 1f));
            font.draw(batch, maps[i].mode, x + 15f, y - 36f);
            font.setColor(Color.WHITE);
            font.getData().setScale(1.1f * FONT_SCALE);
        }
        font.getData().setScale(1f * FONT_SCALE);
        batch.end();

        drawButton(25f, 16f, w * 0.25f, 48f, side.label, true);
        drawButton(w * 0.28f, 16f, w * 0.19f, 48f, "ARSENAL", false);
        drawButton(w * 0.49f, 16f, w * 0.19f, 48f, "SETTINGS", false);
        drawButton(w * 0.71f, 16f, w * 0.26f, 48f, "PLAY", true);
    }

    private void renderStartupError() {
        Gdx.gl.glClearColor(0.08f, 0.025f, 0.035f, 1f);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
        if (batch == null || font == null) return;
        batch.begin();
        font.getData().setScale(1.25f * FONT_SCALE);
        font.setColor(Color.WHITE);
        font.draw(batch, "LIBRESTRIKE FAILED TO START", 24f, Gdx.graphics.getHeight() - 32f);
        font.getData().setScale(0.8f * FONT_SCALE);
        String message = startupErrorMessage == null ? "See Android logcat for details." : startupErrorMessage;
        font.draw(batch, message, 24f, Gdx.graphics.getHeight() - 70f,
            Gdx.graphics.getWidth() - 48f, com.badlogic.gdx.utils.Align.left, true);
        batch.end();
    }

    private void drawButton(float x, float y, float width, float height, String label, boolean primary) {
        shapes.begin(ShapeRenderer.ShapeType.Filled);
        shapes.setColor(primary ? 0.13f : 0.10f, primary ? 0.43f : 0.16f, primary ? 0.31f : 0.22f, 1f);
        shapes.rect(x, y, width, height);
        shapes.end();
        batch.begin();
        font.getData().setScale(0.82f * FONT_SCALE);
        font.setColor(Color.WHITE);
        font.draw(batch, label, x + 10f, y + height * 0.62f, width - 20f,
            com.badlogic.gdx.utils.Align.center, true);
        batch.end();
    }

    private boolean tapped(float x, float y, float width, float height) {
        if (!Gdx.input.justTouched()) return false;
        float touchX = Gdx.input.getX();
        float touchY = Gdx.graphics.getHeight() - Gdx.input.getY();
        return touchX >= x && touchX <= x + width && touchY >= y && touchY <= y + height;
    }

    private void handleMenu() {
        float w = Gdx.graphics.getWidth();
        float h = Gdx.graphics.getHeight();
        int columns = w < 620f ? 1 : 2;
        float margin = 30f;
        float gap = 12f;
        float cardW = (w - margin * 2f - (columns - 1) * gap) / columns;
        float cardH = Math.min(64f, Math.max(48f, (h - 190f) / 4f));
        float startY = h - 86f;
        for (int i = 0; i < maps.length; i++) {
            int col = i % columns;
            int row = i / columns;
            float x = margin + col * (cardW + gap);
            float y = startY - row * (cardH + 8f) - cardH;
            if (tapped(x, y, cardW, cardH)) {
                menuMap = maps[i];
                return;
            }
        }

        if (tapped(25f, 16f, w * 0.25f, 48f)) {
            side = side.other();
            if (!currentWeapon.availableTo(side)) selectWeapon(Weapon.G22);
            if (!currentGrenade.availableTo(side)) currentGrenade = side == Side.TERRORISTS ? Grenade.MOLOTOV : Grenade.INCENDIARY;
        } else if (tapped(w * 0.28f, 16f, w * 0.19f, 48f)) {
            arsenalFromGame = false;
            state = State.ARSENAL;
        } else if (tapped(w * 0.49f, 16f, w * 0.19f, 48f)) {
            state = State.SETTINGS;
        } else if (tapped(w * 0.71f, 16f, w * 0.26f, 48f)
            || Gdx.input.isKeyJustPressed(Input.Keys.ENTER)) {
            startMatch(menuMap);
        }
    }

    private void renderSettings() {
        renderPanel("SETTINGS");
        float w = Gdx.graphics.getWidth();
        float h = Gdx.graphics.getHeight();
        drawButton(w * 0.16f, h * 0.58f, w * 0.27f, 56f, "SENSITIVITY  -", false);
        drawButton(w * 0.57f, h * 0.58f, w * 0.27f, 56f, "SENSITIVITY  +", false);
        drawButton(w * 0.16f, h * 0.39f, w * 0.68f, 56f, highQuality ? "GRAPHICS: HIGH" : "GRAPHICS: LOW", false);
        batch.begin();
        font.setColor(Color.WHITE);
        font.getData().setScale(1f * FONT_SCALE);
        font.draw(batch, "Touch sensitivity: " + String.format(java.util.Locale.US, "%.2f", touchSensitivity),
            w * 0.34f, h * 0.52f);
        batch.end();
        drawButton(w * 0.33f, 20f, w * 0.34f, 48f, "BACK", true);
    }

    private void renderPanel(String title) {
        Gdx.gl.glClearColor(0.035f, 0.055f, 0.08f, 1f);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT | GL20.GL_DEPTH_BUFFER_BIT);
        batch.begin();
        font.setColor(Color.WHITE);
        font.getData().setScale(1.8f * FONT_SCALE);
        font.draw(batch, title, 30f, Gdx.graphics.getHeight() - 24f);
        batch.end();
    }

    private void handleSettings() {
        float w = Gdx.graphics.getWidth();
        float h = Gdx.graphics.getHeight();
        if (tapped(w * 0.16f, h * 0.58f, w * 0.27f, 56f)) {
            touchSensitivity = Math.max(0.05f, touchSensitivity - 0.02f);
            mouseSensitivity = Math.max(0.04f, mouseSensitivity - 0.02f);
            saveSettings();
        } else if (tapped(w * 0.57f, h * 0.58f, w * 0.27f, 56f)) {
            touchSensitivity = Math.min(0.6f, touchSensitivity + 0.02f);
            mouseSensitivity = Math.min(0.45f, mouseSensitivity + 0.02f);
            saveSettings();
        } else if (tapped(w * 0.16f, h * 0.39f, w * 0.68f, 56f)) {
            highQuality = !highQuality;
            float ambient = highQuality ? 0.78f : 0.52f;
            environment.set(new ColorAttribute(ColorAttribute.AmbientLight, ambient, ambient, ambient, 1f));
            saveSettings();
        } else if (tapped(w * 0.33f, 20f, w * 0.34f, 48f)
            || Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) {
            state = State.MENU;
        }
    }

    private void saveSettings() {
        preferences.putFloat("touchSensitivity", touchSensitivity);
        preferences.putFloat("mouseSensitivity", mouseSensitivity);
        preferences.putBoolean("highQuality", highQuality);
        preferences.flush();
    }

    private void renderArsenal() {
        renderPanel("ARSENAL  |  " + side.label);
        float w = Gdx.graphics.getWidth();
        float h = Gdx.graphics.getHeight();
        float margin = 30f;
        float gap = 10f;
        float rowH = Math.min(48f, (h - 150f) / 7f);
        float cellW = (w - margin * 2f - gap) / 2f;
        int shown = 0;
        for (Weapon weapon : Weapon.values()) {
            if (!weapon.availableTo(side)) continue;
            int col = shown % 2;
            int row = shown / 2;
            float x = margin + col * (cellW + gap);
            float y = h - 76f - (row + 1) * rowH;
            drawButton(x, y, cellW, rowH - 5f, weapon.label + "  " + weapon.damage + " DMG",
                weapon == currentWeapon);
            shown++;
        }
        drawButton(w * 0.33f, 18f, w * 0.34f, 48f, "BACK", true);
    }

    private boolean arsenalFromGame;

    private void handleArsenal() {
        float w = Gdx.graphics.getWidth();
        float h = Gdx.graphics.getHeight();
        float margin = 30f;
        float gap = 10f;
        float rowH = Math.min(48f, (h - 150f) / 7f);
        float cellW = (w - margin * 2f - gap) / 2f;
        int shown = 0;
        for (Weapon weapon : Weapon.values()) {
            if (!weapon.availableTo(side)) continue;
            int col = shown % 2;
            int row = shown / 2;
            float x = margin + col * (cellW + gap);
            float y = h - 76f - (row + 1) * rowH;
            if (tapped(x, y, cellW, rowH - 5f)) {
                selectWeapon(weapon);
                state = arsenalFromGame ? State.PLAYING : State.MENU;
                return;
            }
            shown++;
        }
        if (tapped(w * 0.33f, 18f, w * 0.34f, 48f)
            || Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) {
            state = arsenalFromGame ? State.PLAYING : State.MENU;
        }
    }

    private void selectWeapon(Weapon weapon) {
        if (!weapon.availableTo(side)) return;
        currentWeapon = weapon;
        ammo = weapon.magazineSize;
        reserve = weapon.startingReserve;
        reloading = false;
        reloadCooldown = 0f;
        fireCooldown = 0f;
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
        if (!currentWeapon.availableTo(side)) currentWeapon = Weapon.G22;
        selectWeapon(currentWeapon);
        if (!currentGrenade.availableTo(side)) {
            currentGrenade = side == Side.TERRORISTS ? Grenade.MOLOTOV : Grenade.INCENDIARY;
        }
        for (Grenade grenade : Grenade.values()) {
            grenadeInventory[grenade.ordinal()] = grenade.availableTo(side) ? grenade.startingCount : 0;
        }
        grenadePending = false;
        grenadeEffectTime = 0f;
        smokeTime = 0f;
        flashTime = 0f;
        molotovTime = 0f;
        kills = 0;
        deaths = 0;
        createBots();
        try {
            sceneAsset = new GLBLoader().load(Gdx.files.internal("maps/" + map.file));
            scene = new Scene(sceneAsset.scene);
            sceneManager = new SceneManager();
            sceneManager.addScene(scene);
            sceneManager.setCamera(camera);
            float ambient = highQuality ? 0.95f : 0.62f;
            sceneManager.environment.set(new ColorAttribute(ColorAttribute.AmbientLight, ambient, ambient, ambient, 1f));
        } catch (Exception exception) {
            Gdx.app.error("LibreStrike", "Could not load map: " + map.file, exception);
            sceneAsset = null;
            scene = null;
            sceneManager = null;
        }
        if (Gdx.app.getType() == com.badlogic.gdx.Application.ApplicationType.Desktop) {
            Gdx.input.setCursorCatched(true);
        }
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
            if (Gdx.app.getType() == com.badlogic.gdx.Application.ApplicationType.Desktop) {
                Gdx.input.setCursorCatched(false);
            }
            state = State.MENU;
            disposeMatch();
            return;
        }
        if (tapped(Gdx.graphics.getWidth() * 0.84f, Gdx.graphics.getHeight() - 64f,
            Gdx.graphics.getWidth() * 0.14f, 48f)) {
            state = State.MENU;
            disposeMatch();
            return;
        }

        if (Gdx.app.getType() == com.badlogic.gdx.Application.ApplicationType.Desktop
            && Gdx.input.isButtonJustPressed(Input.Buttons.LEFT)) {
            Gdx.input.setCursorCatched(true);
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.B)) {
            arsenalFromGame = true;
            state = State.ARSENAL;
            return;
        }
        if (Gdx.input.isKeyJustPressed(Input.Keys.T)) cycleGrenade();
        if (Gdx.input.isKeyJustPressed(Input.Keys.G)) throwGrenade();
        if (tapped(Gdx.graphics.getWidth() * 0.30f, 10f, Gdx.graphics.getWidth() * 0.17f, 42f)) {
            arsenalFromGame = true;
            state = State.ARSENAL;
            return;
        }
        if (tapped(Gdx.graphics.getWidth() * 0.49f, 10f, Gdx.graphics.getWidth() * 0.15f, 42f)) {
            cycleGrenade();
        }
        if (tapped(Gdx.graphics.getWidth() * 0.66f, 10f, Gdx.graphics.getWidth() * 0.14f, 42f)) {
            throwGrenade();
        }
        if (tapped(Gdx.graphics.getWidth() * 0.82f, 10f, Gdx.graphics.getWidth() * 0.16f, 42f)) {
            startReload();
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
        yaw -= Gdx.input.getDeltaX() * mouseSensitivity;
        pitch -= Gdx.input.getDeltaY() * mouseSensitivity;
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
        for (int i = 0; i < Gdx.input.getMaxPointers(); i++) {
            if (Gdx.input.isTouched(i)) {
                int x = Gdx.input.getX(i);
                int y = Gdx.input.getY(i);
                if (x > width * 0.5f) {
                    yaw -= Gdx.input.getDeltaX(i) * touchSensitivity;
                    pitch -= Gdx.input.getDeltaY(i) * touchSensitivity;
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
            for (int i = 0; i < Gdx.input.getMaxPointers(); i++) {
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
        grenadeCooldown = Math.max(0f, grenadeCooldown - dt);
        grenadeEffectTime = Math.max(0f, grenadeEffectTime - dt);
        smokeTime = Math.max(0f, smokeTime - dt);
        flashTime = Math.max(0f, flashTime - dt);
        molotovTime = Math.max(0f, molotovTime - dt);
        if (grenadePending && grenadeEffectTime <= 0f) detonateGrenade();
        boolean touchFire = false;
        if (Gdx.app.getType() != com.badlogic.gdx.Application.ApplicationType.Desktop) {
            int height = Gdx.graphics.getHeight();
            int width = Gdx.graphics.getWidth();
            for (int i = 0; i < Gdx.input.getMaxPointers(); i++) {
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
            || (Gdx.app.getType() == com.badlogic.gdx.Application.ApplicationType.Desktop
                && Gdx.input.isCursorCatched()
                && Gdx.input.isButtonPressed(Input.Buttons.LEFT));

        if (Gdx.input.isKeyJustPressed(Input.Keys.R)) {
            startReload();
        }
        if (reloading && reloadCooldown <= 0f) {
            int moved = Math.min(currentWeapon.magazineSize - ammo, reserve);
            ammo += moved;
            reserve -= moved;
            reloading = false;
        }
        if (firePressed && fireCooldown <= 0f && reloadCooldown <= 0f) {
            shoot();
        }
        wasFirePressed = firePressed;
    }

    private void startReload() {
        if (currentWeapon != Weapon.KNIFE && ammo < currentWeapon.magazineSize
            && reserve > 0 && reloadCooldown <= 0f) {
            reloadCooldown = currentWeapon.reloadTime;
            fireCooldown = currentWeapon.reloadTime;
            reloading = true;
        }
    }

    private void shoot() {
        if (ammo <= 0 || reloading) {
            fireCooldown = 0.25f;
            return;
        }
        if (currentWeapon != Weapon.KNIFE) ammo--;
        fireCooldown = currentWeapon.fireInterval;
        rayStart.set(camera.position);
        rayEnd.set(camera.direction).nor().scl(80f).add(rayStart);
        direction.set(rayEnd).sub(rayStart);
        float segmentLengthSquared = direction.len2();
        float best = currentWeapon == Weapon.KNIFE ? 2.5f : 80f;
        Bot victim = null;
        for (int i = 0; i < bots.size; i++) {
            Bot bot = bots.get(i);
            if (bot.health <= 0f) continue;
            closest.set(bot.position).sub(rayStart);
            float projection = MathUtils.clamp(closest.dot(direction) / segmentLengthSquared, 0f, 1f);
            closest.set(rayStart).mulAdd(direction, projection);
            float distance = closest.dst(bot.position);
            if (distance < (currentWeapon == Weapon.AWP ? 0.52f : 0.72f)) {
                float along = rayStart.dst2(bot.position);
                if (along < best * best) {
                    best = (float) Math.sqrt(along);
                    victim = bot;
                }
            }
        }
        if (victim != null) {
            victim.health -= currentWeapon.damage;
            if (victim.health <= 0f) {
                kills++;
                victim.respawnTime = 2.5f;
            }
        }
    }

    private void cycleGrenade() {
        Grenade[] available = new Grenade[Grenade.values().length];
        int count = 0;
        for (Grenade grenade : Grenade.values()) {
            if (grenade.availableTo(side)) available[count++] = grenade;
        }
        for (int i = 0; i < count; i++) {
            if (available[i] == currentGrenade) {
                currentGrenade = available[(i + 1) % count];
                return;
            }
        }
        currentGrenade = available[0];
    }

    private void throwGrenade() {
        int inventoryIndex = currentGrenade.ordinal();
        if (grenadeInventory[inventoryIndex] <= 0 || grenadeCooldown > 0f || grenadePending) return;
        grenadeInventory[inventoryIndex]--;
        grenadeCooldown = 0.7f;
        grenadePosition.set(camera.direction).nor().scl(8f).add(camera.position);
        grenadePending = true;
        grenadeEffectTime = 0.65f;
        if (currentGrenade == Grenade.FLASH) flashTime = 1.5f;
        if (currentGrenade == Grenade.SMOKE) smokeTime = 8f;
        if (currentGrenade == Grenade.MOLOTOV || currentGrenade == Grenade.INCENDIARY) molotovTime = 5f;
    }

    private void detonateGrenade() {
        grenadePending = false;
        if (currentGrenade.damage <= 0) return;
        for (int i = 0; i < bots.size; i++) {
            Bot bot = bots.get(i);
            if (bot.health <= 0f) continue;
            float distance = bot.position.dst(grenadePosition);
            if (distance <= currentGrenade.radius) {
                float damage = currentGrenade.damage * (1f - 0.5f * distance / currentGrenade.radius);
                bot.health -= damage;
                if (bot.health <= 0f) {
                    kills++;
                    bot.respawnTime = 2.5f;
                }
            }
        }
    }

    private void updateBots(float dt) {
        for (int i = 0; i < bots.size; i++) {
            Bot bot = bots.get(i);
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
            if (molotovTime > 0f && bot.position.dst(grenadePosition) < 4f) {
                bot.health -= 18f * dt;
                if (bot.health <= 0f) {
                    kills++;
                    bot.respawnTime = 2.5f;
                    continue;
                }
            }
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
                    ammo = currentWeapon.magazineSize;
                    reserve = Math.min(reserve + currentWeapon.magazineSize, currentWeapon.startingReserve);
                    camera.position.set(0f, 1.7f, 8f);
                }
            }
            botInstances.get(i).transform.setToTranslation(bot.position);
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
            if (bots.get(i).health > 0f) {
                modelBatch.render(botInstances.get(i), environment);
            }
        }
        modelBatch.end();

        renderHud();
    }

    private void renderHud() {
        float w = Gdx.graphics.getWidth();
        float h = Gdx.graphics.getHeight();
        batch.begin();
        font.getData().setScale(1f * FONT_SCALE);
        font.setColor(Color.WHITE);
        font.draw(batch, selectedMap.name + "  /  " + selectedMap.mode, 24f, h - 24f);
        font.draw(batch, side.label + "  KILLS " + kills + "   DEATHS " + deaths, 24f, h - 48f);
        font.draw(batch, currentWeapon.label + "   " + ammo + " / " + reserve, w - 230f, h - 24f);
        font.draw(batch, currentGrenade.label + " x" + grenadeInventory[currentGrenade.ordinal()], w - 160f, h - 48f);
        batch.end();
        drawButton(w * 0.84f, h - 64f, w * 0.14f, 42f, "MENU", false);

        shapes.begin(ShapeRenderer.ShapeType.Filled);
        shapes.setColor(Color.WHITE);
        shapes.rect(w * 0.5f - 7f, h * 0.5f - 1f, 14f, 2f);
        shapes.rect(w * 0.5f - 1f, h * 0.5f - 7f, 2f, 14f);
        if (Gdx.app.getType() != com.badlogic.gdx.Application.ApplicationType.Desktop) {
            shapes.setColor(0.15f, 0.85f, 0.65f, 0.45f);
            shapes.circle(w * 0.16f, h * 0.22f, w * 0.055f);
            shapes.setColor(0.95f, 0.45f, 0.28f, 0.55f);
            shapes.circle(w * 0.82f, h * 0.28f, w * 0.055f);
        }
        shapes.end();

        if (Gdx.app.getType() != com.badlogic.gdx.Application.ApplicationType.Desktop) {
            drawButton(w * 0.30f, 10f, w * 0.17f, 42f, "GUN", false);
            drawButton(w * 0.49f, 10f, w * 0.15f, 42f, "GRENADE", false);
            drawButton(w * 0.66f, 10f, w * 0.14f, 42f, "THROW", true);
            drawButton(w * 0.82f, 10f, w * 0.16f, 42f, "RELOAD", false);
            drawButton(w * 0.82f, h * 0.66f, w * 0.15f, 42f, "JUMP", false);
            drawButton(w * 0.75f, h * 0.15f, w * 0.15f, 42f, "FIRE", true);
        }

        if (flashTime > 0f) {
            Gdx.gl.glEnable(GL20.GL_BLEND);
            shapes.begin(ShapeRenderer.ShapeType.Filled);
            shapes.setColor(1f, 1f, 1f, Math.min(0.82f, flashTime * 0.8f));
            shapes.rect(0f, 0f, w, h);
            shapes.end();
            Gdx.gl.glDisable(GL20.GL_BLEND);
        } else if (smokeTime > 0f) {
            Gdx.gl.glEnable(GL20.GL_BLEND);
            shapes.begin(ShapeRenderer.ShapeType.Filled);
            shapes.setColor(0.48f, 0.52f, 0.55f, 0.34f);
            shapes.rect(0f, 0f, w, h);
            shapes.end();
            Gdx.gl.glDisable(GL20.GL_BLEND);
        }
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
