package com.jokni.vulcan.velocity.alert;

import com.google.common.io.ByteArrayDataInput;
import com.jokni.vulcan.velocity.VulcanVelocity;
import com.jokni.vulcan.velocity.config.Config;
import com.jokni.vulcan.velocity.util.MessageFormatter;
import com.velocitypowered.api.proxy.Player;
import com.velocitypowered.api.proxy.ServerConnection;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.JoinConfiguration;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public class AlertManager {
    private final Set<Player> alertsEnabled = ConcurrentHashMap.newKeySet();

    public boolean toggleAlerts(Player player) {
        if (this.alertsEnabled.remove(player)) {
            return false;
        }
        this.alertsEnabled.add(player);
        return true;
    }

    public void enableAlerts(Player player) {
        this.alertsEnabled.add(player);
    }

    public void disableAlerts(Player player) {
        this.alertsEnabled.remove(player);
    }

    public void handleAlert(ServerConnection connection, ByteArrayDataInput input) {
        String[] components = input.readUTF().split("#VULCAN#", -1);
        String checkName = getPart(components, 0, "Unknown Check");
        String checkType = getPart(components, 1, "Unknown Type");
        String vl = getPart(components, 2, "0");
        String player = getPart(components, 3, "Unknown Player");
        String maxVl = getPart(components, 4, "N/A");
        String clientVersion = getPart(components, 5, "Unknown");
        String tps = getPart(components, 6, "N/A");
        String ping = getPart(components, 7, "N/A");
        String description = getPart(components, 8, "");
        String info = getPart(components, 9, "");
        String dev = getPart(components, 10, "");
        String severity = getPart(components, 11, "");
        String serverName = connection.getServerInfo().getName();

        TagResolver resolver = TagResolver.builder()
                .resolver(Placeholder.unparsed("check", checkName))
                .resolver(Placeholder.unparsed("type", checkType))
                .resolver(Placeholder.unparsed("vl", vl))
                .resolver(Placeholder.unparsed("player", player))
                .resolver(Placeholder.unparsed("max-vl", maxVl))
                .resolver(Placeholder.unparsed("client-version", clientVersion))
                .resolver(Placeholder.unparsed("tps", tps))
                .resolver(Placeholder.unparsed("ping", ping))
                .resolver(Placeholder.unparsed("info", info))
                .resolver(Placeholder.unparsed("description", description))
                .resolver(Placeholder.unparsed("server", serverName))
                .resolver(Placeholder.unparsed("dev", dev))
                .resolver(Placeholder.unparsed("severity", severity))
                .build();

        Component alertMessage = MessageFormatter.format(Config.ALERTS_FORMAT, resolver);

        if (Config.ALERTS_CLICK_COMMAND != null && !Config.ALERTS_CLICK_COMMAND.isBlank()) {
            String clickCommand = Config.ALERTS_CLICK_COMMAND
                    .replace("%player%", player)
                    .replace("<player>", player)
                    .replace("%server%", serverName)
                    .replace("<server>", serverName);
            if (clickCommand.startsWith("/")) {
                clickCommand = clickCommand.substring(1);
            }
            alertMessage = alertMessage.clickEvent(ClickEvent.runCommand("/" + clickCommand));
        }

        if (Config.ALERTS_HOVER_FORMAT != null && !Config.ALERTS_HOVER_FORMAT.isEmpty()) {
            List<Component> hoverLines = new ArrayList<>(Config.ALERTS_HOVER_FORMAT.size());
            for (String line : Config.ALERTS_HOVER_FORMAT) {
                hoverLines.add(MessageFormatter.format(line, resolver));
            }
            Component hoverComponent = Component.join(JoinConfiguration.newlines(), hoverLines);
            alertMessage = alertMessage.hoverEvent(hoverComponent.asHoverEvent());
        }

        sendToStaff(serverName, alertMessage);
    }

    public void handlePunishment(ServerConnection connection, ByteArrayDataInput input) {
        String inputString = input.readUTF();
        String[] components = inputString.split("#VULCAN#", -1);

        if (components.length == 0) {
            return;
        }

        String command = components[0];
        if (!command.isBlank()) {
            VulcanVelocity.getInstance().getServer().getCommandManager().executeAsync(
                    VulcanVelocity.getInstance().getServer().getConsoleCommandSource(),
                    command
            );
        }

        String checkName = getPart(components, 1, "Unknown Check");
        String checkType = getPart(components, 2, "Unknown Type");
        String vl = getPart(components, 3, "0");
        String player = getPart(components, 4, "Unknown Player");
        String maxVl = getPart(components, 5, "N/A");
        String serverName = connection.getServerInfo().getName();

        Optional<Player> targetPlayer = VulcanVelocity.getInstance().getServer().getPlayer(player);
        String defaultClientVersion = targetPlayer.map(p -> p.getProtocolVersion().getMostRecentSupportedVersion()).orElse("Unknown");
        String defaultPing = targetPlayer.map(p -> String.valueOf(p.getPing())).orElse("N/A");

        String clientVersion = getPart(components, 6, defaultClientVersion);
        String tps = getPart(components, 7, "N/A");
        String ping = getPart(components, 8, defaultPing);

        TagResolver resolver = TagResolver.builder()
                .resolver(Placeholder.unparsed("check", checkName))
                .resolver(Placeholder.unparsed("type", checkType))
                .resolver(Placeholder.unparsed("vl", vl))
                .resolver(Placeholder.unparsed("player", player))
                .resolver(Placeholder.unparsed("max-vl", maxVl))
                .resolver(Placeholder.unparsed("client-version", clientVersion))
                .resolver(Placeholder.unparsed("tps", tps))
                .resolver(Placeholder.unparsed("ping", ping))
                .resolver(Placeholder.unparsed("server", serverName))
                .build();

        Component punishmentMessage = MessageFormatter.format(Config.PUNISHMENT_FORMAT, resolver);
        sendToStaff(serverName, punishmentMessage);
    }

    private void sendToStaff(String serverName, Component message) {
        for (Player staff : this.alertsEnabled) {
            Optional<ServerConnection> currentServer = staff.getCurrentServer();
            if (currentServer.isEmpty()) {
                continue;
            }
            String staffServerName = currentServer.get().getServerInfo().getName();
            if (Config.IGNORED_SERVERS.contains(staffServerName.toLowerCase(Locale.ROOT))) {
                continue;
            }
            if (Config.DONT_SEND_ALERTS_TO_SAME_SERVER && staffServerName.equals(serverName)) {
                continue;
            }
            staff.sendMessage(message);
        }
    }

    private static String getPart(String[] parts, int index, String fallback) {
        if (index >= parts.length || parts[index] == null || parts[index].isEmpty()) {
            return fallback;
        }
        return parts[index];
    }

    public Set<Player> getAlertsEnabled() {
        return this.alertsEnabled;
    }
}
