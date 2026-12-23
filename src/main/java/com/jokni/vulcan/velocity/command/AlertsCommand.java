package com.jokni.vulcan.velocity.command;

import com.jokni.vulcan.velocity.VulcanVelocity;
import com.jokni.vulcan.velocity.alert.AlertManager;
import com.jokni.vulcan.velocity.config.Config;
import com.jokni.vulcan.velocity.util.MessageFormatter;
import com.velocitypowered.api.command.RawCommand;
import com.velocitypowered.api.proxy.Player;
import net.kyori.adventure.text.Component;

public class AlertsCommand implements RawCommand {

    @Override
    public void execute(RawCommand.Invocation invocation) {
        if (!(invocation.source() instanceof Player player)) {
            invocation.source().sendMessage(Component.text("This command cannot be executed from console!"));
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
}