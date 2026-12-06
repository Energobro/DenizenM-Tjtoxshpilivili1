package com.denizenscript.denizen.paper.utilities;

import com.denizenscript.denizen.Denizen;
import com.denizenscript.denizen.nms.NMSHandler;
import com.denizenscript.denizen.objects.ItemTag;
import com.denizenscript.denizen.objects.LocationTag;
import com.denizenscript.denizen.paper.PaperModule;
import com.denizenscript.denizen.scripts.commands.entity.TeleportCommand;
import com.denizenscript.denizen.scripts.containers.core.ItemScriptContainer;
import com.denizenscript.denizen.scripts.containers.core.ItemScriptHelper;
import com.denizenscript.denizen.utilities.PaperAPITools;
import com.denizenscript.denizencore.DenizenCore;
import com.denizenscript.denizencore.objects.Mechanism;
import com.denizenscript.denizencore.objects.core.ElementTag;
import com.denizenscript.denizencore.objects.core.ListTag;
import com.denizenscript.denizencore.tags.TagContext;
import com.denizenscript.denizencore.utilities.CoreUtilities;
import com.denizenscript.denizen.objects.EntityTag;
import com.denizenscript.denizencore.scripts.ScriptEntry;
import com.denizenscript.denizencore.utilities.debugging.Debug;
import com.destroystokyo.paper.profile.PlayerProfile;
import com.destroystokyo.paper.profile.ProfileProperty;
import io.papermc.paper.entity.TeleportFlag;
import io.papermc.paper.potion.PotionMix;
import io.papermc.paper.world.WeatheringCopperState;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.serializer.gson.GsonComponentSerializer;
import net.md_5.bungee.api.chat.BaseComponent;
import net.md_5.bungee.api.chat.TextComponent;
import io.papermc.paper.world.flag.FeatureDependant;
import org.bukkit.*;
import org.bukkit.block.Sign;
import org.bukkit.block.sign.Side;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.*;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.inventory.*;
import org.bukkit.inventory.meta.BookMeta;
import org.bukkit.inventory.meta.PotionMeta;
import org.bukkit.potion.PotionBrewer;
import org.bukkit.scoreboard.Team;
import org.bukkit.util.Consumer;

import java.net.URI;
import java.util.*;
import java.util.function.Predicate;
import java.util.stream.Collectors;

public class PaperAPIToolsImpl extends PaperAPITools {

    @Override
    public Inventory createInventory(InventoryHolder holder, int slots, String title) {
        return Bukkit.getServer().createInventory(holder, slots, FormattedTextHelper.parse(title, NamedTextColor.BLACK));
    }

    @Override
    public Inventory createInventory(InventoryHolder holder, InventoryType type, String title) {
        return Bukkit.getServer().createInventory(holder, type, FormattedTextHelper.parse(title, NamedTextColor.BLACK));
    }

    @Override
    public String parseComponent(Object input) {
        if (input == null) {
            return null;
        }
        if (input instanceof Component component) {
            return FormattedTextHelper.stringify(component);
        }
        else if (input instanceof BaseComponent[] components) {
            return FormattedTextHelper.stringify(PaperModule.jsonToComponent(bungeeToJson(components.length == 1 ? components[0] : new TextComponent(components))));
        }
        else if (input instanceof BaseComponent component) {
            return FormattedTextHelper.stringify(PaperModule.jsonToComponent(bungeeToJson(component)));
        }
        return super.parseComponent(input);
    }

    @Override
    public String getTitle(Inventory inventory) {
        // TODO: Paper lacks an inventory.getTitle? 0.o
        return NMSHandler.instance.getTitle(inventory);
    }

    @Override
    public void addLink(ServerLinks links, String display, URI uri) {
        links.addLink(FormattedTextHelper.parse(display, NamedTextColor.WHITE), uri);
    }

    @Override
    public void setCustomName(Entity entity, String name) {
        entity.customName(FormattedTextHelper.parse(name, NamedTextColor.WHITE));
    }

