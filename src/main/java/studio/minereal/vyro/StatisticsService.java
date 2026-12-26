package studio.minereal.vyro;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.stat.Stat;
import net.minecraft.stat.Stats;
import net.minecraft.util.WorldSavePath;
import java.io.IOException;
import java.lang.reflect.Type;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

public final class StatisticsService {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Type TYPE = new TypeToken<Map<String, Record>>() {}.getType();
    private static final Map<String, Record> RECORDS = new LinkedHashMap<>();
    private static Path file;
    private static String activeKey;
    private static long lastTickNanos, sessionPlayTimeMillis, lastSave;
    private static boolean writable = true;

    private StatisticsService() {}

    public static void initialize() {
        file = FabricLoader.getInstance().getConfigDir().resolve("vyro-statistics.json");
        if (!Files.exists(file)) return;
        try {
            Map<String, Record> loaded = GSON.fromJson(Files.readString(file), TYPE);
            if (loaded == null) {
                writable = false;
                VyroFpsEngine.LOGGER.error("Statistics file contains JSON null instead of a record map; preserving the original file and disabling writes");
                return;
            }
            for (Map.Entry<String, Record> entry : loaded.entrySet()) {
                    String key = entry.getKey();
                    if (key == null || key.isBlank()) {
                        writable = false;
                        VyroFpsEngine.LOGGER.error("Statistics file contains an invalid record key; preserving the original file and disabling writes");
                        continue;
                    }
                    Record record = entry.getValue();
                    if (record == null) {
                        record = new Record();
                        VyroFpsEngine.LOGGER.warn("Statistics record '{}' was null; recovered it as an empty record", key);
                    }
                    sanitize(record);
                    RECORDS.put(key, record);
            }
        } catch (Exception e) {
            writable = false;
            VyroFpsEngine.LOGGER.error("Cannot read statistics; preserving the existing file and disabling writes", e);
        }
    }

    private static void sanitize(Record r) {
        r.type = safe(r.type);
        r.name = safe(r.name);
        r.address = safe(r.address);
        r.nickname = safe(r.nickname);
        r.uuid = safe(r.uuid);
        r.version = safe(r.version);
        r.mode = r.mode == null || r.mode.isBlank() ? "—" : r.mode;
        r.dimension = r.dimension == null || r.dimension.isBlank() ? "—" : r.dimension;
        r.source = r.source == null || r.source.isBlank() ? "недоступно" : r.source;
        r.playTime = Math.max(0L, r.playTime);
        r.lastPlayed = Math.max(0L, r.lastPlayed);
        r.sessions = Math.max(0, r.sessions);
        r.deaths = Math.max(0, r.deaths);
        r.mobKills = Math.max(0, r.mobKills);
        r.playerKills = Math.max(0, r.playerKills);
    }

    private static String safe(String value) {
        return value == null ? "" : value;
    }

    public static void tick(MinecraftClient client) {
        if (client.player == null || client.world == null) { closeSession(); return; }
        Target target = resolve(client);
        if (target == null) { closeSession(); return; }
        long now = System.currentTimeMillis();
        long nowNanos = System.nanoTime();
        if (!target.key.equals(activeKey)) {
            closeSession();
            activeKey = target.key;
            sessionPlayTimeMillis = 0L;
            lastTickNanos = nowNanos;
            migrateLegacyRecord(target);
            Record started = RECORDS.computeIfAbsent(target.key, k -> new Record());
            started.sessions++;
            if (!client.isInSingleplayer()) {
                started.deathsAvailable = false;
                started.mobKillsAvailable = false;
                started.playerKillsAvailable = false;
                started.source = "ожидание статистики сервера";
            }
        } else {
            Record current = RECORDS.get(target.key);
            long elapsed = StatisticsTime.cappedElapsedMillis(nowNanos, lastTickNanos);
            current.playTime += elapsed;
            sessionPlayTimeMillis += elapsed;
            lastTickNanos = nowNanos;
        }
        Record r = RECORDS.get(target.key);
        r.type = target.type; r.name = target.name; r.address = target.address;
        r.nickname = client.player.getName().getString();
        r.uuid = client.player.getUuidAsString();
        r.version = client.getGameVersion();
        r.mode = client.interactionManager == null ? "—" : String.valueOf(client.interactionManager.getCurrentGameMode());
        r.dimension = client.world.getRegistryKey().getValue().toString();
        r.lastPlayed = now;
        if (client.isInSingleplayer()) readStats(client, r, "Локальная статистика мира");
        if (now - lastSave >= 10000L) save();
    }

