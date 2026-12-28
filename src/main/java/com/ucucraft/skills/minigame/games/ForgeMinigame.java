package com.ucucraft.skills.minigame.games;

import com.ucucraft.skills.minigame.Minigame;
import com.ucucraft.skills.minigame.MinigameResult;
import com.ucucraft.skills.minigame.MinigameSession;
import com.ucucraft.skills.smithing.ForgeRules;
import com.ucucraft.skills.smithing.ForgeRules.Strike;
import com.ucucraft.skills.util.ActionBars;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.sound.Sound;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.configuration.ConfigurationSection;

/**
 * Hammer strikes at an anvil: a marker runs along a bar and a left click strikes. The glowing zone
 * is a good strike, its middle a perfect one. The score is the average of the strikes, 0 to 100.
 */
public final class ForgeMinigame implements Minigame {

    /** Ticks the result of a strike stays on the bar before the next one starts. */
    private static final int PAUSE = 10;
    /** The most a slow connection is made up for, in ticks. */
    private static final int MAX_LAG = 6;

    private static final class State {
        int width;
        List<Integer> zones;
        List<Double> speeds;
        Location from;
        int strike, points, zoneStart, tick, pause, frozen;
        Strike last;

        int zone() {
            return Math.max(1, Math.min(width - 2, zones.get(Math.min(strike, zones.size() - 1)))) | 1;
        }

        double speed() {
            return Math.clamp(speeds.get(Math.min(strike, speeds.size() - 1)), 0.05, 5);
        }
    }

    @Override
    public String id() {
        return "forge";
    }

    @Override
    public void start(MinigameSession session) {
        ConfigurationSection cfg = session.config("minigames.forge");
        State st = new State();
        st.width = Math.max(9, cfg == null ? 25 : cfg.getInt("track-width", 25));
        st.zones = cfg == null ? List.of() : cfg.getIntegerList("zones");
        st.speeds = cfg == null ? List.of() : cfg.getDoubleList("speeds");
        if (st.zones.isEmpty()) st.zones = List.of(7, 5, 5, 3);
        if (st.speeds.isEmpty()) st.speeds = List.of(0.4, 0.45, 0.5, 0.55);
        st.from = session.player().getLocation();
        // The click that opened the game must not count as a strike.
        st.pause = PAUSE;
        session.state(st);
        aim(st);
        session.manager().lang().send(session.player(), "minigame.forge-prompt");
        session.track(session.manager().plugin().getServer().getScheduler()
                .runTaskTimer(session.manager().plugin(), () -> tick(session), 1, 1).getTaskId());
    }

    private static void aim(State st) {
        int first = st.width / 4;
        st.zoneStart = first + ThreadLocalRandom.current().nextInt(Math.max(1, st.width - 1 - st.zone() - first));
        st.tick = 0;
    }

    private void tick(MinigameSession session) {
        State st = (State) session.state();
        Location now = session.player().getLocation();
        if (session.player().isDead() || !now.getWorld().equals(st.from.getWorld()) || now.distanceSquared(st.from) > 9) {
            // Walked away: the strikes not made are missed.
            session.finish(MinigameResult.lose(st.points / st.zones.size()));
            return;
        }
        if (st.pause > 0) {
            if (--st.pause == 0 && st.last != null) {
                st.last = null;
                if (++st.strike >= st.zones.size()) {
                    int score = st.points / st.zones.size();
                    session.finish(score > 0 ? MinigameResult.win(score) : MinigameResult.lose(0));
                    return;
                }
                aim(st);
            }
        } else if (ForgeRules.over(++st.tick, st.speed(), st.width)) {
            land(session, st, Strike.MISS, 0);
        }
        render(session, st);
    }

    @Override
    public void onClick(MinigameSession session) {
        State st = (State) session.state();
        if (st.pause > 0) return;
        // What the player saw left the server one ping ago.
        int seen = st.tick - Math.clamp(Math.round(session.player().getPing() / 50f), 0, MAX_LAG);
        int cell = ForgeRules.cell(seen, st.speed(), st.width);
        land(session, st, ForgeRules.judge(cell, st.zoneStart, st.zone()), cell);
    }

    private void land(MinigameSession session, State st, Strike strike, int cell) {
        st.last = strike;
        st.frozen = cell;
        st.points += strike.points;
        st.pause = PAUSE;
        var player = session.player();
        player.playSound(Sound.sound(Key.key(strike == Strike.MISS ? "block.anvil.land" : "block.anvil.use"), Sound.Source.PLAYER,
                0.5f, strike == Strike.PERFECT ? 1.8f : strike == Strike.GOOD ? 1.3f : 0.6f));
        if (strike != Strike.MISS) {
            var front = player.getEyeLocation().add(player.getLocation().getDirection().multiply(1.2)).subtract(0, 0.4, 0);
            player.getWorld().spawnParticle(strike == Strike.PERFECT ? Particle.LAVA : Particle.CRIT, front, strike == Strike.PERFECT ? 6 : 8, 0.15, 0.1, 0.15, 0.1);
        }
    }

    private void render(MinigameSession session, State st) {
        int marker = st.last != null ? st.frozen : ForgeRules.cell(st.tick, st.speed(), st.width);
        StringBuilder bar = new StringBuilder("<dark_gray>[");
        for (int i = 0; i < st.width; i++) {
            Strike there = ForgeRules.judge(i, st.zoneStart, st.zone());
            if (i == marker) bar.append("<white><bold>◆</bold></white>");
            else bar.append(switch (there) {
                case PERFECT -> "<yellow>▮</yellow>";
                case GOOD -> "<#e8762c>▮</#e8762c>";
                case MISS -> "▬";
            });
        }
        var lang = session.manager().lang();
        String word = st.last == null ? "<gray>" + Math.min(st.strike + 1, st.zones.size()) + "/" + st.zones.size() + "</gray>"
                : lang.plain("minigame.forge-" + st.last.name().toLowerCase(java.util.Locale.ROOT));
        ActionBars.send(session.player(), lang.parse(bar + "]</dark_gray> " + word, Map.of()));
    }
}
