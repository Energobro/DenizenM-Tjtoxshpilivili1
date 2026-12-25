package com.denizenscript.denizen.paper;

import com.denizenscript.denizen.Denizen;
import com.denizenscript.denizen.nms.interfaces.packets.PacketOutChat;
import com.denizenscript.denizen.objects.EntityTag;
import com.denizenscript.denizen.objects.ItemTag;
import com.denizenscript.denizen.objects.MaterialTag;
import com.denizenscript.denizen.paper.datacomponents.ComponentAdaptersRegistry;
import com.denizenscript.denizen.paper.events.*;
import com.denizenscript.denizen.paper.properties.*;
import com.denizenscript.denizen.paper.tags.PaperTagBase;
import com.denizenscript.denizen.paper.tags.TextFormattingTags;
import com.denizenscript.denizen.paper.utilities.FormattedTextHelper;
import com.denizenscript.denizen.paper.utilities.PaperAPIToolsImpl;
import com.denizenscript.denizen.utilities.PaperAPITools;
import com.denizenscript.denizencore.events.ScriptEvent;
import com.denizenscript.denizencore.objects.properties.PropertyParser;
import com.denizenscript.denizencore.utilities.debugging.Debug;
import com.denizenscript.denizencore.utilities.debugging.DebugInternals;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.gson.GsonComponentSerializer;
import org.bukkit.Bukkit;

import java.util.ArrayList;
import java.util.List;

public class PaperModule {

