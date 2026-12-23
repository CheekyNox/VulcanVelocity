package com.jokni.vulcan.velocity.command;

import com.jokni.vulcan.velocity.VulcanVelocity;
import com.jokni.vulcan.velocity.alert.AlertManager;
import com.jokni.vulcan.velocity.config.Config;
import com.jokni.vulcan.velocity.util.MessageFormatter;
import com.velocitypowered.api.command.RawCommand;
import com.velocitypowered.api.proxy.Player;
import net.kyori.adventure.text.Component;
import org.spongepowered.configurate.serialize.SerializationException;

import java.util.List;

public class AlertsCommand implements RawCommand {

    @Override
    public void execute(RawCommand.Invocation invocation) {
        String args = invocation.arguments().trim();
        if (args.equalsIgnoreCase("reload")) {
            if (!invocation.source().hasPermission("vulcanvelocity.reload")) {
                invocation.source().sendMessage(MessageFormatter.format(Config.NO_PERMISSION));
                return;
            }
            try {
                Config.initializeConfig();
                invocation.source().sendMessage(MessageFormatter.format(Config.CONFIG_RELOADED));
            } catch (SerializationException e) {
                VulcanVelocity.getInstance().getLogger().error("Failed to reload VulcanVelocity config.yml!", e);
                invocation.source().sendMessage(MessageFormatter.format("<red>Failed to reload configuration. Check console for details."));
            }
            return;
        }

        if (!(invocation.source() instanceof Player player)) {
            invocation.source().sendMessage(Component.text("This command can only be executed by a player! Use '/vvalerts reload' to reload config."));
            return;
        }

        if (!player.hasPermission("vulcanvelocity.alerts")) {
            player.sendMessage(MessageFormatter.format(Config.NO_PERMISSION));
            return;
        }

        AlertManager alertManager = VulcanVelocity.getInstance().getAlertManager();
        boolean alertsEnabled = alertManager.toggleAlerts(player);

        if (alertsEnabled) {
            player.sendMessage(MessageFormatter.format(Config.ALERTS_ENABLED));
        } else {
            player.sendMessage(MessageFormatter.format(Config.ALERTS_DISABLED));
        }
    }

    @Override
    public List<String> suggest(RawCommand.Invocation invocation) {
        if (invocation.source().hasPermission("vulcanvelocity.reload")
                && invocation.arguments().trim().isEmpty()) {
            return List.of("reload");
        }
        return List.of();
    }
}