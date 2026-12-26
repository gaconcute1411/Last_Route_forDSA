package ui;

import combat.CombatAction;
import combat.CombatEncounter;
import combat.CombatEngine;
import combat.CombatSnapshot;
import combat.EncounterRequest;
import model.Zombie;
import model.ZombieType;

import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GradientPaint;
import java.awt.LinearGradientPaint;
import java.awt.Paint;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.AffineTransform;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.PriorityQueue;
import java.util.Random;
import java.util.Set;

/**
 * Màn hình chiến đấu góc nhìn thứ nhất 2.5D vẽ bằng Java2D.
 *
 * <p><b>Tách biệt UI và Logic:</b> panel chỉ <i>đọc</i> trạng thái trận (snapshot và các getter
 * của {@link CombatEncounter}) để vẽ. Mọi thay đổi trạng thái đi qua đúng hai lối:
 * {@link CombatEngine#tick} (mỗi khung hình) và {@link CombatEngine#applyAction} (khi bấm phím).
 * UI không tự tính sát thương, không tự trừ máu hay đạn.
 *
 * <p>Những thứ chỉ có ở UI: góc nhìn, hướng đứng của từng zombie trên màn hình, món đang cầm và các
 * hiệu ứng (giật súng, loé sáng, zombie ngã...). Mỗi khung hình UI báo cho engine biết con nào đang
 * nằm dưới dấu + ({@link CombatEngine#setAim}); bắn trúng hay không vẫn do engine quyết định.
 *
 * <p>Phím: W/S tiến/lùi, A/D xoay (nhả ra thì giữ nguyên hướng), 1-5 chọn món, Space dùng món đang cầm,
 * F đổi qua lại giữa súng và dao, P tạm dừng, M tắt/bật tiếng, - và + chỉnh âm lượng. B/H/E vẫn dùng ngay bom/hồi máu/serum.
 */
@SuppressWarnings({"serial", "this-escape"})
public class CombatPanel extends JPanel {

    private static final long serialVersionUID = 1L;

    // ===================== Khung hình =====================
    private static final int FRAME_MS = 16;
    /** Timer gọi dày hơn một khung để vẽ xong là chạy tiếp ngay, không phải đợi nhịp sau. */
    private static final int TIMER_MS = 5;
    /** Khựng lâu hơn mức này (kéo cửa sổ, đổi màn hình...) thì bỏ qua, không chạy bù. */
    private static final double MAX_CATCH_UP_MS = 80;

    // ===================== Camera / phối cảnh =====================
    /** Vị trí đường chân trời theo tỉ lệ chiều cao panel. */
    private static final double HORIZON = 0.42;
    /** Tiêu cự = FOCAL * chiều cao panel (px). Với 1.42, zombie cao 1.8m ở cách 1.5m cao ~0.8 panel. */
    private static final double FOCAL = 1.42;
    private static final double CAM_HEIGHT = 1.2;
    /** Độ sâu camera = khoảng cách zombie + hằng số này (để zombie sát mặt không phóng vô cực). */
    private static final double DEPTH_OFFSET = 1.7;
    private static final double ZOMBIE_UNIT_M = 1.8;
    private static final double NEAR = 0.6;
    private static final double MAX_YAW = 0.5;
    private static final int VOLUME_STEP = 10;
    /** Tốc độ xoay khi giữ phím (radian/giây). Tăng dần từ 0 nên chạm nhẹ phím là nhích từng chút. */
    private static final double TURN_SPEED = 0.9;
    /** Nửa bề ngang thân zombie so với chiều cao: tâm ngắm lệch trong khoảng này vẫn trúng. */
    private static final double BODY_HALF = 0.26;
    /** Zombie ở xa rất nhỏ, nên luôn cho lệch tối thiểu chừng này (radian). */
    private static final double MIN_AIM = 0.02;
    /** Số zombie gần nhất hiện trên HUD. */
    private static final int NEAREST_LIST_SIZE = 3;
    /** Màn đêm: độ rõ tối thiểu của zombie ở ngoài tầm nhìn (vẫn thấy bóng mờ để dễ chơi). */
    private static final double NIGHT_MIN_REVEAL = 0.2;
    /** Màn đêm: chỉ hiện thanh máu và khoảng cách khi zombie rõ hơn mức này (con đang ngắm vẫn hiện). */
    private static final double NIGHT_LABEL_REVEAL = 0.6;
    private static final Color NIGHT_FOG = new Color(18, 26, 52);
    private static final Color NIGHT_TINT = new Color(4, 8, 28, 120);

    // ===================== Bố cục đường phố =====================
    private static final double ROAD_HALF = 3.4;
    private static final double WALL_LAT = 5.6;
    private static final double FAR = 400.0;

    // ===================== Súng trên tay (đơn vị: màn hình cao 600) =====================
    private static final double GUN_SCALE = 0.54;
    private static final double GUN_TILT = -0.10;

    private static final Color FOG = new Color(72, 52, 64);
    private static final Color RED_FLASH = new Color(200, 30, 30);

    // ===================== Trạng thái trận (chỉ đọc, đổi qua engine) =====================
    private final CombatEngine engine;
    private final CombatEncounter encounter;
    private CombatSnapshot snapshot;

    // ===================== Vòng lặp & input =====================
    private final Timer timer;
    private long lastFrameNanos = System.nanoTime();
    private double pendingMs;
    private final Set<Integer> held = new HashSet<>();
    private final Map<Integer, Timer> pendingRelease = new HashMap<>();
    private final Random fxRandom = new Random(1234);
    private final CombatArt art = new CombatArt();
    private BufferedImage streetLayer;
    private double streetYaw;
    private double streetAdvance;
    private AffineTransform sceneBase = new AffineTransform();
    /** Đang xoay hoặc bước thì tắt khử răng cưa và làm mịn ảnh cho kịp, dừng lại thì vẽ kỹ. */
    private boolean streetRough;
    private BufferedImage vignette;
    private final Map<BufferedImage, int[]> facadePixels = new HashMap<>();
    private BufferedImage lampGlow;
    /** Camera đã tiến bao xa dọc phố; chỉ khác 0 khi đang vẽ phố, vì khoảng cách zombie vốn tính từ người chơi. */
    private double cameraZ;

    /** Món đang cầm trên tay, Space sẽ dùng món này. */
    private Held item = Held.GUN;
    private double turnSpeed;

    // ===================== Trạng thái chỉ dùng để vẽ =====================
    private double yaw;
    private double animMs;
    private double shakeX;
    private double shakeY;
    private final MuzzleFx muzzleFx = new MuzzleFx();
    private final CombatSounds sounds = new CombatSounds();
    private double recoil;
    private double slash;
    private double emptyClickMs;
    /** 1 khi vừa đổi món, giảm về 0 trong lúc tay đưa món mới lên. */
    private double swapIn;
    private double bombFlash;
    private double healFlash;
    private double hurt;
    private double shake;
    private double serumPulse;
    private int lastPlayerHp;
    private final Map<Integer, Integer> lastHp = new HashMap<>();
    private final Map<Integer, Double> hitFlash = new HashMap<>();
    private final Map<Integer, Placement> lastPlacement = new HashMap<>();
    /** Id các boss đã báo "xuất hiện", để chỉ báo một lần. */
    private final Set<Integer> bossAnnounced = new HashSet<>();
    private final List<DeathFx> deaths = new ArrayList<>();
    private final List<FloatingText> floatingTexts = new ArrayList<>();
    private Zombie aimed;
    private String notice = "";
    private double noticeLife;

    // ===================== Tham số khung vẽ hiện tại (cập nhật mỗi lần paint) =====================
    private double cx;
    private double horizon;
    private double focal;
    private double cosY = 1;
    private double sinY = 0;

    // Màu pha khi vẽ zombie
    private double tintFlash;
    private double tintRed;
    private double tintFog;

    // ===================== Dữ liệu cảnh dựng sẵn =====================
    private final List<Tower> skyline = new ArrayList<>();
    private final List<Building> buildings = new ArrayList<>();
    private final double[][] stars = new double[70][3];

    // =====================================================================
    //  Khởi tạo
    // =====================================================================

    /** Tạo panel và bắt đầu một trận mới bằng {@link CombatEngine#startEncounter}. */
    public CombatPanel(CombatEngine engine, EncounterRequest request) {
        this(engine, Objects.requireNonNull(engine, "engine").startEncounter(request));
    }