    @Override
    public String getCustomName(Entity entity) {
        return FormattedTextHelper.stringify(entity.customName());
    }

    @Override
    public void setPlayerListName(Player player, String name) {
        player.playerListName(FormattedTextHelper.parse(name, NamedTextColor.WHITE));
    }

    @Override
    public String getPlayerListName(Player player) {
        return FormattedTextHelper.stringify(player.playerListName());
    }

    @Override
    public List<String> getSignLines(Sign sign) {
        return PaperModule.stringifyComponentList(sign.getSide(Side.FRONT).lines());
    }

    @Override
    public List<String> getSignBackLines(Sign sign) {
        return PaperModule.stringifyComponentList(sign.getSide(Side.BACK).lines());
    }

    @Override
    public void setSignLine(Sign sign, int line, String text) {
        sign.getSide(Side.FRONT).line(line, FormattedTextHelper.parse(text == null ? "" : text, NamedTextColor.BLACK));
    }

    @Override
    public void setSignBackLine(Sign sign, int line, String text) {
        sign.getSide(Side.BACK).line(line, FormattedTextHelper.parse(text == null ? "" : text, NamedTextColor.BLACK));
    }

    @Override
    public void sendResourcePack(Player player, String url, String hash, boolean forced, String prompt) {
        if (prompt == null && !forced) {
            super.sendResourcePack(player, url, hash, false, null);
        }
        else {
            player.setResourcePack(url, CoreUtilities.toLowerCase(hash), forced, FormattedTextHelper.parse(prompt, NamedTextColor.WHITE));
        }
    }

    @Override
    public void sendSignUpdate(Player player, Location loc, String[] text) {
        List<Component> components = new ArrayList<>();
        for (String line : text) {
            components.add(FormattedTextHelper.parse(line, NamedTextColor.BLACK));
        }
        player.sendSignChange(loc, components);
    }

    @Override
    public String getCustomName(Nameable object) {
        return FormattedTextHelper.stringify(object.customName());
    }

    @Override
    public void setCustomName(Nameable object, String name) {
        object.customName(FormattedTextHelper.parse(name, NamedTextColor.BLACK));
    }

    @Override
    public InventoryView openAnvil(Player player, Location loc) {
        return player.openAnvil(loc, true);
    }

    @Override
    public void teleport(Entity entity, Location loc, PlayerTeleportEvent.TeleportCause cause, List<TeleportCommand.EntityState> entityTeleportFlags, List<TeleportCommand.Relative> relativeTeleportFlags) {
        List<TeleportFlag> teleportFlags = new ArrayList<>();
        if (entityTeleportFlags != null) {
            for (TeleportCommand.EntityState entityTeleportFlag : entityTeleportFlags) {
                teleportFlags.add(TeleportFlag.EntityState.values()[entityTeleportFlag.ordinal()]);
            }
        }
        if (relativeTeleportFlags != null) {
            // TODO: MC 1.21.3: Paper updated this API to work differently due to underlying Minecraft changes.
            for (TeleportCommand.Relative relativeTeleportFlag : relativeTeleportFlags) {
                teleportFlags.add(new ElementTag(relativeTeleportFlag.name()).asEnum(TeleportFlag.Relative.class));
            }
        }
        entity.teleport(loc, cause, teleportFlags.toArray(new TeleportFlag[0]));
    }

    @Override
    public void teleportAsync(Entity entity, Location loc, PlayerTeleportEvent.TeleportCause cause, List<TeleportCommand.EntityState> entityTeleportFlags, List<TeleportCommand.Relative> relativeTeleportFlags) {
        teleportAsync(entity, loc, cause, entityTeleportFlags, relativeTeleportFlags, null);
    }

    @Override
    public void teleportAsync(Entity entity, Location loc, PlayerTeleportEvent.TeleportCause cause, List<TeleportCommand.EntityState> entityTeleportFlags, List<TeleportCommand.Relative> relativeTeleportFlags, Consumer<Boolean> callback) {
        teleportAsync(entity, loc, cause, entityTeleportFlags, relativeTeleportFlags, callback, null);
    }

