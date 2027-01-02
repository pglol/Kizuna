package net.pglol.katamod;

import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.pglol.kata.Dummy;
import net.pglol.kata.Fighting;
import net.pglol.kata.KataEntities;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Bouts on a mat: the Budokan's, and any event area marked out (see Arenas). Whoever bows on an empty mat
 * chooses the bout on a setup card: the kind, who against (a challenger or bots), best of how many, how
 * long, and how good the bots are. Bowing again after one is a rematch. A story scene or a tournament
 * puts its own on (see stage) and can keep the mat for itself (see hold).
 *  - Kumite (points): eight clear, or ahead at time. It never stops for a point. Everything one string lands
 *    is one score, its best: Yuko (1) a light; Waza-ari (2) a kick to the head, a heavy, a sweep; Ippon (3)
 *    a heavy kick to the head, or anything that puts them down.
 *  - Ippon Shobu: one Ippon, or two Waza-ari.
 *  - Kenka (knockout): a free fight. Beaten down once, you're counted over and get up with a second wind;
 *    the second time it's over.
 *  - Takedown: a free fight, the first to put the other down three times (beaten down counts).
 *  - Oyama no Taisho (king of the hill): the rest line up at the mat's side; the king defends it against
 *    each in turn, first out of the mat (or knocked out) loses; a win is a point and the winner holds the
 *    mat. Most points when the time's up wins.
 *  - Gauntlet: bot after bot, each better than the last, until you're beaten; how many you got through.
 *  - Ransen, the custom game: red against blue, one to five a side (each picks a side while it gathers; bots in the
 *    empty places if they're wanted), or a free for all; health, rounds, the time and off-the-mat as they're set.
 *  - Seizon (survival): everyone on the mat together against whoever comes, and they keep coming; the count's how
 *    many went down. Every tenth, whoever was out is back in.
 * Nobody can lock on to their own side, nor to anyone before a round begins.
 * Best of 3 or 5: each bout is a round; the first to take the majority wins the match.
 *
 * The clock runs only while they fight. Level at time: extra time (encho), the next score has it; still
 * level, whoever has more left. No score: the legs, the arms, the back of the head, someone on the floor.
 * Fouls: only stepping out of the mat (jogai) by yourself; knocked out of it, you've time to come back.
 * The first is a warning, each after it a point to the other. Strikes in a break do nothing, and cost
 * nothing. Nobody is hurt for real: no broken bones, and points bouts are padded.
 *
 * Every bout opens with the bow (rei). Nobody else walks on the mat while it's on (they're eased off
 * it). Fighters are walked to their marks, never snapped there.
 */
public final class Tournament {
    private Tournament() {}

    private static final net.minecraft.util.Identifier MAT_HEALTH = net.minecraft.util.Identifier.of(KataMod.ID, "mat_health");

    static final int WAIT_TICKS = 200, SETUP_TICKS = 40 * 20, LINE_WAIT = 10 * 20;

    enum Phase { IDLE, SETUP, WAITING, LINEUP, READY, FIGHT, BREAK, DONE }

    private static final List<Bout> BOUTS = new ArrayList<>();

    static void areasChanged() {
        List<Bout> keep = new ArrayList<>();
        for (Arenas.Area a : Arenas.all()) {
            Bout b = null;
            for (Bout o : BOUTS) if (o.area.name().equals(a.name()) && o.area.equals(a)) b = o;
            if (b == null) {
                for (Bout o : BOUTS) if (o.area.name().equals(a.name())) o.cleanup();
                b = new Bout(a);
            }
            keep.add(b);
        }
        for (Bout o : BOUTS) if (!keep.contains(o)) o.cleanup();
        BOUTS.clear();
        BOUTS.addAll(keep);
    }

    static void register() {
        if (BOUTS.isEmpty()) areasChanged();
        ServerTickEvents.END_SERVER_TICK.register(s -> {
            if (BOUTS.isEmpty()) areasChanged();
            for (Bout b : new ArrayList<>(BOUTS)) b.tick(s);
        });
        ServerPlayNetworking.registerGlobalReceiver(BoutNet.Choose.ID, (payload, ctx) -> {
            for (Bout b : BOUTS) b.chosen(ctx.player(), payload);
        });
        ServerPlayNetworking.registerGlobalReceiver(BoutNet.Side.ID, (payload, ctx) -> {
            for (Bout b : BOUTS) b.sideChosen(ctx.player(), payload.side());
        });
        Fighting.LANDED.add(Tournament::landed);
        // (a brawl's bots really go down: they fall as anyone beaten does)
        Fighting.spare = e -> {
            Bout b = boutOf(e);
            return b != null && !(b.melee() && e instanceof Dummy);
        };
        Fighting.softness = e -> {
            Bout b = boutOf(e);
            return b == null ? 1 : b.phase != Phase.FIGHT ? 0 : b.points() ? 0.6 : b.mode == BoutNet.KNOCKOUT || b.mode == BoutNet.TAKEDOWN ? 1.4 : 1;
        };
        // A finisher only where it'd really be the end of it: in a bout, the last of it; never on your own side.
        net.pglol.kata.Finisher.may = (by, t) -> {
            Bout b = boutOf(t);
            if (b != boutOf(by)) return false;
            if (b == null) return !(by instanceof Dummy d && d.friendly(t)) && !(t instanceof Dummy o && o.friendly(by));
            if (b.phase != Phase.FIGHT) return false;
            if (b.melee()) return !b.sameTeam(by, t);
            Bout.Fighter f = b.of(t);
            return f != null && (b.mode != BoutNet.TAKEDOWN || f.downs >= 2) && (b.mode != BoutNet.KNOCKOUT || f.winds > 0);
        };
        net.pglol.kata.Courtesy.BOWED.add(e -> {
            if (e instanceof ServerPlayerEntity p) for (Bout b : new ArrayList<>(BOUTS)) if (b.phase == Phase.IDLE && b.onMat(p)) b.bowed(p);
        });
        ServerLivingEntityEvents.ALLOW_DEATH.register((e, src, amount) -> {
            Bout b = boutOf(e);
            if (b == null) return true;
            if (b.melee() && e instanceof Dummy) {
                b.brawlOut(e, "is knocked out");
                return true;
            }
            e.setHealth(1);
            Bout.Fighter f = b.of(e);
            if (b.melee()) b.brawlOut(e, "is knocked out");
            else if (f != null && b.phase == Phase.FIGHT) b.knockedOut(f);
            return false;
        });
        // A brawl's teams: no hurting your own side.
        ServerLivingEntityEvents.ALLOW_DAMAGE.register((victim, src, amount) -> {
            Bout b = boutOf(victim);
            return b == null || !b.melee() || !(src.getAttacker() instanceof LivingEntity a) || !b.sameTeam(a, victim);
        });
        BoutCommand.register();
        CommandRegistrationCallback.EVENT.register((d, reg, env) -> d.register(CommandManager.literal("tapout").executes(c -> {
            ServerPlayerEntity p = c.getSource().getPlayerOrThrow();
            Bout b = boutOf(p);
            if (b != null && b.melee() && b.phase == Phase.FIGHT) { // (out, and out of the rounds after it)
                b.roster.remove(p);
                b.brawlOut(p, "taps out");
                b.tellSides(false);
                return 1;
            }
            Bout.Fighter f = b == null ? null : b.of(p);
            if (f == null || b.phase == Phase.DONE) {
                c.getSource().sendFeedback(() -> Text.literal("You're not in a bout."), false);
                return 0;
            }
            b.finish(b.other(f), "Kiken", f.name() + " taps out.");
            return 1;
        })));
    }

    // ---- a bout put on by something else: a story scene, a tournament's bracket

    /** How a bout is fought: the kind (BoutNet's one against one kinds), best of 1, 3 or 5, minutes. */
    public record Rules(int mode, int bestOf, int minutes) { }

    /** How it came out: who won (null: a draw), who lost, how, the last round's score and how long it was fought. */
    public record Result(LivingEntity winner, LivingEntity loser, String how, int akaScore, int aoScore, int akaRounds, int aoRounds, int seconds) { }

    static Bout mat(String area) {
        for (Bout b : BOUTS) if (b.area.name().equals(area)) return b;
        return null;
    }

    /**
     * These two, on that mat (any area, see Arenas), by those rules: walked to their marks, the bow, the fight; done hears
     * how it came out once the mat's clear again (so it can put the next one straight on). Players or NPCs, either side:
     * an NPC brought here is left standing after, not cleared away. False: no such mat, or it's busy.
     */
    public static boolean stage(String area, LivingEntity aka, LivingEntity ao, Rules r, java.util.function.Consumer<Result> done) {
        Bout b = mat(area);
        if (b == null || b.world == null || aka == ao || aka.getWorld() != b.world || ao.getWorld() != b.world
            || r.mode() == BoutNet.KOTH || r.mode() == BoutNet.GAUNTLET || r.mode() == BoutNet.BRAWL || r.mode() == BoutNet.SURVIVAL) return false;
        if (b.phase == Phase.SETUP || b.phase == Phase.WAITING) b.cleanup();
        if (b.phase != Phase.IDLE) return false;
        b.mode = r.mode();
        b.bestOf = r.bestOf() >= 5 ? 5 : r.bestOf() >= 3 ? 3 : 1;
        b.boutTicks = MathHelper.clamp(r.minutes(), 1, 5) * 60 * 20;
        b.whenDone = done;
        b.guests.add(aka);
        b.guests.add(ao);
        b.begin(b.world, aka, ao);
        return true;
    }

    /** Keep a mat for something (a scene, a lesson, a tournament between bouts): nobody can start one of their own on it. */
    public static boolean hold(String area, boolean kept) {
        Bout b = mat(area);
        if (b == null) return false;
        b.kept = kept;
        if (kept && (b.phase == Phase.SETUP || b.phase == Phase.WAITING)) b.cleanup();
        return true;
    }

    static Bout boutOf(LivingEntity e) {
        for (Bout b : BOUTS) if (b.fighting(e)) return b;
        return null;
    }

    static boolean fighting(LivingEntity e) {
        return boutOf(e) != null;
    }

    static void landed(LivingEntity by, LivingEntity t, Fighting.Move m, Fighting.Part part, float power, boolean down) {
        Bout b = boutOf(by);
        if (b != null && b == boutOf(t)) b.landed(by, t, m, part, power, down);
    }

    static String nameOf(LivingEntity e) {
        return e instanceof ServerPlayerEntity ? e.getName().getString() : e.hasCustomName() ? e.getCustomName().getString() : "the bot";
    }

    /** One mat's bouts. */
    static final class Bout {
        final Arenas.Area area;
        final double cx, cz;
        final int y;
        final boolean alongX;
        final Vec3d akaMark, aoMark;
        final float akaYaw, aoYaw;

