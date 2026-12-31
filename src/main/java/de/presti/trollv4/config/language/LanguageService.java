package de.presti.trollv4.config.language;

import de.presti.trollv4.api.RequestUtility;
import de.presti.trollv4.config.Config;
import de.presti.trollv4.main.TrollV4;
import lombok.NonNull;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.io.IOUtils;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

import javax.annotation.Nullable;
import java.io.File;
import java.io.InputStream;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Objects;

/**
 * Utility used to work with Languages.
 */
@Slf4j
public class LanguageService {

    /**
     * The Language that is part of the Plugin itself, so there is always one that works without a connection.
     */
    private static final String BUNDLED_LOCALE = "en_us";

    /**
     * Where the other Languages are downloaded from.
     */
    private static final String DOWNLOAD_URL = "https://raw.githubusercontent.com/DxsSucuk/TrollV4/master/languages/";

    /**
     * A Hashmap containing the locale as key and the YamlConfiguration as value.
     */
    public static final HashMap<String, Language> languageResources = new HashMap<>();

    /**
     * Called to load every Language file into memory.
     */
    public static void initializeLanguages() {
        Path languagePath = getLanguagePath();

        try {
            for (File file : Objects.requireNonNull(languagePath.toFile().listFiles())) {
                if (!file.getName().endsWith(".yml") && !file.getName().endsWith(".yaml")) {
                    log.info("Skipping file {} because it's not a YAML file!", file.getName());
                    continue;
                }

                try {
                    loadLanguageFromInstance(new Language(YamlConfiguration.loadConfiguration(file)));
                } catch (Exception e) {
                    log.error("Couldn't load the language file {}!", file.getName(), e);
                }
            }
        } catch (Exception e) {
            log.error("Couldn't load the language files!", e);
        }
    }

    /**
     * Called to make sure the needed Language files exist and are up to date, and to load them.
     * English comes with the Plugin, any other Language is only downloaded if it is the one selected in the config.
     */
    public static void prepareLanguages() {
        File languagePath = getLanguagePath().toFile();
        if (!languagePath.exists()) {
            if (languagePath.mkdirs()) {
                log.info("Created the language folder!");
            } else {
                log.error("Couldn't create the language folder!");
            }
        }

        try (InputStream inputStream = TrollV4.getInstance().getResource("languages/" + BUNDLED_LOCALE + ".yml")) {
            saveLanguage(BUNDLED_LOCALE, IOUtils.toByteArray(Objects.requireNonNull(inputStream)));
        } catch (Exception e) {
            log.error("Couldn't read the bundled language file!", e);
        }

        String locale = getLocale();
        if (!locale.equals(BUNDLED_LOCALE)) downloadLanguage(locale);

        initializeLanguages();
    }

    /**
     * Called to download a single Language file from the GitHub Repository.
     *
     * @param locale The locale of the Language.
     */
    private static void downloadLanguage(@NonNull String locale) {
        // The locale is read from the config and used in a path and a URL.
        if (!locale.matches("[a-z0-9_-]+")) {
            log.error("{} is not a valid language, using {} instead!", locale, BUNDLED_LOCALE);
            return;
        }

        byte[] content = RequestUtility.getBytes(DOWNLOAD_URL + locale + ".yml");

        // Empty if the request failed or if there is no such Language, for example because it is a custom one.
        if (content.length == 0) {
            if (!Files.exists(getLanguagePath().resolve(locale + ".yml"))) {
                log.warn("Couldn't download the language {}, using {} instead!", locale, BUNDLED_LOCALE);
            }
            return;
        }

        saveLanguage(locale, content);
    }