    @Override
    public void teleportAsync(Entity entity, Location loc, PlayerTeleportEvent.TeleportCause cause, List<TeleportCommand.EntityState> entityTeleportFlags, List<TeleportCommand.Relative> relativeTeleportFlags, Consumer<Boolean> callback, ScriptEntry scriptEntry) {
        List<TeleportFlag> teleportFlags = new ArrayList<>();
        if (entityTeleportFlags != null) {
            for (TeleportCommand.EntityState entityTeleportFlag : entityTeleportFlags) {
                teleportFlags.add(TeleportFlag.EntityState.values()[entityTeleportFlag.ordinal()]);
            }
        }
        if (relativeTeleportFlags != null) {
            for (TeleportCommand.Relative relativeTeleportFlag : relativeTeleportFlags) {
                teleportFlags.add(new ElementTag(relativeTeleportFlag.name()).asEnum(TeleportFlag.Relative.class));
            }
        }
        entity.teleportAsync(loc, cause, teleportFlags.toArray(new TeleportFlag[0])).whenComplete((success, ex) -> {
            DenizenCore.runOnMainThread(() -> {
                if (ex != null) {
                    if (scriptEntry != null) {
                        Debug.echoError(scriptEntry, ex);
                    }
                    else {
                        Debug.echoError(ex);
                    }
                    if (callback != null) {
                        callback.accept(false);
                    }
                    return;
                }
                boolean succeeded = Boolean.TRUE.equals(success);
                if (!succeeded && entity.isValid()) {
                    String message = "Async teleport of '" + new EntityTag(entity).getDenizenObject().identify() + "' to " + loc + " was refused - likely cancelled by another plugin, or the destination is unreachable.";
                    if (scriptEntry != null) {
                        Debug.echoError(scriptEntry, message);
                    }
                    else {
                        Debug.echoError(message);
                    }
                }
                if (callback != null) {
                    callback.accept(succeeded);
                }
            });
        });
    }

    record BrewingRecipeMatchers(String inputMatcher, String ingredientMatcher) {}
    public static final Map<NamespacedKey, BrewingRecipeMatchers> potionMixes = new HashMap<>();

    @Override
    public void registerBrewingRecipe(String keyName, ItemStack result, String input, String ingredient, ItemScriptContainer itemScriptContainer) {
        TagContext context = DenizenCore.implementation.getTagContext(itemScriptContainer);
        RecipeChoice inputChoice = parseBrewingRecipeChoice(itemScriptContainer, input, context);
        if (inputChoice == null) {
            return;
        }
        RecipeChoice ingredientChoice = parseBrewingRecipeChoice(itemScriptContainer, ingredient, context);
        if (ingredientChoice == null) {
            return;
        }
        NamespacedKey key = new NamespacedKey(Denizen.getInstance(), keyName);
        potionMixes.put(key, new BrewingRecipeMatchers(input.startsWith("matcher:") ? input : null, ingredient.startsWith("matcher:") ? ingredient : null));
        Bukkit.getPotionBrewer().addPotionMix(new PotionMix(key, result, inputChoice, ingredientChoice));
    }

    @Override
    public void clearBrewingRecipes() {
        PotionBrewer brewer = Bukkit.getPotionBrewer();
        for (NamespacedKey mix : new ArrayList<>(potionMixes.keySet())) {
            brewer.removePotionMix(mix);
            potionMixes.remove(mix);
        }
    }

    public static RecipeChoice parseBrewingRecipeChoice(ItemScriptContainer container, String choice, TagContext context) {
        if (choice.startsWith("matcher:")) {
            String matcher = choice.substring("matcher:".length());
            return PotionMix.createPredicateChoice(item -> new ItemTag(item).tryAdvancedMatcher(matcher, context));
        }
        boolean exact = true;
        if (choice.startsWith("material:")) {
            choice = choice.substring("material:".length());
            exact = false;
        }
        ItemStack[] items = ItemScriptHelper.textToItemArray(container, choice, exact);
        if (items == null) {
            return null;
        }
        if (exact) {
            return new RecipeChoice.ExactChoice(items);
        }
        Material[] mats = new Material[items.length];
        for (int i = 0; i < items.length; i++) {
            mats[i] = items[i].getType();
        }
        return new RecipeChoice.MaterialChoice(mats);
    }

