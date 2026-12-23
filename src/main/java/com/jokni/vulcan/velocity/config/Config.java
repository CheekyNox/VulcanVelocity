package com.jokni.vulcan.velocity.config;

import com.jokni.vulcan.velocity.VulcanVelocity;
import io.leangen.geantyref.TypeToken;
import org.spongepowered.configurate.ConfigurationNode;
import org.spongepowered.configurate.serialize.SerializationException;
import org.spongepowered.configurate.yaml.YamlConfigurationLoader;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

public final class Config {
    private static ConfigurationNode configuration;

    public static String ALERTS_FORMAT;
    public static String PUNISHMENT_FORMAT;
    public static String ALERTS_CLICK_COMMAND;
    public static String NO_PERMISSION;
    public static String PREFIX;
    public static String ALERTS_ENABLED;
    public static String ALERTS_DISABLED;
    public static String CONFIG_RELOADED;
    public static List<String> ALERTS_HOVER_FORMAT;

    public static boolean DONT_SEND_ALERTS_TO_SAME_SERVER;
    public static boolean ENABLE_ALERTS_ON_JOIN;
    public static Set<String> IGNORED_SERVERS = Set.of();

    private static final double CURRENT_CONFIG_VERSION = 2.1;

    private static final String DEFAULT_PREFIX = "<dark_red><bold>Vulcan</bold></dark_red>";
    private static final String DEFAULT_ALERTS_FORMAT = "%prefix% <gray>(%server%) <white>%player% <gray>failed <white>%check% <gray>(<white>Type %type%<gray>) [<red>%vl%<gray>/<red>%max-vl%<gray>]";
    private static final String DEFAULT_PUNISHMENT_FORMAT = "%prefix% <gray>(%server%) <white>%player% <gray>was punished for <white>%check% <gray>(<white>Type %type%<gray>) [<red>%vl%<gray>/<red>%max-vl%<gray>]";
    private static final String DEFAULT_NO_PERMISSION = "<red>You don't have permission to execute that command!";
    private static final String DEFAULT_ALERTS_ENABLED = "%prefix% <gray>Vulcan Velocity alerts <green>enabled<gray>!";
    private static final String DEFAULT_ALERTS_DISABLED = "%prefix% <gray>Vulcan Velocity alerts <red>disabled<gray>!";
    private static final String DEFAULT_CONFIG_RELOADED = "%prefix% <gray>Configuration <green>reloaded<gray>!";
    private static final String DEFAULT_CLICK_COMMAND = "server %server%";
    private static final List<String> DEFAULT_HOVER_FORMAT = List.of(
            "<gray>Ping: <red>%ping% <dark_gray>| <gray>TPS: <red>%tps% <dark_gray>| <gray>Version: <red>%client-version%",
            "",
            "<gray>Description:",
            "<gray>%description%",
            "",
            "<gray>Information:",
            "<gray>%info%",
            "",
            "<gray>Click to go to <aqua>%server%<gray>."
    );

    public static void initializeConfig() throws SerializationException {
        VulcanVelocity instance = VulcanVelocity.getInstance();
        try {
            File dataFolder = instance.getDataFolder();
            if (!dataFolder.exists() && !dataFolder.mkdirs()) {
                instance.getLogger().error("Failed to create VulcanVelocity data directory: {}", dataFolder.getAbsolutePath());
                loadDefaults();
                return;
            }

            File configFile = new File(dataFolder, "config.yml");
            if (!configFile.exists()) {
                try (InputStream in = instance.getClass().getClassLoader().getResourceAsStream("config.yml")) {
                    if (in != null) {
                        Files.copy(in, configFile.toPath());
                    }
                } catch (IOException e) {
                    instance.getLogger().error("Error while copying default VulcanVelocity configuration file!", e);
                }
            }

            YamlConfigurationLoader loader = YamlConfigurationLoader.builder()
                    .path(configFile.toPath())
                    .build();
            configuration = loader.load();

            ConfigurationNode versionNode = configuration.node("config-version-do-not-touch");
            if (versionNode.isNull()) {
                instance.getLogger().warn("config.yml is missing 'config-version-do-not-touch'. Keeping your file and applying defaults for any missing keys.");
            } else if (versionNode.getDouble() != CURRENT_CONFIG_VERSION) {
                instance.getLogger().warn("config.yml version ({}) does not match expected version ({}). Applying defaults for any missing keys.",
                        versionNode.getDouble(), CURRENT_CONFIG_VERSION);
            }

            PREFIX = configuration.node("prefix").getString(DEFAULT_PREFIX);
            ALERTS_FORMAT = configuration.node("alerts", "format").getString(DEFAULT_ALERTS_FORMAT);
            ALERTS_ENABLED = configuration.node("messages", "alerts-enabled").getString(DEFAULT_ALERTS_ENABLED);
            ALERTS_DISABLED = configuration.node("messages", "alerts-disabled").getString(DEFAULT_ALERTS_DISABLED);
            CONFIG_RELOADED = configuration.node("messages", "config-reloaded").getString(DEFAULT_CONFIG_RELOADED);
            NO_PERMISSION = configuration.node("messages", "no-permission").getString(DEFAULT_NO_PERMISSION);
            PUNISHMENT_FORMAT = configuration.node("punishments", "format").getString(DEFAULT_PUNISHMENT_FORMAT);
            ALERTS_CLICK_COMMAND = configuration.node("alerts", "click-command").getString(DEFAULT_CLICK_COMMAND);

            List<String> hoverList = configuration.node("alerts", "hover-format").getList(TypeToken.get(String.class));
            ALERTS_HOVER_FORMAT = hoverList != null ? hoverList : Collections.unmodifiableList(DEFAULT_HOVER_FORMAT);

            ENABLE_ALERTS_ON_JOIN = configuration.node("settings", "enable-alerts-on-join").getBoolean(true);
            DONT_SEND_ALERTS_TO_SAME_SERVER = configuration.node("settings", "dont-send-alerts-to-same-server").getBoolean(true);

            List<String> ignoredServersList = configuration.node("settings", "ignored-servers").getList(TypeToken.get(String.class));
            IGNORED_SERVERS = ignoredServersList == null
                    ? Set.of()
                    : ignoredServersList.stream()
                            .filter(s -> s != null && !s.isBlank())
                            .map(s -> s.toLowerCase(Locale.ROOT))
                            .collect(Collectors.toUnmodifiableSet());

        } catch (IOException e) {
            instance.getLogger().error("Error while loading VulcanVelocity's configuration file!", e);
            loadDefaults();
        }
    }

    private static void loadDefaults() {
        PREFIX = DEFAULT_PREFIX;
        ALERTS_FORMAT = DEFAULT_ALERTS_FORMAT;
        ALERTS_ENABLED = DEFAULT_ALERTS_ENABLED;
        ALERTS_DISABLED = DEFAULT_ALERTS_DISABLED;
        CONFIG_RELOADED = DEFAULT_CONFIG_RELOADED;
        NO_PERMISSION = DEFAULT_NO_PERMISSION;
        PUNISHMENT_FORMAT = DEFAULT_PUNISHMENT_FORMAT;
        ALERTS_CLICK_COMMAND = DEFAULT_CLICK_COMMAND;
        ALERTS_HOVER_FORMAT = DEFAULT_HOVER_FORMAT;
        ENABLE_ALERTS_ON_JOIN = true;
        DONT_SEND_ALERTS_TO_SAME_SERVER = true;
        IGNORED_SERVERS = Set.of();
    }

    private Config() {
        throw new UnsupportedOperationException("This is a utility class and cannot be instantiated");
    }
}