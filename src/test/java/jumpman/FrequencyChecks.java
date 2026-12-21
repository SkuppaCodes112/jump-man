package jumpman;

import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;

public final class FrequencyChecks {
    private FrequencyChecks() {}

    public static void main(String[] args) throws Exception {
        Path root = Files.createTempDirectory("skupps-stations-");
        checkPadMapping();
        checkRecords(root.resolve("records"));
        checkBossHits();
        checkChangedLevelElements();
        SwingUtilities.invokeAndWait(() -> {
            try {
                checkCampaignAndPractice(root.resolve("play"));
            } catch (ReflectiveOperationException e) {
                throw new AssertionError(e);
            }
        });
        if (args.length > 0 && args[0].equals("--xinput")) {
            var source = Class.forName("jumpman.WindowsGamepad").asSubclass(Gamepad.Source.class)
                    .getDeclaredConstructor().newInstance();
            Gamepad.Sample sample = source.poll();
            System.out.printf("Native XInput poll completed. Controller slot %d.%n", sample.slot());
        }
        System.out.println("Passed map unlocks, old saves, practice records, controller input, and disconnect recovery.");
    }

    private static void checkPadMapping() {
        FakePad input = new FakePad();
        Gamepad pad = new Gamepad(input);
        input.sample = new Gamepad.Sample(0, Gamepad.A, 0, 0, 0);
        check(!pad.poll().pressed(Gamepad.A), "connecting with A held cannot confirm");
        input.set(0);
        pad.poll();
        input.sample = new Gamepad.Sample(0, Gamepad.LEFT, 16000, 12000, 45);
        var frame = pad.poll();
        check(frame.horizontal() == -1 && frame.vertical() == -1, "D-pad overrides the same stick axis");
        check(frame.pressed(Gamepad.X), "the trigger has a fire press");
        input.sample = new Gamepad.Sample(0, Gamepad.X, 9000, 8000, 30);
        frame = pad.poll();
        check(frame.horizontal() == 1 && frame.vertical() == -1 && !frame.pressed(Gamepad.X),
                "stick hysteresis and fire sources avoid repeated presses");
        input.sample = new Gamepad.Sample(0, 0, 4000, 4000, 10);
        check(pad.poll().held() == 0, "drift and released triggers are neutral");
    }

    private static void checkRecords(Path directory) throws Exception {
        Files.createDirectory(directory);
        Files.writeString(directory.resolve("slot-1.properties"),
                "level=3\nlives=2\nscore=900\nlaser=false\nchips=0000\nsentries=\n");
        GameData data = new GameData(directory);
        check(data.unlockedLevel() == 3, "existing campaign saves unlock stations");
        check(!data.recordPractice(4, 100, 500), "locked stations reject records");
        check(data.recordPractice(3, 300, 200) && data.recordPractice(3, 360, 300), "record both practice runs");
        check(data.saveSlot(0, new Game().checkpoint()), "replacement campaign checkpoint saves");
        GameData reloaded = new GameData(directory);
        check(reloaded.unlockedLevel() == 3, "unlock history survives replacing a slot");
        check(reloaded.practiceRecord(3).equals(new GameData.PracticeRecord(300, 300)),
                "fastest clear and best score persist independently");
        check(FrequencyMap.hit(21, 49) == 0 && FrequencyMap.hit(164, 49) == 1
                && FrequencyMap.hit(164, 134) == -1, "map hit targets match the station grid");
    }

    private static void checkBossHits() {
        Game game = new Game();
        for (boolean shockwave : new boolean[]{false, true}) {
            game.startPractice(11);
            game.dismissLevelTitle();
            game.dragon.flames.add(new DragonFight.Flame(game.x - 4, 1, 0, shockwave));
            game.step(new Game.Input(0, 0, false, false, false));
            check(game.screen == Game.Screen.DYING && game.lastHit == (shockwave ? Game.Hit.SHOCKWAVE : Game.Hit.FLAME),
                    "the boss distinguishes fire from the landing wave");
            for (int tick = 0; tick < Game.KNOCKOUT_TICKS; tick++) {
                game.step(new Game.Input(0, 0, false, false, false));
            }
            check(game.screen == Game.Screen.PLAYING && game.hitNoticeUntil > game.tick,
                    "the hit reason stays readable after respawning");
        }
    }

    private static void checkChangedLevelElements() {
        var shortcut = Level.RELAY_WORKS.ladders().getLast();
        Game game = new Game();
        game.startPractice(2);
        game.dismissLevelTitle();
        game.x = shortcut.x();
        for (int i = 0; i < 30; i++) game.step(new Game.Input(0, -1, false, false, false));
        check(game.grounded && game.feet == shortcut.top(), "Relay Works alternate ladder connects both decks");

        game.startPractice(4);
        game.dismissLevelTitle();
        var deck = Level.STATIC_YARD.platforms().get(2);
        game.x = (deck.left() + deck.right()) / 2.0;
        game.feet = deck.y();
        for (int i = 0; i < 54; i++) game.step(new Game.Input(0, 0, false, false, false));
        check(game.grounded && game.collapseAge(2) == 53, "the first cracked deck gives 54 ticks to cross");
        game.step(new Game.Input(0, 0, false, false, false));
        check(!game.grounded, "the cracked deck still drops");

        game.startPractice(8);
        game.dismissLevelTitle();
        for (int i = 0; i < 6; i++) game.step(new Game.Input(-1, 0, false, false, false));
        check(game.hasChip(0) && game.lives == 3, "Ember Relay gives a chip before the ember zone");
    }