    @Override
    public String getBrewingRecipeInputMatcher(NamespacedKey recipeId) {
        BrewingRecipeMatchers matchers = potionMixes.get(recipeId);
        return matchers != null ? matchers.inputMatcher() : null;
    }

    @Override
    public String getBrewingRecipeIngredientMatcher(NamespacedKey recipeId) {
        BrewingRecipeMatchers matchers = potionMixes.get(recipeId);
        return matchers != null ? matchers.ingredientMatcher() : null;
    }

    @Override
    public RecipeChoice createPredicateRecipeChoice(Predicate<ItemStack> predicate) {
        return PotionMix.createPredicateChoice(predicate);
    }

    @Override
    public String getDeathMessage(PlayerDeathEvent event) {
        return FormattedTextHelper.stringify(event.deathMessage());
    }

    @Override
    public void setDeathMessage(PlayerDeathEvent event, String message) {
        event.deathMessage(FormattedTextHelper.parse(message, NamedTextColor.WHITE));
    }

    public Set<UUID> modifiedTextures = new HashSet<>();

    @Override
    public void setSkin(Player player, String name) {
        // Note: this API is present on all supported versions, but currently used for 1.19+ only
        PlayerProfile skinProfile = Bukkit.createProfile(name);
        boolean isOwnName = CoreUtilities.equalsIgnoreCase(player.getName(), name);
        if (isOwnName && modifiedTextures.contains(player.getUniqueId())) {
            skinProfile.removeProperty("textures");
        }
        Bukkit.getScheduler().runTaskAsynchronously(Denizen.instance, () -> {
            if (!skinProfile.complete()) {
                return;
            }
            DenizenCore.runOnMainThread(() -> {
                PlayerProfile playerProfile = player.getPlayerProfile();
                ProfileProperty textures = getProfileProperty(skinProfile, "textures");
                if (textures != null) {
                    playerProfile.setProperty(textures);
                }
                else {
                    playerProfile.removeProperty("textures");
                }
                player.setPlayerProfile(playerProfile);
                if (isOwnName) {
                    modifiedTextures.remove(player.getUniqueId());
                }
                else {
                    modifiedTextures.add(player.getUniqueId());
                }
            });
        });
    }

    @Override
    public void setSkinBlob(Player player, String blob) {
        List<String> split = CoreUtilities.split(blob, ';');
        PlayerProfile playerProfile = player.getPlayerProfile();
        ProfileProperty currentTextures = getProfileProperty(playerProfile, "textures");
        String value = split.get(0);
        String signature = split.size() > 1 ? split.get(1) : null;
        if (currentTextures == null || (!value.equals(currentTextures.getValue()) && (signature == null || !signature.equals(currentTextures.getSignature())))) {
            modifiedTextures.add(player.getUniqueId());
        }
        playerProfile.setProperty(new ProfileProperty("textures", value, signature));
        player.setPlayerProfile(playerProfile);
    }

    public ProfileProperty getProfileProperty(PlayerProfile profile, String name) {
        for (ProfileProperty property : profile.getProperties()) {
            if (property.getName().equals(name)) {
                return property;
            }
        }
        return null;
    }

    @Override
    public <T extends Entity> T spawnEntity(Location location, Class<T> type, Consumer<T> configure, CreatureSpawnEvent.SpawnReason reason) {
        return location.getWorld().spawn(location, type, configure, reason);
    }

    @Override
    public void setTeamPrefix(Team team, String prefix) {
        team.prefix(FormattedTextHelper.parse(prefix, NamedTextColor.WHITE));
    }

    @Override
    public void setTeamSuffix(Team team, String suffix) {
        team.suffix(FormattedTextHelper.parse(suffix, NamedTextColor.WHITE));
    }

