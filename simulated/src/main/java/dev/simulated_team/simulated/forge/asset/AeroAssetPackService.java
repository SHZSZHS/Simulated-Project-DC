package dev.simulated_team.simulated.forge.asset;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Enumeration;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * Builds a resource pack from a user-supplied Create Aeronautics archive.
 *
 * <p>No original textures, models, sounds or translations are shipped with the port. The player
 * downloads the official archive and places it in {@code resourcepacks/}; this class only reads
 * that local archive and turns its {@code assets/} into a directory resource pack.</p>
 */
public final class AeroAssetPackService {
    public static final String PACK_ID = "simulated:official_assets";
    public static final String PACK_NAME = "Create Aeronautics Original Assets";
    public static final List<String> NAMESPACES = List.of("aeronautics", "simulated", "offroad");
    public static final String OFFICIAL_PAGE_URL =
            "https://www.curseforge.com/minecraft/mc-mods/create-aeronautics";
    public static final Path CACHE_PATH = Path.of(".cache", "aeronautics", "pack");

    private static final Path CACHE_STAGING_PATH = Path.of(".cache", "aeronautics", "pack.tmp");
    private static final String SOURCES_FILE = ".sources";
    private static final String FINGERPRINT_HEADER = "format=4";
    private static final int PACK_FORMAT = 15;
    private static final Pattern NEOFORGE_OBJ_LOADER =
            Pattern.compile("(\"loader\"\\s*:\\s*)\"neoforge:obj\"");
    private static final Logger LOGGER = LoggerFactory.getLogger("Simulated/AeroAssets");
    private static final Gson PACK_META_GSON = new GsonBuilder().setPrettyPrinting().create();

    private static volatile boolean available;

    private AeroAssetPackService() {
    }

    public static boolean isAvailable() {
        return available;
    }

    /**
     * Refreshes the extracted asset cache and reports whether it can be mounted.
     * Runs during resource-pack discovery, so it must never throw into Minecraft's reload.
     */
    public static synchronized boolean prepare(Path gameDirectory) {
        final Path resourcePacksDirectory = gameDirectory.resolve("resourcepacks");
        final Path cacheRoot = gameDirectory.resolve(CACHE_PATH);
        final Path stagingRoot = gameDirectory.resolve(CACHE_STAGING_PATH);
        final List<Path> archives = findAssetArchives(resourcePacksDirectory);
        final String fingerprint = fingerprint(archives);

        try {
            if (cacheMatches(cacheRoot, fingerprint)) {
                available = true;
                LOGGER.info("[Aeronautics] Using player-provided original assets from resourcepacks/ "
                        + "(cache: {})", cacheRoot);
                logMissingNamespaces(cacheRoot.resolve("assets"));
                return true;
            }

            // A partial extraction must not be left behind as a seemingly valid cache. In
            // particular, removing the archive has to remove the mounted assets on the next reload.
            deleteRecursively(cacheRoot);
            deleteRecursively(stagingRoot);
            available = false;

            if (archives.isEmpty()) {
                LOGGER.warn("[Aeronautics] No official Create Aeronautics asset archive was found in {}. "
                        + "Place the official JAR or ZIP there and restart the game. The asset notice "
                        + "screen will be shown.", resourcePacksDirectory);
                return false;
            }

            final Path assetsRoot = stagingRoot.resolve("assets");
            Files.createDirectories(assetsRoot);

            for (final Path archive : archives) {
                try {
                    extractAssets(archive, stagingRoot);
                } catch (IOException | RuntimeException exception) {
                    LOGGER.warn("[Aeronautics] Could not extract assets from {}; continuing with the "
                            + "other archives", archive, exception);
                }
            }

            if (!hasAnyNamespace(assetsRoot)) {
                LOGGER.warn("[Aeronautics] The archives in {} contained no assets for aeronautics, "
                        + "simulated or offroad. The asset notice screen will be shown.", resourcePacksDirectory);
                deleteRecursively(stagingRoot);
                return false;
            }

            writePackMeta(stagingRoot);
            Files.writeString(stagingRoot.resolve(SOURCES_FILE), fingerprint, StandardCharsets.UTF_8);
            moveDirectory(stagingRoot, cacheRoot);

            available = true;
            LOGGER.info("[Aeronautics] Mounted player-provided original assets from resourcepacks/ "
                    + "(extracted cache: {})", cacheRoot);
            logMissingNamespaces(cacheRoot.resolve("assets"));
            return true;
        } catch (IOException | RuntimeException exception) {
            LOGGER.error("[Aeronautics] Failed to prepare player-provided original assets from {}. "
                    + "The asset notice screen will be shown.", resourcePacksDirectory, exception);
            available = false;
            deleteQuietly(stagingRoot);
            return false;
        }
    }