    /** Tạo panel hiển thị một trận đã có sẵn (ví dụ do GameEngine tạo). */
    public CombatPanel(CombatEngine engine, CombatEncounter encounter) {
        this.engine = Objects.requireNonNull(engine, "engine");
        this.encounter = Objects.requireNonNull(encounter, "encounter");
        // tick với deltaMs = 0 không đổi gì, chỉ trả về snapshot hiện tại.
        this.snapshot = engine.tick(encounter, 0);
        this.lastPlayerHp = snapshot.getPlayerHp();

        setPreferredSize(new Dimension(960, 600));
        setMinimumSize(new Dimension(640, 400));
        setBackground(Color.BLACK);
        setFocusable(true);
        addKeyListener(new InputHandler());
        addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                requestFocusInWindow();
            }
        });
        addFocusListener(new FocusAdapter() {
            @Override
            public void focusLost(FocusEvent e) {
                releaseAllKeys();
            }
        });

        timer = new Timer(TIMER_MS, e -> catchUp());
        buildScenery();
        observe();
    }

    public CombatEngine getEngine() {
        return engine;
    }

    public CombatEncounter getEncounter() {
        return encounter;
    }

    /** Góc nhìn hiện tại (radian): 0 là dọc theo phố, dương là sang phải. */
    public double getViewAngle() {
        return yaw;
    }

    /** Snapshot mới nhất mà panel đang hiển thị. */
    public CombatSnapshot getSnapshot() {
        return snapshot;
    }

    /** Bắt đầu vòng lặp khung hình (tự gọi khi panel được thêm vào cửa sổ). */
    public void start() {
        if (!timer.isRunning()) {
            timer.start();
        }
    }

    /** Dừng vòng lặp khung hình (tự gọi khi panel bị gỡ khỏi cửa sổ). */
    public void stop() {
        timer.stop();
    }

    @Override
    public void addNotify() {
        super.addNotify();
        start();
        sounds.startCity();
        SwingUtilities.invokeLater(this::requestFocusInWindow);
    }

    @Override
    public void removeNotify() {
        stop();
        sounds.stopCity();
        releaseAllKeys();
        super.removeNotify();
    }

    // =====================================================================
    //  Vòng lặp khung hình
    // =====================================================================

    /** Máy vẽ chậm thì chạy bù vài nhịp, để tốc độ trận đấu theo đồng hồ thật chứ không theo số khung hình. */
    private void catchUp() {
        long now = System.nanoTime();
        double elapsedMs = Math.min(MAX_CATCH_UP_MS, (now - lastFrameNanos) / 1e6);
        lastFrameNanos = now;
        pendingMs += elapsedMs;
        while (pendingMs >= FRAME_MS) {
            pendingMs -= FRAME_MS;
            onFrame();
        }
    }

    /** Một khung hình: engine tick 16ms, cập nhật hiệu ứng, vẽ lại. (package-private để test.) */
    void onFrame() {
        engine.setMoveDirection(encounter, heldDirection());
        snapshot = engine.tick(encounter, FRAME_MS);

        boolean paused = snapshot.isPaused();
        boolean running = !paused && !snapshot.isFinished();
        if (running) {
            animMs += FRAME_MS;
            turn();
            explainMoveLimit();
            sounds.update(FRAME_MS, snapshot.getActiveZombies(), yaw, zombie -> bearing(zombie, animMs / 1000.0));
        }
        if (!paused) {
            decayEffects();
        }
        observe();
        repaint();
    }

    /** Xoay camera khi giữ A/D. Nhả phím thì dừng lại ở hướng đang nhìn, không tự quay về giữa. */
    private void turn() {
        int direction = (held.contains(KeyEvent.VK_D) ? 1 : 0) - (held.contains(KeyEvent.VK_A) ? 1 : 0);
        turnSpeed += (direction * TURN_SPEED - turnSpeed) * (direction == 0 ? 0.4 : 0.1);
        yaw += turnSpeed * FRAME_MS / 1000.0;
        yaw = Math.max(-MAX_YAW, Math.min(MAX_YAW, yaw));
    }

    private void explainMoveLimit() {
        double advance = encounter.getPlayerAdvance();
        if (heldDirection() > 0 && advance >= engine.getMaxAdvance()) {
            showNotice("KHÔNG TIẾN THÊM ĐƯỢC · bấm S để lùi");
        } else if (heldDirection() < 0 && advance <= 0) {
            showNotice("ĐÃ VỀ CHỖ XUẤT PHÁT · không lùi thêm được");
        }
    }

    /** Báo cho engine con gần nhất có thân nằm dưới dấu +. */
    private void updateAim() {
        Zombie best = null;
        for (Zombie zombie : snapshot.getActiveZombies()) {
            double offset = Math.abs(bearing(zombie, animMs / 1000.0) - yaw);
            double depth = Math.max(0.8, zombie.getDistanceToPlayer()) + DEPTH_OFFSET;
            double body = Math.atan(BODY_HALF * ZOMBIE_UNIT_M * heightMul(zombie.getType()) * zombie.getSizeScale() / depth);
            boolean underCrosshair = offset <= Math.max(MIN_AIM, body);
            if (!zombie.isDead() && underCrosshair
                    && (best == null || zombie.getDistanceToPlayer() < best.getDistanceToPlayer())) {
                best = zombie;
            }
        }
        engine.setAim(encounter, best == null ? CombatEngine.NO_ZOMBIE : best.getId());
    }

    /** Con sẽ mất máu nếu bấm Space với món đang cầm; null nếu không trúng ai hoặc món không gây sát thương. */
    private Zombie currentTarget() {
        switch (item) {
            case GUN:
                return encounter.getAmmoCount() > 0 ? engine.findShootTarget(encounter) : null;
            case KNIFE:
                return engine.findKnifeTarget(encounter);
            case BOMB:
                return encounter.getBombCount() > 0 ? engine.findNearestZombie(encounter) : null;
            default:
                return null;
        }
    }

    /** W tiến, S lùi; giữ cả hai thì đứng yên. */
    private int heldDirection() {
        int forward = held.contains(KeyEvent.VK_W) ? 1 : 0;
        int back = held.contains(KeyEvent.VK_S) ? 1 : 0;
        return forward - back;
    }

    private void decayEffects() {
        muzzleFx.update(FRAME_MS);
        recoil = Math.max(0, recoil - FRAME_MS / 300.0);
        emptyClickMs -= FRAME_MS;
        swapIn = Math.max(0, swapIn - FRAME_MS / 200.0);
        slash = Math.max(0, slash - FRAME_MS / 260.0);
        bombFlash = Math.max(0, bombFlash - FRAME_MS / 550.0);
        healFlash = Math.max(0, healFlash - FRAME_MS / 450.0);
        hurt = Math.max(0, hurt - FRAME_MS / 550.0);
        shake = Math.max(0, shake - FRAME_MS / 300.0);
        serumPulse = Math.max(0, serumPulse - FRAME_MS / 600.0);
        double mag = shake * shake;
        shakeX = (fxRandom.nextDouble() * 2 - 1) * mag;
        shakeY = (fxRandom.nextDouble() * 2 - 1) * mag;
        for (Map.Entry<Integer, Double> en : hitFlash.entrySet()) {
            en.setValue(Math.max(0, en.getValue() - FRAME_MS / 260.0));
        }
        noticeLife = Math.max(0, noticeLife - FRAME_MS / 1200.0);
        for (FloatingText text : floatingTexts) {
            text.age += FRAME_MS;
        }
        floatingTexts.removeIf(text -> text.age > FloatingText.LIFE_MS);
        Iterator<DeathFx> it = deaths.iterator();
        while (it.hasNext()) {
            DeathFx d = it.next();
            d.age += FRAME_MS;
            if (d.age > DeathFx.LIFE_MS) {
                it.remove();
            }
        }
    }

    /**
     * So sánh snapshot mới với khung trước để kích hoạt hiệu ứng (chỉ quan sát, không tính toán
     * luật chơi): máu người chơi giảm, máu zombie giảm, zombie biến mất khỏi danh sách (đã chết).
     */
    private void observe() {
        int hp = snapshot.getPlayerHp();
        if (hp < lastPlayerHp) {
            hurt = 1;
            shake = Math.max(shake, 0.5);
            Zombie biter = engine.findNearestZombie(encounter);
            sounds.bite(biter, biter == null ? 0 : bearing(biter, animMs / 1000.0) - yaw);
        }
        lastPlayerHp = hp;

        Set<Integer> seen = new HashSet<>();
        for (Zombie z : snapshot.getActiveZombies()) {
            seen.add(z.getId());
            if (z.isBoss() && bossAnnounced.add(z.getId())) {
                showNotice("BOSS XUẤT HIỆN · hạ gục nó để thắng");
                shake = Math.max(shake, 0.8);
            }
            Integer prev = lastHp.put(z.getId(), z.getCurrentHp());
            if (prev != null && z.getCurrentHp() < prev) {
                hitFlash.put(z.getId(), 1.0);
                sounds.zombieHurt(z, bearing(z, animMs / 1000.0) - yaw);
                addFloatingText(lastPlacement.get(z.getId()), "-" + (prev - z.getCurrentHp()), UiTheme.GOLD);
            }
        }
        Iterator<Map.Entry<Integer, Placement>> it = lastPlacement.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<Integer, Placement> en = it.next();
            if (!seen.contains(en.getKey())) {
                deaths.add(new DeathFx(en.getValue()));
                sounds.zombieDies();
                addFloatingText(en.getValue(), en.getValue().boss ? "BOSS HẠ GỤC" : "HẠ GỤC",
                        en.getValue().boss ? UiTheme.GOLD : UiTheme.ACCENT);
                it.remove();
            }
        }
        lastHp.keySet().retainAll(seen);
        hitFlash.keySet().retainAll(seen);
        updateAim();
        aimed = currentTarget();
    }

    private void addFloatingText(Placement place, String text, Color color) {
        if (place != null) { // null khi zombie đang ở ngoài khung hình
            floatingTexts.add(new FloatingText(text, place.sx, place.fy - place.hpx * 0.75, color));
        }
    }

    /** Nói vì sao đòn vừa rồi không gây sát thương. Đang hồi chiêu thì thôi vì phím được giữ liên tục. */
    private void explainMiss(CombatAction action, boolean ready) {
        if (snapshot.isFinished() || snapshot.isPaused() || !ready) {
            return;
        }
        if (action == CombatAction.SHOOT && snapshot.getAmmoCount() == 0) {
            showNotice("HẾT ĐẠN · bấm F để cầm dao");
            if (emptyClickMs <= 0) { // giữ Space thì chỉ lách cách thưa thớt
                sounds.emptyGun();
                emptyClickMs = 400;
            }
        } else if (action == CombatAction.SHOOT) {
            showNotice("CHƯA TRÚNG AI · xoay A/D để đưa dấu + vào zombie");
        } else if (action == CombatAction.KNIFE) {
            Zombie nearest = engine.findNearestZombie(encounter);
            if (nearest != null) {
                double missing = nearest.getDistanceToPlayer() - engine.getKnifeRange();
                showNotice("CHÉM HỤT · tiến thêm (W) " + CombatAimHud.meters(missing) + " nữa mới tới");
            }
        }
    }

    private void changeVolume(int step) {
        GameSound.setVolume(GameSound.getVolume() + step);
        showNotice("ÂM LƯỢNG " + GameSound.getVolume() + "%");
        repaint();
    }

    private void showNotice(String text) {
        notice = text;
        noticeLife = 1;
    }

    // =====================================================================
    //  Điều khiển bàn phím
    // =====================================================================

    /**
     * Gửi một hành động cho engine, rồi so sánh trước/sau để biết hành động có thực sự diễn ra
     * hay không (engine có thể bỏ qua vì hồi chiêu, hết đạn...) và bật hiệu ứng tương ứng.
     */
    private void perform(CombatAction action) {
        int ammoBefore = snapshot.getAmmoCount();
        int bombsBefore = encounter.getBombCount();
        int medkitsBefore = encounter.getMedkitCount();
        int serumsBefore = encounter.getSerumCount();
        boolean knifeReady = encounter.getKnifeCooldownMs() <= 0;
        boolean gunReady = encounter.getShootCooldownMs() <= 0;

        snapshot = engine.applyAction(encounter, action);

        if (snapshot.getAmmoCount() < ammoBefore) {
            muzzleFx.fire();
            sounds.shoot();
            recoil = 1;
            shake = Math.max(shake, 0.3);
        }
        if (encounter.getBombCount() < bombsBefore) {
            bombFlash = 1;
            shake = 1;
            sounds.explode();
        }
        if (encounter.getMedkitCount() < medkitsBefore) {
            healFlash = 1;
        }
        if (encounter.getSerumCount() < serumsBefore) {
            serumPulse = 1;
        }
        if (action == CombatAction.KNIFE && knifeReady && encounter.getKnifeCooldownMs() > 0) {
            slash = 1;
            sounds.slash();
        } else if (action == CombatAction.KNIFE) {
            explainMiss(action, knifeReady);
        } else if (action == CombatAction.SHOOT && snapshot.getAmmoCount() == ammoBefore) {
            explainMiss(action, gunReady);
        }
        if (action == CombatAction.PAUSE) {
            // Hiệu ứng loé ngắn không được đóng băng giữa chừng khi tạm dừng.
            recoil = 0;
            slash = 0;
            bombFlash = 0;
            healFlash = 0;
        }
        observe();
        repaint();
    }

    private void select(Held next) {
        if (next != item) {
            swapIn = 1;
            sounds.swapWeapon();
            slash = 0;
        }
        item = next;
        observe();
        repaint();
    }

    /** Space: dùng món đang cầm. Giữ phím chỉ lặp lại với súng và dao, để không lỡ tay phí vật phẩm. */
    private void useItem(boolean repeat) {
        boolean weapon = item == Held.GUN || item == Held.KNIFE;
        if (repeat && !weapon) {
            return;
        }
        if (!weapon && countOf(item) == 0) {
            showNotice("HẾT " + item.label + " · bấm 1 để cầm súng");
            return;
        }
        perform(item.action);
        if (!weapon && countOf(item) == 0) {
            select(Held.GUN); // dùng hết thì cầm lại súng
        }
    }

    private int countOf(Held wanted) {
        switch (wanted) {
            case BOMB:
                return encounter.getBombCount();
            case MEDKIT:
                return encounter.getMedkitCount();
            case SERUM:
                return encounter.getSerumCount();
            default:
                return encounter.getAmmoCount();
        }
    }

    private void releaseAllKeys() {
        for (Timer t : pendingRelease.values()) {
            t.stop();
        }
        pendingRelease.clear();
        held.clear();
    }

    private final class InputHandler extends KeyAdapter {

        @Override
        public void keyPressed(KeyEvent e) {
            int code = e.getKeyCode();

            // Trên một số hệ điều hành, phím giữ lâu sinh ra cặp "nhả giả + nhấn" liên tục.
            // Nếu nhấn lại trong lúc đang chờ nhả thì coi là phím lặp, không phải lần nhấn mới.
            Timer pending = pendingRelease.remove(code);
            boolean repeat;
            if (pending != null) {
                pending.stop();
                repeat = true;
            } else {
                repeat = !held.add(code);
            }

            switch (code) {
                case KeyEvent.VK_A:
                case KeyEvent.VK_D:
                case KeyEvent.VK_W:
                case KeyEvent.VK_S:
                    break; // xoay, tiến/lùi: xử lý trong onFrame dựa trên tập phím đang giữ
                case KeyEvent.VK_SPACE:
                    useItem(repeat); // giữ phím để đánh liên tục, engine tự giới hạn hồi chiêu
                    break;
                case KeyEvent.VK_1:
                    select(Held.GUN);
                    break;
                case KeyEvent.VK_2:
                    select(Held.KNIFE);
                    break;
                case KeyEvent.VK_3:
                    select(Held.BOMB);
                    break;
                case KeyEvent.VK_4:
                    select(Held.MEDKIT);
                    break;
                case KeyEvent.VK_5:
                    select(Held.SERUM);
                    break;
                case KeyEvent.VK_F:
                    if (!repeat) {
                        select(item == Held.KNIFE ? Held.GUN : Held.KNIFE);
                    }
                    break;
                case KeyEvent.VK_B:
                    if (!repeat) {
                        perform(CombatAction.BOMB);
                    }
                    break;
                case KeyEvent.VK_H:
                    if (!repeat) {
                        perform(CombatAction.HEAL);
                    }
                    break;
                case KeyEvent.VK_E:
                    if (!repeat) {
                        perform(CombatAction.USE_SERUM);
                    }
                    break;
                case KeyEvent.VK_MINUS:
                case KeyEvent.VK_SUBTRACT:
                    changeVolume(-VOLUME_STEP);
                    break;
                case KeyEvent.VK_EQUALS: // phím + không cần giữ Shift
                case KeyEvent.VK_PLUS:
                case KeyEvent.VK_ADD:
                    changeVolume(VOLUME_STEP);
                    break;
                case KeyEvent.VK_M:
                    if (!repeat) {
                        GameSound.setMuted(!GameSound.isMuted());
                        showNotice(GameSound.isMuted() ? "ĐÃ TẮT TIẾNG" : "ĐÃ BẬT TIẾNG");
                    }
                    break;
                case KeyEvent.VK_P:
                    if (!repeat) {
                        perform(CombatAction.PAUSE);
                    }
                    break;
                default:
                    break;
            }
        }

        @Override
        public void keyReleased(KeyEvent e) {
            final int code = e.getKeyCode();
            Timer old = pendingRelease.remove(code);
            if (old != null) {
                old.stop();
            }
            Timer t = new Timer(40, ev -> {
                pendingRelease.remove(code);
                held.remove(code);
            });
            t.setRepeats(false);
            pendingRelease.put(code, t);
            t.start();
        }
    }

    // =====================================================================
    //  Vẽ
    // =====================================================================

    @Override
    protected void paintComponent(Graphics g0) {
        super.paintComponent(g0);
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) {
            return;
        }
        Graphics2D g = (Graphics2D) g0.create();
        try {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);

            double u = h / 600.0;
            cx = w / 2.0;
            horizon = h * HORIZON;
            focal = FOCAL * h;
            cosY = Math.cos(yaw);
            sinY = Math.sin(yaw);

            AffineTransform base = g.getTransform();
            sceneBase = base;
            // Súng giật thì góc nhìn hất lên theo, cảnh vật tụt xuống một chút
            g.translate(shakeX * 10 * u, shakeY * 10 * u + recoil * recoil * 12 * u);
            drawSky(g, w, h);
            drawSkyline(g, w);
            drawStreet(g, w, h);
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            drawKnifeLine(g);
            drawDeaths(g);
            drawZombies(g, w, h);
            g.setTransform(base);

            drawScreenEffects(g, w, h);
            drawWeapon(g, w, h);
            drawHud(g, w, h);
            drawAimHud(g, w, h);
            drawZombieLists(g, w, h);
            drawStatusBanner(g, w, h);
            boolean onTarget = aimed != null && aimed.getId() == encounter.getAimedZombieId();
            CombatAimHud.drawCrosshair(g, cx, horizon, u, onTarget, recoil);
            drawFloatingTexts(g, h);
            drawNotice(g, w, h);
            drawOverlay(g, w, h);
        } finally {
            g.dispose();
        }
    }

    // ---------------------------------------------------------------------
    //  Phép chiếu
    // ---------------------------------------------------------------------

    /** Chiếu điểm (ngang, cao, sâu) trong thế giới ra màn hình; null nếu nằm sau mặt phẳng gần. */
    private double[] project(double lat, double up, double worldZ) {
        double fwd = worldZ - cameraZ;
        double xp = lat * cosY - fwd * sinY;
        double zp = fwd * cosY + lat * sinY;
        if (zp < NEAR) {
            return null;
        }
        return new double[]{cx + focal * xp / zp, horizon + focal * (CAM_HEIGHT - up) / zp, zp};
    }

    /** Tô một đa giác 3D, cắt theo mặt phẳng gần để không bị méo khi một phần nằm sau camera. */
    private void fillPoly3D(Graphics2D g, Paint paint, double[]... pts) {
        int n = pts.length;
        double[][] cam = new double[n][];
        for (int i = 0; i < n; i++) {
            double lat = pts[i][0];
            double up = pts[i][1];
            double fwd = pts[i][2] - cameraZ;
            cam[i] = new double[]{lat * cosY - fwd * sinY, up, fwd * cosY + lat * sinY};
        }
        List<double[]> out = new ArrayList<>(n + 2);
        for (int i = 0; i < n; i++) {
            double[] a = cam[i];
            double[] b = cam[(i + 1) % n];
            boolean ain = a[2] >= NEAR;
            boolean bin = b[2] >= NEAR;
            if (ain) {
                out.add(a);
            }
            if (ain != bin) {
                double t = (NEAR - a[2]) / (b[2] - a[2]);
                out.add(new double[]{a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * t, NEAR});
            }
        }
        if (out.size() < 3) {
            return;
        }
        Path2D.Double path = new Path2D.Double();
        for (int i = 0; i < out.size(); i++) {
            double[] c = out.get(i);
            double sx = cx + focal * c[0] / c[2];
            double sy = horizon + focal * (CAM_HEIGHT - c[1]) / c[2];
            if (i == 0) {
                path.moveTo(sx, sy);
            } else {
                path.lineTo(sx, sy);
            }
        }
        path.closePath();
        g.setPaint(paint);
        g.fill(path);
    }

    private double screenX(double bearing) {
        return cx + focal * Math.tan(bearing - yaw);
    }

    // ---------------------------------------------------------------------
    //  Bầu trời, đường chân trời, mặt đất
    // ---------------------------------------------------------------------

    private void drawSky(Graphics2D g, int w, int h) {
        Color skyTop = isNight() ? new Color(2, 3, 10) : new Color(8, 8, 22);
        Color skyLow = isNight() ? new Color(26, 32, 62) : new Color(140, 62, 56);
        g.setPaint(new GradientPaint(0, 0, skyTop, 0, (float) horizon, skyLow));
        g.fill(new Rectangle2D.Double(0, -40, w, horizon + 42)); // dư phía trên cho lúc rung màn hình

        // Sao
        for (double[] s : stars) {
            double bearing = s[0];
            double x = screenX(bearing);
            if (x < -4 || x > w + 4) {
                continue;
            }
            double y = s[1] * horizon * 0.7;
            double tw = 0.5 + 0.5 * Math.sin(animMs / 500.0 + s[2] * 40);
            g.setColor(new Color(255, 240, 220, (int) (60 + 120 * tw * s[2])));
            double r = 0.8 + 1.4 * s[2];
            g.fill(new Ellipse2D.Double(x - r, y - r, r * 2, r * 2));
        }

        // Mặt trăng
        double mx = screenX(-0.32);
        double my = horizon * 0.30;
        double mr = h * 0.045;
        g.setPaint(new RadialGradientPaint((float) mx, (float) my, (float) (mr * 3.2),
                new float[]{0f, 1f}, new Color[]{new Color(255, 230, 200, 90), new Color(255, 230, 200, 0)}));
        g.fill(new Ellipse2D.Double(mx - mr * 3.2, my - mr * 3.2, mr * 6.4, mr * 6.4));
        g.setColor(new Color(250, 232, 214));
        g.fill(new Ellipse2D.Double(mx - mr, my - mr, mr * 2, mr * 2));
        g.setColor(new Color(220, 196, 180));
        g.fill(new Ellipse2D.Double(mx - mr * 0.35, my - mr * 0.1, mr * 0.5, mr * 0.5));
        g.fill(new Ellipse2D.Double(mx + mr * 0.15, my - mr * 0.6, mr * 0.35, mr * 0.35));
    }

    private void drawSkyline(Graphics2D g, int w) {
        for (Tower t : skyline) {
            double x0 = screenX(t.phi);
            double x1 = screenX(t.phi + t.width);
            if (x1 < 0 || x0 > w) {
                continue;
            }
            double top = horizon - focal * t.height / t.dist;
            int shade = (int) (20 + 26 * t.tone);
            g.setColor(new Color(shade + 10, shade, shade + 12));
            g.fill(new Rectangle2D.Double(x0, top, x1 - x0 + 1, horizon - top + 2));
            // vài ô cửa sáng
            if (x1 - x0 > 14) {
                g.setColor(new Color(255, 190, 90, 70));
                int rows = (int) ((horizon - top) / 12);
                for (int r = 1; r < rows; r++) {
                    for (int c = 0; c < 3; c++) {
                        if (((t.seed >> (r * 3 + c)) & 3) == 0) {
                            g.fill(new Rectangle2D.Double(x0 + 4 + c * (x1 - x0 - 8) / 3.0, top + r * 12, 4, 5));
                        }
                    }
                }
            }
        }
    }

    /** Nền đường phố chỉ đổi khi xoay camera, tiến/lùi hoặc thay kích thước. */
    private void drawStreet(Graphics2D g, int w, int h) {
        // Lớp nền có đúng số điểm ảnh thật của màn hình (Windows phóng 125%...) nên chép ra không phải co giãn.
        AffineTransform screen = g.getTransform();
        int pixelW = (int) Math.ceil(w * screen.getScaleX());
        int pixelH = (int) Math.ceil(h * screen.getScaleY());
        if (streetLayer == null || streetLayer.getWidth() != pixelW || streetLayer.getHeight() != pixelH) {
            streetLayer = new BufferedImage(pixelW, pixelH, BufferedImage.TYPE_INT_ARGB_PRE);
            streetYaw = Double.NaN;
            vignette = makeVignette(pixelW, pixelH, isNight());
        }
        double advance = encounter.getPlayerAdvance();
        if (Double.isNaN(streetYaw) || Math.abs(yaw - streetYaw) * focal > 0.2
                || Math.abs(advance - streetAdvance) > 0.002 || streetRough) {
            boolean first = Double.isNaN(streetYaw);
            streetRough = !first && (Math.abs(yaw - streetYaw) * focal > 0.2
                    || Math.abs(advance - streetAdvance) > 0.002);
            cameraZ = advance;
            Graphics2D layer = streetLayer.createGraphics();
            layer.setBackground(new Color(0, true));
            layer.clearRect(0, 0, pixelW, pixelH);
            layer.scale(screen.getScaleX(), screen.getScaleY());
            layer.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    streetRough ? RenderingHints.VALUE_ANTIALIAS_OFF : RenderingHints.VALUE_ANTIALIAS_ON);
            drawGround(layer, w, h);
            drawRoadMarks(layer);
            drawCrack(layer);
            drawBuildings(layer);
            if (isNight()) { // trời tối: đèn đường vẽ sau đó nên vẫn sáng
                layer.setColor(NIGHT_TINT);
                layer.fill(new Rectangle2D.Double(0, 0, w, h));
            }
            layer.setRenderingHint(RenderingHints.KEY_INTERPOLATION, streetRough
                    ? RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR : RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            drawLamps(layer);
            drawStreetProps(layer);
            drawFog(layer, w, h);
            layer.setTransform(new AffineTransform());
            layer.drawImage(vignette, 0, 0, null);
            layer.dispose();
            cameraZ = 0;
            streetYaw = yaw;
            streetAdvance = advance;
        }
        if (screen.getTranslateY() > sceneBase.getTranslateY()) { // cảnh tụt xuống khi súng giật: lấp dải trống phía trên
            g.setTransform(AffineTransform.getTranslateInstance(sceneBase.getTranslateX(), sceneBase.getTranslateY()));
            Shape clip = g.getClip();
            g.clipRect(0, 0, pixelW, (int) Math.ceil(screen.getTranslateY() - sceneBase.getTranslateY()) + 1);
            g.drawImage(streetLayer, 0, 0, null);
            g.setClip(clip);
        }
        g.setTransform(AffineTransform.getTranslateInstance(
                Math.rint(screen.getTranslateX()), Math.rint(screen.getTranslateY())));
        g.drawImage(streetLayer, 0, 0, null);
        g.setTransform(screen);
    }

    /** Lớp tối dần ở rìa. Vẽ một lần rồi gộp vào nền phố vì tô gradient cả màn hình mỗi khung rất chậm. */
    private static BufferedImage makeVignette(int w, int h, boolean night) {
        BufferedImage image = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB_PRE);
        Graphics2D g = image.createGraphics();
        // Ban đêm: giữa màn hình sáng như có đèn pin, rìa tối hẳn.
        g.setPaint(night
                ? new RadialGradientPaint(w / 2f, h / 2f, Math.max(w, h) * 0.78f, new float[]{0.28f, 1f},
                        new Color[]{new Color(0, 0, 8, 0), new Color(0, 0, 8, 215)})
                : new RadialGradientPaint(w / 2f, h / 2f, Math.max(w, h) * 0.78f, new float[]{0.45f, 1f},
                        new Color[]{new Color(0, 0, 0, 0), new Color(0, 0, 0, 150)}));
        g.fillRect(0, 0, w, h);
        g.dispose();
        return image;
    }

    private static BufferedImage makeLampGlow() {
        int size = 128;
        BufferedImage image = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB_PRE);
        Graphics2D g = image.createGraphics();
        g.setPaint(new RadialGradientPaint(size / 2f, size / 2f, size / 2f, new float[]{0f, 0.25f, 1f},
                new Color[]{new Color(255, 236, 170, 235), new Color(255, 200, 110, 110),
                        new Color(255, 170, 80, 0)}));
        g.fillRect(0, 0, size, size);
        g.dispose();
        return image;
    }

    private void drawGround(Graphics2D g, int w, int h) {
        g.setPaint(new GradientPaint(0, (float) horizon, new Color(46, 40, 44), 0, h, new Color(14, 13, 16)));
        g.fill(new Rectangle2D.Double(0, horizon, w, h - horizon));

        Color sidewalk = new Color(74, 70, 74);
        Paint road = new GradientPaint(0, (float) horizon, new Color(57, 51, 58), 0, h, new Color(24, 24, 33));
        Color curb = new Color(110, 104, 100);
        fillPoly3D(g, sidewalk, new double[]{-WALL_LAT, 0, 0}, new double[]{-ROAD_HALF, 0, 0},
                new double[]{-ROAD_HALF, 0, FAR}, new double[]{-WALL_LAT, 0, FAR});
        fillPoly3D(g, sidewalk, new double[]{ROAD_HALF, 0, 0}, new double[]{WALL_LAT, 0, 0},
                new double[]{WALL_LAT, 0, FAR}, new double[]{ROAD_HALF, 0, FAR});
        fillPoly3D(g, road, new double[]{-ROAD_HALF, 0, 0}, new double[]{ROAD_HALF, 0, 0},
                new double[]{ROAD_HALF, 0, FAR}, new double[]{-ROAD_HALF, 0, FAR});
        fillPoly3D(g, curb, new double[]{-ROAD_HALF - 0.18, 0, 0}, new double[]{-ROAD_HALF, 0, 0},
                new double[]{-ROAD_HALF, 0, FAR}, new double[]{-ROAD_HALF - 0.18, 0, FAR});
        fillPoly3D(g, curb, new double[]{ROAD_HALF, 0, 0}, new double[]{ROAD_HALF + 0.18, 0, 0},
                new double[]{ROAD_HALF + 0.18, 0, FAR}, new double[]{ROAD_HALF, 0, FAR});
        for (int side : new int[]{-1, 1}) {
            for (int z = 4; z <= 36; z += 2) {
                fillPoly3D(g, new Color(43, 40, 48), new double[]{side * 3.6, 0, z},
                        new double[]{side * WALL_LAT, 0, z}, new double[]{side * WALL_LAT, 0, z + .05},
                        new double[]{side * 3.6, 0, z + .05});
            }
        }
    }

    /** Biên vết nứt lấy từ Street_Straight_Crack1.gltf, thu hẹp theo làn đường. */
    private void drawCrack(Graphics2D g) {
        double[][] rim = {{-2.8,-.1}, {-2.4,.12}, {-1.96,.35}, {-.97,.2}, {-.41,.3}, {0,.21},
                {.64,.3}, {.93,.3}, {1.23,.55}, {2.05,.12}, {2.43,-.21}, {2.8,.02},
                {2.43,-.3}, {2.05,-.16}, {1.23,-.3}, {.93,-.24}, {.64,-.3}, {0,-.9},
                {-.71,-.92}, {-.97,-.32}, {-1.96,-.25}, {-2.4,-.14}, {-2.8,-.2}};
        double[][] points = new double[rim.length][3];
        for (int i = 0; i < rim.length; i++) {
            points[i][0] = rim[i][0] * .84 - .42;
            points[i][2] = 5.65 + rim[i][1] * .61;
        }
        fillPoly3D(g, new Color(93, 78, 69), points);
        for (double[] point : points) {
            point[2] = 5.63 + (point[2] - 5.65) * .75;
        }
        fillPoly3D(g, new Color(20, 18, 23), points);
    }

    private void drawRoadMarks(Graphics2D g) {
        Color line = new Color(214, 190, 80);
        Color white = new Color(190, 190, 190);
        // vạch giữa đường (đứt đoạn)
        for (int k = 0; k < 45; k++) {
            double z0 = 2 + k * 5.0;
            fillPoly3D(g, line, new double[]{-0.1, 0, z0}, new double[]{0.1, 0, z0},
                    new double[]{0.1, 0, z0 + 2.5}, new double[]{-0.1, 0, z0 + 2.5});
        }
        // vạch mép đường
        double e = ROAD_HALF - 0.25;
        fillPoly3D(g, white, new double[]{-e - 0.06, 0, 0}, new double[]{-e + 0.06, 0, 0},
                new double[]{-e + 0.06, 0, FAR}, new double[]{-e - 0.06, 0, FAR});
        fillPoly3D(g, white, new double[]{e - 0.06, 0, 0}, new double[]{e + 0.06, 0, 0},
                new double[]{e + 0.06, 0, FAR}, new double[]{e - 0.06, 0, FAR});
        // vạch qua đường
        for (int i = 0; i < 8; i++) {
            double x0 = -ROAD_HALF + 0.35 + i * 0.82;
            fillPoly3D(g, new Color(170, 170, 170, 200), new double[]{x0, 0, 21}, new double[]{x0 + 0.45, 0, 21},
                    new double[]{x0 + 0.45, 0, 24}, new double[]{x0, 0, 24});
        }
    }

    private void drawBuildings(Graphics2D g) {
        for (int side : new int[]{-1, 1}) {
            double x = side * (WALL_LAT + .35);
            fillPoly3D(g, new Color(33, 30, 39), new double[]{x, 0, 0}, new double[]{x, 0, 110},
                    new double[]{x, 7, 110}, new double[]{x, 7, 0});
        }
        for (int i = buildings.size() - 1; i >= 0; i--) {
            Building b = buildings.get(i);
            double lat = b.side * WALL_LAT;
            int base = (int) (24 + 20 * b.tone);
            Color wall = new Color(base, base + 2, base + 8);
            BufferedImage facade = art.street("building_" + "EAGHBFCD".charAt(i % 8));
            if (facade != null && b.z0 < 62 && drawFacade(g, b, facade)) {
                continue;
            }
            fillPoly3D(g, wall, new double[]{lat, 0, b.z0}, new double[]{lat, 0, b.z1},
                    new double[]{lat, b.height, b.z1}, new double[]{lat, b.height, b.z0});
            // gờ mái
            fillPoly3D(g, new Color(base - 8, base - 8, base - 2), new double[]{lat, b.height - 0.6, b.z0},
                    new double[]{lat, b.height - 0.6, b.z1}, new double[]{lat, b.height, b.z1},
                    new double[]{lat, b.height, b.z0});
            // cửa ra vào tầng trệt
            double pitch = (b.z1 - b.z0) / 3.0;
            fillPoly3D(g, new Color(10, 10, 14), new double[]{lat, 0, b.z0 + pitch + 0.2},
                    new double[]{lat, 0, b.z0 + pitch + 1.4}, new double[]{lat, 2.3, b.z0 + pitch + 1.4},
                    new double[]{lat, 2.3, b.z0 + pitch + 0.2});
            // cửa sổ
            for (int r = 0; r < b.rows; r++) {
                for (int c = 0; c < 3; c++) {
                    double wz0 = b.z0 + 0.45 + c * pitch;
                    double u0 = 3.2 + r * 3.0;
                    boolean lit = ((b.litMask >> (r * 3 + c)) & 1L) != 0;
                    Color wc = lit ? new Color(236, 188, 96, 205) : new Color(8, 9, 14);
                    fillPoly3D(g, wc, new double[]{lat, u0, wz0}, new double[]{lat, u0, wz0 + 1.2},
                            new double[]{lat, u0 + 1.6, wz0 + 1.2}, new double[]{lat, u0 + 1.6, wz0});
                }
            }
        }
    }

    /**
     * Chiếu từng cột ảnh lên tường. Nghịch đảo độ sâu biến thiên tuyến tính trên màn hình.
     * Ghi thẳng vào mảng điểm ảnh của lớp nền: gọi drawImage cho từng cột chậm hơn nhiều.
     */
    private boolean drawFacade(Graphics2D g, Building b, BufferedImage image) {
        // Kéo mặt tiền đầu phố qua mép khung khi camera xoay về phía đó.
        double wallStart = b.z0 <= 6 ? 1.5 : b.z0;
        double start = Math.max(wallStart, cameraZ + (NEAR + .01 - b.side * WALL_LAT * sinY) / cosY);
        if (start >= b.z1) {
            return true; // đã đi qua toà nhà này
        }
        double[] near = project(b.side * WALL_LAT, 0, start);
        double[] far = project(b.side * WALL_LAT, 0, b.z1);
        if (near == null || far == null || Math.abs(far[0] - near[0]) < 2) {
            return false;
        }
        double scale = streetLayer.getWidth() / (double) getWidth();
        int left = Math.max(0, (int) Math.floor(Math.min(near[0], far[0]) * scale));
        int right = Math.min(streetLayer.getWidth(), (int) Math.ceil(Math.max(near[0], far[0]) * scale));
        int[] source = pixelsOf(image);
        double height = Math.min(b.height, 8.5);
        for (int x = left; x < right; x++) {
            double fraction = ((x + 0.5) / scale - near[0]) / (far[0] - near[0]);
            double inverseZ = (1 - fraction) / near[2] + fraction / far[2];
            double along = fraction / far[2] / inverseZ;
            // tính theo vị trí thật trên tường để cửa sổ không trôi khi đầu tường bị cắt
            double u = (start + along * (b.z1 - start) - wallStart) / (b.z1 - wallStart);
            if (b.side > 0) {
                u = 1 - u;
            }
            int column = Math.max(0, Math.min(image.getWidth() - 1, (int) (u * image.getWidth())));
            double top = (horizon + focal * (CAM_HEIGHT - height) * inverseZ) * scale;
            double bottom = (horizon + focal * CAM_HEIGHT * inverseZ) * scale;
            drawColumn(source, image.getWidth(), image.getHeight(), column, x, top, bottom);
        }
        return true;
    }

    /** Kéo giãn một cột ảnh nguồn vào cột x của lớp nền, từ top tới bottom. */
    private void drawColumn(int[] source, int sourceW, int sourceH, int column, int x, double top, double bottom) {
        int layerW = streetLayer.getWidth();
        int[] target = ((DataBufferInt) streetLayer.getRaster().getDataBuffer()).getData();
        double ratio = sourceH / (bottom - top);
        int firstY = Math.max(0, (int) Math.floor(top));
        int lastY = Math.min(streetLayer.getHeight(), (int) Math.ceil(bottom));
        for (int y = firstY; y < lastY; y++) {
            int row = Math.max(0, Math.min(sourceH - 1, (int) ((y + 0.5 - top) * ratio)));
            int color = source[row * sourceW + column];
            if (color >>> 24 >= 128) { // bỏ qua điểm trong suốt phía trên mái
                target[y * layerW + x] = color;
            }
        }
    }

    private int[] pixelsOf(BufferedImage image) {
        return facadePixels.computeIfAbsent(image,
                key -> key.getRGB(0, 0, key.getWidth(), key.getHeight(), null, 0, key.getWidth()));
    }

    private void drawStreetProps(Graphics2D g) {
        drawProp(g, "Vehicle_Truck", -2.65, 34, 2.7);
        drawProp(g, "Container_Green", 4.45, 27, 2.15);
        drawProp(g, "TrafficBarrier_1", 2.4, 22, 1.05);
        drawProp(g, "TrafficCone_1", 1.3, 21, 0.58);
        drawProp(g, "Vehicle_Pickup", 3.25, 16.5, 1.65);
        drawProp(g, "car_police", -3.05, 14, 1.55);
        drawProp(g, "TrafficBarrier_1", -2.65, 10.8, 0.92);
        drawProp(g, "TrafficCone_1", -1.65, 9.6, 0.55);
        drawProp(g, "Pallet_Broken", 3.9, 8.6, 0.48);
        drawProp(g, "CinderBlock", 3.2, 7.8, 0.23);
    }

    private void drawProp(Graphics2D g, String name, double lat, double depth, double height) {
        BufferedImage image = art.street(name);
        double[] foot = project(lat, 0, depth);
        if (image == null || foot == null) {
            return;
        }
        int h = (int) Math.round(focal * height / foot[2]);
        int w = h * image.getWidth() / image.getHeight();
        int x = (int) Math.round(foot[0]) - w / 2;
        int y = (int) Math.round(foot[1]);
        g.setColor(new Color(0, 0, 0, 105));
        g.fill(new Ellipse2D.Double(x - w * .07, y - h * .08, w * 1.14, h * .14));
        g.drawImage(image, x, y - h, w, h, null);
    }

    private void drawLamps(Graphics2D g) {
        if (lampGlow == null) {
            lampGlow = makeLampGlow();
        }
        Color pole = new Color(18, 18, 22);
        for (int k = 6; k >= 0; k--) {
            double fwd = 7 + 16 * k;
            for (int side = -1; side <= 1; side += 2) {
                double lat = side * 4.2;
                BufferedImage lamp = art.street("StreetLights");
                double[] foot = project(lat, 0, fwd);
                if (lamp != null && foot != null) {
                    int height = (int) Math.round(focal * 4.7 / foot[2]);
                    int width = (int) (height * 0.30);
                    int poleX = (int) foot[0] + side * width / 16;
                    g.drawImage(lamp, poleX - side * width, (int) foot[1] - height, side * width, height, null);
                } else {
                    fillPoly3D(g, pole, new double[]{lat - 0.07, 0, fwd}, new double[]{lat + 0.07, 0, fwd},
                            new double[]{lat + 0.07, 4.6, fwd}, new double[]{lat - 0.07, 4.6, fwd});
                    fillPoly3D(g, pole, new double[]{lat - 0.5 * side, 4.55, fwd}, new double[]{lat + 0.07, 4.55, fwd},
                            new double[]{lat + 0.07, 4.7, fwd}, new double[]{lat - 0.5 * side, 4.7, fwd});
                }
                double[] head = project(lat - (lamp == null ? 0.45 : 1.15) * side, 4.5, fwd);
                if (head != null && head[2] > 1.0) {
                    double r = Math.max(5, focal * (isNight() ? 3.2 : 2.4) / head[2]);
                    g.drawImage(lampGlow, (int) (head[0] - r), (int) (head[1] - r), (int) (2 * r), (int) (2 * r), null);
                }
            }
        }
    }

    private void drawFog(Graphics2D g, int w, int h) {
        double top = horizon - 0.10 * h;
        double bottom = horizon + 0.14 * h;
        Color fog = fogColor();
        g.setPaint(new LinearGradientPaint(0, (float) top, 0, (float) bottom, new float[]{0f, 0.42f, 1f},
                new Color[]{new Color(fog.getRed(), fog.getGreen(), fog.getBlue(), 0),
                        new Color(fog.getRed() + 40, fog.getGreen() + 25, fog.getBlue() + 20, 190),
                        new Color(fog.getRed(), fog.getGreen(), fog.getBlue(), 0)}));
        g.fill(new Rectangle2D.Double(0, top, w, bottom - top));
    }

    // ---------------------------------------------------------------------
    //  Zombie
    // ---------------------------------------------------------------------

    private static double heightMul(ZombieType type) {
        switch (type) {
            case TANK:
                return 1.25;
            case RUNNER:
                return 0.97;
            default:
                return 1.0;
        }
    }

    /** Hướng đứng của zombie trên màn hình (chỉ để hiển thị): cố định theo id, cộng chút đung đưa. */
    private double bearing(Zombie z, double t) {
        int hsh = z.getId() * 0x9E3779B1;
        hsh ^= hsh >>> 15;
        hsh *= 0x85EBCA6B;
        hsh ^= hsh >>> 13;
        double frac = (hsh & 0xFFFF) / 65535.0;
        double sway = z.getState() == Zombie.State.IDLE ? 0 : 0.012 * Math.sin(t * 2.2 + z.getId());
        return (frac - 0.5) * 0.9 + sway;
    }

    private void drawZombies(Graphics2D g, int w, int h) {
        lastPlacement.clear();
        double t = animMs / 1000.0;
        List<Draw> draws = new ArrayList<>();
        int leftCount = 0;
        int rightCount = 0;
        double leftNear = Double.MAX_VALUE;
        double rightNear = Double.MAX_VALUE;

        for (Zombie z : snapshot.getActiveZombies()) {
            if (z.isDead()) {
                continue;
            }
            double d = Math.max(0.8, z.getDistanceToPlayer());
            double zc = d + DEPTH_OFFSET;
            double lat = zc * Math.tan(bearing(z, t));
            double xp = lat * cosY - zc * sinY;
            double zp = zc * cosY + lat * sinY;
            boolean left = xp < 0;
            if (zp < NEAR) {
                if (left) {
                    leftCount++;
                    leftNear = Math.min(leftNear, d);
                } else {
                    rightCount++;
                    rightNear = Math.min(rightNear, d);
                }
                continue;
            }
            double s = focal / zp;
            double hpx = ZOMBIE_UNIT_M * heightMul(z.getType()) * z.getSizeScale() * s;
            double sx = cx + xp * s;
            double fy = horizon + CAM_HEIGHT * s;
            if (sx + hpx * 0.6 < 0) {
                leftCount++;
                leftNear = Math.min(leftNear, d);
                continue;
            }
            if (sx - hpx * 0.6 > w) {
                rightCount++;
                rightNear = Math.min(rightNear, d);
                continue;
            }
            draws.add(new Draw(z, sx, fy, hpx, zp, d));
        }

        draws.sort(Comparator.comparingDouble((Draw dr) -> dr.zp).reversed());
        for (Draw dr : draws) {
            drawOneZombie(g, dr, t);
        }

        if (leftCount > 0) {
            drawEdgeArrow(g, true, leftCount, leftNear, w, h);
        }
        if (rightCount > 0) {
            drawEdgeArrow(g, false, rightCount, rightNear, w, h);
        }
    }

    private void drawOneZombie(Graphics2D g, Draw dr, double t) {
        Zombie z = dr.zombie;
        ZombieType type = z.getType();
        Zombie.State st = z.getState();
        double hpx = dr.hpx;

        lastPlacement.put(z.getId(), new Placement(z.getId(), type, dr.sx, dr.fy, hpx, dr.distance * 3.2 + z.getId(),
                z.isBoss()));

        // bóng dưới chân
        g.setColor(new Color(0, 0, 0, 110));
        double shw = hpx * (type == ZombieType.TANK ? 0.42 : 0.30);
        g.fill(new Ellipse2D.Double(dr.sx - shw, dr.fy - hpx * 0.025, shw * 2, hpx * 0.05));

        // Màn đêm: càng ra xa tầm nhìn càng mờ và nhuốm màu đêm; boss nhuốm đỏ để dễ nhận ra.
        double reveal = reveal(dr.distance);
        tintFog = Math.min(0.6, Math.max(0, (dr.distance - 4) / 22.0));
        if (reveal < 1) {
            tintFog = Math.max(tintFog, (1 - reveal) * 0.85);
        }
        tintRed = st == Zombie.State.ATTACK ? 0.14 : 0;
        if (z.isBoss()) {
            tintRed = Math.max(tintRed, 0.22);
        }
        double bodyAlpha = reveal >= 1 ? 1.0 : 0.3 + 0.7 * reveal;
        Double fl = hitFlash.get(z.getId());
        tintFlash = fl == null ? 0 : Math.min(1, fl) * 0.35;

        double phase = dr.distance * 3.2 + z.getId();
        double sway = Math.sin(t * 1.6 + z.getId() * 1.7) * 0.02;
        double lean = (type == ZombieType.RUNNER && st != Zombie.State.IDLE) ? 0.10 : 0;
        // Sắp cắn thì chồm về phía người chơi, trúng đòn thì bật ngửa ra sau
        boolean biting = st == Zombie.State.ATTACK && (z.getAttackCooldown() < 0.2 || z.getAttackCooldown() > 1.3);
        double lunge = (biting ? 1.10 : 1.0) * (1 - 0.06 * tintFlash);
        double side = z.getId() % 2 == 0 ? 1 : -1;
        sway += side * 0.16 * tintFlash;
        drawBody(g, type, st, dr.sx, dr.fy, hpx * lunge, phase, t + z.getId(), sway + lean, bodyAlpha,
                CombatArt.frameFor(type, st, t + z.getId() * 0.37, z.getAttackCooldown()));
        tintFlash = 0;
        tintRed = 0;
        tintFog = 0;
        if (fl != null && fl > 0) {
            drawBlood(g, z.getId() + z.getCurrentHp(), dr.sx, dr.fy - hpx * 0.66, hpx * 0.5, 1 - fl);
        }

        boolean isAimed = aimed != null && aimed.getId() == z.getId();
        if (reveal >= NIGHT_LABEL_REVEAL || isAimed || z.isBoss()) {
            drawZombieOverhead(g, z, dr, t);
            drawDistance(g, dr);
        }
        if (isAimed) {
            drawReticle(g, dr, t);
        }
    }

    // Khoảng cách dưới chân: xanh là đã vào tầm dao
    private void drawDistance(Graphics2D g, Draw dr) {
        boolean inKnifeRange = dr.zombie.getDistanceToPlayer() <= engine.getKnifeRange();
        String label = CombatAimHud.meters(dr.zombie.getDistanceToPlayer());
        Font font = font(Math.max(12, Math.min(22, dr.hpx * 0.07)));
        g.setFont(font);
        float x = (float) (dr.sx - g.getFontMetrics().stringWidth(label) / 2.0);
        float y = (float) Math.min(getHeight() * 0.80, dr.fy + font.getSize() + 4);
        text(g, label, x, y, font, inKnifeRange ? UiTheme.ACCENT : UiTheme.TEXT);
    }

    // Bốn góc khung ngắm quanh con sẽ trúng đòn của món đang cầm; đổi sang xanh khi dao cũng với tới
    private void drawReticle(Graphics2D g, Draw dr, double t) {
        boolean inKnifeRange = dr.zombie.getDistanceToPlayer() <= engine.getKnifeRange();
        double half = dr.hpx * 0.30 * (1 + 0.03 * Math.sin(t * 6));
        double top = dr.fy - dr.hpx * 1.02;
        double bottom = dr.fy;
        double arm = Math.max(8, half * 0.35);
        g.setStroke(new BasicStroke((float) Math.max(2, dr.hpx * 0.012)));
        g.setColor(inKnifeRange ? UiTheme.ACCENT : UiTheme.GOLD);
        for (int side = -1; side <= 1; side += 2) {
            double x = dr.sx + side * half;
            g.draw(new Line2D.Double(x, top, x, top + arm));
            g.draw(new Line2D.Double(x, top, x - side * arm, top));
            g.draw(new Line2D.Double(x, bottom, x, bottom - arm));
            g.draw(new Line2D.Double(x, bottom, x - side * arm, bottom));
        }
    }

    // Vạch trên mặt đường tại đúng tầm dao, cùng phép chiếu với zombie nên chân chạm vạch là chém được
    private void drawKnifeLine(Graphics2D g) {
        double depth = engine.getKnifeRange() + DEPTH_OFFSET;
        boolean ready = engine.findKnifeTarget(encounter) != null;
        fillPoly3D(g, UiTheme.alpha(UiTheme.ACCENT, ready ? 230 : 120),
                new double[]{-ROAD_HALF, 0, depth}, new double[]{ROAD_HALF, 0, depth},
                new double[]{ROAD_HALF, 0, depth + 0.07}, new double[]{-ROAD_HALF, 0, depth + 0.07});
        double[] label = project(-0.8, 0, depth - 0.12);
        if (label != null) {
            double u = getHeight() / 600.0;
            text(g, "TẦM DAO " + CombatAimHud.meters(engine.getKnifeRange()), (float) label[0],
                    (float) (label[1] + 10 * u), font(12 * u), UiTheme.ACCENT);
        }
    }

    private void drawFloatingTexts(Graphics2D g, int h) {
        double u = h / 600.0;
        Font font = font(26 * u);
        g.setFont(font);
        for (FloatingText item : floatingTexts) {
            double progress = Math.min(1, item.age / FloatingText.LIFE_MS);
            float x = (float) (item.x - g.getFontMetrics(font).stringWidth(item.text) / 2.0);
            float y = (float) (Math.max(60 * u, item.y) - 46 * u * progress);
            text(g, item.text, x, y, font, UiTheme.alpha(item.color, (int) (255 * (1 - progress * progress))));
        }
    }

    private void drawAimHud(Graphics2D g, int w, int h) {
        double u = h / 600.0;
        double pad = 18 * u;
        double radarWidth = 188 * u;
        List<CombatAimHud.Blip> blips = new ArrayList<>();
        for (Zombie zombie : snapshot.getActiveZombies()) {
            blips.add(new CombatAimHud.Blip(zombie, bearing(zombie, animMs / 1000.0) - yaw));
        }
        CombatAimHud.drawRadar(g, w - pad - radarWidth, pad + 84 * u, radarWidth, 132 * u, u,
                blips, aimed, engine.getKnifeRange());
        double boxWidth = 270 * u;
        double boxHeight = 86 * u;
        CombatAimHud.drawWeapons(g, w - pad - boxWidth, h - pad - boxHeight, boxWidth, boxHeight, u,
                engine, encounter);
    }

    /** Trận ban đêm (theo CombatProfile của engine). */
    private boolean isNight() {
        return engine.getProfile().isNight();
    }

    /** Màu sương mù: ấm vào ban ngày, xanh đen vào ban đêm. */
    private Color fogColor() {
        return isNight() ? NIGHT_FOG : FOG;
    }

    /**
     * Độ rõ của zombie ở khoảng cách này: 1 = rõ hẳn. Ban đêm giữ 1 trong 60% đầu của tầm nhìn,
     * rồi giảm dần tới NIGHT_MIN_REVEAL ở rìa tầm nhìn và xa hơn. Chỉ ảnh hưởng hiển thị;
     * engine vẫn tính trúng/phát hiện như bình thường.
     */
    private double reveal(double distance) {
        if (!isNight()) {
            return 1.0;
        }
        double vision = engine.getProfile().getVisibilityRange();
        double clear = vision * 0.6;
        if (distance <= clear) {
            return 1.0;
        }
        double k = Math.min(1.0, (distance - clear) / (vision - clear));
        return 1.0 - (1.0 - NIGHT_MIN_REVEAL) * k;
    }

    private static Zombie findBoss(List<Zombie> zombies) {
        for (Zombie zombie : zombies) {
            if (zombie.isBoss() && !zombie.isDead()) {
                return zombie;
            }
        }
        return null;
    }

    /** Giữa phía trên: thanh máu boss khi boss ra sân, nhắc boss còn ở cuối đợt, nhãn màn đêm. */
    private void drawStatusBanner(Graphics2D g, int w, int h) {
        double u = h / 600.0;
        double y = 18 * u;
        Zombie boss = findBoss(snapshot.getActiveZombies());
        if (boss != null) {
            double bw = 300 * u;
            double bh = 26 * u;
            double ratio = Math.max(0, Math.min(1, boss.getCurrentHp() / (double) boss.getMaxHp()));
            drawBar(g, (w - bw) / 2, y, bw, bh, ratio, UiTheme.RED, "BOSS",
                    boss.getCurrentHp() + " / " + boss.getMaxHp(), u);
            y += bh + 14 * u;
        } else if (engine.getProfile().hasBoss() && !engine.getProfile().isLegacy()
                && bossAnnounced.isEmpty() && !snapshot.isFinished()) {
            y = drawCenteredTag(g, w, y, u, "BOSS Ở CUỐI ĐỢT · hạ gục để thắng", UiTheme.GOLD);
        }
        if (isNight()) {
            drawCenteredTag(g, w, y, u, "MÀN ĐÊM · nhìn rõ trong "
                    + CombatAimHud.meters(engine.getProfile().getVisibilityRange()), UiTheme.TEXT_DIM);
        }
    }

    /** Dòng chữ nhỏ căn giữa; trả về y của dòng kế tiếp. */
    private double drawCenteredTag(Graphics2D g, int w, double y, double u, String label, Color color) {
        Font f = font(12 * u);
        g.setFont(f);
        text(g, label, (float) ((w - g.getFontMetrics().stringWidth(label)) / 2.0), (float) (y + 12 * u), f, color);
        return y + 18 * u;
    }

    /**
     * Hai danh sách ở cột phải, dưới radar: 3 con gần nhất và các con sắp ra (xem trước hàng đợi).
     * Chỉ đọc từ snapshot (toàn bản sao), không đụng tới encounter.
     */
    private void drawZombieLists(Graphics2D g, int w, int h) {
        double u = h / 600.0;
        double pad = 18 * u;
        double bw = 188 * u;
        double x = w - pad - bw;
        double y = pad + (84 + 132 + 14) * u; // ngay dưới radar

        List<Zombie> nearest = nearestZombies(snapshot.getActiveZombies(), NEAREST_LIST_SIZE);
        y = drawZombieList(g, x, y, bw, u, "GẦN NHẤT", nearest, false);
        drawZombieList(g, x, y + 6 * u, bw, u, "SẮP RA", snapshot.getUpcomingZombies(), true);
    }

    /** Vẽ một danh sách, trả về toạ độ y của mép dưới khung. */
    private double drawZombieList(Graphics2D g, double x, double y, double bw, double u,
                                  String title, List<Zombie> rows, boolean spawnDistance) {
        double rowH = 18 * u;
        double bh = rowH * (1 + Math.max(1, rows.size())) + 8 * u;
        UiTheme.drawFrame(g, x, y, bw, bh, UiTheme.PANEL_GLASS, UiTheme.BORDER);
        text(g, title, (float) (x + 10 * u), (float) (y + rowH), font(11 * u), UiTheme.TEXT_DIM);

        double ry = y + rowH * 2;
        if (rows.isEmpty()) {
            text(g, "—", (float) (x + 10 * u), (float) ry, font(12 * u), UiTheme.TEXT_DIM);
            return y + bh;
        }
        Font f = font(12 * u);
        for (Zombie z : rows) {
            String left = "#" + z.getId() + " " + (z.isBoss() ? "BOSS" : z.getType().name());
            String right = (spawnDistance ? "~" : "") + CombatAimHud.meters(z.getDistanceToPlayer());
            text(g, left, (float) (x + 10 * u), (float) ry, f, z.isBoss() ? UiTheme.GOLD : typeColor(z.getType()));
            g.setFont(f);
            float rx = (float) (x + bw - 10 * u - g.getFontMetrics().stringWidth(right));
            boolean inKnife = !spawnDistance && z.getDistanceToPlayer() <= engine.getKnifeRange();
            text(g, right, rx, (float) ry, f, inKnife ? UiTheme.ACCENT : UiTheme.TEXT);
            ry += rowH;
        }
        return y + bh;
    }

    /**
     * Lấy tối đa limit zombie sống gần nhất bằng PriorityQueue (min-heap theo khoảng cách,
     * hòa thì theo id). source là bản sao từ snapshot nên poll ở đây không ảnh hưởng trận.
     */
    private static List<Zombie> nearestZombies(List<Zombie> source, int limit) {
        PriorityQueue<Zombie> heap = new PriorityQueue<>(
                Comparator.comparingDouble(Zombie::getDistanceToPlayer).thenComparingInt(Zombie::getId));
        for (Zombie zombie : source) {
            if (!zombie.isDead()) {
                heap.offer(zombie);
            }
        }
        List<Zombie> result = new ArrayList<>(limit);
        while (result.size() < limit && !heap.isEmpty()) {
            result.add(heap.poll());
        }
        return result;
    }

    private void drawNotice(Graphics2D g, int w, int h) {
        if (noticeLife <= 0) {
            return;
        }
        double u = h / 600.0;
        Font font = font(16 * u);
        g.setFont(font);
        double width = g.getFontMetrics().stringWidth(notice) + 36 * u;
        int alpha = (int) (255 * Math.min(1, noticeLife * 3));
        double x = (w - width) / 2;
        double y = h * 0.20;
        UiTheme.drawFrame(g, x, y, width, 34 * u, UiTheme.alpha(UiTheme.BACKGROUND, alpha * 4 / 5),
                UiTheme.alpha(UiTheme.RED, alpha));
        text(g, notice, (float) (x + 18 * u), (float) (y + 23 * u), font, UiTheme.alpha(UiTheme.TEXT, alpha));
    }

    /** Vẽ thân zombie trong hệ toạ độ đơn vị (chân ở gốc, đỉnh đầu ở y = -1). */
    private void drawBody(Graphics2D g, ZombieType type, Zombie.State st, double x, double fy, double hpx,
                          double phase, double t, double rotate, double alpha, int frame) {
        AffineTransform old = g.getTransform();
        java.awt.Composite oldComp = g.getComposite();
        if (alpha < 1) {
            g.setComposite(AlphaComposite.SrcOver.derive((float) Math.max(0, alpha)));
        }
        g.translate(x, fy);
        g.rotate(rotate);
        g.scale(hpx, hpx);
        double pixelHeight = hpx * old.getScaleY();
        BufferedImage pose = art.pose(type, frame, pixelHeight);
        if (pose != null) {
            double strength = 1 - (1 - tintFog) * (1 - tintRed) * (1 - tintFlash);
            if (strength > 0) {
                Color overlay = mix(fogColor(), RED_FLASH, tintRed / strength);
                pose = art.tinted(pose, mix(overlay, Color.WHITE, tintFlash / strength), strength);
            }
            double unit = CombatArt.FRAME_W / (double) pose.getWidth() / CombatArt.BODY_H;
            g.translate(-CombatArt.FRAME_W / 2.0 / CombatArt.BODY_H, -CombatArt.FOOT_Y / (double) CombatArt.BODY_H);
            g.scale(unit, unit);
            g.drawImage(pose, 0, 0, null);
        } else switch (type) {
            case RUNNER:
                drawRunner(g, st, phase, t);
                break;
            case TANK:
                drawTank(g, st, phase, t);
                break;
            default:
                drawWalker(g, st, phase, t);
                break;
        }
        g.setTransform(old);
        g.setComposite(oldComp);
    }

    private static double[] handPose(Zombie.State st, double t, double rest, double reach, double raise) {
        switch (st) {
            case DETECT:
                return new double[]{reach, raise + 0.10};
            case CHASE:
                return new double[]{reach, reach > 0 ? rest - 0.14 : rest};
            case ATTACK:
                return new double[]{reach + 0.04, raise + 0.05 * Math.sin(t * 14)};
            default:
                return new double[]{reach - 0.02, rest};
        }
    }

    private void drawWalker(Graphics2D g, Zombie.State st, double ph, double t) {
        Color skin = new Color(128, 160, 112);
        Color shirt = new Color(70, 86, 128);
        Color pants = new Color(58, 48, 42);
        double s = Math.sin(ph);
        double bob = Math.abs(s) * 0.012;
        double legL = Math.max(0, s) * 0.03;
        double legR = Math.max(0, -s) * 0.03;

        fill(g, new RoundRectangle2D.Double(-0.135, -0.48, 0.125, 0.48 - legL, 0.04, 0.04), pants);
        fill(g, new RoundRectangle2D.Double(0.010, -0.48, 0.125, 0.48 - legR, 0.04, 0.04), pants);
        fill(g, new RoundRectangle2D.Double(-0.145, -0.020 - legL, 0.135, 0.02, 0.01, 0.01), new Color(30, 26, 24));
        fill(g, new RoundRectangle2D.Double(0.010, -0.020 - legR, 0.135, 0.02, 0.01, 0.01), new Color(30, 26, 24));

        fill(g, new RoundRectangle2D.Double(-0.16, -0.80 - bob, 0.32, 0.34, 0.08, 0.08), shirt);
        // áo rách và vết máu
        fill(g, tri(-0.16, -0.46 - bob, -0.10, -0.46 - bob, -0.13, -0.40 - bob), shirt);
        fill(g, tri(0.00, -0.46 - bob, 0.08, -0.46 - bob, 0.04, -0.39 - bob), shirt);
        fill(g, new Ellipse2D.Double(-0.02, -0.70 - bob, 0.11, 0.09), new Color(120, 28, 28));

        double[] hp = handPose(st, t, -0.50, 0.21, -0.74);
        double swing = Math.sin(ph) * 0.03;
        limb(g, 0.15, -0.76 - bob, hp[0], hp[1] - swing, 0.075, skin);
        limb(g, -0.15, -0.76 - bob, -hp[0], hp[1] + swing, 0.075, skin);
        fill(g, new Ellipse2D.Double(hp[0] - 0.04, hp[1] - swing - 0.04, 0.08, 0.08), skin);
        fill(g, new Ellipse2D.Double(-hp[0] - 0.04, hp[1] + swing - 0.04, 0.08, 0.08), skin);

        double tilt = st == Zombie.State.DETECT ? -0.02 : 0;
        fill(g, new Ellipse2D.Double(-0.085, -1.00 - bob + tilt, 0.17, 0.19), skin);
        fill(g, new Arc2D.Double(-0.085, -1.00 - bob + tilt, 0.17, 0.19, 30, 120, Arc2D.CHORD), new Color(40, 34, 30));
        fill(g, new Ellipse2D.Double(-0.052, -0.93 - bob, 0.030, 0.030), new Color(238, 232, 150));
        fill(g, new Ellipse2D.Double(0.022, -0.93 - bob, 0.030, 0.030), new Color(238, 232, 150));
        fill(g, new Ellipse2D.Double(-0.042, -0.922 - bob, 0.012, 0.014), new Color(20, 20, 20));
        fill(g, new Ellipse2D.Double(0.032, -0.922 - bob, 0.012, 0.014), new Color(20, 20, 20));
        fill(g, new Ellipse2D.Double(-0.030, -0.870 - bob, 0.060, 0.030), new Color(50, 14, 14));
    }

    private void drawRunner(Graphics2D g, Zombie.State st, double ph, double t) {
        Color skin = new Color(196, 192, 104);
        Color shirt = new Color(158, 36, 36);
        Color pants = new Color(44, 44, 54);
        double s = Math.sin(ph * 1.6);
        double bob = Math.abs(s) * 0.018;
        double legL = Math.max(0, s) * 0.06;
        double legR = Math.max(0, -s) * 0.06;

        fill(g, new RoundRectangle2D.Double(-0.085, -0.48, 0.075, 0.48 - legL, 0.03, 0.03), pants);
        fill(g, new RoundRectangle2D.Double(0.010, -0.48, 0.075, 0.48 - legR, 0.03, 0.03), pants);

        fill(g, new RoundRectangle2D.Double(-0.115, -0.80 - bob, 0.23, 0.34, 0.07, 0.07), shirt);
        // áo rách để lộ xương sườn
        fill(g, new RoundRectangle2D.Double(-0.06, -0.66 - bob, 0.12, 0.16, 0.03, 0.03), skin);
        g.setColor(tint(new Color(150, 146, 74)));
        g.setStroke(new BasicStroke(0.008f));
        for (int i = 0; i < 3; i++) {
            g.draw(new Line2D.Double(-0.05, -0.64 + i * 0.04 - bob, 0.05, -0.64 + i * 0.04 - bob));
        }

        double[] hp = handPose(st, t, -0.45, 0.19, -0.76);
        double swing = Math.sin(ph * 1.6) * 0.05;
        limb(g, 0.115, -0.76 - bob, hp[0], hp[1] - swing, 0.05, skin);
        limb(g, -0.115, -0.76 - bob, -hp[0], hp[1] + swing, 0.05, skin);
        for (int side = -1; side <= 1; side += 2) {
            double hx = side * hp[0];
            double hy = hp[1] + side * swing;
            fill(g, tri(hx - 0.04, hy, hx + 0.04, hy, hx, hy + 0.09), skin);
        }

        fill(g, new Ellipse2D.Double(-0.078, -0.99 - bob, 0.156, 0.18), skin);
        // mắt đỏ phát sáng
        fill(g, new Ellipse2D.Double(-0.062, -0.935 - bob, 0.040, 0.026), new Color(255, 40, 30));
        fill(g, new Ellipse2D.Double(0.022, -0.935 - bob, 0.040, 0.026), new Color(255, 40, 30));
        // miệng há
        fill(g, new Ellipse2D.Double(-0.035, -0.885 - bob, 0.070, 0.050), new Color(54, 8, 8));
        fill(g, tri(-0.03, -0.885 - bob, -0.012, -0.885 - bob, -0.021, -0.865 - bob), new Color(240, 236, 220));
        fill(g, tri(0.012, -0.885 - bob, 0.03, -0.885 - bob, 0.021, -0.865 - bob), new Color(240, 236, 220));
    }

    private void drawTank(Graphics2D g, Zombie.State st, double ph, double t) {
        Color skin = new Color(124, 88, 132);
        Color skinDark = new Color(96, 66, 104);
        Color steel = new Color(78, 84, 96);
        Color steelLight = new Color(122, 130, 144);
        Color pants = new Color(44, 40, 52);
        double s = Math.sin(ph * 0.7);
        double bob = Math.abs(s) * 0.010;
        double legL = Math.max(0, s) * 0.02;
        double legR = Math.max(0, -s) * 0.02;

        fill(g, new RoundRectangle2D.Double(-0.275, -0.42, 0.245, 0.42 - legL, 0.06, 0.06), pants);
        fill(g, new RoundRectangle2D.Double(0.030, -0.42, 0.245, 0.42 - legR, 0.06, 0.06), pants);
        fill(g, new RoundRectangle2D.Double(-0.285, -0.035 - legL, 0.265, 0.035, 0.015, 0.015), steel);
        fill(g, new RoundRectangle2D.Double(0.020, -0.035 - legR, 0.265, 0.035, 0.015, 0.015), steel);

        fill(g, new RoundRectangle2D.Double(-0.30, -0.86 - bob, 0.60, 0.48, 0.12, 0.12), skin);
        // giáp ngực
        Path2D.Double plate = new Path2D.Double();
        plate.moveTo(-0.23, -0.84 - bob);
        plate.lineTo(0.23, -0.84 - bob);
        plate.lineTo(0.16, -0.50 - bob);
        plate.lineTo(-0.16, -0.50 - bob);
        plate.closePath();
        fill(g, plate, steel);
        g.setColor(tint(steelLight));
        g.setStroke(new BasicStroke(0.012f));
        g.draw(new Line2D.Double(-0.20, -0.82 - bob, 0.20, -0.82 - bob));
        for (int i = -1; i <= 1; i += 2) {
            fill(g, new Ellipse2D.Double(i * 0.15 - 0.014, -0.80 - bob, 0.028, 0.028), steelLight);
            fill(g, new Ellipse2D.Double(i * 0.10 - 0.014, -0.56 - bob, 0.028, 0.028), steelLight);
        }
        fill(g, new RoundRectangle2D.Double(-0.30, -0.44 - bob, 0.60, 0.05, 0.02, 0.02), new Color(36, 34, 40));

        double[] hp = handPose(st, t, -0.46, 0.39, -0.70);
        double swing = Math.sin(ph * 0.7) * 0.02;
        limb(g, 0.34, -0.76 - bob, hp[0], hp[1] - swing, 0.15, skinDark);
        limb(g, -0.34, -0.76 - bob, -hp[0], hp[1] + swing, 0.15, skinDark);
        fill(g, new Ellipse2D.Double(hp[0] - 0.09, hp[1] - swing - 0.09, 0.18, 0.18), skin);
        fill(g, new Ellipse2D.Double(-hp[0] - 0.09, hp[1] + swing - 0.09, 0.18, 0.18), skin);

        // vai giáp có gai
        fill(g, new Ellipse2D.Double(-0.46, -0.90 - bob, 0.22, 0.17), steel);
        fill(g, new Ellipse2D.Double(0.24, -0.90 - bob, 0.22, 0.17), steel);
        fill(g, tri(-0.42, -0.90 - bob, -0.36, -0.90 - bob, -0.39, -0.97 - bob), steelLight);
        fill(g, tri(0.30, -0.90 - bob, 0.36, -0.90 - bob, 0.33, -0.97 - bob), steelLight);

        // đầu nhỏ lún giữa hai vai
        fill(g, new RoundRectangle2D.Double(-0.080, -1.00 - bob, 0.16, 0.15, 0.05, 0.05), skin);
        fill(g, new Arc2D.Double(-0.085, -1.005 - bob, 0.17, 0.12, 0, 180, Arc2D.CHORD), steel);
        fill(g, new Ellipse2D.Double(-0.055, -0.945 - bob, 0.035, 0.022), new Color(255, 150, 40));
        fill(g, new Ellipse2D.Double(0.020, -0.945 - bob, 0.035, 0.022), new Color(255, 150, 40));
        fill(g, new RoundRectangle2D.Double(-0.045, -0.905 - bob, 0.09, 0.022, 0.01, 0.01), new Color(44, 12, 14));
    }

    private void fill(Graphics2D g, Shape s, Color c) {
        g.setColor(tint(c));
        g.fill(s);
    }

    private void limb(Graphics2D g, double x1, double y1, double x2, double y2, double width, Color c) {
        g.setColor(tint(c));
        g.setStroke(new BasicStroke((float) width, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(new Line2D.Double(x1, y1, x2, y2));
    }

    private static Path2D.Double tri(double x1, double y1, double x2, double y2, double x3, double y3) {
        Path2D.Double p = new Path2D.Double();
        p.moveTo(x1, y1);
        p.lineTo(x2, y2);
        p.lineTo(x3, y3);
        p.closePath();
        return p;
    }

    private Color tint(Color c) {
        Color r = c;
        if (tintFog > 0) {
            r = mix(r, fogColor(), tintFog);
        }
        if (tintRed > 0) {
            r = mix(r, RED_FLASH, tintRed);
        }
        if (tintFlash > 0) {
            r = mix(r, Color.WHITE, tintFlash);
        }
        return r;
    }

    private static Color mix(Color a, Color b, double t) {
        return new Color(
                (int) Math.round(a.getRed() + (b.getRed() - a.getRed()) * t),
                (int) Math.round(a.getGreen() + (b.getGreen() - a.getGreen()) * t),
                (int) Math.round(a.getBlue() + (b.getBlue() - a.getBlue()) * t),
                a.getAlpha());
    }

    /** Thanh máu, nhãn loại và dấu "!" phía trên đầu zombie. */
    private void drawZombieOverhead(Graphics2D g, Zombie z, Draw dr, double t) {
        double hpx = dr.hpx;
        double ratio = Math.max(0, Math.min(1, z.getCurrentHp() / (double) z.getMaxHp()));
        double barW = Math.max(30, Math.min(150, hpx * 0.55));
        if (z.isBoss()) {
            barW = Math.min(230, barW * 1.5);
        }
        double barH = Math.max(4, Math.min(11, hpx * 0.04));
        double bx = dr.sx - barW / 2;
        double by = Math.max(2, dr.fy - hpx - barH - Math.max(8, hpx * 0.05));

        g.setColor(new Color(0, 0, 0, 170));
        g.fill(new RoundRectangle2D.Double(bx - 1.5, by - 1.5, barW + 3, barH + 3, barH, barH));
        g.setColor(hpColor(ratio));
        g.fill(new RoundRectangle2D.Double(bx, by, barW * ratio, barH, barH * 0.8, barH * 0.8));
        g.setColor(new Color(255, 255, 255, 120));
        g.setStroke(new BasicStroke(1f));
        g.draw(new RoundRectangle2D.Double(bx - 1.5, by - 1.5, barW + 3, barH + 3, barH, barH));

        if (hpx > 70) {
            String label = z.isBoss() ? "BOSS" : z.getType().name().substring(0, 1);
            Font f = new Font(Font.SANS_SERIF, Font.BOLD, (int) Math.max(10, Math.min(18, hpx * 0.06)));
            g.setFont(f);
            g.setColor(z.isBoss() ? UiTheme.GOLD : typeColor(z.getType()));
            g.drawString(label, (float) (bx - g.getFontMetrics().stringWidth(label) - 5), (float) (by + barH));
        }
        if (z.getState() == Zombie.State.DETECT) {
            double pulse = 1 + 0.12 * Math.sin(t * 18);
            Font f = new Font(Font.SANS_SERIF, Font.BOLD, (int) Math.max(14, Math.min(60, hpx * 0.20 * pulse)));
            g.setFont(f);
            g.setColor(new Color(255, 80, 60));
            String ex = "!";
            g.drawString(ex, (float) (dr.sx - g.getFontMetrics().stringWidth(ex) / 2.0), (float) (by - barH));
        }
    }

    private static Color typeColor(ZombieType type) {
        switch (type) {
            case RUNNER:
                return new Color(255, 120, 100);
            case TANK:
                return new Color(190, 150, 230);
            default:
                return new Color(170, 220, 150);
        }
    }

    private static Color hpColor(double ratio) {
        if (ratio > 0.5) {
            return new Color(90, 200, 90);
        }
        if (ratio > 0.25) {
            return new Color(232, 196, 60);
        }
        return new Color(226, 62, 54);
    }

    private void drawEdgeArrow(Graphics2D g, boolean left, int count, double nearest, int w, int h) {
        double u = h / 600.0;
        double danger = Math.max(0, Math.min(1, 1 - (nearest - 1.5) / 16.0));
        int alpha = (int) (110 + 140 * danger);
        double x = left ? 10 * u : w - 10 * u;
        double y = h * 0.46;
        double dir = left ? -1 : 1;
        Path2D.Double arrow = tri(x, y - 22 * u, x, y + 22 * u, x + dir * 22 * u, y);
        g.setColor(new Color(235, 60, 50, alpha));
        g.fill(arrow);
        Font f = new Font(Font.SANS_SERIF, Font.BOLD, (int) (18 * u));
        g.setFont(f);
        String s = "x" + count;
        FontMetrics fm = g.getFontMetrics();
        float tx = (float) (left ? x + 26 * u : x - 26 * u - fm.stringWidth(s));
        text(g, s, tx, (float) (y + 6 * u), f, new Color(255, 190, 180, alpha));
    }

    // ---------------------------------------------------------------------
    //  Hiệu ứng zombie chết
    // ---------------------------------------------------------------------

    private void drawDeaths(Graphics2D g) {
        for (DeathFx d : deaths) {
            double k = Math.min(1, d.age / DeathFx.LIFE_MS);
            Placement p = d.placement;
            tintFog = 0.15;
            tintFlash = Math.max(0, 0.6 - k * 1.5);
            double dir = (p.id % 2 == 0) ? 1 : -1;
            double ease = 1 - (1 - k) * (1 - k);
            // Ngã ngửa ra sau: nhìn từ trước thì người ngắn lại dần trên mặt đường
            AffineTransform old = g.getTransform();
            g.translate(p.sx, p.fy);
            g.scale(1, 1 - 0.78 * k * k);
            drawBody(g, p.type, Zombie.State.CHASE, 0, 0, p.hpx, p.phase, 0, dir * ease * 0.35,
                    Math.min(1, 3 * (1 - k)), 9);
            g.setTransform(old);
            tintFog = 0;
            tintFlash = 0;

            drawBlood(g, p.id, p.sx, p.fy - p.hpx * 0.55, p.hpx, k);
        }
    }

    /** Máu văng ra từ (x, y). progress đi từ 0 tới 1; cùng seed thì luôn văng cùng một kiểu. */
    private static void drawBlood(Graphics2D g, int seed, double x, double y, double size, double progress) {
        Random r = new Random(seed * 7919L);
        double ease = 1 - (1 - progress) * (1 - progress);
        g.setColor(new Color(130, 14, 14, (int) (220 * (1 - progress))));
        for (int i = 0; i < 16; i++) {
            double angle = r.nextDouble() * Math.PI * 2;
            double reach = (0.15 + r.nextDouble() * 0.55) * size;
            double px = x + Math.cos(angle) * reach * ease;
            double py = y + Math.sin(angle) * reach * 0.6 * ease + size * 0.4 * progress * progress;
            double radius = Math.max(1.5, size * (0.008 + 0.018 * r.nextDouble()));
            g.fill(new Ellipse2D.Double(px - radius, py - radius, radius * 2, radius * 2));
        }
    }

    // ---------------------------------------------------------------------
    //  Hiệu ứng toàn màn hình, vũ khí
    // ---------------------------------------------------------------------

    private void drawScreenEffects(Graphics2D g, int w, int h) {
        double cxs = w / 2.0;
        double cys = h / 2.0;
        float radius = (float) (Math.max(w, h) * 0.78);

        if (encounter.isSerumActive()) {
            double pulse = 0.5 + 0.5 * Math.sin(animMs / 260.0);
            int a = (int) (50 + 40 * pulse + 80 * serumPulse);
            g.setPaint(new RadialGradientPaint((float) cxs, (float) cys, radius, new float[]{0.5f, 1f},
                    new Color[]{new Color(60, 200, 255, 0), new Color(60, 200, 255, Math.min(255, a))}));
            g.fillRect(0, 0, w, h);
        }
        if (hurt > 0) {
            int a = (int) (Math.min(1, hurt) * 190);
            g.setPaint(new RadialGradientPaint((float) cxs, (float) cys, radius, new float[]{0.3f, 1f},
                    new Color[]{new Color(220, 0, 0, 0), new Color(220, 0, 0, a)}));
            g.fillRect(0, 0, w, h);
        }
        if (healFlash > 0) {
            g.setColor(new Color(60, 230, 120, (int) (70 * healFlash)));
            g.fillRect(0, 0, w, h);
        }
        if (bombFlash > 0) {
            double k = 1 - bombFlash;
            g.setColor(new Color(255, 214, 140, (int) (200 * bombFlash * bombFlash)));
            g.fillRect(0, 0, w, h);
            double r = (0.1 + k * 0.8) * h;
            g.setColor(new Color(255, 240, 200, (int) (200 * bombFlash)));
            g.setStroke(new BasicStroke((float) (6 * bombFlash + 1)));
            g.draw(new Ellipse2D.Double(cxs - r, horizon - r * 0.45, r * 2, r * 0.9));
        }
    }

    private void drawWeapon(Graphics2D g, int w, int h) {
        double u = h / 600.0;
        AffineTransform old = g.getTransform();

        // Tay nhún theo bước chân
        double bob = Math.sin(encounter.getPlayerAdvance() * 4.5) * 6 * u;
        double lift = Math.abs(bob) - swapIn * swapIn * 260 * u;
        if (item == Held.GUN) {
            drawGun(g, w * 0.58 + bob, h - lift, u);
        } else if (item != Held.KNIFE) {
            drawHeldItem(g, w * 0.60 + bob, h - lift, u);
        } else if (slash <= 0) {
            drawKnife(g, w * 0.68 + bob, h - lift, -0.18, u);
        }
        g.setTransform(old);

        // Dao: vung chém từ phải sang trái
        if (slash > 0) {
            double k = 1 - slash;
            double px = w * 0.84;
            double py = h * 1.02;
            double ang = 0.7 - k * 1.9;
            drawKnife(g, px, py, ang, u);
            g.setTransform(old);

            g.setColor(new Color(255, 255, 255, (int) (200 * slash)));
            g.setStroke(new BasicStroke((float) (10 * u * slash + 2), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            double rad = h * 0.62;
            g.draw(new Arc2D.Double(px - rad, py - rad, rad * 2, rad * 2, 90 - Math.toDegrees(ang) - 70,
                    70, Arc2D.OPEN));
        }
    }

    /** Bàn tay cầm dao, xoay quanh cổ tay. Người gọi tự khôi phục transform. */
    private void drawKnife(Graphics2D g, double x, double y, double angle, double u) {
        g.translate(x, y);
        g.rotate(angle);
        g.scale(u * 0.52, u * 0.52);
        g.drawImage(art.knife, -200, -680, null);
    }

    /** Bom, hộp cứu thương hoặc serum đang cầm: ảnh trong balo trên nắm tay. */
    private void drawHeldItem(Graphics2D g, double x, double y, double u) {
        g.translate(x, y);
        g.scale(u, u);
        g.setColor(new Color(36, 40, 48));
        g.fill(poly(-70, 0, 70, 0, 46, -60, -46, -60));
        g.setColor(new Color(188, 142, 112));
        g.fill(new Ellipse2D.Double(-48, -110, 96, 76));
        UiTheme.drawIcon(g, UiTheme.image("inventory/" + item.name() + ".png"), -60, -200, 120);
    }

    /**
     * Hai tay cầm súng, (x, y) là giữa cạnh dưới màn hình của súng. Khi bắn: nòng hất lên, súng lùi về
     * phía người chơi (to ra), khoá nòng bật ra sau, rồi tất cả trở về chỗ cũ.
     */
    private void drawGun(Graphics2D g, double x, double y, double u) {
        double kick = recoil * recoil;
        g.translate(x, y);
        g.scale(u, u);
        AffineTransform rest = g.getTransform();

        g.translate(8 * kick, -20 * kick);
        g.rotate(GUN_TILT + 0.11 * kick);
        double size = GUN_SCALE * (1 + 0.14 * kick);
        g.scale(size, size);
        boolean slideBack = recoil > 0.6;
        // Đầu nòng nằm ở đâu trên màn hình sau khi súng nghiêng và giật, để lửa và khói luôn bám đúng chỗ
        Point2D muzzle = g.getTransform().transform(new Point2D.Double(0, slideBack ? -580 : -555), null);
        AffineTransform fx = new AffineTransform(rest.getScaleX(), 0, 0, rest.getScaleY(), muzzle.getX(), muzzle.getY());
        AffineTransform gun = g.getTransform();
        g.setTransform(fx);
        muzzleFx.drawShells(g);
        g.setTransform(gun);
        g.drawImage(slideBack ? art.gunFired : art.gunReady, -315, -590, null);
        g.setTransform(fx);
        muzzleFx.draw(g);
    }

    private static Path2D.Double poly(double... c) {
        Path2D.Double p = new Path2D.Double();
        p.moveTo(c[0], c[1]);
        for (int i = 2; i + 1 < c.length; i += 2) {
            p.lineTo(c[i], c[i + 1]);
        }
        p.closePath();
        return p;
    }

    // ---------------------------------------------------------------------
    //  HUD
    // ---------------------------------------------------------------------

    private void drawHud(Graphics2D g, int w, int h) {
        double u = h / 600.0;
        double pad = 18 * u;

        // --- Máu người chơi ---
        int maxHp = Math.max(1, encounter.getMaxPlayerHp());
        double hpRatio = Math.max(0, Math.min(1, snapshot.getPlayerHp() / (double) maxHp));
        double bw = 270 * u;
        double bh = 26 * u;
        drawBar(g, pad, pad, bw, bh, hpRatio, UiTheme.hpColor(hpRatio),
                "MÁU", snapshot.getPlayerHp() + " / " + maxHp, u);
        if (hpRatio <= 0.25 && !snapshot.isFinished()) {
            double pulse = 0.5 + 0.5 * Math.sin(System.nanoTime() / 1.2e8);
            g.setColor(new Color(255, 40, 40, (int) (60 + 150 * pulse)));
            g.setStroke(new BasicStroke((float) (2.5 * u)));
            g.draw(new Rectangle2D.Double(pad - 3, pad - 3, bw + 6, bh + 6));
        }

        // --- Tiếng ồn (0..100) ---
        int noise = Math.max(0, Math.min(100, snapshot.getNoiseLevel()));
        double ny = pad + bh + 10 * u;
        drawBar(g, pad, ny, bw, bh, noise / 100.0, noiseColor(noise), "TIẾNG ỒN", String.valueOf(noise), u);

        // --- Vật phẩm ---
        double cy = ny + bh + 10 * u;
        drawChip(g, pad, cy, "3", "BOMB", encounter.getBombCount(), u);
        drawChip(g, pad + 92 * u, cy, "4", "MEDKIT", encounter.getMedkitCount(), u);
        drawChip(g, pad + 184 * u, cy, "5", "SERUM", encounter.getSerumCount(), u);
        if (encounter.isSerumActive()) {
            double sy = cy + 46 * u;
            double ratio = Math.min(1, encounter.getSerumRemainingMs() / 10000.0);
            drawBar(g, pad, sy, bw, bh, ratio, new Color(70, 200, 255), "SERUM",
                    String.format("%.1fs", encounter.getSerumRemainingMs() / 1000.0), u);
        }

        // --- Zombie còn lại ---
        double bxw = 188 * u;
        double bxh = 74 * u;
        double bx = w - pad - bxw;
        UiTheme.drawFrame(g, bx, pad, bxw, bxh, UiTheme.PANEL_GLASS, UiTheme.RED);
        UiTheme.drawIcon(g, UiTheme.image("ui/icon_zombie.png"), (int) (bx + bxw - 62 * u), (int) (pad + 4 * u),
                (int) (50 * u));
        text(g, "ZOMBIE CÒN LẠI", (float) (bx + 14 * u), (float) (pad + 22 * u), font(12 * u), UiTheme.TEXT_DIM);
        String left = String.valueOf(snapshot.getRemainingTotalZombies());
        text(g, left, (float) (bx + 14 * u), (float) (pad + 62 * u), font(40 * u), UiTheme.RED);
        String field = snapshot.getActiveZombies().size() + " đang tới";
        g.setFont(font(13 * u));
        text(g, field, (float) (bx + bxw - 14 * u - g.getFontMetrics().stringWidth(field)),
                (float) (pad + 68 * u), font(12 * u), UiTheme.TEXT_DIM);

        // --- Đạn ---
        double hintY2 = h - pad * 0.7;
        double hintY1 = hintY2 - 17 * u;
        double abh = 66 * u;
        double aby = hintY1 - 18 * u - abh;
        UiTheme.drawFrame(g, pad, aby, 250 * u, abh, UiTheme.PANEL_GLASS, UiTheme.GOLD);
        int ammo = snapshot.getAmmoCount();
        boolean blink = ammo == 0 && (System.nanoTime() / 300_000_000L) % 2 == 0;
        text(g, "ĐẠN", (float) (pad + 14 * u), (float) (aby + 22 * u), font(12 * u), UiTheme.TEXT_DIM);
        text(g, String.valueOf(ammo), (float) (pad + 14 * u), (float) (aby + 58 * u), font(38 * u),
                ammo == 0 ? (blink ? new Color(255, 60, 50) : new Color(150, 60, 56)) : new Color(255, 214, 110));
        int icons = Math.min(ammo, 30);
        for (int i = 0; i < icons; i++) {
            int col = i % 15;
            int row = i / 15;
            double ix = pad + 92 * u + col * 10 * u;
            double iy = aby + 14 * u + row * 24 * u;
            g.setColor(new Color(214, 170, 70));
            g.fill(new RoundRectangle2D.Double(ix, iy + 6 * u, 6.5 * u, 14 * u, 3 * u, 3 * u));
            g.setColor(new Color(240, 220, 160));
            g.fill(new RoundRectangle2D.Double(ix, iy, 6.5 * u, 8 * u, 3 * u, 3 * u));
        }

        // --- Gợi ý phím ---
        Color hint = new Color(220, 224, 232, 150);
        text(g, "SPACE  dùng " + item.label + "     1-5  đổi món     F  đổi súng/dao", (float) pad, (float) hintY1,
                font(12 * u), UiTheme.TEXT);
        text(g, "W / S  tiến, lùi     A / D  xoay     P  tạm dừng     F1  hướng dẫn     - / + / M  âm lượng", (float) pad, (float) hintY2, font(12 * u), hint);
    }

    private static Color noiseColor(int noise) {
        if (noise < 40) {
            return UiTheme.ACCENT;
        }
        return noise < 75 ? UiTheme.DANGER : UiTheme.RED;
    }

    /** Khung kính tối: nhãn và giá trị ở trên, thanh chia đốt ở dưới. */
    private void drawBar(Graphics2D g, double x, double y, double bw, double bh, double ratio, Color fill,
                         String label, String value, double u) {
        UiTheme.drawFrame(g, x, y, bw, bh, UiTheme.PANEL_GLASS, UiTheme.BORDER);
        double barX = x + 78 * u;
        double barW = bw - 152 * u;
        UiTheme.drawSegmentBar(g, barX, y + bh * 0.28, barW, bh * 0.44, ratio, ratio, fill);
        float base = (float) (y + bh * 0.68);
        text(g, label, (float) (x + 10 * u), base, font(12 * u), UiTheme.TEXT_DIM);
        Font valueFont = font(13 * u);
        g.setFont(valueFont);
        int valueWidth = g.getFontMetrics().stringWidth(value);
        text(g, value, (float) (x + bw - 10 * u - valueWidth), base, valueFont, UiTheme.TEXT);
    }

    /** Ô vật phẩm: phím bấm, ảnh trong balo và số lượng. Hết đồ thì mờ đi. */
    private void drawChip(Graphics2D g, double x, double y, String key, String name, int count, double u) {
        boolean has = count > 0;
        double cw = 84 * u;
        double ch = 36 * u;
        boolean holding = item.name().equals(name);
        Color border = has ? UiTheme.ACCENT : UiTheme.BORDER;
        UiTheme.drawFrame(g, x, y, cw, ch, UiTheme.PANEL_GLASS, holding ? UiTheme.GOLD : border);
        Color keyColor = has ? UiTheme.ACCENT : UiTheme.BLOCKED;
        text(g, key, (float) (x + 10 * u), (float) (y + 24 * u), font(16 * u), keyColor);
        if (has) {
            UiTheme.drawIcon(g, UiTheme.image("inventory/" + name + ".png"), (int) (x + 27 * u), (int) (y + 6 * u),
                    (int) (24 * u));
        }
        text(g, "x" + count, (float) (x + 56 * u), (float) (y + 24 * u), font(15 * u),
                has ? UiTheme.TEXT : UiTheme.BLOCKED);
    }

    private static Font font(double size) {
        return UiTheme.font(Font.BOLD, (int) Math.max(8, Math.round(size)));
    }

    private void text(Graphics2D g, String s, float x, float y, Font f, Color c) {
        g.setFont(f);
        g.setColor(new Color(0, 0, 0, Math.min(190, c.getAlpha())));
        g.drawString(s, x + 1.5f, y + 1.5f);
        g.setColor(c);
        g.drawString(s, x, y);
    }

    // ---------------------------------------------------------------------
    //  Lớp phủ PAUSED / VICTORY / DEFEAT
    // ---------------------------------------------------------------------

    private void drawOverlay(Graphics2D g, int w, int h) {
        String title;
        String sub;
        Color color;
        if (snapshot.isFinished()) {
            if (snapshot.isVictory()) {
                title = "CHIẾN THẮNG";
                sub = "Đã dọn sạch zombie trên đường này";
                color = UiTheme.ACCENT;
            } else {
                title = "THẤT BẠI";
                sub = "Bạn đã bị zombie áp đảo";
                color = UiTheme.RED;
            }
        } else if (snapshot.isPaused()) {
            title = "TẠM DỪNG";
            sub = "Nhấn P để chơi tiếp";
            color = UiTheme.TEXT;
        } else {
            return;
        }
        double u = h / 600.0;
        g.setColor(new Color(0, 0, 0, 150));
        g.fillRect(0, 0, w, h);

        double bandH = 150 * u;
        double by = h / 2.0 - bandH / 2;
        g.setPaint(new LinearGradientPaint(0, (float) by, 0, (float) (by + bandH), new float[]{0f, 0.5f, 1f},
                new Color[]{new Color(0, 0, 0, 0), new Color(0, 0, 0, 170), new Color(0, 0, 0, 0)}));
        g.fill(new Rectangle2D.Double(0, by, w, bandH));

        Font tf = UiTheme.font(Font.BOLD, (int) (76 * u));
        g.setFont(tf);
        FontMetrics fm = g.getFontMetrics();
        float tx = (float) ((w - fm.stringWidth(title)) / 2.0);
        float ty = (float) (h / 2.0 + 14 * u);
        text(g, title, tx, ty, tf, color);

        Font sf = UiTheme.font(Font.PLAIN, (int) (22 * u));
        g.setFont(sf);
        fm = g.getFontMetrics();
        text(g, sub, (float) ((w - fm.stringWidth(sub)) / 2.0), (float) (h / 2.0 + 52 * u), sf,
                new Color(230, 232, 240, 220));
    }

    // =====================================================================
    //  Dựng cảnh (chạy một lần)
    // =====================================================================

    private void buildScenery() {
        Random r = new Random(7);
        double phi = -1.35;
        while (phi < 1.35) {
            Tower t = new Tower();
            t.phi = phi;
            t.width = 0.035 + r.nextDouble() * 0.07;
            t.dist = 90 + r.nextDouble() * 80;
            t.height = 10 + r.nextDouble() * 34;
            t.tone = r.nextDouble();
            t.seed = r.nextLong();
            skyline.add(t);
            phi += t.width + r.nextDouble() * 0.01;
        }

        for (int side = -1; side <= 1; side += 2) {
            double z = 3 + (side > 0 ? 3 : 0);
            while (z < 120) {
                Building b = new Building();
                b.side = side;
                b.z0 = z;
                b.z1 = z + 6.0 + r.nextDouble() * 1.5;
                b.height = 8 + r.nextDouble() * 15;
                b.tone = r.nextDouble();
                b.rows = Math.max(1, (int) ((b.height - 3.2) / 3.0));
                b.litMask = r.nextLong() & r.nextLong() | r.nextLong() & r.nextLong();
                buildings.add(b);
                z = b.z1 + 0.8 + r.nextDouble() * 0.6;
            }
        }
        buildings.sort(Comparator.comparingDouble(b -> b.z0));

        for (double[] s : stars) {
            s[0] = (r.nextDouble() - 0.5) * 3.0;
            s[1] = r.nextDouble();
            s[2] = r.nextDouble();
        }
    }

    // =====================================================================
    //  Cấu trúc dữ liệu nhỏ phục vụ vẽ
    // =====================================================================

    /** Các món cầm trên tay, theo thứ tự phím 1-5. Tên trùng tên ảnh trong assets/game/inventory. */
    private enum Held {
        GUN("SÚNG", CombatAction.SHOOT),
        KNIFE("DAO", CombatAction.KNIFE),
        BOMB("BOM", CombatAction.BOMB),
        MEDKIT("HỘP CỨU THƯƠNG", CombatAction.HEAL),
        SERUM("SERUM", CombatAction.USE_SERUM);

        final String label;
        final CombatAction action;

        Held(String label, CombatAction action) {
            this.label = label;
            this.action = action;
        }
    }

    private static final class Tower {
        double phi;
        double width;
        double dist;
        double height;
        double tone;
        long seed;
    }

    private static final class Building {
        int side;
        double z0;
        double z1;
        double height;
        double tone;
        int rows;
        long litMask;
    }

    private static final class Draw {
        final Zombie zombie;
        final double sx;
        final double fy;
        final double hpx;
        final double zp;
        final double distance;

        Draw(Zombie zombie, double sx, double fy, double hpx, double zp, double distance) {
            this.zombie = zombie;
            this.sx = sx;
            this.fy = fy;
            this.hpx = hpx;
            this.zp = zp;
            this.distance = distance;
        }
    }

    /** Vị trí zombie trên màn hình ở khung vẽ gần nhất (dùng để dựng hiệu ứng ngã khi zombie chết). */
    private static final class Placement {
        final int id;
        final ZombieType type;
        final double sx;
        final double fy;
        final double hpx;
        final double phase;
        final boolean boss;

        Placement(int id, ZombieType type, double sx, double fy, double hpx, double phase, boolean boss) {
            this.boss = boss;
            this.id = id;
            this.type = type;
            this.sx = sx;
            this.fy = fy;
            this.hpx = hpx;
            this.phase = phase;
        }
    }

    /** Chữ bay lên rồi mờ dần: lượng máu vừa mất hoặc "HẠ GỤC". */
    private static final class FloatingText {
        static final double LIFE_MS = 900;
        final String text;
        final double x;
        final double y;
        final Color color;
        double age;

        FloatingText(String text, double x, double y, Color color) {
            this.text = text;
            this.x = x;
            this.y = y;
            this.color = color;
        }
    }

    private static final class DeathFx {
        static final double LIFE_MS = 900;
        final Placement placement;
        double age;

        DeathFx(Placement placement) {
            this.placement = placement;
        }
    }

    // =====================================================================
    //  Chạy thử độc lập
    // =====================================================================

    /** Mở cửa sổ mẫu để chạy thử giao diện mà chưa cần GameEngine: 8 zombie, stage 2, 20 đạn... */
    public static void main(String[] args) {
        GameSound.enable();
        SwingUtilities.invokeLater(() -> {
            EncounterRequest request = new EncounterRequest(8, 2, 42L, 100, 20, 2, 2, 1);
            CombatPanel panel = new CombatPanel(new CombatEngine(), request);

            JFrame frame = new JFrame("Combat Demo - 2.5D");
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.setContentPane(panel);
            frame.pack();
            frame.setLocationRelativeTo(null);
            frame.setVisible(true);
            panel.requestFocusInWindow();
        });
    }
}