    private static void checkCampaignAndPractice(Path directory) throws ReflectiveOperationException {
        GameData data = new GameData(directory);
        Game.Checkpoint campaign = new Game().checkpoint();
        check(data.saveSlot(0, campaign) && data.unlockedLevel() == 1, "new campaign starts with one station");
        FakePad input = new FakePad();
        input.set(0);
        GamePanel panel = new GamePanel(data, ignored -> {}, new Gamepad(input));
        var model = GamePanel.class.getDeclaredField("game");
        model.setAccessible(true);
        Game game = (Game) model.get(panel);
        tick(panel);
        padTap(panel, input, Gamepad.DOWN);
        padTap(panel, input, Gamepad.DOWN);
        padTap(panel, input, Gamepad.A);
        padTap(panel, input, Gamepad.RIGHT);
        padTap(panel, input, Gamepad.A);
        check(!game.practice && game.screen == Game.Screen.TITLE, "the map blocks a locked station");
        padTap(panel, input, Gamepad.LEFT);
        padTap(panel, input, Gamepad.A);
        check(game.practice && game.screen == Game.Screen.LEVEL_TITLE, "A loads a practice station");
        input.set(Gamepad.A);
        tick(panel);
        tick(panel);
        check(game.screen == Game.Screen.PLAYING && game.grounded, "the title-confirm press cannot jump");
        input.set(0);
        tick(panel);
        input.set(Gamepad.A | Gamepad.RIGHT);
        tick(panel);
        check(!game.grounded && game.feet < 181 && game.x > 28, "a fresh controller press jumps right");
        input.sample = Gamepad.Sample.DISCONNECTED;
        tick(panel);
        check(game.screen == Game.Screen.PAUSED, "disconnect pauses a controller-driven run");
        input.set(Gamepad.A);
        tick(panel);
        check(game.screen == Game.Screen.PAUSED, "reconnecting with A down does not resume");
        input.set(0);
        tick(panel);
        padTap(panel, input, Gamepad.A);
        check(game.screen == Game.Screen.PLAYING, "a fresh press resumes");

        clearTower(panel, game);
        check(game.screen == Game.Screen.LEVEL_CLEAR && data.practiceRecord(1) != null,
                "a practice clear records the attempt");
        check(data.unlockedLevel() == 1 && data.loadSlot(0).equals(campaign),
                "practice leaves campaign progress and checkpoints intact");
        padTap(panel, input, Gamepad.A);
        check(game.screen == Game.Screen.TITLE && !game.practice, "practice completion returns to the map");
        panel.loadSlot(0, campaign);
        key(panel, KeyEvent.VK_ENTER);
        clearTower(panel, game);
        check(data.unlockedLevel() == 2, "campaign completion unlocks the next station");

        data.unlockThrough(11);
        check(panel.startPractice(11), "the unlocked boss can be practised");
        key(panel, KeyEvent.VK_ENTER);
        tick(panel);
        game.x = DragonFight.SWITCH_X;
        game.feet = DragonFight.FLOOR;
        game.grounded = true;
        padTap(panel, input, Gamepad.Y);
        check(game.screen == Game.Screen.BRIDGE_COLLAPSE && data.practiceRecord(11) != null,
                "Y works at the bridge switch and records a boss-practice clear");
    }

    private static void clearTower(GamePanel panel, Game game) throws ReflectiveOperationException {
        for (int wait = 0; wait < 60 && !game.grounded; wait++) tick(panel);
        check(game.grounded, "the jump has settled before arranging the clear fixture");
        for (int index = 0; index < Level.SIGNAL_TOWER.chips().size(); index++) {
            Level.Chip chip = Level.SIGNAL_TOWER.chips().get(index);
            game.x = chip.x();
            game.feet = chip.y() + 8;
            game.grounded = true;
            game.invincible = 30;
            tick(panel);
            check(game.hasChip(index), "collected the chip in the clear fixture");
        }
        game.x = Level.SIGNAL_TOWER.exitX();
        game.feet = Level.SIGNAL_TOWER.exitY();
        game.grounded = true;
        tick(panel);
    }

    private static final class FakePad implements Gamepad.Source {
        Gamepad.Sample sample = Gamepad.Sample.DISCONNECTED;

        void set(int buttons) {
            sample = new Gamepad.Sample(0, buttons, 0, 0, 0);
        }

        @Override
        public Gamepad.Sample poll() {
            return sample;
        }
    }

    private static void padTap(GamePanel panel, FakePad input, int buttons) throws ReflectiveOperationException {
        input.set(buttons);
        tick(panel);
        input.set(0);
        tick(panel);
    }

    private static void key(GamePanel panel, int key) {
        for (boolean release : new boolean[]{false, true}) {
            var action = panel.getActionMap().get(KeyStroke.getKeyStroke(key, 0, release));
            action.actionPerformed(new ActionEvent(panel, ActionEvent.ACTION_PERFORMED, "check"));
        }
    }

    private static void tick(GamePanel panel) throws ReflectiveOperationException {
        var next = GamePanel.class.getDeclaredField("nextTick");
        var update = GamePanel.class.getDeclaredMethod("update");
        next.setAccessible(true);
        update.setAccessible(true);
        next.setLong(panel, System.nanoTime());
        update.invoke(panel);
    }

    private static void check(boolean passed, String message) {
        if (!passed) throw new AssertionError(message);
    }
}