        Bout(Arenas.Area a) {
            area = a;
            cx = (a.x0() + a.x1() + 1) / 2.0;
            cz = (a.z0() + a.z1() + 1) / 2.0;
            y = a.y();
            alongX = a.x1() - a.x0() >= a.z1() - a.z0();
            double off = MathHelper.clamp((alongX ? a.x1() - a.x0() : a.z1() - a.z0()) / 4.0, 2, 3.5);
            akaMark = alongX ? new Vec3d(cx - off, y, cz) : new Vec3d(cx, y, cz - off);
            aoMark = alongX ? new Vec3d(cx + off, y, cz) : new Vec3d(cx, y, cz + off);
            akaYaw = alongX ? -90 : 0;
            aoYaw = alongX ? 90 : 180;
        }

        // ---- the settings, chosen on the card

        int mode = BoutNet.OFFICIAL, bestOf = 1, boutTicks = 3 * 60 * 20, level = 1;
        boolean bots;

        // ---- state

        static final class Fighter {
            final LivingEntity e;
            final boolean bot;
            final String side;
            int score, fouls, still, rounds, downs;
            /** Ippon shobu's halves; the string they're scoring in (its best so far, when it last landed); last struck; second winds had. */
            int halves, stringPts, stringAt = -1000, struckAt = -1000, winds;
            /** Ticks off the mat on their feet; the health they had going into a break (held there: no healing in it). */
            int offTicks;
            float hpHold = -1;
            boolean bowed;

            Fighter(LivingEntity e, boolean bot, String side) {
                this.e = e;
                this.bot = bot;
                this.side = side;
            }

            String name() {
                return bot ? nameOf(e) : e.getName().getString();
            }
        }

        Phase phase = Phase.IDLE;
        /** Put on by something else (see stage): who's told how it came out, and who isn't ours to clear away. */
        private java.util.function.Consumer<Result> whenDone;
        private final Set<LivingEntity> guests = new HashSet<>();
        private Result result;
        private boolean kept;
        /** Ticks fought this round, and into extra time (0: not in it). */
        private int clock, extra;
        /** Being counted over, and when it began. */
        private Fighter counted;
        private int countAt;
        private int until, started, setupAt, waitStart, kothStart, lineAt, botBowAt, gauntletWins;
        private Fighter aka, ao;
        private VillagerEntity ref;
        private ServerPlayerEntity chooser, waiting;
        private final List<LivingEntity> line = new ArrayList<>();
        private final java.util.Map<LivingEntity, Integer> points = new java.util.LinkedHashMap<>();
        private LivingEntity king;
        private HonorEvent rei;
        private boolean kothOver;
        /** Fought just now: they step off the mat before they can be matched again. */
        private final Set<UUID> resting = new HashSet<>();
        /** Walks to marks in progress: who, from, to, facing (from, to), start tick, ticks. */
        private final List<Object[]> glides = new ArrayList<>();

        boolean fighting(LivingEntity e) {
            if (melee()) {
                for (Member m : brawl) if (m.e == e && !m.out) return true;
                return false;
            }
            return (aka != null && aka.e == e) || (ao != null && ao.e == e);
        }

        // ---- the brawl (ransen): teams of players and bots together on the mat

        static final class Member {
            final LivingEntity e;
            final int team;
            final boolean bot;
            boolean out;

            Member(LivingEntity e, int team, boolean bot) {
                this.e = e;
                this.team = team;
                this.bot = bot;
            }
        }

        private final List<Member> brawl = new ArrayList<>();
        /** 0: two teams, 1: everyone on the mat against whoever comes (survival), 2: free for all. */
        private int brawlTeams, gatherUntil;
        private final List<ServerPlayerEntity> gathered = new ArrayList<>();

        /** A custom game: places a side, health (1: as they are), bots in the empty places, off the mat is out; rounds each has. */
        private final int[] size = {2, 2}, teamRounds = new int[2];
        private float health = 1;
        private boolean fill = true, ringOut = true;
        private int roundsHad;
        /** Who's picked (or been given) which side, kept from round to round; everyone who was in it; who set it up. */
        private final java.util.Map<UUID, Integer> sides = new java.util.HashMap<>();
        private final List<ServerPlayerEntity> roster = new ArrayList<>();
        private ServerPlayerEntity host;
        /** Survival: how many they've put down, the most anyone has on this mat, when the next of them comes. */
        private int downed, most, nextAt;

        boolean melee() {
            return mode == BoutNet.BRAWL || mode == BoutNet.SURVIVAL;
        }

        private int on(int side) {
            int n = 0;
            for (ServerPlayerEntity p : gathered) if (sides.getOrDefault(p.getUuid(), 0) == side) n++;
            return n;
        }

        /** In it, on whichever side has more room (if there is any). */
        private void gather(ServerPlayerEntity p) {
            if (mode == BoutNet.BRAWL && brawlTeams == 0) {
                int red = size[0] - on(0), blue = size[1] - on(1);
                if (red <= 0 && blue <= 0) {
                    if (world.getServer().getTicks() % 40 == 0) p.sendMessage(Text.literal("Both sides are full."), true);
                    return;
                }
                // (with their own party, as long as there's room)
                int with = -1;
                for (ServerPlayerEntity q : gathered) if (with < 0 && Party.same(p.getUuid(), q.getUuid())) with = sides.getOrDefault(q.getUuid(), 0);
                sides.put(p.getUuid(), with == 0 && red > 0 ? 0 : with == 1 && blue > 0 ? 1 : red >= blue ? 0 : 1);
            } else if (gathered.size() >= 8) return;
            gathered.add(p);
        }

        /** The host's party, wherever they've got to: asked along, and put on the mat if they'll come. */
        private void call(ServerPlayerEntity p) {
            for (ServerPlayerEntity q : Party.mates(p)) {
                if (gathered.contains(q) || boutOf(q) != null || !q.isAlive() || q.isSpectator() || net.pglol.katamod.story.Waking.in(q)) continue;
                int secs = Math.max(6, (gatherUntil - world.getServer().getTicks()) / 20);
                Talk.soft(q, p, nameOf(p), "Your party's going on the mat.", List.of("I'm in.", "Not this time."), secs * 20, i -> {
                    if (i != 0 || phase != Phase.LINEUP || host != p || q.isRemoved() || q.hasVehicle()) return;
                    q.teleport(world, p.getX(), y, p.getZ(), p.getYaw(), 0); // (onto it beside them: gathered like anybody who steps on)
                });
            }
        }

        void sideChosen(ServerPlayerEntity p, int side) {
            if (phase != Phase.LINEUP || mode != BoutNet.BRAWL || brawlTeams != 0 || !gathered.contains(p)) return;
            if (side == 2) {
                if (p == host) gatherUntil = world.getServer().getTicks();
                return;
            }
            if (side < 0 || side > 1 || sides.getOrDefault(p.getUuid(), 0) == side) return;
            if (on(side) >= size[side]) p.sendMessage(Text.literal("That side is full."), true);
            else sides.put(p.getUuid(), side);
            lobby();
        }

        private void lobby() {
            if (mode != BoutNet.BRAWL || brawlTeams != 0) return;
            String[] names = {"", ""};
            for (ServerPlayerEntity p : gathered) {
                int t = sides.getOrDefault(p.getUuid(), 0);
                names[t] += (names[t].isEmpty() ? "" : ",") + nameOf(p);
            }
            int secs = Math.max(0, gatherUntil - world.getServer().getTicks()) / 20;
            for (ServerPlayerEntity p : gathered) if (ServerPlayNetworking.canSend(p, BoutNet.Lobby.ID))
                ServerPlayNetworking.send(p, new BoutNet.Lobby(true, names[0], names[1], size[0], size[1], sides.getOrDefault(p.getUuid(), 0), p == host, secs));
        }

        private static void lobbyOff(ServerPlayerEntity p) {
            if (ServerPlayNetworking.canSend(p, BoutNet.Lobby.ID)) ServerPlayNetworking.send(p, new BoutNet.Lobby(false, "", "", 0, 0, 0, false, 0));
        }

        /** Everyone in it told who's with them; and, till it's begun, that there's nobody to lock on to. */
        private void tellSides(boolean notYet) {
            for (Member m : brawl) {
                if (!m.bot && !roster.contains(m.e)) { // (tapped out)
                    letGo(m.e);
                    continue;
                }
                List<Integer> with = new ArrayList<>();
                for (Member o : brawl) if (o != m && o.team == m.team && (o.bot || roster.contains(o.e))) with.add(o.e.getId());
                tell(m.e, notYet, with, brawlTeams == 0 && m.team == 1);
            }
        }

        /** It's begun: each on whoever's nearest of the others. */
        private void lockNearest() {
            for (Member m : brawl) {
                if (m.out || m.bot) continue;
                LivingEntity best = null;
                for (Member o : brawl) if (!o.out && o.team != m.team && (best == null || o.e.squaredDistanceTo(m.e) < best.squaredDistanceTo(m.e))) best = o.e;
                if (best != null) focus(m.e, best.getId());
            }
        }

        boolean sameTeam(LivingEntity a, LivingEntity b) {
            int ta = -1, tb = -2;
            for (Member m : brawl) {
                if (m.e == a) ta = m.team;
                if (m.e == b) tb = m.team;
            }
            return ta == tb;
        }

        private static final String[] TEAM = {"RED", "BLUE"};

