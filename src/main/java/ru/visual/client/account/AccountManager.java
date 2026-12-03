package ru.visual.client.account;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.User;
import ru.visual.client.VisualClient;
import ru.visual.client.mixin.MinecraftAccountAccessor;

import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.regex.Pattern;

/** Список оффлайн-аккаунтов (ники) и смена текущей сессии. Работает на серверах с offline-mode. */
public final class AccountManager {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Pattern VALID = Pattern.compile("^[A-Za-z0-9_]{3,16}$");
    private static final List<String> NAMES = new ArrayList<>();
    private static String current;
    private static boolean loaded;

    private AccountManager() {}

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("pepevisual_accounts.json");
    }

    public static synchronized List<String> names() {
        load();
        return List.copyOf(NAMES);
    }

    public static boolean isValid(String name) {
        return name != null && VALID.matcher(name).matches();
    }

    public static synchronized boolean add(String name) {
        load();
        if (!isValid(name) || NAMES.contains(name) || NAMES.size() >= 256) return false;
        NAMES.add(name);
        save();
        return true;
    }

    public static synchronized void remove(String name) {
        load();
        NAMES.remove(name);
        save();
    }

    public static String currentName() {
        Minecraft mc = Minecraft.getInstance();
        return mc.getUser() != null ? mc.getUser().getName() : "?";
    }

    public static String random() {
        String[] a = {"Dark", "Swift", "Ice", "Fire", "Neo", "Pixel", "Frost", "Toxic", "Shadow", "Cool"};
        String[] b = {"Wolf", "Fox", "Blade", "Rider", "Craft", "Hunter", "Ghost", "Storm", "Miner", "Knight"};
        Random r = new Random();
        String n = a[r.nextInt(a.length)] + b[r.nextInt(b.length)] + r.nextInt(100);
        return n.length() > 16 ? n.substring(0, 16) : n;
    }

    /** Меняет ник текущей игровой сессии на оффлайн. */
    public static boolean login(String name) {
        if (!isValid(name)) return false;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null || mc.getConnection() != null) return false; // Never replace identity in a live session.
        UUID uuid = UUID.nameUUIDFromBytes(("OfflinePlayer:" + name).getBytes(StandardCharsets.UTF_8));
        try {
            load();
            // Cast before modifying anything: missing accessor leaves the current identity untouched.
            MinecraftAccountAccessor access = (MinecraftAccountAccessor) (Object) mc;
            User user = new User(name, uuid, "0", Optional.empty(), Optional.empty());
            access.pepevisual$setUser(user);
            // Replace even an unfinished future. A previous online lookup cannot restore the old profile later.
            access.pepevisual$setProfileFuture(CompletableFuture.completedFuture(null));
            current = name;
            save();
            return true;
        } catch (Throwable t) {
            VisualClient.LOGGER.error("Не удалось сменить аккаунт", t);
            return false;
        }
    }

    private static void load() {
        if (loaded) return;
        loaded = true;
        Path f = file();
        if (!Files.exists(f)) return;
        try (Reader r = Files.newBufferedReader(f)) {
            JsonObject o = GSON.fromJson(r, JsonObject.class);
            if (o != null && o.has("accounts") && o.get("accounts").isJsonArray()) {
                for (var e : o.getAsJsonArray("accounts")) {
                    try {
                        String n = e.getAsString();
                        if (isValid(n) && !NAMES.contains(n) && NAMES.size() < 256) NAMES.add(n);
                    } catch (Exception ignored) {} // одна испорченная запись не должна терять остальные
                }
            }
            if (o != null && o.has("current") && o.get("current").isJsonPrimitive()) current = o.get("current").getAsString();
        } catch (Exception e) {
            VisualClient.LOGGER.error("Не удалось прочитать аккаунты", e);
        }
    }

    private static void save() {
        try {
            JsonObject o = new JsonObject();
            JsonArray a = new JsonArray();
            for (String n : NAMES) a.add(n);
            o.add("accounts", a);
            if (current != null) o.addProperty("current", current);
            ru.visual.client.module.Config.writeAtomic(file(), o);
        } catch (Exception e) {
            VisualClient.LOGGER.error("Не удалось сохранить аккаунты", e);
        }
    }
}