    @Override
    public String getTeamPrefix(Team team) {
        return FormattedTextHelper.stringify(team.prefix());
    }

    @Override
    public String getTeamSuffix(Team team) {
        return FormattedTextHelper.stringify(team.suffix());
    }

    @Override
    public String convertTextToMiniMessage(String text, boolean splitNewlines) {
        if (splitNewlines) {
            List<String> lines = CoreUtilities.split(text, '\n');
            return lines.stream().map(l -> convertTextToMiniMessage(l, false)).collect(Collectors.joining("\n"));
        }
        return MiniMessage.miniMessage().serialize(FormattedTextHelper.parse(text, NamedTextColor.WHITE, false));
    }

    @Override
    public Merchant createMerchant(String title) {
        return Bukkit.createMerchant(FormattedTextHelper.parse(title, NamedTextColor.BLACK));
    }

    @Override
    public String getText(TextDisplay textDisplay) {
        return FormattedTextHelper.stringify(textDisplay.text());
    }

    @Override
    public void setText(TextDisplay textDisplay, String text) {
        textDisplay.text(FormattedTextHelper.parse(text, NamedTextColor.WHITE));
    }

    @Override
    public void kickPlayer(Player player, String message) {
        player.kick(FormattedTextHelper.parse(message, NamedTextColor.WHITE));
    }

    @Override
    public String getClientBrand(Player player) {
        String clientBrand = player.getClientBrandName();
        return clientBrand != null ? clientBrand : "unknown";
    }

    @Override
    public Object parseToKyori(String text) {
        return FormattedTextHelper.parse(text, NamedTextColor.WHITE);
    }

    @Override
    public String parseTextToAdventureJson(String text) {
        Component parsed = FormattedTextHelper.parse(text, NamedTextColor.WHITE);
        return GsonComponentSerializer.gson().serialize(parsed);
    }

    @Override
    public boolean canUseEquipmentSlot(LivingEntity entity, EquipmentSlot slot) {
        return entity.canUseEquipmentSlot(slot);
    }

    @Override
    public boolean hasCustomName(PotionMeta meta) {
        return meta.hasCustomPotionName();
    }

    @Override
    public void setMaterialTags(Material type, Set<NamespacedKey> tags) {
        BlockTagsSetter.INSTANCE.setTags(type, tags);
    }

    @Override
    public String getPage(BookMeta meta, int page) {
        return FormattedTextHelper.stringify(meta.page(page));
    }

    @Override
    public ListTag getPages(BookMeta meta) {
        return new ListTag(meta.pages(), page -> new ElementTag(FormattedTextHelper.stringify(page), true));
    }

    @Override
    public void addPage(BookMeta meta, String page) {
        meta.addPages(FormattedTextHelper.parse(page, NamedTextColor.BLACK));
    }

    @Override
    public void setPages(BookMeta meta, List<String> pages) {
        List<Component> parsedPages = new ArrayList<>(pages.size());
        for (String page : pages) {
            parsedPages.add(FormattedTextHelper.parse(page, NamedTextColor.BLACK));
        }
        meta.setPages(new ArrayList<>());
        meta.addPages(parsedPages.toArray(new Component[0]));
    }

    @Override
    public void setJsonPages(BookMeta meta, List<String> jsonPages) {
        List<Component> parsedPages = new ArrayList<>(jsonPages.size());
        for (String jsonPage : jsonPages) {
            parsedPages.add(PaperModule.jsonToComponent(jsonPage));
        }
        meta.setPages(new ArrayList<>());
        meta.addPages(parsedPages.toArray(new Component[0]));
    }

    @Override
    public void sendMessage(CommandSender sender, String text) {
        sender.sendMessage(FormattedTextHelper.parse(text, NamedTextColor.WHITE));
    }

    @Override
    public void sendMessage(CommandSender sender, String text, UUID senderId) {
        sender.sendMessage(FormattedTextHelper.parse(text, NamedTextColor.WHITE));
    }