    public static void init() {
        Debug.log("Loading Paper support module...");

        ScriptEvent.notNameParts.add(0, "PaperImpl");
        // Events
        ScriptEvent.registerScriptEvent(AnvilBlockDamagedScriptEvent.class);
        ScriptEvent.registerScriptEvent(AreaEnterExitScriptEventPaperImpl.class);
        ScriptEvent.registerScriptEvent(BlockPreDispenseScriptEvent.class);
        ScriptEvent.registerScriptEvent(CreeperIgnitesScriptEvent.class);
        ScriptEvent.registerScriptEvent(DragonEggFormScriptEvent.class);
        ScriptEvent.registerScriptEvent(EntityAddToWorldScriptEvent.class);
        ScriptEvent.registerScriptEvent(EntityKnocksbackEntityScriptEvent.class);
        ScriptEvent.registerScriptEvent(EntityLoadCrossbowScriptEvent.class);
        ScriptEvent.registerScriptEvent(EntityPathfindScriptEvent.class);
        ScriptEvent.registerScriptEvent(EntityRemoveFromWorldScriptEvent.class);
        ScriptEvent.registerScriptEvent(EntityStepsOnScriptEvent.class);
        ScriptEvent.registerScriptEvent(EntityTeleportedByPortalScriptEvent.class);
        ScriptEvent.registerScriptEvent(ExperienceOrbMergeScriptEvent.class);
        ScriptEvent.registerScriptEvent(PlayerAbsorbsExperienceScriptEvent.class);
        ScriptEvent.registerScriptEvent(PlayerBeaconEffectScriptEvent.class);
        ScriptEvent.registerScriptEvent(PlayerChangesFramedItemScriptEvent.class);
        ScriptEvent.registerScriptEvent(PlayerChoosesArrowScriptEvent.class);
        ScriptEvent.registerScriptEvent(PlayerChunkUnloadScriptEvent.class);
        ScriptEvent.registerScriptEvent(PlayerClicksFakeEntityScriptEvent.class);
        ScriptEvent.registerScriptEvent(PlayerClicksInRecipeBookScriptEvent.class);
        ScriptEvent.registerScriptEvent(PlayerClientOptionsChangeScriptEvent.class);
        ScriptEvent.registerScriptEvent(PlayerCustomClickScriptEvent.class);
        ScriptEvent.registerScriptEvent(PlayerCompletesAdvancementScriptEventPaperImpl.class);
        ScriptEvent.registerScriptEvent(PlayerDeepSleepScriptEvent.class);
        ScriptEvent.registerScriptEvent(PlayerElytraBoostScriptEvent.class);
        ScriptEvent.registerScriptEvent(PlayerFailsToMoveScriptEvent.class);
        ScriptEvent.registerScriptEvent(EntityEquipsArmorScriptEvent.class);
        ScriptEvent.registerScriptEvent(PlayerGrantedAdvancementCriterionScriptEvent.class);
        ScriptEvent.registerScriptEvent(PlayerHarvestsBlockScriptEvent.class);
        ScriptEvent.registerScriptEvent(PlayerInsertsIntoLecternScriptEvent.class);
        ScriptEvent.registerScriptEvent(PlayerInventorySlotChangeScriptEvent.class);
        ScriptEvent.registerScriptEvent(PlayerItemCooldownStartsScriptEvent.class);
        ScriptEvent.registerScriptEvent(PlayerItemTakesDamageScriptEventPaperImpl.class);
        ScriptEvent.registerScriptEvent(PlayerJumpsScriptEventPaperImpl.class);
        ScriptEvent.registerScriptEvent(PlayerLecternPageChangeScriptEvent.class);
        ScriptEvent.registerScriptEvent(PlayerLoadsWorldScriptEvent.class);
        ScriptEvent.registerScriptEvent(PlayerLoomPatternSelectScriptEvent.class);
        ScriptEvent.registerScriptEvent(PlayerNamesEntityScriptEvent.class);
        ScriptEvent.registerScriptEvent(PlayerOpenSignScriptEvent.class);
        ScriptEvent.registerScriptEvent(PlayerChangesUncheckedSignScriptEvent.class);
        ScriptEvent.registerScriptEvent(PlayerPicksBlockScriptEvent.class);
        ScriptEvent.registerScriptEvent(PlayerPicksEntityScriptEvent.class);
        ScriptEvent.registerScriptEvent(PlayerPreparesGrindstoneCraftScriptEvent.class);
        ScriptEvent.registerScriptEvent(PlayerQuitsScriptEventPaperImpl.class);
        ScriptEvent.registerScriptEvent(PlayerJoinsScriptEventPaperImpl.class);
        ScriptEvent.registerScriptEvent(PlayerRaiseLowerItemScriptEventPaperImpl.class);
        ScriptEvent.registerScriptEvent(PlayerReceivesLinksScriptEvent.class);
        ScriptEvent.registerScriptEvent(PlayerSelectsStonecutterRecipeScriptEvent.class);
        ScriptEvent.registerScriptEvent(PlayerSelectsTradeScriptEvent.class);
        ScriptEvent.registerScriptEvent(PlayerSetSpawnScriptEvent.class);
        ScriptEvent.registerScriptEvent(PlayerShieldDisableScriptEvent.class);
        ScriptEvent.registerScriptEvent(PlayerSpectatesEntityScriptEvent.class);
        ScriptEvent.registerScriptEvent(PlayerStopsSpectatingScriptEvent.class);
        ScriptEvent.registerScriptEvent(PlayerTracksEntityScriptEvent.class);
        ScriptEvent.registerScriptEvent(PlayerTradesWithMerchantScriptEvent.class);
        ScriptEvent.registerScriptEvent(PreEntitySpawnScriptEvent.class);
        ScriptEvent.registerScriptEvent(PrePlayerAttackEntityScriptEvent.class);
        ScriptEvent.registerScriptEvent(ProjectileCollideScriptEvent.class);
        ScriptEvent.registerScriptEvent(ServerListPingScriptEventPaperImpl.class);
        ScriptEvent.registerScriptEvent(ServerResourcesReloadedScriptEvent.class);
        ScriptEvent.registerScriptEvent(SkeletonHorseTrapScriptEvent.class);
        ScriptEvent.registerScriptEvent(TargetBlockHitScriptEvent.class);
        ScriptEvent.registerScriptEvent(UnknownCommandScriptEvent.class);
        ScriptEvent.registerScriptEvent(VaultChangesStateScriptEvent.class);
        ScriptEvent.registerScriptEvent(WardenChangesAngerLevelScriptEvent.class);
        ScriptEvent.registerScriptEvent(WorldBorderFinishesMovingScriptEvent.class);
        ScriptEvent.registerScriptEvent(WorldGameRuleChangeScriptEvent.class);

        // Properties
        PropertyParser.registerProperty(EntityArmsRaised.class, EntityTag.class);
        PropertyParser.registerProperty(EntityAutoExpire.class, EntityTag.class);
        PropertyParser.registerProperty(EntityBodyStingers.class, EntityTag.class);
        PropertyParser.registerProperty(EntityCarryingEgg.class, EntityTag.class);
        PropertyParser.registerProperty(EntityCanTick.class, EntityTag.class);
        PropertyParser.registerProperty(EntityDescription.class, EntityTag.class);
        PropertyParser.registerProperty(EntityDrinkingPotion.class, EntityTag.class);
        PropertyParser.registerProperty(EntityEggLayTime.class, EntityTag.class);
        PropertyParser.registerProperty(EntityFriction.class, EntityTag.class);
        PropertyParser.registerProperty(EntityImmovable.class, EntityTag.class);
        PropertyParser.registerProperty(EntityLeftHanded.class, EntityTag.class);
        PropertyParser.registerProperty(EntityMainHand.class, EntityTag.class);
        PropertyParser.registerProperty(EntityReputation.class, EntityTag.class);
        PropertyParser.registerProperty(EntityShouldBurn.class, EntityTag.class);
        PropertyParser.registerProperty(EntitySkin.class, EntityTag.class);
        PropertyParser.registerProperty(EntitySkinBlob.class, EntityTag.class);
        PropertyParser.registerProperty(EntitySkinTextures.class, EntityTag.class);
        PropertyParser.registerProperty(EntitySneaking.class, EntityTag.class);
        PropertyParser.registerProperty(EntityWaypointColor.class, EntityTag.class);
        PropertyParser.registerProperty(EntityWaypointStyle.class, EntityTag.class);
        PropertyParser.registerProperty(EntityWitherInvulnerable.class, EntityTag.class);
        PropertyParser.registerProperty(ItemArmorStand.class, ItemTag.class);
        PropertyParser.registerProperty(ItemRemovedComponents.class, ItemTag.class);
        PropertyParser.registerProperty(MaterialChainPart.class, MaterialTag.class);

        ComponentAdaptersRegistry.register();
        PaperElementExtensions.register();
        PaperEntityExtensions.register();
        PaperItemExtensions.register();
        PaperPlayerExtensions.register();
        PaperWorldExtensions.register();
        new TextFormattingTags();
        // Paper Tags
        new PaperTagBase();

        // Other helpers
        Bukkit.getPluginManager().registerEvents(new PaperEventHelpers(), Denizen.getInstance());
        DebugInternals.alternateTrimLogic = FormattedTextHelper::bukkitSafeDebugTrimming;
        PaperAPITools.instance = new PaperAPIToolsImpl();
        PacketOutChat.convertComponentToJsonString = (o) -> componentToJson((Component) o);
    }

    public static Component jsonToComponent(String json) {
        if (json == null) {
            return null;
        }
        try {
            return GsonComponentSerializer.gson().deserialize(json);
        }
        catch (Exception ex) {
            Debug.verboseLog("Failed to parse json to component: " + json);
            throw ex;
        }
    }

    public static String componentToJson(Component component) {
        if (component == null) {
            return null;
        }
        return GsonComponentSerializer.gson().serialize(component);
    }

    public static List<String> stringifyComponentList(List<Component> components) {
        List<String> result = new ArrayList<>(components.size());
        for (Component component : components) {
            result.add(FormattedTextHelper.stringify(component));
        }
        return result ;
    }
}