        private void brawlTick(ServerWorld w, int now) {
            switch (phase) {
                case LINEUP -> {
                    // Gathering: anyone stepping on in the next few seconds is in it.
                    for (ServerPlayerEntity p : w.getPlayers(p -> onMat(p) && p.isAlive() && !p.isSpectator() && !gathered.contains(p))) gather(p);
                    gathered.removeIf(p -> {
                        boolean gone = p.isRemoved() || p.squaredDistanceTo(cx, y, cz) > 24 * 24;
                        if (gone) lobbyOff(p);
                        return gone;
                    });
                    if (gathered.isEmpty()) {
                        cleanup();
                        return;
                    }
                    if (!gathered.contains(host)) host = gathered.get(0);
                    if (now >= gatherUntil) startBrawl(w, now);
                    else if (now % 10 == 0) {
                        scoreboard(w);
                        lobby();
                    }
                }
                case READY -> {
                    for (Member m : brawl) if (m.e instanceof Dummy d) d.calm();
                    if (now >= until) {
                        phase = Phase.FIGHT;
                        started = now;
                        nextAt = now;
                        tellSides(false);
                        lockNearest();
                        call(w, "始め", "HAJIME", mode == BoutNet.SURVIVAL ? "They keep coming. How many?" : brawlTeams == 2 ? "Last one standing" : "Last team standing", 0, false);
                    }
                }
                case FIGHT -> {
                    for (Member m : brawl) {
                        if (m.out) continue;
                        boolean gone = m.e.isRemoved() || !m.e.isAlive() || m.e.getWorld() != w || (m.e instanceof ServerPlayerEntity p && (p.isDisconnected() || p.isSpectator()));
                        if (gone) {
                            m.out = true;
                            continue;
                        }
                        if (!onMat(m.e) && (m.e.isOnGround() || m.e.getY() < y - 0.1)) {
                            if (!m.bot && (mode == BoutNet.SURVIVAL || !ringOut)) {
                                // Back in; against a crowd it costs them.
                                if (gliding(m.e)) continue;
                                if (mode == BoutNet.SURVIVAL) m.e.setHealth(Math.max(1.5f, m.e.getHealth() - m.e.getMaxHealth() * 0.12f));
                                place(m.e, new Vec3d(cx, y, cz), m.e.getYaw());
                                continue;
                            }
                            if (m.bot && mode == BoutNet.BRAWL && !ringOut) {
                                snap(m.e, new Vec3d(cx, y, cz), m.e.getYaw());
                                continue;
                            }
                            brawlOut(m.e, "is off the mat");
                            return;
                        }
                        // The bots go for whoever's nearest on another side.
                        if (m.bot && m.e instanceof Dummy d && now % 10 == 0) {
                            LivingEntity best = null;
                            double bd = 1e9;
                            for (Member o : brawl)
                                if (!o.out && o.team != m.team && o.e.squaredDistanceTo(d) < bd) {
                                    bd = o.e.squaredDistanceTo(d);
                                    best = o.e;
                                }
                            if (best != null) d.engage(best, 40);
                        }
                    }
                    if (now % 10 == 0) scoreboard(w);
                    if (mode == BoutNet.SURVIVAL) {
                        survival(w, now);
                        return;
                    }
                    java.util.Set<Integer> teams = new HashSet<>();
                    for (Member m : brawl) if (!m.out) teams.add(m.team);
                    if (teams.size() <= 1) finishBrawl(w, teams.isEmpty() ? -1 : teams.iterator().next());
                    else if (now - started > boutTicks) finishBrawl(w, -1);
                }
                case DONE -> {
                    if (now >= until) {
                        if (mode == BoutNet.BRAWL && !matchOver) nextBrawlRound(w, now);
                        else cleanup();
                    }
                }
                default -> { }
            }
        }

        /** They come one after another, more of them at once the longer it goes, and better; every tenth down, whoever's out is back in. */
        private void survival(ServerWorld w, int now) {
            int up = 0, bots = 0;
            LivingEntity like = null;
            for (Member m : brawl) {
                if (m.out) continue;
                if (m.bot) bots++;
                else {
                    up++;
                    like = m.e;
                }
            }
            if (up == 0) {
                phase = Phase.DONE;
                matchOver = true;
                until = now + 120;
                for (Member m : brawl) if (m.e instanceof Dummy d && !m.out) d.calm();
                for (Member m : brawl) if (!m.bot) letGo(m.e);
                boolean best = downed > most;
                most = Math.max(most, downed);
                call(w, downed + "人", downed + " DOWN", best ? "The most anyone's put down on this mat" : "This mat's best is " + most, 0, false);
                for (Member m : brawl) if (m.e instanceof ServerPlayerEntity sp) {
                    Shop.add(sp, area.credits(5 * downed));
                    Shop.xp(sp, 20 + 4 * downed);
                }
                return;
            }
            brawl.removeIf(m -> m.bot && m.out && m.e.isRemoved());
            int players = 0;
            for (Member m : brawl) if (!m.bot) players++;
            int atOnce = Math.min(8, 1 + players + downed / 6);
            if (bots >= atOnce || now < nextAt) return;
            nextAt = now + Math.max(14, 36 - downed / 2);
            // In over the edge, on a side nobody's stood at.
            Vec3d at = null;
            double far = -1;
            for (int i = 0; i < 6; i++) {
                double a = w.getRandom().nextDouble() * Math.PI * 2, rx = (area.x1() - area.x0()) / 2.0 - 0.6, rz = (area.z1() - area.z0()) / 2.0 - 0.6;
                Vec3d p = new Vec3d(cx + MathHelper.clamp(Math.cos(a) * rx * 1.4, -rx, rx), y, cz + MathHelper.clamp(Math.sin(a) * rz * 1.4, -rz, rz));
                double d = 1e9;
                for (Member m : brawl) if (!m.out) d = Math.min(d, m.e.squaredDistanceTo(p));
                if (d > far) {
                    far = d;
                    at = p;
                }
            }
            int lvl = MathHelper.clamp(level - 1 + downed / 8 + (w.getRandom().nextInt(4) == 0 ? 1 : 0), 0, 3);
            Dummy d = spawnBot(w, at, like, lvl);
            var hp = d.getAttributeInstance(net.minecraft.entity.attribute.EntityAttributes.GENERIC_MAX_HEALTH);
            if (hp != null) hp.setBaseValue(like.getMaxHealth() * (0.4 + 0.03 * Math.min(20, downed))); // (a crowd: each goes down quicker than one alone would)
            d.setHealth(d.getMaxHealth());
            d.side = "mat-1";
            brawl.add(new Member(d, 1, true));
        }

        /** They're nobody's side any more: no colour, no one they can't lock on to, their own health. */
        private static void letGo(LivingEntity e) {
            tell(e, false, List.of());
            var hp = e.getAttributeInstance(net.minecraft.entity.attribute.EntityAttributes.GENERIC_MAX_HEALTH);
            if (hp != null) hp.removeModifier(MAT_HEALTH);
            e.setHealth(Math.min(e.getHealth(), e.getMaxHealth()));
        }

        /** The same people, the same sides, again. */
        private void nextBrawlRound(ServerWorld w, int now) {
            gathered.clear();
            for (ServerPlayerEntity p : roster) if (!p.isRemoved() && !p.isDisconnected() && p.getWorld() == w && !p.isSpectator() && p.squaredDistanceTo(cx, y, cz) < 32 * 32) gathered.add(p);
            if (gathered.isEmpty()) {
                cleanup(); // (while it still knows who was in it: they've to be told)
                return;
            }
            for (Member m : brawl) {
                if (m.bot) m.e.discard();
                else if (!gathered.contains(m.e)) letGo(m.e);
            }
            brawl.clear();
            startBrawl(w, now);
        }