    /**
     * Called to write a Language file, unless the existing one is already up to date.
     *
     * @param locale  The locale of the Language.
     * @param content The content of the Language file.
     */
    private static void saveLanguage(@NonNull String locale, byte[] content) {
        Path languageFile = getLanguagePath().resolve(locale + ".yml");

        try {
            if (Files.exists(languageFile)) {
                StringReader stringReader = new StringReader(new String(content, StandardCharsets.UTF_8));
                Language newLanguage = new Language(YamlConfiguration.loadConfiguration(stringReader));
                Language oldLanguage = new Language(YamlConfiguration.loadConfiguration(languageFile.toFile()));

                if (!oldLanguage.compareVersion(newLanguage)) {
                    log.info("Language file {} is up to date!", locale);
                    return;
                }

                log.info("Language file {} is outdated! Will update!", locale);
            }

            // Not using YamlConfiguration#save, since that method breaks the whole file somehow? Unsure why?
            Files.write(languageFile, content);
            log.info("Saved Language file {}!", locale);
        } catch (Exception e) {
            log.error("Couldn't write the language file {}!", locale, e);
        }
    }

    /**
     * Called to load a Language from a YamlConfiguration.
     *
     * @param local The local of the Language.
     * @return The Language.
     */
    public static @Nullable Language loadLanguageFromFile(@NonNull String local) {
        Path languageFile = new File(getLanguagePath().toFile(), local + ".yml").toPath();
        if (Files.exists(languageFile)) {
            try {
                YamlConfiguration yamlConfiguration = YamlConfiguration.loadConfiguration(languageFile.toFile());
                Language language = new Language(yamlConfiguration);
                return loadLanguageFromInstance(language);
            } catch (Exception exception) {
                log.error("Error while getting Language File!", exception);
                return null;
            }
        } else {
            return null;
        }
    }

    public static @Nullable Language loadLanguageFromInstance(@Nullable Language language) {
        if (language == null) return null;

        languageResources.putIfAbsent(language.getLocale(), language);
        return language;
    }

    /**
     * Called to get a specific String from the default Language file.
     *
     * @param key       The key of the String.
     * @param parameter The Parameters to replace placeholders in the String.
     * @return The String.
     */
    public static @NonNull String getDefault(@NonNull String key, @Nullable Object... parameter) {
        return getDefault(key, null, parameter);
    }

    /**
     * Called to get a specific String from the default Language file.
     *
     * @param key       The key of the String.
     * @param parameter The Parameters to replace placeholders in the String.
     * @return The String.
     */
    public static @NonNull String getDefault(@NonNull String key, @Nullable Player p, @Nullable Object... parameter) {
        return getByLocale(getLocale(), key, p, parameter);
    }

    /**
     * Called to get a specific String from the Language file.
     *
     * @param locale     The locale of the Language file.
     * @param key        The key of the String.
     * @param parameters The Parameters to replace placeholders in the String.
     * @return The String.
     */
    public static @NonNull String getByLocale(@NonNull String locale, @NonNull String key, @Nullable Object... parameters) {
        return getByLocale(locale, key, null, parameters);
    }

    /**
     * Called to get a specific String from the Language file.
     *
     * @param locale     The locale of the Language file.
     * @param key        The key of the String.
     * @param player     The player.
     * @param parameters The Parameters to replace placeholders in the String.
     * @return The String.
     */
    public static @NonNull String getByLocale(@NonNull String locale, @NonNull String key, @Nullable Player player, @Nullable Object... parameters) {
        if (!languageResources.containsKey(locale) && !locale.equalsIgnoreCase("en_us")) return getByLocale("en_us", key, player, parameters);

        Language language = languageResources.get(locale);

        String resource = "Missing language resource!";

        if (language == null) return resource;
        if (player == null) return language.getResource(key, parameters);

        return language.getResource(key, player, parameters);
    }

    /**
     * Get the Path to the language folder.
     *
     * @return {@link Path}
     */
    public static Path getLanguagePath() {
        return new File("plugins/TrollV4", "languages").toPath();
    }

    /**
     * Get current Locale.
     *
     * @return the Locale that should be used.
     */
    public static String getLocale() {
        return Config.getConfig().getString("Language", BUNDLED_LOCALE).toLowerCase();
    }

    /**
     * Clear out the language resource.
     */
    public static void clear() {
        languageResources.clear();
    }
}