    /** Returns only top-level archives that actually carry one of the original asset namespaces. */
    private static List<Path> findAssetArchives(Path resourcePacksDirectory) {
        final List<Path> archives = new ArrayList<>();
        if (!Files.isDirectory(resourcePacksDirectory)) {
            return archives;
        }

        try (Stream<Path> paths = Files.list(resourcePacksDirectory)) {
            paths.filter(Files::isRegularFile)
                    .filter(AeroAssetPackService::isArchiveName)
                    .sorted()
                    .forEach(path -> {
                        if (isAssetArchive(path)) {
                            archives.add(path);
                        }
                    });
        } catch (IOException exception) {
            LOGGER.warn("[Aeronautics] Could not list {}: {}", resourcePacksDirectory, exception.toString());
        }
        return archives;
    }

    private static boolean isArchiveName(Path path) {
        final String name = path.getFileName().toString().toLowerCase(Locale.ROOT);
        return name.endsWith(".jar") || name.endsWith(".zip");
    }

    private static boolean isAssetArchive(Path archive) {
        try (ZipFile zip = new ZipFile(archive.toFile())) {
            if (hasNamespacedAssets(zip)) {
                return true;
            }

            final Enumeration<? extends ZipEntry> entries = zip.entries();
            while (entries.hasMoreElements()) {
                final ZipEntry entry = entries.nextElement();
                if (entry.isDirectory() || !isCandidateNestedJar(entry.getName())) {
                    continue;
                }

                Path temp = null;
                try {
                    temp = copyEntryToTemp(zip, entry);
                    try (ZipFile nested = new ZipFile(temp.toFile())) {
                        if (hasNamespacedAssets(nested)) {
                            return true;
                        }
                    }
                } catch (IOException exception) {
                    LOGGER.warn("[Aeronautics] Could not inspect nested archive {} in {}: {}",
                            entry.getName(), archive, exception.toString());
                } finally {
                    deleteQuietly(temp);
                }
            }
            return false;
        } catch (IOException exception) {
            LOGGER.warn("[Aeronautics] Could not inspect resource pack archive {}: {}",
                    archive, exception.toString());
            return false;
        }
    }

    private static boolean hasNamespacedAssets(ZipFile zip) {
        final Enumeration<? extends ZipEntry> entries = zip.entries();
        while (entries.hasMoreElements()) {
            final ZipEntry entry = entries.nextElement();
            if (!entry.isDirectory() && isNamespacedAsset(entry.getName())) {
                return true;
            }
        }
        return false;
    }

    private static boolean isNamespacedAsset(String name) {
        for (final String namespace : NAMESPACES) {
            if (name.startsWith("assets/" + namespace + "/")) {
                return true;
            }
        }
        return false;
    }

    private static boolean isCandidateNestedJar(String name) {
        final String lower = name.toLowerCase(Locale.ROOT);
        if (!(lower.startsWith("meta-inf/jars/") || lower.startsWith("meta-inf/jarjar/"))
                || !lower.endsWith(".jar")) {
            return false;
        }
        final String fileName = lower.substring(lower.lastIndexOf('/') + 1);
        return fileName.contains("aeronautics") || fileName.contains("simulated") || fileName.contains("offroad");
    }