        private void startBrawl(ServerWorld w, int now) {
            brawl.clear();
            List<ServerPlayerEntity> ps = new ArrayList<>(gathered);
            gathered.clear();
            LivingEntity like = ps.get(0);
            int n = ps.size();
            roster.clear();
            roster.addAll(ps);
            for (ServerPlayerEntity p : ps) lobbyOff(p);
            matchOver = false;
            switch (brawlTeams) {
                case 1 -> {
                    for (ServerPlayerEntity p : ps) brawl.add(new Member(p, 0, false));
                }
                case 2 -> {
                    for (int i = 0; i < n; i++) brawl.add(new Member(ps.get(i), i, false));
                    for (int i = n; i < Math.min(8, fill ? Math.max(2, size[0] + size[1]) : 2); i++) brawl.add(new Member(spawnBot(w, aoMark, like, level), i, true));
                }
                default -> {
                    int[] count = new int[2];
                    for (ServerPlayerEntity p : ps) {
                        int t = sides.getOrDefault(p.getUuid(), 0);
                        brawl.add(new Member(p, t, false));
                        count[t]++;
                    }
                    // Bots in the empty places; or, if they're not wanted, only so there's somebody there at all.
                    for (int t = 0; t < 2; t++)
                        for (int k = count[t]; k < (fill ? size[t] : 1); k++) {
                            Dummy d = spawnBot(w, t == 0 ? akaMark : aoMark, like, level);
                            d.side = "mat-" + t;
                            brawl.add(new Member(d, t, true));
                        }
                }
            }
            for (Member m : brawl) {
                var hp = m.e.getAttributeInstance(net.minecraft.entity.attribute.EntityAttributes.GENERIC_MAX_HEALTH);
                if (hp != null) {
                    hp.removeModifier(MAT_HEALTH);
                    if (health != 1) hp.addTemporaryModifier(new net.minecraft.entity.attribute.EntityAttributeModifier(MAT_HEALTH, health - 1, net.minecraft.entity.attribute.EntityAttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
                }
                m.e.setHealth(m.e.getMaxHealth());
                if (m.e instanceof Dummy d) d.calm();
            }
            // Out to their places: the two sides at the two ends; a free for all round a ring.
            int[] k = new int[8], of = new int[2];
            for (Member m : brawl) if (m.team < 2) of[m.team]++;
            for (int i = 0; i < brawl.size(); i++) {
                Member m = brawl.get(i);
                Vec3d at;
                float yaw;
                if (brawlTeams == 2) {
                    double a = Math.PI * 2 * i / brawl.size(), rad = Math.min(5.5, Math.min(area.x1() - area.x0(), area.z1() - area.z0()) / 2.0 - 1);
                    at = new Vec3d(cx + Math.cos(a) * rad, y, cz + Math.sin(a) * rad);
                    yaw = (float) Math.toDegrees(Math.atan2(-(cx - at.x), cz - at.z));
                } else {
                    int j = k[m.team]++;
                    Vec3d base = m.team == 0 ? akaMark : aoMark;
                    double spread = (j - (of[m.team] - 1) / 2.0) * 1.7;
                    at = alongX ? base.add(0, 0, spread) : base.add(spread, 0, 0);
                    yaw = m.team == 0 ? akaYaw : aoYaw;
                }
                place(m.e, at, yaw);
            }
            started = now;
            phase = Phase.READY;
            until = now + 70;
            tellSides(true);
            String what = switch (brawlTeams) {
                case 1 -> n == 1 ? "Alone, against all of them" : n + " of you, against all of them";
                case 2 -> brawl.size() + " in, one comes out";
                default -> of[0] + " against " + of[1] + (bestOf > 1 ? "  ·  round " + (roundsHad + 1) + "  ·  " + teamRounds[0] + " - " + teamRounds[1] : "");
            };
            call(w, mode == BoutNet.SURVIVAL ? "生存" : "乱戦", mode == BoutNet.SURVIVAL ? "SEIZON" : "RANSEN", what, 0, false);
        }

        /** Out of the brawl: knocked out, or off the mat. Players off to the side; bots gone. */
        void brawlOut(LivingEntity e, String why) {
            for (Member m : brawl) {
                if (m.e != e || m.out) continue;
                m.out = true;
                if (m.bot) {
                    if (e.getHealth() > 0) e.discard(); // (beaten, it falls and goes in its own time)
                    if (mode == BoutNet.SURVIVAL) {
                        downed++;
                        if (downed % 10 == 0) backIn();
                        scoreboard(world);
                        return;
                    }
                } else {
                    e.setHealth(e.getMaxHealth());
                    int i = 0;
                    for (Member o : brawl) if (o.out && !o.bot) i++;
                    place(e, linePos(i - 1), lineYaw());
                    focus(e, -1);
                }
                call(world, "退場", "OUT", nameOf(e) + " " + why, brawlTeams == 2 ? 3 : m.team == 0 ? 1 : 2, true);
                return;
            }
        }

        /** Ten more down: everyone who'd gone out is stood up again, half fresh; everyone else gets their breath. */
        private void backIn() {
            boolean any = false;
            for (Member m : brawl) {
                if (m.bot) continue;
                if (m.out) {
                    if (!roster.contains(m.e) || m.e.isRemoved()) continue;
                    m.out = false;
                    any = true;
                    m.e.setHealth(m.e.getMaxHealth() * 0.5f);
                    place(m.e, new Vec3d(cx, y, cz), m.e.getYaw());
                } else m.e.setHealth(Math.min(m.e.getMaxHealth(), m.e.getHealth() + m.e.getMaxHealth() * 0.25f));
            }
            call(world, downed + "人", downed + " DOWN", any ? "Everyone's back in" : "A breath, and more of them", 1, false);
        }

        private void finishBrawl(ServerWorld w, int team) {
            phase = Phase.DONE;
            until = w.getServer().getTicks() + 90;
            roundsHad++;
            if (team >= 0 && team < 2) teamRounds[team]++;
            int need = bestOf / 2 + 1;
            matchOver = brawlTeams == 2 || bestOf <= 1 || teamRounds[0] >= need || teamRounds[1] >= need || roundsHad >= bestOf + 2; // (draws: it doesn't go on for ever)
            if (!matchOver) {
                for (Member m : brawl) if (m.e instanceof Dummy d && !m.out) d.calm();
                call(w, "勝ち", team < 0 ? "NOBODY'S ROUND" : TEAM[team] + "'S ROUND", teamRounds[0] + " - " + teamRounds[1], team + 1, false);
                return;
            }
            for (Member m : brawl) if (!m.bot) letGo(m.e); // (it's over: no sides from here)
            if (brawlTeams == 0 && bestOf > 1) team = teamRounds[0] == teamRounds[1] ? -1 : teamRounds[0] > teamRounds[1] ? 0 : 1;
            for (Member m : brawl) if (m.e instanceof Dummy d && !m.out) d.calm();
            String who;
            if (team < 0) who = "Time, and nobody's won it";
            else if (brawlTeams == 2) {
                LivingEntity last = null;
                for (Member m : brawl) if (!m.out && m.team == team) last = m.e;
                who = (last == null ? "Someone" : nameOf(last)) + " is the last one standing";
            } else who = (brawlTeams == 1 ? (team == 0 ? "The fighters" : "The bots") : TEAM[team]) + " take it";
            call(w, "勝負あり", "SHOBU ARI", who, team == 0 ? 1 : team == 1 ? 2 : 0, false);
            for (Member m : brawl)
                if (m.e instanceof ServerPlayerEntity sp) {
                    boolean won = m.team == team;
                    Shop.add(sp, area.credits(won ? 45 : 10));
                    Shop.xp(sp, won ? 60 : 25);
                }
            w.playSound(null, cx, y, cz, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundCategory.PLAYERS, 0.8f, 1f);
        }

        Fighter of(Entity e) {
            return aka != null && aka.e == e ? aka : ao != null && ao.e == e ? ao : null;
        }

        Fighter other(Fighter f) {
            return f == aka ? ao : aka;
        }

        boolean onMat(Entity e) {
            double x = e.getX(), z = e.getZ(), ey = e.getY();
            return e.getWorld() == world && x >= area.x0() && x < area.x1() + 1 && z >= area.z0() && z < area.z1() + 1 && ey >= y - 0.5 && ey < y + 4;
        }

        private ServerWorld world;
        private int seq;
        private String cKanji = "", cRomaji = "", cSub = "";
        private int cSide;
        private boolean cMinor;

        private void call(ServerWorld w, String kanji, String romaji, String sub, int side, boolean minor) {
            seq++;
            cKanji = kanji;
            cRomaji = romaji;
            cSub = sub;
            cSide = side;
            cMinor = minor;
            if (ref != null && !minor) {
                ref.swingHand(net.minecraft.util.Hand.MAIN_HAND);
            }
            if (!minor) w.playSound(null, cx, y, cz, SoundEvents.BLOCK_NOTE_BLOCK_BELL.value(), SoundCategory.PLAYERS, 0.9f, romaji.startsWith("YAME") ? 0.8f : 1.2f);
            scoreboard(w);
        }

        private int left(int now) {
            if (mode == BoutNet.SURVIVAL) return phase == Phase.FIGHT ? (now - started) / 20 : 0; // (how long they've lasted)
            if (mode == BoutNet.BRAWL) return Math.max(0, boutTicks - (phase == Phase.FIGHT ? now - started : 0)) / 20;
            if (mode == BoutNet.KOTH && kothStart > 0) return Math.max(0, boutTicks - (now - kothStart)) / 20;
            return aka == null ? 0 : Math.max(0, extra > 0 ? EXTRA - extra : boutTicks - clock) / 20;
        }

        private void scoreboard(ServerWorld w) {
            int ph = switch (phase) { case IDLE -> 0; case WAITING -> 1; case READY -> 2; case FIGHT -> 3; case BREAK -> 4; case DONE -> 5; case SETUP -> 6; case LINEUP -> 7; };
            int now = w.getServer().getTicks();
            int wait = phase == Phase.LINEUP && !line.isEmpty() ? Math.max(0, LINE_WAIT - (now - lineAt)) / 20 : 0;
            StringBuilder ln = new StringBuilder();
            for (LivingEntity e : line) {
                if (ln.length() > 0) ln.append(',');
                ln.append(nameOf(e)).append(':').append(points.getOrDefault(e, 0));
            }
            int akaS = aka == null ? 0 : mode == BoutNet.KOTH ? points.getOrDefault(aka.e, 0) : mode == BoutNet.TAKEDOWN ? aka.downs : mode == BoutNet.GAUNTLET ? gauntletWins : mode == BoutNet.SUDDEN ? aka.halves : aka.score;
            int aoS = ao == null ? 0 : mode == BoutNet.KOTH ? points.getOrDefault(ao.e, 0) : mode == BoutNet.TAKEDOWN ? ao.downs : mode == BoutNet.SUDDEN ? ao.halves : ao.score;
            String akaN = aka != null ? aka.name() : phase == Phase.LINEUP && king != null ? nameOf(king) : phase == Phase.SETUP && chooser != null ? nameOf(chooser) : "";
            String aoN = ao == null ? "" : ao.name();
            if (melee()) {
                // Who's still in, a side each (or, a free for all, how many are left).
                int[] in = new int[2];
                int left = 0;
                for (Member m : brawl) if (!m.out) {
                    left++;
                    if (m.team < 2) in[m.team]++;
                }
                if (phase == Phase.LINEUP) {
                    akaN = mode == BoutNet.SURVIVAL ? "SEIZON" : "RANSEN";
                    aoN = gathered.size() + " IN";
                    wait = Math.max(0, gatherUntil - now) / 20;
                } else if (brawlTeams == 2) {
                    akaN = "FREE FOR ALL";
                    aoN = left + " LEFT";
                    akaS = aoS = 0;
                } else if (mode == BoutNet.SURVIVAL) {
                    akaN = in[0] + "";
                    aoN = in[1] + "";
                    akaS = downed;
                    aoS = most;
                } else {
                    akaN = "RED";
                    aoN = "BLUE";
                    akaS = in[0];
                    aoS = in[1];
                }
            }
            for (ServerPlayerEntity p : w.getPlayers()) {
                if (p.squaredDistanceTo(cx, y, cz) > 48 * 48) continue;
                if (!ServerPlayNetworking.canSend(p, BoutNet.Bout.ID)) continue;
                int you = aka != null && aka.e == p ? 1 : ao != null && ao.e == p ? 2 : 0;
                if (melee() && brawlTeams == 0) for (Member m : brawl) if (m.e == p) you = m.team + 1;
                ServerPlayNetworking.send(p, new BoutNet.Bout(ph, akaN, aoN, akaS, aoS,
                    aka == null ? 0 : aka.fouls, ao == null ? 0 : ao.fouls, left(now), you, seq, cKanji, cRomaji, cSub, cSide, cMinor, wait,
                    mode, hp(aka), hp(ao), ln.toString(), aka == null ? melee() ? teamRounds[0] : 0 : aka.rounds, ao == null ? melee() ? teamRounds[1] : 0 : ao.rounds, bestOf));
            }
        }

        private static int hp(Fighter f) {
            return f == null ? 0 : Math.round(100 * Math.max(0, f.e.getHealth()) / Math.max(1, f.e.getMaxHealth()));
        }

        // ---- setting it up

        private void setup(ServerPlayerEntity p, int now) {
            unprompt();
            phase = Phase.SETUP;
            chooser = p;
            setupAt = now;
            if (ServerPlayNetworking.canSend(p, BoutNet.Setup.ID)) ServerPlayNetworking.send(p, new BoutNet.Setup(true, area.botsOnly()));
            else chosen(p, new BoutNet.Choose(BoutNet.OFFICIAL, 1, 1, 3, 1, 2, 2, 100, true, true));
        }

        private void unprompt() {
            if (world != null) for (ServerPlayerEntity p : world.getServer().getPlayerManager().getPlayerList()) prompt(p, false);
        }

        private void closeSetup() {
            if (chooser != null && ServerPlayNetworking.canSend(chooser, BoutNet.Setup.ID)) ServerPlayNetworking.send(chooser, new BoutNet.Setup(false, false));
        }

        void chosen(ServerPlayerEntity p, BoutNet.Choose c) {
            if (phase != Phase.SETUP || p != chooser) return;
            ServerWorld w = (ServerWorld) p.getWorld();
            int now = w.getServer().getTicks();
            int m = c.mode();
            if (m < 0 || m > BoutNet.SURVIVAL || !onMat(p)) {
                resting.add(p.getUuid());
                chooser = null;
                phase = Phase.IDLE;
                scoreboard(w);
                return;
            }
            mode = m;
            bots = c.bots() == 1 || area.botsOnly() || m == BoutNet.GAUNTLET;
            bestOf = m == BoutNet.KOTH || m == BoutNet.GAUNTLET || m == BoutNet.SURVIVAL ? 1 : c.rounds() == 5 ? 5 : c.rounds() == 3 ? 3 : 1;
            boutTicks = MathHelper.clamp(c.minutes(), 1, 5) * 60 * 20;
            level = MathHelper.clamp(c.level(), 0, 3);
            chooser = null;
            gauntletWins = 0;
            if (melee()) {
                brawlTeams = mode == BoutNet.SURVIVAL ? 1 : c.bots() == 2 ? 2 : 0;
                size[0] = MathHelper.clamp(c.red(), 1, 5);
                size[1] = MathHelper.clamp(c.blue(), 1, 5);
                health = mode == BoutNet.SURVIVAL ? 1 : MathHelper.clamp(c.health(), 50, 300) / 100f;
                fill = c.fill();
                ringOut = c.ringOut();
                teamRounds[0] = teamRounds[1] = roundsHad = downed = 0;
                sides.clear();
                roster.clear();
                gathered.clear();
                host = p;
                gather(p);
                gatherUntil = now + (mode == BoutNet.BRAWL && brawlTeams == 0 ? 600 : 160);
                phase = Phase.LINEUP;
                call(w, mode == BoutNet.SURVIVAL ? "生存" : "乱戦", mode == BoutNet.SURVIVAL ? "SEIZON" : "RANSEN", "Step onto the mat to join in", 0, true);
                call(p);
                lobby();
                return;
            }
            if (mode == BoutNet.KOTH) {
                line.clear();
                points.clear();
                king = p;
                points.put(p, 0);
                kothStart = 0;
                phase = Phase.LINEUP;
                lineAt = now;
                if (bots) for (int i = 0; i < 3; i++) joinLine(w, spawnBot(w, linePos(i), p, level + (i == 2 ? 1 : 0)), now);
                call(w, "お山の大将", "OYAMA NO TAISHO", bots ? "The line is formed" : "Step onto the mat to join the line", 0, true);
                return;
            }
            if (bots) {
                begin(w, p, spawnBot(w, aoMark, p, mode == BoutNet.GAUNTLET ? 0 : level));
                return;
            }
            phase = Phase.WAITING;
            waiting = p;
            waitStart = now;
            scoreboard(w);
        }

        private static final String[] LEVEL = {"Kata bot (shodan)", "Kata bot", "Kata bot (expert)", "Kata bot (master)"};

        private Dummy spawnBot(ServerWorld w, Vec3d at, LivingEntity like, int lvl) {
            Dummy bot = new Dummy(KataEntities.DUMMY, w);
            bot.refreshPositionAndAngles(at.x, at.y, at.z, aoYaw, 0);
            bot.setCustomName(Text.literal(LEVEL[MathHelper.clamp(lvl, 0, 3)]));
            bot.setHome(BlockPos.ofFloored(at));
            bot.ring = new net.minecraft.util.math.Box(area.x0() + 1.6, y - 2, area.z0() + 1.6, area.x1() - 0.6, y + 6, area.z1() - 0.6); // (nobody's walked off it by being outfought)
            bot.respawn = false; // the bout's: gone with the bout
            bot.skill = MathHelper.clamp(lvl, 0, 3);
            // A real fighter, with your health.
            bot.mortal = true;
            if (like != null) {
                var hp = bot.getAttributeInstance(net.minecraft.entity.attribute.EntityAttributes.GENERIC_MAX_HEALTH);
                if (hp != null) hp.setBaseValue(like.getMaxHealth());
                bot.setHealth(like.getMaxHealth());
            }
            w.spawnEntity(bot);
            return bot;
        }

        /** Two bots, to watch. */
        boolean exhibition(int levelA, int levelB, Rules r) {
            if (phase != Phase.IDLE || world == null) return false;
            mode = r.mode();
            Dummy a = spawnBot(world, akaMark, null, levelA), b = spawnBot(world, aoMark, null, levelB);
            b.setCustomName(Text.literal(b.getCustomName().getString() + " II"));
            boolean on = stage(area.name(), a, b, r, null);
            guests.clear(); // (ours: gone with the bout)
            if (!on) {
                a.discard();
                b.discard();
                mode = BoutNet.OFFICIAL;
            }
            return on;
        }

        /** Where the line stands: along one side of the mat, just off it. */
        private Vec3d linePos(int i) {
            return alongX ? new Vec3d(cx - 4 + i * 1.6, y, area.z0() - 1.2) : new Vec3d(area.x0() - 1.2, y, cz - 4 + i * 1.6);
        }

        private float lineYaw() {
            return alongX ? 0 : -90;
        }

        private void joinLine(ServerWorld w, LivingEntity e, int now) {
            if (line.contains(e) || e == king) return;
            if (line.isEmpty()) lineAt = now;
            line.add(e);
            points.putIfAbsent(e, 0);
            place(e, linePos(line.size() - 1), lineYaw());
            scoreboard(w);
        }

        private void standLine() {
            for (int i = 0; i < line.size(); i++) {
                LivingEntity e = line.get(i);
                if (e instanceof Dummy d) {
                    d.calm();
                    Vec3d at = linePos(i);
                    // Walked there (it's off the mat, in the crowd's view: no curtain for a bot finding its place).
                    if (d.squaredDistanceTo(at) > 0.5 && !gliding(d)) {
                        if (d.squaredDistanceTo(at) > 64) snap(d, at, lineYaw());
                        else d.setHome(BlockPos.ofFloored(at)); // it walks back to its spot by itself
                    } else if (d.squaredDistanceTo(at) <= 0.5) d.setYaw(lineYaw());
                }
            }
        }

        // ---- the tick

        void tick(MinecraftServer server) {
            ServerWorld w = Arenas.world(server, area);
            if (w == null) return;
            world = w;
            int now = server.getTicks();
            glide(now);
            resting.removeIf(id -> {
                ServerPlayerEntity p = server.getPlayerManager().getPlayer(id);
                return p == null || !onMat(p);
            });
            if (phase == Phase.IDLE && now % 100 == 0) {
                var box = new net.minecraft.util.math.Box(area.x0() - 2, y - 2, area.z0() - 2, area.x1() + 3, y + 5, area.z1() + 3);
                for (Dummy d : w.getEntitiesByClass(Dummy.class, box, d -> d.hasCustomName() && d.getCustomName().getString().startsWith("Kata bot") && !d.respawn)) d.discard();
                for (VillagerEntity v : w.getEntitiesByClass(VillagerEntity.class, box.expand(2), v -> v != ref && v.hasCustomName() && "Referee".equals(v.getCustomName().getString()))) v.discard();
            }
            if (phase == Phase.READY || phase == Phase.FIGHT || phase == Phase.BREAK) keepOff(w);
            if (melee() && phase != Phase.IDLE && phase != Phase.SETUP) {
                brawlTick(w, now);
                return;
            }
            switch (phase) {
                case IDLE, WAITING -> lookForFighters(w, now);
                case SETUP -> {
                    if (chooser == null || chooser.isRemoved() || !onMat(chooser) || now - setupAt > SETUP_TICKS) {
                        closeSetup();
                        if (chooser != null) resting.add(chooser.getUuid());
                        chooser = null;
                        phase = Phase.IDLE;
                        scoreboard(w);
                    } else if (now % 20 == 0) scoreboard(w);
                }
                case LINEUP -> lineup(w, now);
                case READY, BREAK -> {
                    if (!present(w)) return;
                    hold();
                    // A break is a pause, not a rest: nobody comes out of it with more than they went in with.
                    if (phase == Phase.BREAK)
                        for (Fighter f : new Fighter[] {aka, ao}) if (f.hpHold > 0 && f.e.getHealth() > f.hpHold) f.e.setHealth(f.hpHold);
                    if (counted != null) count(w, now);
                    if (mode == BoutNet.KOTH) standLine();
                    if (phase == Phase.READY && rei != null) {
                        for (Fighter f : new Fighter[] {aka, ao}) {
                            if (!f.bot || rei.bowed(f.e)) continue;
                            Fighter o = other(f);
                            if (botBowAt == 0 && rei.bowed(o.e)) botBowAt = now + 12;
                            if ((botBowAt != 0 && now >= botBowAt) || now >= until - 45) net.pglol.kata.Courtesy.bow(f.e);
                        }
                    }
                    if (now >= until) {
                        if (rei != null) {
                            rei.close();
                            rei = null;
                        }
                        boolean first = aka.score + ao.score + aka.fouls + ao.fouls + aka.downs + ao.downs + clock == 0 && phase == Phase.READY;
                        boolean ready = phase == Phase.READY;
                        phase = Phase.FIGHT;
                        for (Fighter f : new Fighter[] {aka, ao}) {
                            tell(f.e, false, List.of());
                            if (ready) focus(f.e, other(f).e.getId());
                            f.hpHold = -1;
                            f.offTicks = 0;
                            if (f.bot && f.e instanceof Dummy d) d.rest(Math.max(8, 28 - 6 * level) + w.getRandom().nextInt(16));
                        }
                        if (!first) call(w, "続けて始め", "TSUZUKETE HAJIME", "Carry on", 0, false);
                        else call(w, startKanji(), startCall(), startSub(), 0, false);
                    }
                }
                case FIGHT -> fight(w, now);
                case DONE -> {
                    if (mode == BoutNet.KOTH) standLine();
                    if (now >= until) {
                        if (mode == BoutNet.KOTH && kothStart > 0 && !kothOver) nextRound(w, now);
                        else if (nextMatchRound(w)) { }
                        else cleanup();
                    }
                }
            }
        }

        private String startKanji() {
            return switch (mode) {
                case BoutNet.SUDDEN -> "一本勝負";
                default -> "始め";
            };
        }

        private String startCall() {
            String r = bestOf > 1 ? " · ROUND " + (aka.rounds + ao.rounds + 1) : "";
            return switch (mode) {
                case BoutNet.OFFICIAL -> "KUMITE HAJIME" + r;
                case BoutNet.SUDDEN -> "IPPON SHOBU HAJIME" + r;
                case BoutNet.GAUNTLET -> "HAJIME · BOUT " + (gauntletWins + 1);
                default -> "HAJIME" + r;
            };
        }

        private String startSub() {
            return switch (mode) {
                case BoutNet.OFFICIAL -> "Eight points clear, or ahead at time";
                case BoutNet.SUDDEN -> "One ippon, or two waza-ari";
                case BoutNet.KNOCKOUT -> "You get one second wind";
                case BoutNet.TAKEDOWN -> "Put them down three times";
                case BoutNet.GAUNTLET -> "As long as you can last";
                default -> "Out of the mat loses";
            };
        }

        private void fight(ServerWorld w, int now) {
            if (!present(w)) return;
            if (now % 10 == 0) scoreboard(w);
            if (mode == BoutNet.KOTH) {
                standLine();
                if (kothTimeUp(w, now)) return;
                for (Fighter f : new Fighter[] {aka, ao}) {
                    if (f.bot && f.e instanceof Dummy d && now % 10 == 0) d.engage(other(f).e, 40);
                    if (!onMat(f.e) && (f.e.isOnGround() || f.e.getY() < y - 0.1)) {
                        round(w, other(f), f, nameOf(f.e) + " is off the mat.");
                        return;
                    }
                }
                return;
            }
            clock++;
            if (mode != BoutNet.GAUNTLET && extra > 0 ? ++extra > EXTRA : mode != BoutNet.GAUNTLET && clock >= boutTicks) {
                Fighter win = ahead(extra > 0);
                if (win != null) finish(win, "Time", extra > 0 || mode == BoutNet.KNOCKOUT ? win.name() + " has more left." : "Time is up.");
                else if (extra > 0) draw(w);
                else {
                    extra = 1;
                    call(w, "延長", "ENCHO", mode == BoutNet.TAKEDOWN ? "Level: the next one down loses" : "Level: the next score has it", 0, false);
                }
                return;
            }
            if (mode != BoutNet.GAUNTLET && extra == 0 && boutTicks - clock == 15 * 20) call(w, "あとしばらく", "ATO SHIBARAKU", "Fifteen seconds", 3, true);
            for (Fighter f : new Fighter[] {aka, ao}) {
                if (f.bot && f.e instanceof Dummy d && now % 10 == 0) d.engage(other(f).e, 40);
                // Off the mat: never while they're flying or down (thrown, knocked, slammed: the fight goes on
                // and they get up where they landed). On their feet off it: a bot walks itself back on; a free
                // fight only resets if someone stays off (6 s); points bouts call jogai after a second off.
                boolean down = !f.e.isOnGround() || (f.e instanceof Dummy dd && dd.down() > 0) || net.pglol.kata.Fighting.lying(f.e, 40, 20);
                if (!onMat(f.e) && !down) f.offTicks++;
                else if (onMat(f.e)) f.offTicks = 0;
                boolean driven = now - f.struckAt < 60 || f.e instanceof Dummy; // (knocked out of it, not walked out)
                if (f.offTicks > (points() ? driven ? 80 : 25 : 120)) {
                    f.offTicks = 0;
                    if (points() && !driven) jogai(w, f);
                    else {
                        breakAndReset(w, 40);
                        call(w, "場外", "JOGAI", "Back to the marks", 3, true);
                    }
                    return;
                }
                if (f.offTicks > 0 && f.offTicks % 40 == 0 && f.e instanceof ServerPlayerEntity sp)
                    sp.sendMessage(Text.literal("Back onto the mat"), true);
                if (f.e instanceof ServerPlayerEntity p && p.isSneaking() && p.getVelocity().horizontalLengthSquared() < 0.002) {
                    if (++f.still >= 60) {
                        finish(other(f), "Kiken", f.name() + " taps out.");
                        return;
                    }
                } else f.still = 0;
            }
        }

        /** Anyone not in the bout is eased off the mat while it's on (the line waits beside it). */
        private void keepOff(ServerWorld w) {
            for (ServerPlayerEntity p : w.getPlayers(p -> onMat(p) && !fighting(p) && !p.isSpectator() && !p.isCreative())) {
                Vec3d to = p.getPos().subtract(cx, p.getY(), cz).multiply(1, 0, 1);
                Vec3d out = to.lengthSquared() < 1e-3 ? new Vec3d(1, 0, 0) : to.normalize();
                p.setVelocity(out.x * 0.35, Math.max(p.getVelocity().y, 0.05), out.z * 0.35);
                p.velocityModified = true;
                if (w.getServer().getTicks() % 40 == 0) p.sendMessage(Text.literal("A bout is on: off the mat."), true);
            }
        }

        // ---- king of the hill

        private void lineup(ServerWorld w, int now) {
            if (king == null || king.isRemoved() || !king.isAlive() || (king instanceof ServerPlayerEntity kp && kp.isDisconnected())) {
                endKoth(w, "The king left.");
                return;
            }
            for (ServerPlayerEntity p : w.getPlayers(p -> onMat(p) && p != king && p.isAlive() && !p.isSpectator() && !line.contains(p))) joinLine(w, p, now);
            line.removeIf(e -> e.isRemoved() || !e.isAlive() || e.squaredDistanceTo(cx, y, cz) > 20 * 20);
            standLine();
            if (kothStart > 0 && kothTimeUp(w, now)) return;
            if (line.isEmpty()) {
                if (now % 20 == 0) scoreboard(w);
                return;
            }
            int wait = bots && kothStart == 0 ? 60 : kothStart == 0 ? LINE_WAIT : 30;
            if (now - lineAt >= wait) {
                if (kothStart == 0) kothStart = now;
                LivingEntity next = line.remove(0);
                begin(w, king, next);
            } else if (now % 10 == 0) scoreboard(w);
        }

        private boolean kothTimeUp(ServerWorld w, int now) {
            if (kothStart == 0 || now - kothStart < boutTicks) return false;
            LivingEntity best = null;
            int top = -1;
            boolean tie = false;
            for (var en : points.entrySet()) {
                if (en.getValue() > top) {
                    top = en.getValue();
                    best = en.getKey();
                    tie = false;
                } else if (en.getValue() == top) tie = true;
            }
            if (best == null || tie) endKoth(w, "Time: level at the top.");
            else {
                final LivingEntity champion = best;
                endKoth(w, nameOf(champion) + " holds the hill with " + top + (top == 1 ? " point." : " points."));
                if (champion instanceof ServerPlayerEntity sp) {
                    Shop.add(sp, area.credits(60));
                    Shop.xp(sp, 80);
                }
            }
            return true;
        }

        private void endKoth(ServerWorld w, String why) {
            kothOver = true;
            phase = Phase.DONE;
            until = w.getServer().getTicks() + 100;
            for (LivingEntity e : points.keySet()) if (e instanceof ServerPlayerEntity sp) Shop.add(sp, area.credits(10 + 6 * points.getOrDefault(e, 0)));
            call(w, "勝負あり", "SHOBU ARI", why, 0, false);
            w.playSound(null, cx, y, cz, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundCategory.PLAYERS, 0.8f, 1f);
        }

        private void round(ServerWorld w, Fighter win, Fighter lose, String why) {
            points.merge(win.e, 1, Integer::sum);
            king = win.e;
            lose.e.setHealth(lose.e.getMaxHealth());
            win.e.setHealth(win.e.getMaxHealth());
            if (!lose.e.isRemoved() && lose.e.isAlive() && lose.e.squaredDistanceTo(cx, y, cz) < 20 * 20) {
                line.add(lose.e);
                place(lose.e, linePos(line.size() - 1), lineYaw());
            }
            // The king lets go of the one who's out (the next one's who they'll lock on to).
            focus(win.e, -1);
            phase = Phase.DONE;
            kothOver = false;
            until = w.getServer().getTicks() + 50;
            hold();
            call(w, "勝ち", (win == aka ? "AKA" : "AO") + " NO KACHI", why + " A point to " + nameOf(win.e), win == aka ? 1 : 2, false);
        }

        private void nextRound(ServerWorld w, int now) {
            aka = ao = null;
            phase = Phase.LINEUP;
            lineAt = now;
            if (king != null) place(king, akaMark, akaYaw);
            scoreboard(w);
        }

        /** Extra time (ticks). */
        static final int EXTRA = 45 * 20;

        boolean points() {
            return mode == BoutNet.OFFICIAL || mode == BoutNet.SUDDEN;
        }

        /** Who's ahead, or null: on the score, or (byHealth) on what they've left. */
        private Fighter ahead(boolean byHealth) {
            int a = byHealth || mode == BoutNet.KNOCKOUT ? hp(aka) - 100 * aka.winds : mode == BoutNet.TAKEDOWN ? aka.downs : mode == BoutNet.SUDDEN ? aka.halves * 100 + aka.score : aka.score;
            int b = byHealth || mode == BoutNet.KNOCKOUT ? hp(ao) - 100 * ao.winds : mode == BoutNet.TAKEDOWN ? ao.downs : mode == BoutNet.SUDDEN ? ao.halves * 100 + ao.score : ao.score;
            return a > b ? aka : b > a ? ao : null;
        }

        /** Nothing left. */
        void knockedOut(Fighter f) {
            if (phase != Phase.FIGHT) return;
            ServerWorld w = (ServerWorld) f.e.getWorld();
            if (mode == BoutNet.KOTH) round(w, other(f), f, nameOf(f.e) + " is knocked out.");
            else if (mode == BoutNet.TAKEDOWN) {
                floor(f);
                f.e.setHealth(f.e.getMaxHealth() * 0.6f);
                takenDown(w, other(f), f);
            } else if (mode == BoutNet.KNOCKOUT && f.winds == 0) {
                // Down, and counted over; up again with a second wind.
                f.winds = 1;
                floor(f);
                counted = f;
                countAt = w.getServer().getTicks();
                other(f).hpHold = other(f).e.getHealth();
                f.hpHold = -1;
                phase = Phase.BREAK;
                until = countAt + 90;
                hold();
                call(w, "倒れた", "DOWN", f.name() + " is down", f == aka ? 2 : 1, false);
            } else finish(other(f), "Knockout", f.name() + " is knocked out.");
        }

        private void floor(Fighter f) {
            Vec3d away = f.e.getPos().subtract(other(f).e.getPos()).multiply(1, 0, 1);
            away = away.lengthSquared() < 1e-4 ? new Vec3d(1, 0, 0) : away.normalize();
            Fighting.knockdown(f.e, away.multiply(0.3).add(0, 0.26, 0));
        }

        private static final String[] COUNT = {"一", "二", "三"}, COUNTED = {"ICHI", "NI", "SAN"};

        private void count(ServerWorld w, int now) {
            int t = now - countAt - 26;
            if (t >= 0 && t % 18 == 0 && t / 18 < 3) call(w, COUNT[t / 18], COUNTED[t / 18], "", 0, false);
            if (now < until) return;
            counted.e.setHealth(counted.e.getMaxHealth() * 0.4f);
            counted = null;
        }

        private void takenDown(ServerWorld w, Fighter a, Fighter b) {
            a.downs++;
            if (a.downs >= 3 || extra > 0) finish(a, "Takedown", a.name() + (extra > 0 ? " puts them down first." : " put them down three times."));
            else call(w, "倒し", "TAOSHI · " + a.downs, a.name() + " puts " + b.name() + " down", a == aka ? 1 : 2, false);
        }

        // ---- bowing onto it: a bout set up, or the last one again

        /** The last bout's people and settings, while it can still be asked for again. */
        private record Again(int mode, int bestOf, int ticks, int level, boolean bots, List<UUID> who, int until) { }

        private Again again;
        private final Set<UUID> bowedAgain = new HashSet<>(), prompted = new HashSet<>();

        private void prompt(ServerPlayerEntity p, boolean on) {
            if (on ? prompted.add(p.getUuid()) : prompted.remove(p.getUuid())) net.pglol.kata.Courtesy.ask(p, on);
        }

        void bowed(ServerPlayerEntity p) {
            if (kept || p.isSpectator()) return;
            int now = world.getServer().getTicks();
            if (again == null || now > again.until || !again.who.contains(p.getUuid())) {
                setup(p, now);
                return;
            }
            Again g = again;
            bowedAgain.add(p.getUuid());
            ServerPlayerEntity o = null;
            for (UUID id : g.who) if (!id.equals(p.getUuid())) o = world.getServer().getPlayerManager().getPlayer(id);
            if (!g.bots && (o == null || !onMat(o))) {
                setup(p, now);
                return;
            }
            if (!g.bots && !bowedAgain.contains(o.getUuid())) {
                o.sendMessage(Text.literal(nameOf(p) + " wants another. Bow back."), true);
                p.sendMessage(Text.literal("Another? Waiting for " + nameOf(o) + " to bow."), true);
                return;
            }
            mode = g.mode;
            bestOf = g.bestOf;
            boutTicks = g.ticks;
            level = g.level;
            bots = g.bots;
            begin(world, p, g.bots ? spawnBot(world, aoMark, p, level) : o);
        }

        private void lookForFighters(ServerWorld w, int now) {
            if (now % 5 != 0 || kept) return;
            List<ServerPlayerEntity> on = w.getPlayers(p -> onMat(p) && p.isAlive() && !p.isSpectator() && !resting.contains(p.getUuid()));
            if (phase == Phase.IDLE) {
                // The mat's free: bow on it to set one up (the prompt shows), or to go again.
                boolean more = again != null && now <= again.until;
                List<ServerPlayerEntity> here = w.getPlayers(p -> onMat(p) && p.isAlive() && !p.isSpectator());
                for (ServerPlayerEntity p : w.getPlayers()) if (!here.contains(p)) prompt(p, false);
                for (ServerPlayerEntity p : here) {
                    prompt(p, true);
                    if (now % 40 == 0) p.sendMessage(Text.literal(more && again.who.contains(p.getUuid()) ? "Bow to go again" : "Bow to set up a bout"), true);
                }
                return;
            }
            if (waiting == null || !onMat(waiting) || waiting.isRemoved()) {
                phase = Phase.IDLE;
                scoreboard(w);
                waiting = null;
                return;
            }
            for (ServerPlayerEntity p : on) {
                if (p == waiting) continue;
                begin(w, waiting, p);
                return;
            }
            if ((now - waitStart) % 20 == 0) scoreboard(w);
        }

        private void clearMat(ServerWorld w, LivingEntity keep) {
            var box = new net.minecraft.util.math.Box(area.x0() - 2, y - 2, area.z0() - 2, area.x1() + 3, y + 5, area.z1() + 3);
            for (Dummy d : w.getEntitiesByClass(Dummy.class, box, d -> d != keep && !guests.contains(d) && !points.containsKey(d) && !d.respawn)) d.discard();
        }

        private void begin(ServerWorld w, LivingEntity a, LivingEntity b) {
            unprompt();
            bowedAgain.clear();
            clock = extra = 0;
            counted = null;
            clearMat(w, b instanceof Dummy ? b : null);
            int ar = aka != null && aka.e == a ? aka.rounds : 0, br = ao != null && ao.e == b ? ao.rounds : 0;
            aka = new Fighter(a, a instanceof Dummy, "AKA");
            ao = new Fighter(b, b instanceof Dummy, "AO");
            aka.rounds = ar;
            ao.rounds = br;
            waiting = null;
            if (area.referee() && (ref == null || ref.isRemoved())) {
                ref = EntityType.VILLAGER.create(w);
                if (ref != null) {
                    Vec3d rp = alongX ? new Vec3d(cx, y, area.z1() + 1.5) : new Vec3d(area.x1() + 1.5, y, cz);
                    ref.refreshPositionAndAngles(rp.x, rp.y, rp.z, alongX ? 180 : 90, 0);
                    ref.setAiDisabled(true);
                    ref.setInvulnerable(true);
                    ref.setSilent(true);
                    ref.setCustomName(Text.literal("Referee"));
                    ref.setCustomNameVisible(true);
                    w.spawnEntity(ref);
                }
            }
            for (Fighter f : new Fighter[] {aka, ao}) f.e.setHealth(f.e.getMaxHealth());
            started = w.getServer().getTicks();
            reset();
            // Nobody's locked on to anybody till it starts.
            tell(a, true, List.of());
            tell(b, true, List.of());
            phase = Phase.READY;
            until = started + 110;
            botBowAt = 0;
            if (rei != null) rei.close();
            rei = HonorEvent.open("bout", () -> {
                call(w, "礼", "REI", "Honour shown", 0, true);
                until = Math.min(until, w.getServer().getTicks() + 30);
            }, aka.e, ao.e);
            call(w, "礼", "REI", aka.name() + "  vs  " + ao.name(), 0, false);
        }

        private static void tell(LivingEntity e, boolean notYet, List<Integer> mates) {
            tell(e, notYet, mates, false);
        }

        private static void tell(LivingEntity e, boolean notYet, List<Integer> mates, boolean blue) {
            if (e instanceof ServerPlayerEntity p && ServerPlayNetworking.canSend(p, BoutNet.Sides.ID)) ServerPlayNetworking.send(p, new BoutNet.Sides(notYet, mates, blue));
        }

        private static void focus(LivingEntity e, int on) {
            if (e instanceof ServerPlayerEntity p && ServerPlayNetworking.canSend(p, BoutNet.Focus.ID)) ServerPlayNetworking.send(p, new BoutNet.Focus(on));
        }

        private boolean present(ServerWorld w) {
            for (Fighter f : new Fighter[] {aka, ao}) {
                boolean gone = f.e.isRemoved() || !f.e.isAlive() || f.e.getWorld() != w || (f.e instanceof ServerPlayerEntity p && (p.isDisconnected() || p.isSpectator()));
                if (gone) {
                    if (mode == BoutNet.KOTH) {
                        points.remove(f.e);
                        if (f.e == king) king = other(f).e;
                        round(w, other(f), f, nameOf(f.e) + " left.");
                        line.remove(f.e);
                    } else {
                        bestOf = 1; // the match is over: whoever stayed has it
                        finish(other(f), "Kiken", f.name() + " left the bout.");
                    }
                    return false;
                }
            }
            return true;
        }

        private void hold() {
            for (Fighter f : new Fighter[] {aka, ao}) if (f != null && f.bot && f.e instanceof Dummy d) d.calm();
        }

        private void reset() {
            place(aka.e, akaMark, akaYaw);
            place(ao.e, aoMark, aoYaw);
        }

        // ---- moving people to their marks: walked there, never snapped

        private boolean gliding(LivingEntity e) {
            for (Object[] g : glides) if (g[0] == e) return true;
            return false;
        }

        /** Ticks a transition lasts (the move happens at its middle, behind it). */
        static final int CURTAIN = 26;
        private int curtainMid = -1;

        /**
         * Someone to their mark: never snapped there in view. The ones moved see shoji doors slide shut
         * (fighters) or a fade (the line), are moved while it's closed, and it opens on them in place;
         * anyone watching nearby gets a soft veil over the moment, and a puff where they went from and to.
         */
        private void place(LivingEntity e, Vec3d at, float yaw) {
            glides.removeIf(g -> g[0] == e);
            int now = world.getServer().getTicks();
            if (e.getWorld() != world) {
                snap(e, at, yaw);
                return;
            }
            if (curtainMid < now) {
                curtainMid = now + CURTAIN / 2;
                for (ServerPlayerEntity v : world.getPlayers(v -> v.squaredDistanceTo(cx, y, cz) < 40 * 40))
                    if (v != e && !fighting(v) && !line.contains(v)) curtain(v, 2);
            }
            if (e instanceof ServerPlayerEntity p) curtain(p, fighting(p) || p == king ? 1 : 0);
            glides.add(new Object[] {e, at, yaw});
        }

        private static void curtain(ServerPlayerEntity p, int kind) {
            if (ServerPlayNetworking.canSend(p, BoutNet.Curtain.ID)) ServerPlayNetworking.send(p, new BoutNet.Curtain(kind, CURTAIN));
        }

        /** The middle of a transition: everyone waiting to move is moved, behind it. */
        private void glide(int now) {
            if (glides.isEmpty() || now < curtainMid) return;
            for (Object[] g : glides) {
                LivingEntity e = (LivingEntity) g[0];
                if (e.isRemoved()) continue;
                Vec3d to = (Vec3d) g[1];
                snap(e, to, (float) g[2]);
            }
            glides.clear();
        }

        private static void snap(LivingEntity e, Vec3d at, float yaw) {
            if (e instanceof ServerPlayerEntity p) p.networkHandler.requestTeleport(at.x, at.y, at.z, yaw, p.getPitch());
            else {
                e.refreshPositionAndAngles(at.x, at.y, at.z, yaw, 0);
                e.setHeadYaw(yaw);
                e.setBodyYaw(yaw);
            }
            e.setVelocity(Vec3d.ZERO);
            e.velocityModified = true;
            e.fallDistance = 0;
        }

        private void breakAndReset(ServerWorld w, int ticks) {
            for (Fighter f : new Fighter[] {aka, ao}) if (f != null) f.hpHold = f.e.getHealth(); // no healing in the break
            phase = Phase.BREAK;
            until = w.getServer().getTicks() + ticks;
            hold();
            reset();
        }

        // ---- judging

        void landed(LivingEntity by, LivingEntity t, Fighting.Move m, Fighting.Part part, float power, boolean down) {
            if (melee()) {
                if (phase == Phase.FIGHT && !(t instanceof Dummy) && t.getHealth() <= 1.01f) brawlOut(t, "is knocked out");
                return;
            }
            Fighter a = of(by), b = of(t);
            if (a == null || b == null || a == b || phase != Phase.FIGHT || !(by.getWorld() instanceof ServerWorld w)) return;
            int now = w.getServer().getTicks();
            b.struckAt = now;
            boolean floored = net.pglol.kata.Fighting.lying(t, 40, 20) || (t instanceof Dummy d && d.down() > 0);
            if (t.getHealth() <= 1.01f) {
                knockedOut(b);
                return;
            }
            if (!points()) {
                if (mode == BoutNet.TAKEDOWN && down && !floored) takenDown(w, a, b);
                return;
            }
            boolean kick = m.leg(), sweep = m.path() == Fighting.Path.LOW_KICK && down;
            Vec3d face = Vec3d.fromPolar(0, t.getYaw()), to = by.getPos().subtract(t.getPos()).multiply(1, 0, 1);
            boolean behind = to.lengthSquared() > 1e-4 && to.normalize().dotProduct(face) < -0.35;
            if (part == Fighting.Part.LEG && kick && m.path() != Fighting.Path.LOW_KICK) part = Fighting.Part.TORSO;
            boolean head = part == Fighting.Part.HEAD, driven = m.heavy() && power >= 0.35f;
            if (floored || part == Fighting.Part.ARM || head && behind || part == Fighting.Part.LEG && !sweep) return; // (no score, and the fight goes on)
            score(w, a, b, sweep ? 2 : down || head && kick && driven ? 3 : head && kick || driven ? 2 : 1, now);
        }

        private static final String[] SCORE = {"Yuko", "Waza-ari", "Ippon"}, SCORED = {"有効", "技あり", "一本"};

        /** A clean one. All of a string is one score, its best: what this adds to it (if it does) goes on the board; nothing stops. */
        private void score(ServerWorld w, Fighter a, Fighter b, int pts, int now) {
            if (now - a.stringAt > 24 || b.stringAt > a.stringAt) a.stringPts = 0;
            a.stringAt = now;
            if (pts <= a.stringPts) return;
            boolean half = a.stringPts < 2 && pts >= 2;
            a.score += pts - a.stringPts;
            a.stringPts = pts;
            if (half) a.halves++;
            String what = SCORE[pts - 1];
            if (extra > 0) finish(a, what, a.name() + " has it in extra time.");
            else if (mode == BoutNet.SUDDEN && (pts == 3 || a.halves >= 2)) finish(a, "Ippon", a.name() + (pts == 3 ? " takes it with an ippon." : " has two waza-ari: that makes an ippon."));
            else if (mode == BoutNet.OFFICIAL && a.score - b.score >= CLEAR) finish(a, what, a.name() + " is " + CLEAR + " clear.");
            else call(w, SCORED[pts - 1], what.toUpperCase(), a.name() + "  +" + pts, a == aka ? 1 : 2, pts < 3);
        }

        /** So far ahead it's won. */
        static final int CLEAR = 8;

        /** Stepped out by themselves: told once, then a point to the other each time. */
        private void jogai(ServerWorld w, Fighter f) {
            f.fouls++;
            Fighter o = other(f);
            if (f.fouls > 1) {
                o.score++;
                if (mode == BoutNet.SUDDEN && f.fouls > 2) o.halves++;
                if (extra > 0 || mode == BoutNet.SUDDEN && o.halves >= 2 || mode == BoutNet.OFFICIAL && o.score - f.score >= CLEAR) {
                    finish(o, "Jogai", f.name() + " stepped out of it.");
                    return;
                }
            }
            breakAndReset(w, 40);
            call(w, "場外", "JOGAI", f.name() + (f.fouls > 1 ? " stepped out. A point to " + o.name() : " stepped out: a warning"), 3, false);
        }

        /** The match is still on (best of 3 or 5, or the gauntlet's next bot): the next round, true. */
        private boolean nextMatchRound(ServerWorld w) {
            if (aka == null || ao == null || matchOver) return false;
            if (mode == BoutNet.GAUNTLET) {
                if (lastWinner != aka) return false; // beaten: that's the run
                gauntletWins++;
                LivingEntity you = aka.e;
                ao.e.discard();
                Dummy next = spawnBot(w, aoMark, you, Math.min(3, gauntletWins / 2));
                ((LivingEntity) you).setHealth(Math.min(you.getMaxHealth(), you.getHealth() + you.getMaxHealth() * 0.35f)); // a breather, not a full heal
                Fighter keepA = aka;
                aka = keepA;
                ao = new Fighter(next, true, "AO");
                started = w.getServer().getTicks();
                reset();
                tell(you, true, List.of());
                phase = Phase.READY;
                until = started + 60;
                call(w, "次", "TSUGI · BOUT " + (gauntletWins + 1), gauntletWins + " down. The next one's better.", 1, false);
                return true;
            }
            int need = bestOf / 2 + 1;
            if (bestOf <= 1 || aka.rounds >= need || ao.rounds >= need) return false;
            // The next round: fresh, back to the marks.
            for (Fighter f : new Fighter[] {aka, ao}) {
                f.score = f.fouls = f.downs = f.still = f.halves = f.stringPts = f.winds = 0;
                f.stringAt = f.struckAt = -1000;
                f.e.setHealth(f.e.getMaxHealth());
            }
            started = w.getServer().getTicks();
            clock = extra = 0;
            reset();
            for (Fighter f : new Fighter[] {aka, ao}) tell(f.e, true, List.of());
            phase = Phase.READY;
            until = started + 70;
            call(w, "第" + (aka.rounds + ao.rounds + 1) + "戦", "ROUND " + (aka.rounds + ao.rounds + 1), aka.rounds + " - " + ao.rounds, 0, false);
            return true;
        }

        private boolean matchOver;
        private Fighter lastWinner;

        void finish(Fighter win, String how, String why) {
            if (win == null || phase == Phase.DONE) return;
            ServerWorld w = (ServerWorld) win.e.getWorld();
            phase = Phase.DONE;
            until = w.getServer().getTicks() + 80;
            hold();
            lastWinner = win;
            win.rounds++;
            int need = bestOf / 2 + 1;
            boolean match = mode == BoutNet.GAUNTLET ? win != aka : bestOf <= 1 || win.rounds >= need;
            matchOver = match;
            if (!match) {
                until = w.getServer().getTicks() + 60;
                String r = mode == BoutNet.GAUNTLET ? "Bout " + (gauntletWins + 1) + " to " + win.name() : "Round to " + win.name() + " (" + aka.rounds + " - " + ao.rounds + ")";
                call(w, "勝ち", (win == aka ? "AKA" : "AO") + " NO KACHI", how + ": " + why + " " + r, win == aka ? 1 : 2, false);
                return;
            }
            String tail = mode == BoutNet.GAUNTLET ? " Through " + gauntletWins + (gauntletWins == 1 ? " bot." : " bots.") : bestOf > 1 ? " Match " + aka.rounds + " - " + ao.rounds + "." : "";
            call(w, "勝負あり", "SHOBU ARI · " + (win == aka ? "AKA" : "AO") + " NO KACHI", how + ": " + why + tail, win == aka ? 1 : 2, false);
            settle(win, how);
            for (Fighter f : new Fighter[] {aka, ao}) if (f.e instanceof ServerPlayerEntity sp) {
                int base = mode == BoutNet.GAUNTLET ? 15 * gauntletWins : (f == win ? 40 : 10) * (bestOf > 1 ? 2 : 1);
                Shop.add(sp, area.credits(base));
                Shop.xp(sp, f == win ? 60 : 25);
            }
            w.playSound(null, cx, y, cz, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundCategory.PLAYERS, 0.8f, 1f);
        }

        private void settle(Fighter win, String how) {
            result = new Result(win == null ? null : win.e, win == null ? null : other(win).e, how, aka.score, ao.score, aka.rounds, ao.rounds,
                clock / 20);
            net.pglol.kata.KataCore.LOG.info("Bout on {}: kind {}, {} {}-{} {}, {} to {}, {} s (health {} {}, downs {} {}, gap {})", area.name(), mode, aka.name(), aka.score, ao.score, ao.name(),
                how, win == null ? "nobody" : win.side, result.seconds(), hp(aka), hp(ao), aka.downs + aka.winds, ao.downs + ao.winds, String.format("%.1f", aka.e.distanceTo(ao.e)));
        }

        private void draw(ServerWorld w) {
            phase = Phase.DONE;
            matchOver = true;
            settle(null, "Draw");
            until = w.getServer().getTicks() + 80;
            hold();
            call(w, "引き分け", "HIKIWAKE", "Time, and level: a draw", 0, false);
        }

        void cleanup() {
            if (rei != null) {
                rei.close();
                rei = null;
            }
            for (LivingEntity e : new ArrayList<>(points.keySet())) {
                if (e instanceof Dummy) e.discard();
                else if (e instanceof ServerPlayerEntity) {
                    e.setHealth(e.getMaxHealth());
                    resting.add(e.getUuid());
                }
            }
            for (Member m : brawl) {
                if (m.bot) m.e.discard();
                else if (!m.e.isRemoved()) {
                    letGo(m.e);
                    m.e.setHealth(m.e.getMaxHealth());
                    resting.add(m.e.getUuid());
                    focus(m.e, -1);
                }
            }
            brawl.clear();
            for (ServerPlayerEntity p : gathered) lobbyOff(p);
            gathered.clear();
            roster.clear();
            sides.clear();
            host = null;
            line.clear();
            points.clear();
            glides.clear();
            king = null;
            kothStart = 0;
            kothOver = false;
            matchOver = false;
            lastWinner = null;
            gauntletWins = 0;
            int wasMode = mode;
            mode = BoutNet.OFFICIAL;
            ServerWorld w = world;
            for (Fighter f : new Fighter[] {aka, ao}) {
                if (f == null) continue;
                if (f.bot && !guests.contains(f.e)) f.e.discard();
                else if (f.bot) {
                    f.e.setHealth(f.e.getMaxHealth());
                    ((Dummy) f.e).calm();
                } else {
                    f.e.setHealth(f.e.getMaxHealth());
                    resting.add(f.e.getUuid());
                    tell(f.e, false, List.of());
                    focus(f.e, -1);
                }
            }
            if (ref != null) ref.discard();
            ref = null;
            List<UUID> who = new ArrayList<>();
            if (aka != null && result != null && whenDone == null && guests.isEmpty()) for (Fighter f : new Fighter[] {aka, ao}) if (!f.bot) who.add(f.e.getUuid());
            bowedAgain.clear();
            again = who.isEmpty() || wasMode == BoutNet.KOTH || wasMode == BoutNet.GAUNTLET ? null
                : new Again(wasMode, bestOf, boutTicks, level, bots, who, world.getServer().getTicks() + 20 * 20);
            counted = null;
            clock = extra = 0;
            aka = ao = null;
            guests.clear();
            phase = Phase.IDLE;
            if (w != null) scoreboard(w);
            var tell = whenDone;
            Result was = result;
            whenDone = null;
            result = null;
            if (tell != null && was != null) tell.accept(was);
        }
    }
}
