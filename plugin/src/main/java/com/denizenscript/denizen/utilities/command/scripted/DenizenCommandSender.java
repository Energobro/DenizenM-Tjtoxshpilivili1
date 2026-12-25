package com.denizenscript.denizen.utilities.command.scripted;

import com.denizenscript.denizencore.objects.core.ListTag;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import net.md_5.bungee.api.chat.BaseComponent;
import org.bukkit.Bukkit;
import org.bukkit.Server;
import org.bukkit.command.CommandSender;
import org.bukkit.command.ConsoleCommandSender;
import org.bukkit.conversations.Conversation;
import org.bukkit.conversations.ConversationAbandonedEvent;
import org.bukkit.permissions.Permission;
import org.bukkit.permissions.PermissionAttachment;
import org.bukkit.permissions.PermissionAttachmentInfo;
import org.bukkit.plugin.Plugin;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Set;
import java.util.UUID;

/**
 * Used to send commands and record their output.
 */
public class DenizenCommandSender implements ConsoleCommandSender {

    static DenizenCommandSender answeringScript = null;

    public static CommandSender getConsole() {
        DenizenCommandSender sender = answeringScript;
        return sender != null && Bukkit.isPrimaryThread() ? sender : Bukkit.getConsoleSender();
    }

    private ArrayList<String> output = new ArrayList<>();

    public boolean silent = false;

    private final Spigot spigot = new Spigot() {
        @Override
        public void sendMessage(BaseComponent component) {
            DenizenCommandSender.this.sendMessage(BaseComponent.toLegacyText(component));
        }

        @Override
        public void sendMessage(BaseComponent... components) {
            DenizenCommandSender.this.sendMessage(BaseComponent.toLegacyText(components));
        }

        @Override
        public void sendMessage(UUID sender, BaseComponent component) {
            sendMessage(component);
        }

        @Override
        public void sendMessage(UUID sender, BaseComponent... components) {
            sendMessage(components);
        }
    };

    public ArrayList<String> getOutput() {
        return output;
    }

    public ListTag getOutputList() {
        synchronized (output) {
            return new ListTag(output);
        }
    }

    public void clearOutput() {
        synchronized (output) {
            output.clear();
        }
    }

    private void capture(String text) {
        synchronized (output) {
            output.add(text);
        }
    }

    @Override
    public void sendMessage(String s) {
        capture(s);
        if (!silent) {
            Bukkit.getServer().getConsoleSender().sendMessage(s);
        }
    }

    @Override
    public void sendMessage(String[] strings) {
        for (String string : strings) {
            sendMessage(string);
        }
    }

    @Override
    public void sendMessage(UUID uuid, String s) {
        capture(s);
        if (!silent) {
            Bukkit.getServer().getConsoleSender().sendMessage(uuid, s);
        }
    }

    @Override
    public void sendMessage(UUID uuid, String[] strings) {
        synchronized (output) {
            output.addAll(Arrays.asList(strings));
        }
        if (!silent) {
            Bukkit.getServer().getConsoleSender().sendMessage(uuid, strings);
        }
    }

    @Override
    public Server getServer() {
        return Bukkit.getConsoleSender().getServer();
    }

    @Override
    public void sendMessage(Component message) {
        capture(LegacyComponentSerializer.legacySection().serialize(message));
        if (!silent) {
            Bukkit.getServer().getConsoleSender().sendMessage(message);
        }
    }

    @Override
    public String getName() {
        return Bukkit.getConsoleSender().getName();
    }

    @Override
    public Component name() {
        return Bukkit.getConsoleSender().name();
    }

    @Override
    public Spigot spigot() {
        return spigot;
    }

    @Override
    public boolean isConversing() {
        return Bukkit.getConsoleSender().isConversing();
    }

    @Override
    public void acceptConversationInput(String s) {
        Bukkit.getConsoleSender().acceptConversationInput(s);
    }

    @Override
    public boolean beginConversation(Conversation conversation) {
        return Bukkit.getConsoleSender().beginConversation(conversation);
    }

    @Override
    public void abandonConversation(Conversation conversation) {
        Bukkit.getConsoleSender().abandonConversation(conversation);
    }

    @Override
    public void abandonConversation(Conversation conversation, ConversationAbandonedEvent conversationAbandonedEvent) {
        Bukkit.getConsoleSender().abandonConversation(conversation, conversationAbandonedEvent);
    }

    @Override
    public void sendRawMessage(String s) {
        // TODO: Maybe handle this?
        Bukkit.getConsoleSender().sendRawMessage(s);
    }

    @Override
    public void sendRawMessage(UUID uuid, String s) {
        // TODO: Maybe handle this?
        Bukkit.getConsoleSender().sendRawMessage(uuid, s);
    }

    @Override
    public boolean isPermissionSet(String s) {
        return Bukkit.getConsoleSender().isPermissionSet(s);
    }

    @Override
    public boolean isPermissionSet(Permission permission) {
        return Bukkit.getConsoleSender().isPermissionSet(permission);
    }

    @Override
    public boolean hasPermission(String s) {
        return Bukkit.getConsoleSender().hasPermission(s);
    }

    @Override
    public boolean hasPermission(Permission permission) {
        return Bukkit.getConsoleSender().hasPermission(permission);
    }

    @Override
    public PermissionAttachment addAttachment(Plugin plugin, String s, boolean b) {
        return Bukkit.getConsoleSender().addAttachment(plugin, s, b);
    }

    @Override
    public PermissionAttachment addAttachment(Plugin plugin) {
        return Bukkit.getConsoleSender().addAttachment(plugin);
    }

    @Override
    public PermissionAttachment addAttachment(Plugin plugin, String s, boolean b, int i) {
        return Bukkit.getConsoleSender().addAttachment(plugin, s, b, i);
    }

    @Override
    public PermissionAttachment addAttachment(Plugin plugin, int i) {
        return Bukkit.getConsoleSender().addAttachment(plugin, i);
    }

    @Override
    public void removeAttachment(PermissionAttachment permissionAttachment) {
        Bukkit.getConsoleSender().removeAttachment(permissionAttachment);
    }

    @Override
    public void recalculatePermissions() {
        Bukkit.getConsoleSender().recalculatePermissions();
    }

    @Override
    public Set<PermissionAttachmentInfo> getEffectivePermissions() {
        return Bukkit.getConsoleSender().getEffectivePermissions();
    }

    @Override
    public boolean isOp() {
        return Bukkit.getConsoleSender().isOp();
    }

    @Override
    public void setOp(boolean b) {
        Bukkit.getConsoleSender().setOp(b);
    }
}