    public static void onStatisticsPacket(MinecraftClient client, net.minecraft.network.packet.s2c.play.StatisticsS2CPacket packet) {
        if (client.player == null || client.world == null || packet == null) return;
        Target t = resolve(client);
        if (t == null) return;
        if (!t.key.equals(activeKey)) tick(client);
        Record r = RECORDS.get(t.key);
        if (r == null) return;

        var updated = packet.stats();
        Stat<?> deaths = Stats.CUSTOM.getOrCreateStat(Stats.DEATHS);
        Stat<?> mobs = Stats.CUSTOM.getOrCreateStat(Stats.MOB_KILLS);
        Stat<?> players = Stats.CUSTOM.getOrCreateStat(Stats.PLAYER_KILLS);
        boolean changed = false;
        if (updated.containsKey(deaths)) {
            r.deaths = Math.max(0, client.player.getStatHandler().getStat(deaths));
            r.deathsAvailable = true;
            changed = true;
        }
        if (updated.containsKey(mobs)) {
            r.mobKills = Math.max(0, client.player.getStatHandler().getStat(mobs));
            r.mobKillsAvailable = true;
            changed = true;
        }
        if (updated.containsKey(players)) {
            r.playerKills = Math.max(0, client.player.getStatHandler().getStat(players));
            r.playerKillsAvailable = true;
            changed = true;
        }
        if (changed) r.source = "Получено от сервера";
    }

    private static void readStats(MinecraftClient c, Record r, String source) {
        Stat<?> deaths = Stats.CUSTOM.getOrCreateStat(Stats.DEATHS);
        Stat<?> mobs = Stats.CUSTOM.getOrCreateStat(Stats.MOB_KILLS);
        Stat<?> players = Stats.CUSTOM.getOrCreateStat(Stats.PLAYER_KILLS);
        r.deaths = Math.max(0, c.player.getStatHandler().getStat(deaths));
        r.mobKills = Math.max(0, c.player.getStatHandler().getStat(mobs));
        r.playerKills = Math.max(0, c.player.getStatHandler().getStat(players));
        r.deathsAvailable = true;
        r.mobKillsAvailable = true;
        r.playerKillsAvailable = true;
        r.source = source;
    }

    public static String[] displayLines(MinecraftClient c) {
        Target t = c.player == null || c.world == null ? null : resolve(c);
        Record r = t == null ? null : RECORDS.get(t.key);
        if (r == null) return new String[]{"Войди в сервер или одиночный мир.", "Каждый мир и сервер хранится отдельно.", "Данные сохраняются локально."};
        long session = t.key.equals(activeKey)
            ? StatisticsTime.sessionElapsedMillis(sessionPlayTimeMillis, System.nanoTime(), lastTickNanos) : 0L;
        return new String[]{
            "Цель: " + trim(r.name, 38), "Ник: " + trim(r.nickname, 38),
            "Время всего: " + duration(r.playTime), "Текущая сессия: " + duration(session), "Сессий: " + r.sessions,
            "Убийства мобов: " + (r.mobKillsAvailable ? r.mobKills : "недоступно"),
            "Убийства игроков: " + (r.playerKillsAvailable ? r.playerKills : "недоступно"),
            "Всего убийств: " + (r.mobKillsAvailable && r.playerKillsAvailable ? r.mobKills + r.playerKills : "недоступно"),
            "Смерти: " + (r.deathsAvailable ? r.deaths : "недоступно"), "Версия: " + r.version,
            "Режим: " + r.mode, "Измерение: " + trim(r.dimension, 38),
            "Последняя активность: " + date(r.lastPlayed), "Источник: " + (r.hasAnyStats() ? r.source : "статистика не получена")
        };
    }