    @Override
    public void broadcast(String text, Predicate<Player> filter) {
        Component message = null;
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (filter == null || filter.test(player)) {
                if (message == null) {
                    message = FormattedTextHelper.parse(text, NamedTextColor.WHITE);
                }
                player.sendMessage(message);
            }
        }
    }

    @Override
    public void sendActionBar(Player player, String text) {
        player.sendActionBar(FormattedTextHelper.parse(text, NamedTextColor.WHITE));
    }

    @Override
    public void spawnParticle(Collection<Player> players, Particle particle, Location location, int count, double offsetX, double offsetY, double offsetZ, double extra, Object data, boolean forced) {
        // The world is passed to the builder explicitly rather than letting it read one off the location, because ParticleBuilder.spawn() calls
        // getWorld() on whatever location it holds - and on a LocationTag that is the resolve-through-Bukkit-and-cache-back path, a get on
        // CraftServer.worlds, which is a plain LinkedHashMap. The location(World, x, y, z) overload builds a plain Bukkit Location instead, so the
        // getWorld() inside spawn() is only a field read. Taking the world from a receiver is likewise a walk down entity.level().getWorld().
        // That is what lets 'playeffect ... targets:<player>' run on an async script's own thread - see PlayEffectCommand.isAsyncSafe.
        // Behaviour is unchanged: the world only picks which level does the sending, and sendParticlesSource still drops any receiver whose own
        // level differs, so passing the whole list keeps the existing cross-world filtering exactly as it was.
        String worldName = location instanceof LocationTag locationTag ? locationTag.getWorldName() : location.getWorld() == null ? null : location.getWorld().getName();
        if (worldName == null) {
            // A location with no world at all is a script error, and used to surface as an NPE from inside the particle call - so say so rather than going quiet.
            Debug.echoError("Cannot play an effect at a location with no world: " + location);
            return;
        }
        if (players.isEmpty()) {
            return;
        }
        World world = null;
        for (Player player : players) {
            if (player.getWorld().getName().equals(worldName)) {
                world = player.getWorld();
                break;
            }
        }
        if (world == null) {
            // Nobody is in the location's world, so every receiver would have been filtered out anyway.
            return;
        }
        particle.builder()
                .location(world, location.getX(), location.getY(), location.getZ())
                .count(count)
                .offset(offsetX, offsetY, offsetZ)
                .extra(extra)
                .data(data)
                .force(forced)
                .receivers(players)
                .spawn();
    }

    @Override
    public String parseTextToJson(String formattedText, BaseColor baseColor) {
        return PaperModule.componentToJson(FormattedTextHelper.parse(formattedText, switch (baseColor) {
            case WHITE -> NamedTextColor.WHITE;
            case BLACK -> NamedTextColor.BLACK;
            case GRAY -> NamedTextColor.GRAY;
            case DARK_GRAY -> NamedTextColor.DARK_GRAY;
        }));
    }

    @Override
    public String parseJsonToText(String json) {
        return FormattedTextHelper.stringify(PaperModule.jsonToComponent(json));
    }

    @Override
    public double[] getRecentTps() {
        return Bukkit.getTPS();
    }

    @Override
    public String getCopperGolemState(CopperGolem copperGolem) {
        return copperGolem.getWeatheringState().name();
    }

    @Override
    public void setCopperGolemState(ElementTag variant, CopperGolem copperGolem, Mechanism mechanism) {
        if (mechanism.requireEnum(WeatheringCopperState.class)) {
            copperGolem.setWeatheringState(variant.asEnum(WeatheringCopperState.class));
        }
    }

    @Override
    public boolean isEnabledByFeature(Material material, World world) {
        // Paper has no Material.isEnabledByFeature - the world holds the feature flags and is asked instead.
        // A material that isn't an item (fire, water, piston heads, ...) only has a block form to ask about, so pick whichever it has.
        FeatureDependant dependant = material.isItem() ? material.asItemType() : material.asBlockType();
        return world.isEnabled(dependant);
    }
}