    private static void extractAssets(Path archive, Path packRoot) throws IOException {
        try (ZipFile zip = new ZipFile(archive.toFile())) {
            extractFromZip(zip, packRoot);

            final Enumeration<? extends ZipEntry> entries = zip.entries();
            while (entries.hasMoreElements()) {
                final ZipEntry entry = entries.nextElement();
                if (entry.isDirectory() || !isCandidateNestedJar(entry.getName())) {
                    continue;
                }

                Path temp = null;
                try {
                    temp = copyEntryToTemp(zip, entry);
                    try (ZipFile nested = new ZipFile(temp.toFile())) {
                        if (hasNamespacedAssets(nested)) {
                            extractFromZip(nested, packRoot);
                        }
                    }
                } catch (IOException exception) {
                    LOGGER.warn("[Aeronautics] Could not extract nested assets from {} in {}: {}",
                            entry.getName(), archive, exception.toString());
                } finally {
                    deleteQuietly(temp);
                }
            }
        }
    }

    private static void extractFromZip(ZipFile zip, Path packRoot) throws IOException {
        final Path normalizedRoot = packRoot.toAbsolutePath().normalize();
        final Enumeration<? extends ZipEntry> entries = zip.entries();
        while (entries.hasMoreElements()) {
            final ZipEntry entry = entries.nextElement();
            if (entry.isDirectory()) {
                continue;
            }

            final String name = entry.getName();
            if (!name.startsWith("assets/")) {
                continue;
            }

            final Path destination = normalizedRoot.resolve(name).normalize();
            if (!destination.startsWith(normalizedRoot)) {
                LOGGER.warn("[Aeronautics] Ignoring unsafe asset path {} in {}", name, zip.getName());
                continue;
            }

            if (Files.isDirectory(destination)) {
                continue;
            }

            final boolean json = name.endsWith(".json");
            try (InputStream input = zip.getInputStream(entry)) {
                if (json && Files.exists(destination) && !isNamespacedAsset(name)) {
                    mergeJson(destination, input);
                    continue;
                }

                Files.createDirectories(destination.getParent());
                if (json) {
                    final String contents = new String(input.readAllBytes(), StandardCharsets.UTF_8);
                    Files.writeString(destination, adaptForForge(contents), StandardCharsets.UTF_8);
                } else {
                    Files.copy(input, destination, StandardCopyOption.REPLACE_EXISTING);
                }
            }
        }
    }

    /**
     * Auxiliary JSON files are merged so several archives can contribute to the same pack.
     * The owning namespaces (aeronautics, simulated, offroad) are kept whole, exactly as in the
     * Fabric port; only JSON from ancillary namespaces can be merged.
     */
    private static void mergeJson(Path target, InputStream incoming) {
        try {
            final JsonElement existing = JsonParser.parseString(Files.readString(target, StandardCharsets.UTF_8));
            final JsonElement added;
            try (Reader reader = new InputStreamReader(incoming, StandardCharsets.UTF_8)) {
                added = JsonParser.parseReader(reader);
            }
            if (existing == null || added == null) {
                throw new JsonParseException("empty JSON document");
            }
            Files.writeString(target, adaptForForge(merge(existing, added).toString()),
                    StandardCharsets.UTF_8);
        } catch (Exception exception) {
            LOGGER.warn("[Aeronautics] Could not merge JSON {}; keeping the first copy: {}",
                    target, exception.toString());
        }
    }

    private static JsonElement merge(JsonElement first, JsonElement second) {
        if (first.isJsonObject() && second.isJsonObject()) {
            final JsonObject result = first.getAsJsonObject().deepCopy();
            for (final Map.Entry<String, JsonElement> entry : second.getAsJsonObject().entrySet()) {
                if (result.has(entry.getKey())) {
                    result.add(entry.getKey(), merge(result.get(entry.getKey()), entry.getValue()));
                } else {
                    result.add(entry.getKey(), entry.getValue().deepCopy());
                }
            }
            return result;
        }

        if (first.isJsonArray() && second.isJsonArray()) {
            final JsonArray result = first.getAsJsonArray().deepCopy();
            for (final JsonElement element : second.getAsJsonArray()) {
                if (!result.contains(element)) {
                    result.add(element.deepCopy());
                }
            }
            return result;
        }
        return second;
    }