    private static Target resolve(MinecraftClient c) {
        try {
            String uuid = c.player.getUuidAsString();
            if (c.isInSingleplayer() && c.getServer() != null) {
                Path root = c.getServer().getSavePath(WorldSavePath.ROOT).toAbsolutePath().normalize();
                Path n = root.getFileName();
                String legacyKey = "sp:" + hash("world:" + root);
                return new Target("sp:" + hash("world:" + root + "|player:" + uuid), legacyKey, uuid,
                    "Мир", n == null ? "Одиночный мир" : n.toString(), "");
            }
            var s = c.getCurrentServerEntry();
            if (s == null && c.getNetworkHandler() != null) {
                s = c.getNetworkHandler().getServerInfo();
            }
            if (s != null && s.address != null && !s.address.isBlank()) {
                String address = s.address.trim().toLowerCase(Locale.ROOT);
                String legacyKey = "mp:" + hash("server:" + address);
                return new Target("mp:" + hash("server:" + address + "|player:" + uuid), legacyKey, uuid,
                    "Сервер", s.name == null || s.name.isBlank() ? s.address : s.name, s.address);
            }
        } catch (Exception e) { VyroFpsEngine.LOGGER.warn("Could not resolve statistics target", e); }
        return null;
    }

    /**
     * Older VYRO builds keyed records only by world/server. Migrate only when
     * the stored UUID matches the active profile; ambiguous legacy records are
     * deliberately retained instead of being assigned to the wrong player.
     */
    private static void migrateLegacyRecord(Target target) {
        if (RECORDS.containsKey(target.key) || target.legacyKey == null) return;
        Record legacy = RECORDS.get(target.legacyKey);
        if (legacy == null || !target.uuid.equals(legacy.uuid)) return;
        RECORDS.remove(target.legacyKey);
        RECORDS.put(target.key, legacy);
        VyroFpsEngine.LOGGER.info("Migrated legacy statistics record for {}", target.name);
        save();
    }

    private static String hash(String value) {
        try { return java.util.HexFormat.of().formatHex(java.security.MessageDigest.getInstance("SHA-256").digest(value.getBytes(java.nio.charset.StandardCharsets.UTF_8))); }
        catch (Exception e) { return Integer.toHexString(value.hashCode()); }
    }
    private static String duration(long ms) { long m=ms/60000L; return (m/60L)+" ч "+(m%60L)+" мин"; }
    private static String date(long ms) {
        if (ms<=0) return "—";
        return java.time.format.DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm").withZone(java.time.ZoneId.systemDefault()).format(java.time.Instant.ofEpochMilli(ms));
    }
    private static String trim(String s,int n) { if(s==null||s.isBlank()) return "—"; return s.length()<=n?s:s.substring(0,n-1)+"…"; }
    public static void shutdown() { closeSession(); }
    private static void closeSession() {
        if (activeKey != null) {
            Record current = RECORDS.get(activeKey);
            if (current != null) {
                long elapsed = StatisticsTime.cappedElapsedMillis(System.nanoTime(), lastTickNanos);
                current.playTime += elapsed;
                sessionPlayTimeMillis += elapsed;
            }
            save();
        }
        activeKey = null;
        lastTickNanos = 0;
        sessionPlayTimeMillis = 0L;
    }

    private static void save() {
        if (!writable || file == null) return;
        try {
            Files.createDirectories(file.getParent());
            Path temp=file.resolveSibling(file.getFileName()+".tmp");
            Files.writeString(temp,GSON.toJson(RECORDS));
            try { Files.move(temp,file,StandardCopyOption.REPLACE_EXISTING,StandardCopyOption.ATOMIC_MOVE); }
            catch(java.nio.file.AtomicMoveNotSupportedException e) { Files.move(temp,file,StandardCopyOption.REPLACE_EXISTING); }
            lastSave=System.currentTimeMillis();
        } catch(IOException e) { VyroFpsEngine.LOGGER.warn("Could not save VYRO statistics",e); }
    }

    private record Target(String key,String legacyKey,String uuid,String type,String name,String address) {}
    private static final class Record {
        String type="",name="",address="",nickname="",uuid="",version="",mode="—",dimension="—",source="недоступно";
        long playTime,lastPlayed; int sessions,deaths,mobKills,playerKills;
        boolean deathsAvailable,mobKillsAvailable,playerKillsAvailable;
        boolean hasAnyStats() { return deathsAvailable || mobKillsAvailable || playerKillsAvailable; }
    }
}