    /**
     * Official 1.21.1 NeoForge models use the {@code neoforge:obj} loader id. The same OBJ
     * loader is registered as {@code forge:obj} on 1.20.1 Forge, with the same model and
     * flip_v options. Adapt the extracted copy so those models can be loaded by this port.
     */
    private static String adaptForForge(String json) {
        final Matcher matcher = NEOFORGE_OBJ_LOADER.matcher(json);
        return matcher.find() ? matcher.replaceAll("$1\"forge:obj\"") : json;
    }

    private static void writePackMeta(Path packRoot) throws IOException {
        final JsonObject pack = new JsonObject();
        pack.addProperty("pack_format", PACK_FORMAT);
        pack.addProperty("description", "Original Create Aeronautics assets (player-provided)");
        final JsonObject meta = new JsonObject();
        meta.add("pack", pack);
        Files.writeString(packRoot.resolve("pack.mcmeta"), PACK_META_GSON.toJson(meta), StandardCharsets.UTF_8);
    }

    private static boolean hasAnyNamespace(Path assetsRoot) {
        for (final String namespace : NAMESPACES) {
            if (Files.isDirectory(assetsRoot.resolve(namespace))) {
                return true;
            }
        }
        return false;
    }

    private static void logMissingNamespaces(Path assetsRoot) {
        for (final String namespace : NAMESPACES) {
            if (!Files.isDirectory(assetsRoot.resolve(namespace))) {
                LOGGER.warn("[Aeronautics] The player-provided archive has no assets/{}/ directory; "
                        + "resources in that namespace may be missing", namespace);
            }
        }
    }

    private static String fingerprint(List<Path> archives) {
        final StringBuilder builder = new StringBuilder(FINGERPRINT_HEADER);
        for (final Path archive : archives) {
            builder.append('\n').append(archive.toAbsolutePath().normalize()).append('|');
            try {
                builder.append(Files.size(archive)).append('|')
                        .append(Files.getLastModifiedTime(archive).toMillis());
            } catch (IOException exception) {
                builder.append("unreadable");
            }
        }
        return builder.toString();
    }

    private static boolean cacheMatches(Path cacheRoot, String fingerprint) {
        try {
            return Files.isDirectory(cacheRoot.resolve("assets"))
                    && Files.isRegularFile(cacheRoot.resolve("pack.mcmeta"))
                    && fingerprint.equals(Files.readString(cacheRoot.resolve(SOURCES_FILE), StandardCharsets.UTF_8));
        } catch (IOException exception) {
            return false;
        }
    }

    private static Path copyEntryToTemp(ZipFile zip, ZipEntry entry) throws IOException {
        final Path temp = Files.createTempFile("aeronautics-assets-", ".jar");
        try (InputStream input = zip.getInputStream(entry)) {
            Files.copy(input, temp, StandardCopyOption.REPLACE_EXISTING);
            return temp;
        } catch (IOException | RuntimeException exception) {
            deleteQuietly(temp);
            throw exception;
        }
    }

    private static void moveDirectory(Path source, Path target) throws IOException {
        try {
            Files.move(source, target, StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException exception) {
            Files.move(source, target);
        }
    }

    private static void deleteRecursively(Path root) throws IOException {
        if (!Files.exists(root)) {
            return;
        }
        try (Stream<Path> paths = Files.walk(root)) {
            for (final Path path : paths.sorted(Comparator.reverseOrder()).toList()) {
                Files.deleteIfExists(path);
            }
        }
    }

    private static void deleteQuietly(Path path) {
        if (path == null) {
            return;
        }
        try {
            Files.deleteIfExists(path);
        } catch (IOException ignored) {
            // Best-effort cleanup of a temporary file.
        }
    }
}
