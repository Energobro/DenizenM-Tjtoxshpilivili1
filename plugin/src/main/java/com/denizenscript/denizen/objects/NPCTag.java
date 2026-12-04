package com.denizenscript.denizen.objects;

import com.denizenscript.denizen.Denizen;
import com.denizenscript.denizen.npc.DenizenNPCHelper;
import com.denizenscript.denizen.npc.traits.*;
import com.denizenscript.denizen.scripts.commands.npc.EngageCommand;
import com.denizenscript.denizen.scripts.containers.core.AssignmentScriptContainer;
import com.denizenscript.denizen.scripts.containers.core.InteractScriptContainer;
import com.denizenscript.denizen.scripts.containers.core.InteractScriptHelper;
import com.denizenscript.denizen.scripts.triggers.AbstractTrigger;
import com.denizenscript.denizen.tags.core.NPCTagBase;
import com.denizenscript.denizen.utilities.BukkitImplDeprecations;
import com.denizenscript.denizencore.flags.AbstractFlagTracker;
import com.denizenscript.denizencore.flags.FlaggableObject;
import com.denizenscript.denizencore.objects.*;
import com.denizenscript.denizencore.objects.core.*;
import com.denizenscript.denizencore.tags.Attribute;
import com.denizenscript.denizencore.tags.ObjectTagProcessor;
import com.denizenscript.denizencore.tags.TagContext;
import com.denizenscript.denizencore.utilities.CoreConfiguration;
import com.denizenscript.denizencore.utilities.CoreUtilities;
import com.denizenscript.denizencore.utilities.debugging.Debug;
import net.citizensnpcs.api.CitizensAPI;
import net.citizensnpcs.api.ai.Navigator;
import net.citizensnpcs.api.ai.TeleportStuckAction;
import net.citizensnpcs.api.event.DespawnReason;
import net.citizensnpcs.api.npc.NPC;
import net.citizensnpcs.api.npc.NPCRegistry;
import net.citizensnpcs.api.trait.Trait;
import net.citizensnpcs.api.trait.trait.Equipment;
import net.citizensnpcs.api.trait.trait.Owner;
import net.citizensnpcs.api.util.DataKey;
import net.citizensnpcs.api.util.MemoryDataKey;
import net.citizensnpcs.npc.ai.NPCHolder;
import net.citizensnpcs.npc.skin.SkinnableEntity;
import net.citizensnpcs.trait.*;
import net.citizensnpcs.trait.waypoint.*;
import net.citizensnpcs.util.Anchor;
import net.citizensnpcs.util.Pose;
import org.bukkit.*;
import org.bukkit.entity.*;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

import java.util.*;

public class NPCTag implements ObjectTag, Adjustable, InventoryHolder, EntityFormObject, FlaggableObject {

    // <--[ObjectType]
    // @name NPCTag
    // @prefix n
    // @base EntityTag
    // @implements FlaggableObject
    // @ExampleTagBase npc
    // @ExampleValues <npc>
    // @ExampleForReturns
    // - kill %VALUE%
    // @ExampleForReturns
    // - heal %VALUE%
    // @ExampleForReturns
    // - walk %VALUE% <player.location>
    // @format
    // The identity format for NPCs is the NPC's id number.
    // For example, 'n@5'.
    // Or, an NPC's id number, followed by a comma, followed by a custom registry name.
    // For example 'n@12,specialnpcs'
    //
    // @description
    // An NPCTag represents an NPC configured through Citizens.
    //
    // This object type is flaggable.
    // Flags on this object type will be stored in the Citizens saves.yml file, under the 'denizen_flags' trait.
    //
    // -->

    public static NPCRegistry getRegistryByName(String name) {
        NPCRegistry registry = CitizensAPI.getNamedNPCRegistry(name);
        if (registry != null) {
            return registry;
        }
        for (NPCRegistry possible : CitizensAPI.getNPCRegistries()) {
            if (possible.getName().equals(name)) {
                return possible;
            }
        }
        return null;
    }

    public static NPCTag fromEntity(Entity entity) {
        return new NPCTag(((NPCHolder) entity).getNPC());
    }

    @Fetchable("n")
    public static NPCTag valueOf(String string, TagContext context) {
        if (string == null) {
            return null;
        }
        if (string.startsWith("n@")) {
            string = string.substring("n@".length());
        }
        NPCRegistry registry;
        int commaIndex = string.indexOf(',');
        String idText = string;
        if (commaIndex == -1) {
            registry = CitizensAPI.getNPCRegistry();
        }
        else {
            registry = getRegistryByName(string.substring(commaIndex + 1));
            if (registry == null) {
                if (context == null || context.showErrors()) {
                    Debug.echoError("Unknown NPC registry for '" + string + "'.");
                }
                return null;
            }
            idText = string.substring(0, commaIndex);
        }
        if (ArgumentHelper.matchesInteger(idText)) {
            int id = Integer.parseInt(idText);
            NPC npc = registry.getById(id);
            if (npc != null) {
                return new NPCTag(npc);
            }
            else if (context == null || context.showErrors()) {
                Debug.echoError("NPC '" + id + "' does not exist in " + registry.getName() + ".");
            }
        }
        return null;
    }

    public static boolean matches(String string) {
        if (CoreUtilities.toLowerCase(string).startsWith("n@")) {
            return true;
        }
        if (valueOf(string, CoreUtilities.noDebugContext) != null) {
            return true;
        }
        return false;
    }

    public boolean isValid() {
        return npc != null && npc.getOwningRegistry().getById(npc.getId()) != null;
    }

    @Override
    public AbstractFlagTracker getFlagTracker() {
        return npc.getOrAddTrait(DenizenFlagsTrait.class).fullFlagData;
    }

    public boolean hasFlag(String flag) {
        DenizenFlagsTrait flagTrait = npc.getTraitNullable(DenizenFlagsTrait.class);
        if (flagTrait == null) {
            return false;
        }
        return flagTrait.fullFlagData.hasFlag(flag);
    }

    @Override
    public void reapplyTracker(AbstractFlagTracker tracker) {
        // Nothing to do.
    }

    public NPC npc;

    public NPCTag(NPC citizensNPC) {
        this.npc = citizensNPC;
    }

    public NPC getCitizen() {
        return npc;
    }

    public Entity getEntity() {
        try {
            return getCitizen().getEntity();
        }
        catch (NullPointerException ex) {
            Debug.echoError("Uh oh! Denizen has encountered a NPE while trying to fetch an NPC entity. " +
                    "Has this NPC been removed?");
            if (CoreConfiguration.debugVerbose) {
                Debug.echoError(ex);
            }
            return null;
        }
    }

    public LivingEntity getLivingEntity() {
        try {
            if (getCitizen().getEntity() instanceof LivingEntity) {
                return (LivingEntity) getCitizen().getEntity();
            }
            else {
                Debug.log("Uh oh! Tried to get the living entity of a non-living NPC!");
                return null;
            }
        }
        catch (NullPointerException ex) {
            Debug.echoError("Uh oh! Denizen has encountered a NPE while trying to fetch an NPC livingEntity. " +
                    "Has this NPC been removed?");
            if (CoreConfiguration.debugVerbose) {
                Debug.echoError(ex);
            }
            return null;
        }
    }

    @Override
    public EntityTag getDenizenEntity() {
        try {
            return new EntityTag(getCitizen().getEntity());
        }
        catch (NullPointerException ex) {
            Debug.echoError("Uh oh! Denizen has encountered a NPE while trying to fetch an NPC EntityTag. " +
                    "Has this NPC been removed?");
            if (CoreConfiguration.debugVerbose) {
                Debug.echoError(ex);
            }
            return null;
        }
    }

    @Override
    public Inventory getInventory() {
        return DenizenNPCHelper.getInventory(getCitizen());
    }

    public InventoryTag getDenizenInventory() {
        return new InventoryTag(getInventory(), this);
    }

    public EntityType getEntityType() {
        return getCitizen().getEntity().getType();
    }

    public Navigator getNavigator() {
        return getCitizen().getNavigator();
    }

    public int getId() {
        return npc.getId();
    }

    public String getName() {
        return getCitizen().getName();
    }

    public List<InteractScriptContainer> getInteractScripts() {
        return InteractScriptHelper.getInteractScripts(this);
    }

    public List<InteractScriptContainer> getInteractScripts(PlayerTag player, Class<? extends AbstractTrigger> triggerType) {
        return InteractScriptHelper.getInteractScripts(this, player, true, triggerType);
    }

    public List<InteractScriptContainer> getInteractScriptsQuietly(PlayerTag player, Class<? extends AbstractTrigger> triggerType) {
        return InteractScriptHelper.getInteractScripts(this, player, false, triggerType);
    }

    public void destroy() {
        getCitizen().destroy();
    }

    @Override
    public LocationTag getLocation() {
        if (isSpawned()) {
            return new LocationTag(getEntity().getLocation());
        }
        else {
            return new LocationTag(getCitizen().getStoredLocation());
        }
    }

    public LocationTag getEyeLocation() {
        if (isSpawned() && getCitizen().getEntity() instanceof LivingEntity) {
            return new LocationTag(((LivingEntity) getCitizen().getEntity()).getEyeLocation());
        }
        else if (isSpawned()) {
            return new LocationTag(getEntity().getLocation());
        }
        else {
            return new LocationTag(getCitizen().getStoredLocation());
        }
    }

    public World getWorld() {
        if (isSpawned()) {
            return getEntity().getWorld();
        }
        else {
            return getCitizen().getStoredLocation().getWorld();
        }
    }

    @Override
    public String toString() {
        return identify();
    }

    @Override
    public Object getJavaObject() {
        return getCitizen();
    }

    public boolean isSpawned() {
        return npc.isSpawned();
    }

    public UUID getOwner() {
        return getCitizen().getOrAddTrait(Owner.class).getOwnerId();
    }

    public Equipment getEquipmentTrait() {
        return getCitizen().getOrAddTrait(Equipment.class);
    }

    public NicknameTrait getNicknameTrait() {
        return getCitizen().getOrAddTrait(NicknameTrait.class);
    }

    public FishingTrait getFishingTrait() {
        return getCitizen().getOrAddTrait(FishingTrait.class);
    }

    public net.citizensnpcs.api.trait.trait.Inventory getInventoryTrait() {
        return getCitizen().getOrAddTrait(net.citizensnpcs.api.trait.trait.Inventory.class);
    }

    public PushableTrait getPushableTrait() {
        return getCitizen().getOrAddTrait(PushableTrait.class);
    }

    public LookClose getLookCloseTrait() {
        return getCitizen().getOrAddTrait(LookClose.class);
    }

    public TriggerTrait getTriggerTrait() {
        return getCitizen().getOrAddTrait(TriggerTrait.class);
    }

    public ListTag action(String actionName, PlayerTag player, Map<String, ObjectTag> context) {
        ListTag result = new ListTag();
        if (getCitizen() != null) {
            if (getCitizen().hasTrait(AssignmentTrait.class)) {
                for (AssignmentScriptContainer container : getCitizen().getOrAddTrait(AssignmentTrait.class).containerCache) {
                    if (container != null && container.shouldEnable()) {
                        ListTag singleResult = Denizen.getInstance().npcHelper.getActionHandler().doAction(actionName, this, player, container, context);
                        if (singleResult != null) {
                            result.addAll(singleResult);
                        }
                    }
                }
            }
        }
        return result;
    }

    public ListTag action(String actionName, PlayerTag player) {
        return action(actionName, player, null);
    }

    private String prefix = "npc";

    @Override
    public String getPrefix() {
        return prefix;
    }

    @Override
    public String debuggable() {
        if (npc.getOwningRegistry() == CitizensAPI.getNPCRegistry()) {
            return "<LG>n@<Y>" + npc.getId() + "<GR> (" + getName() + "<GR>)";
        }
        else {
            return "<LG>n@<Y>" + npc.getId() + "<LG>," + npc.getOwningRegistry().getName() + "<GR> (" + getName() + "<GR>)";
        }
    }

    @Override
    public boolean isUnique() {
        return true;
    }

    @Override
    public String identify() {
        if (npc.getOwningRegistry() == CitizensAPI.getNPCRegistry()) {
            return "n@" + npc.getId();
        }
        else {
            return "n@" + npc.getId() + "," + npc.getOwningRegistry().getName();
        }
    }

    @Override
    public String identifySimple() {
        return identify();
    }

    @Override
    public NPCTag setPrefix(String prefix) {
        this.prefix = prefix;
        return this;
    }

    @Override
    public boolean equals(Object o) {
        if (o == null) {
            return false;
        }
        if (!(o instanceof NPCTag)) {
            return false;
        }
        return getId() == ((NPCTag) o).getId();
    }

    @Override
    public int hashCode() {
        return getId();
    }

    @Override
    public boolean isTruthy() {
        return isSpawned();
    }

    public static void register() {

        AbstractFlagTracker.registerFlagHandlers(tagProcessor);

        // Defined in EntityTag
        tagProcessor.registerTag(ElementTag.class, "is_npc", (attribute, object) -> {
            return new ElementTag(true);
        });

        // Defined in EntityTag
        tagProcessor.registerTag(ObjectTag.class, "location", (attribute, object) -> {
            if (object.isSpawned()) {
                return new EntityTag(object).doLocationTag(attribute);
            }
            return object.getLocation();
        });

        // <--[tag]
        // @attribute <NPCTag.previous_location>
        // @returns LocationTag
        // @description
        // Returns the NPC's previous navigated location.
        //
        // @example
        // # Teleports the NPC back to its previous navigated location if available.
        // - if <npc.previous_location.exists>:
        //     - teleport <npc> <npc.previous_location>
        // -->
        tagProcessor.registerTag(LocationTag.class, "previous_location", (attribute, object) -> {
            return NPCTagBase.previousLocations.get(object.getId());
        });

        // Defined in EntityTag
        tagProcessor.registerTag(LocationTag.class, "eye_location", (attribute, object) -> {
            return object.getEyeLocation();
        });

        // <--[tag]
        // @attribute <NPCTag.has_nickname>
        // @returns ElementTag(Boolean)
        // @description
        // Returns true if the NPC has a nickname.
        //
        // @example
        // # Checks whether the NPC has a custom nickname set.
        // - if <npc.has_nickname>:
        //     - narrate "NPC nickname: <npc.nickname>"
        // -->
        tagProcessor.registerTag(ElementTag.class, "has_nickname", (attribute, object) -> {
            NPC citizen = object.getCitizen();
            return new ElementTag(citizen.hasTrait(NicknameTrait.class) && citizen.getOrAddTrait(NicknameTrait.class).hasNickname());
        });

        // <--[tag]
        // @attribute <NPCTag.is_sitting>
        // @returns ElementTag(Boolean)
        // @description
        // Returns true if the NPC is sitting. Relates to <@link command sit>.
        //
        // @example
        // # Checks whether the NPC is currently sitting.
        // - if <npc.is_sitting>:
        //     - narrate "<npc.name> is currently sitting."
        // -->
        tagProcessor.registerTag(ElementTag.class, "is_sitting", (attribute, object) -> {
            NPC citizen = object.getCitizen();
            return new ElementTag(citizen.hasTrait(SittingTrait.class) && citizen.getOrAddTrait(SittingTrait.class).isSitting());
        });

        // <--[tag]
        // @attribute <NPCTag.is_sleeping>
        // @returns ElementTag(Boolean)
        // @description
        // Returns true if the NPC is sleeping. Relates to <@link command sleep>.
        //
        // @example
        // # Checks whether the NPC is currently sleeping.
        // - if <npc.is_sleeping>:
        //     - narrate "<npc.name> is currently sleeping."
        // -->
        tagProcessor.registerTag(ElementTag.class, "is_sleeping", (attribute, object) -> {
            NPC citizen = object.getCitizen();
            return new ElementTag(citizen.hasTrait(SleepingTrait.class) && citizen.getOrAddTrait(SleepingTrait.class).isSleeping());
        });

        // <--[tag]
        // @attribute <NPCTag.nickname>
        // @returns ElementTag
        // @description
        // Returns the NPC's display name, as set by the Nickname trait (or the default NPC name).
        //
        // @example
        // # Displays the NPC's nickname to the player.
        // - narrate "Hello, my name is <npc.nickname>."
        // -->
        tagProcessor.registerTag(ElementTag.class, "nickname", (attribute, object) -> {
            return new ElementTag(object.getCitizen().hasTrait(NicknameTrait.class) ? object.getCitizen().getOrAddTrait(NicknameTrait.class)
                    .getNickname() : object.getName(), true);
        });

        // Documented in EntityTag
        tagProcessor.registerTag(ElementTag.class, "name", (attribute, object) -> {
            return new ElementTag(object.getName(), true);
        });

        // <--[tag]
        // @attribute <NPCTag.traits>
        // @returns ListTag
        // @description
        // Returns a list of all the NPC's traits.
        //
        // @example
        // # Narrates all Citizens traits currently attached to the NPC.
        // - narrate "NPC traits: <npc.traits>"
        // -->
        tagProcessor.registerTag(ListTag.class, "traits", (attribute, object) -> {
            List<String> list = new ArrayList<>();
            for (Trait trait : object.getCitizen().getTraits()) {
                list.add(trait.getName());
            }
            return new ListTag(list);
        }, "list_traits");

        // <--[tag]
        // @attribute <NPCTag.has_trait[<trait>]>
        // @returns ElementTag(Boolean)
        // @description
        // Returns whether the NPC has a specified trait.
        //
        // @example
        // # Checks whether the NPC has the lookclose trait enabled.
        // - if <npc.has_trait[lookclose]>:
        //     - narrate "<npc.name> has the lookclose trait."
        // -->
        tagProcessor.registerTag(ElementTag.class, ElementTag.class, "has_trait", (attribute, object, param) -> {
            Class<? extends Trait> trait = CitizensAPI.getTraitFactory().getTraitClass(param.asString());
            return trait != null ? new ElementTag(object.getCitizen().hasTrait(trait)) : null;
        });

        // <--[tag]
        // @attribute <NPCTag.pushable>
        // @returns ElementTag(Boolean)
        // @description
        // Returns whether the NPC is pushable.
        //
        // @example
        // # Checks whether the NPC can be pushed by entities.
        // - if <npc.pushable>:
        //     - narrate "<npc.name> is pushable."
        // -->
        tagProcessor.registerTag(ElementTag.class, "pushable", (attribute, object) -> {
            return new ElementTag(object.getPushableTrait().isPushable());
        }, "is_pushable");

        // <--[tag]
        // @attribute <NPCTag.has_trigger[<trigger>]>
        // @returns ElementTag(Boolean)
        // @description
        // Returns whether the NPC has a specified trigger.
        //
        // @example
        // # Checks whether the NPC has a click trigger enabled.
        // - if <npc.has_trigger[click]>:
        //     - narrate "Click <npc.name> to interact."
        // -->
        tagProcessor.registerTag(ElementTag.class, ElementTag.class, "has_trigger", (attribute, object, param) -> {
            if (!object.getCitizen().hasTrait(TriggerTrait.class)) {
                return new ElementTag(false);
            }
            TriggerTrait trait = object.getCitizen().getOrAddTrait(TriggerTrait.class);
            return new ElementTag(trait.hasTrigger(param.asString()));
        });

        // <--[tag]
        // @attribute <NPCTag.has_anchors>
        // @returns ElementTag(Boolean)
        // @description
        // Returns whether the NPC has anchors assigned.
        //
        // @example
        // # Checks whether the NPC has any anchors assigned.
        // - if <npc.has_anchors>:
        //     - narrate "Assigned anchors: <npc.list_anchors>"
        // -->
        tagProcessor.registerTag(ElementTag.class, "has_anchors", (attribute, object) -> {
            return new ElementTag(!object.getCitizen().getOrAddTrait(Anchors.class).getAnchors().isEmpty());
        });

        // <--[tag]
        // @attribute <NPCTag.list_anchors>
        // @returns ListTag
        // @description
        // Returns a list of anchor names currently assigned to the NPC.
        //
        // @example
        // # Narrates all anchor names assigned to the NPC.
        // - narrate "NPC anchors: <npc.list_anchors>"
        // -->
        tagProcessor.registerTag(ListTag.class, "list_anchors", (attribute, object) -> {
            return new ListTag(object.getCitizen().getOrAddTrait(Anchors.class).getAnchors(), anchor -> new ElementTag(anchor.getName(), true));
        });

        // <--[tag]
        // @attribute <NPCTag.anchor[<name>]>
        // @returns LocationTag
        // @description
        // Returns the location associated with the specified anchor, or null if it doesn't exist.
        //
        // @example
        // # Teleports the NPC to its 'home' anchor location if assigned.
        // - if <npc.list_anchors.contains[home]>:
        //     - teleport <npc> <npc.anchor[home]>
        // -->
        tagProcessor.registerTag(ObjectTag.class, "anchor", (attribute, object) -> {
            Anchors trait = object.getCitizen().getOrAddTrait(Anchors.class);
            if (attribute.hasParam()) {
                Anchor anchor = trait.getAnchor(attribute.getParam());
                if (anchor != null) {
                    return new LocationTag(anchor.getLocation());
                }
                else {
                    attribute.echoError("NPC Anchor '" + attribute.getParam() + "' is not defined.");
                    return null;
                }
            }
            else {
                attribute.echoError("npc.anchor[...] tag must have an input.");
            }
            return null;
        }, "anchors");

        // <--[tag]
        // @attribute <NPCTag.constant[<constant_name>]>
        // @returns ElementTag
        // @description
        // Returns the specified constant from the NPC.
        //
        // @example
        // # Displays the value of a custom constant stored on the NPC.
        // - narrate "Greeting: <npc.constant[greeting].if_null[Hello!]>"
        // -->
        tagProcessor.registerTag(ElementTag.class, ElementTag.class, "constant", (attribute, object, param) -> {
            if (object.getCitizen().hasTrait(ConstantsTrait.class)
                    && object.getCitizen().getOrAddTrait(ConstantsTrait.class).getConstant(param.asString()) != null) {
                return new ElementTag(object.getCitizen().getOrAddTrait(ConstantsTrait.class).getConstant(param.asString()), true);
            }
            else {
                return null;
            }
        });

        // <--[tag]
        // @attribute <NPCTag.has_pose[<name>]>
        // @returns ElementTag(Boolean)
        // @description
        // Returns true if the NPC has the specified pose, otherwise returns false.
        //
        // @example
        // # Checks whether the NPC has a saved pose named 'guard'.
        // - if <npc.has_pose[guard]>:
        //     - narrate "The guard pose is saved on <npc.name>."
        // -->
        tagProcessor.registerTag(ElementTag.class, ElementTag.class, "has_pose", (attribute, object, param) -> {
            return new ElementTag(object.getCitizen().getOrAddTrait(Poses.class).hasPose(param.asString()));
        });

        // <--[tag]
        // @attribute <NPCTag.pose[<name>]>
        // @returns LocationTag
        // @description
        // Returns the pose as a LocationTag with x, y, and z set to 0, and the world set to the first
        // possible available world Bukkit knows about.
        //
        // @example
        // # Reads the yaw and pitch of the NPC's saved 'guard' pose.
        // - if <npc.has_pose[guard]>:
        //     - narrate "Guard pose facing: yaw=<npc.pose[guard].yaw>, pitch=<npc.pose[guard].pitch>"
        // -->
        tagProcessor.registerTag(LocationTag.class, ElementTag.class, "pose", (attribute, object, param) -> {
            Pose pose = object.getCitizen().getOrAddTrait(Poses.class).getPose(param.asString());
            if (pose == null) {
                return null;
            }
            return new LocationTag(Bukkit.getWorlds().get(0), 0, 0, 0, pose.getYaw(), pose.getPitch());
        }, "get_pose");

        // <--[tag]
        // @attribute <NPCTag.name_hologram_npc>
        // @returns NPCTag
        // @description
        // Returns the NPCTag of a hologram attached to this NPC as its nameplate (if any).
        // Note that this can regenerate at any time.
        //
        // @example
        // # Displays the ID of the NPC's nameplate hologram NPC if present.
        // - if <npc.name_hologram_npc.exists>:
        //     - narrate "Nameplate hologram NPC ID: <npc.name_hologram_npc.id>"
        // -->
        tagProcessor.registerTag(ObjectTag.class, "name_hologram_npc", (attribute, object) -> {
            if (!object.getCitizen().hasTrait(HologramTrait.class)) {
                return null;
            }
            HologramTrait hologram = object.getCitizen().getTraitNullable(HologramTrait.class);
            Entity entity = hologram.getNameEntity();
            if (entity == null) {
                return null;
            }
            return new EntityTag(entity).getDenizenObject();
        });

        // <--[tag]
        // @attribute <NPCTag.hologram_npcs>
        // @returns ListTag(NPCTag)
        // @description
        // Returns the list of hologram NPCs attached to an NPC (if any).
        // Note that these can regenerate at any time.
        //
        // @example
        // # Counts how many hologram NPCs are attached to this NPC.
        // - if <npc.hologram_npcs.exists>:
        //     - narrate "Hologram NPC count: <npc.hologram_npcs.size>"
        // -->
        tagProcessor.registerTag(ListTag.class, "hologram_npcs", (attribute, object) -> {
            if (!object.getCitizen().hasTrait(HologramTrait.class)) {
                return null;
            }
            HologramTrait hologram = object.getCitizen().getTraitNullable(HologramTrait.class);
            Collection<Entity> stands = hologram.getHologramEntities();
            if (stands == null || stands.isEmpty()) {
                return null;
            }
            return new ListTag(stands, stand -> new EntityTag(stand).getDenizenObject());
        });

        // <--[tag]
        // @attribute <NPCTag.hologram_lines>
        // @returns ListTag
        // @mechanism NPCTag.hologram_lines
        // @description
        // Returns the list of hologram lines attached to an NPC.
        //
        // @example
        // # Displays all hologram text lines attached to the NPC.
        // - if <npc.hologram_lines.exists>:
        //     - narrate "Hologram lines: <npc.hologram_lines.separated_by[ | ]>"
        // -->
        tagProcessor.registerTag(ListTag.class, "hologram_lines", (attribute, object) -> {
            if (!object.getCitizen().hasTrait(HologramTrait.class)) {
                return null;
            }
            HologramTrait hologram = object.getCitizen().getTraitNullable(HologramTrait.class);
            return new ListTag(hologram.getLines());
        });

        // <--[tag]
        // @attribute <NPCTag.hologram_direction>
        // @returns ElementTag
        // @mechanism NPCTag.hologram_direction
        // @deprecated This was removed from Citizens.
        // @description
        // Returns the direction of an NPC's hologram as "BOTTOM_UP" or "TOP_DOWN".
        // -->
        tagProcessor.registerTag(ElementTag.class, "hologram_direction", (attribute, object) -> {
            BukkitImplDeprecations.npcHologramDirection.warn(attribute.context);
            if (!object.getCitizen().hasTrait(HologramTrait.class)) {
                return null;
            }
            //HologramTrait hologram = object.getCitizen().getTraitNullable(HologramTrait.class);
            //return new ElementTag(hologram.getDirection());
            return null;
        });

        // <--[tag]
        // @attribute <NPCTag.hologram_line_height>
        // @returns ElementTag(Decimal)
        // @mechanism NPCTag.hologram_line_height
        // @description
        // Returns the line height for an NPC's hologram. Can be -1, indicating a default value should be used.
        //
        // @example
        // # Displays the line height configured for the NPC's hologram.
        // - if <npc.hologram_line_height.exists>:
        //     - narrate "Hologram line height: <npc.hologram_line_height>"
        // -->
        tagProcessor.registerTag(ElementTag.class, "hologram_line_height", (attribute, object) -> {
            if (!object.getCitizen().hasTrait(HologramTrait.class)) {
                return null;
            }
            HologramTrait hologram = object.getCitizen().getTraitNullable(HologramTrait.class);
            return new ElementTag(hologram.getLineHeight());
        });

        // <--[tag]
        // @attribute <NPCTag.engaged[(<player>)]>
        // @returns ElementTag(Boolean)
        // @description
        // Returns whether the NPC is currently engaged.
        // See <@link command engage>
        //
        // @example
        // # Checks whether the NPC is globally engaged or engaged with the player.
        // - if <npc.engaged> || <npc.engaged[<player>]>:
        //     - narrate "<npc.name> is currently busy."
        // -->
        tagProcessor.registerTag(ElementTag.class, "engaged", (attribute, object) -> {
            return new ElementTag(EngageCommand.getEngaged(object.getCitizen(), attribute.hasParam() ? attribute.paramAsType(PlayerTag.class) : null));
        }, "is_engaged");

        // <--[tag]
        // @attribute <NPCTag.invulnerable>
        // @returns ElementTag(Boolean)
        // @description
        // Returns whether the NPC is currently invulnerable.
        // See <@link command vulnerable>
        //
        // @example
        // # Checks whether the NPC is currently invulnerable.
        // - if <npc.invulnerable>:
        //     - narrate "<npc.name> cannot take damage."
        // -->
        tagProcessor.registerTag(ElementTag.class, "invulnerable", (attribute, object) -> {
            return new ElementTag(object.getCitizen().data().get(NPC.Metadata.DEFAULT_PROTECTED, true));
        }, "vulnerable");

        // <--[tag]
        // @attribute <NPCTag.id>
        // @returns ElementTag(Number)
        // @description
        // Returns the NPC's ID number.
        //
        // @example
        // # Displays the NPC's numeric Citizens ID.
        // - narrate "NPC ID: <npc.id>"
        // -->
        tagProcessor.registerTag(ElementTag.class, "id", (attribute, object) -> {
            return new ElementTag(object.getId());
        });

        // <--[tag]
        // @attribute <NPCTag.owner>
        // @returns PlayerTag
        // @mechanism NPCTag.owner
        // @description
        // Returns the owner of the NPC as a PlayerTag, if any.
        //
        // @example
        // # Displays the name of the player who owns the NPC, if any.
        // - if <npc.owner.exists>:
        //     - narrate "NPC owner: <npc.owner.name>"
        // -->
        tagProcessor.registerTag(ObjectTag.class, "owner", (attribute, object) -> {
            UUID owner = object.getOwner();
            if (owner == null) {
                return null;
            }
            OfflinePlayer player = Bukkit.getOfflinePlayer(owner);
            if (player.isOnline() || player.hasPlayedBefore()) {
                return new PlayerTag(player);
            }
            return null;
        });

        // <--[tag]
        // @attribute <NPCTag.has_skin>
        // @returns ElementTag(Boolean)
        // @mechanism NPCTag.skin
        // @description
        // Returns whether the NPC has a custom skin.
        //
        // @example
        // # Checks whether the NPC has a custom skin configured.
        // - if <npc.has_skin>:
        //     - narrate "Custom skin: <npc.skin>"
        // -->
        tagProcessor.registerTag(ElementTag.class, "has_skin", (attribute, object) -> {
            return new ElementTag(object.getCitizen().hasTrait(SkinTrait.class) && object.getCitizen().getOrAddTrait(SkinTrait.class).getSkinName() != null);
        });

        // <--[tag]
        // @attribute <NPCTag.skin_blob>
        // @returns ElementTag
        // @mechanism NPCTag.skin_blob
        // @description
        // Returns the NPC's custom skin blob, if any.
        // In the format: "texture;signature" (two values separated by a semicolon).
        // See also <@link language Player Entity Skins (Skin Blobs)>.
        //
        // @example
        // # Applies the NPC's custom skin blob to the player if present.
        // - if <npc.skin_blob.exists>:
        //     - adjust <player> skin_blob:<npc.skin_blob>
        // -->
        tagProcessor.registerTag(ElementTag.class, "skin_blob", (attribute, object) -> {
            if (object.getCitizen().hasTrait(SkinTrait.class)) {
                SkinTrait skin = object.getCitizen().getOrAddTrait(SkinTrait.class);
                String tex = skin.getTexture();
                String sign = "";
                if (skin.getSignature() != null) {
                    sign = ";" + skin.getSignature();
                }
                return new ElementTag(tex + sign, true);
            }
            return null;
        });

        // <--[tag]
        // @attribute <NPCTag.skull_skin>
        // @returns ElementTag
        // @description
        // Returns the NPC's current skin blob, formatted for input to a Player Skull item.
        // In the format: "UUID|Texture" (two values separated by pipes).
        // See also <@link language Player Entity Skins (Skin Blobs)>.
        //
        // @example
        // # Gives the player a head item textured with the NPC's skin.
        // - if <npc.has_skin>:
        //     - give <item[player_head].with[skull_skin=<npc.skull_skin>]>
        // -->
        tagProcessor.registerTag(ElementTag.class, "skull_skin", (attribute, object) -> {
            if (!object.getCitizen().hasTrait(SkinTrait.class)) {
                return null;
            }
            SkinTrait skin = object.getCitizen().getOrAddTrait(SkinTrait.class);
            return new ElementTag(skin.getSkinName() + "|" + skin.getTexture(), true);
        });

        // <--[tag]
        // @attribute <NPCTag.skin>
        // @returns ElementTag
        // @mechanism NPCTag.skin
        // @description
        // Returns the NPC's custom skin, if any.
        //
        // @example
        // # Displays the NPC's custom skin name if one is set.
        // - if <npc.has_skin>:
        //     - narrate "NPC skin name: <npc.skin>"
        // -->
        tagProcessor.registerTag(ElementTag.class, "skin", (attribute, object) -> {
            if (object.getCitizen().hasTrait(SkinTrait.class)) {
                return new ElementTag(object.getCitizen().getOrAddTrait(SkinTrait.class).getSkinName(), true);
            }
            return null;
        });

        // <--[tag]
        // @attribute <NPCTag.auto_update_skin>
        // @returns ElementTag(Boolean)
        // @mechanism NPCTag.auto_update_skin
        // @description
        // Returns whether the NPC is set to automatically update skins from name.
        //
        // @example
        // # Checks whether the NPC automatically updates its skin from its name.
        // - if <npc.auto_update_skin.if_null[false]>:
        //     - narrate "<npc.name> updates its skin automatically."
        // -->
        tagProcessor.registerTag(ElementTag.class, "auto_update_skin", (attribute, object) -> {
            if (object.getCitizen().hasTrait(SkinTrait.class)) {
                return new ElementTag(object.getCitizen().getOrAddTrait(SkinTrait.class).shouldUpdateSkins());
            }
            return null;
        });

        // <--[tag]
        // @attribute <NPCTag.inventory>
        // @returns InventoryTag
        // @description
        // Returns the InventoryTag of the NPC.
        //
        // @example
        // # Opens the NPC's inventory for the player.
        // - inventory open destination:<npc.inventory>
        // -->
        tagProcessor.registerTag(InventoryTag.class, "inventory", (attribute, object) -> {
            return object.getDenizenInventory();
        });

        // <--[tag]
        // @attribute <NPCTag.is_spawned>
        // @returns ElementTag(Boolean)
        // @description
        // Returns whether the NPC is spawned.
        //
        // @example
        // # Checks whether the NPC is currently spawned in the world.
        // - if <npc.is_spawned>:
        //     - narrate "<npc.name> is spawned at <npc.location.simple>."
        // -->
        tagProcessor.registerTag(ElementTag.class, "is_spawned", (attribute, object) -> {
            return new ElementTag(object.isSpawned());
        });

        // <--[tag]
        // @attribute <NPCTag.is_protected>
        // @returns ElementTag(Boolean)
        // @description
        // Returns whether the NPC is protected.
        //
        // @example
        // # Checks whether the NPC is protected from damage.
        // - if <npc.is_protected>:
        //     - narrate "<npc.name> is protected."
        // -->
        tagProcessor.registerTag(ElementTag.class, "is_protected", (attribute, object) -> {
            return new ElementTag(object.getCitizen().isProtected());
        });

        // <--[tag]
        // @attribute <NPCTag.lookclose>
        // @returns ElementTag(Boolean)
        // @mechanism NPCTag.lookclose
        // @description
        // Returns whether the NPC has lookclose enabled.
        //
        // @example
        // # Checks whether the NPC has lookclose enabled.
        // - if <npc.lookclose>:
        //     - narrate "<npc.name> is watching nearby players."
        // -->
        tagProcessor.registerTag(ElementTag.class, "lookclose", (attribute, object) -> {
            NPC citizen = object.getCitizen();
            if (citizen.hasTrait(LookClose.class)) {
                // There is no method to check if the NPC has LookClose enabled...
                // LookClose.toString() returns "LookClose{" + enabled + "}"
                String lookclose = citizen.getOrAddTrait(LookClose.class).toString();
                lookclose = lookclose.substring(10, lookclose.length() - 1);
                return new ElementTag(Boolean.parseBoolean(lookclose));
            }
            return new ElementTag(false);
        });

        // <--[tag]
        // @attribute <NPCTag.controllable>
        // @returns ElementTag(Boolean)
        // @mechanism NPCTag.controllable
        // @description
        // Returns whether the NPC has controllable enabled.
        //
        // @example
        // # Checks whether players can ride and control the NPC.
        // - if <npc.controllable>:
        //     - narrate "Right-click <npc.name> to ride and control it."
        // -->
        tagProcessor.registerTag(ElementTag.class, "controllable", (attribute, object) -> {
            if (object.getCitizen().hasTrait(Controllable.class)) {
                return new ElementTag(object.getCitizen().getOrAddTrait(Controllable.class).isEnabled());
            }
            return new ElementTag(false);
        });

        // <--[tag]
        // @attribute <NPCTag.targetable>
        // @returns ElementTag(Boolean)
        // @mechanism NPCTag.targetable
        // @description
        // Returns whether the NPC is targetable.
        //
        // @example
        // # Checks whether entities can target the NPC.
        // - if <npc.targetable>:
        //     - narrate "<npc.name> can be targeted by mobs."
        // -->
        tagProcessor.registerTag(ElementTag.class, "targetable", (attribute, object) -> {
            TargetableTrait trait = object.getCitizen().getTraitNullable(TargetableTrait.class);
            if (trait != null) {
                return new ElementTag(trait.isTargetable());
            }
            return new ElementTag(object.getCitizen().data().get(NPC.Metadata.DEFAULT_PROTECTED, true));
        });

        // <--[tag]
        // @attribute <NPCTag.teleport_on_stuck>
        // @returns ElementTag(Boolean)
        // @mechanism NPCTag.teleport_on_stuck
        // @description
        // Returns whether the NPC teleports when it is stuck.
        //
        // @example
        // # Checks whether the NPC teleports when pathfinding gets stuck.
        // - if <npc.teleport_on_stuck>:
        //     - narrate "<npc.name> teleports when stuck."
        // -->
        tagProcessor.registerTag(ElementTag.class, "teleport_on_stuck", (attribute, object) -> {
            return new ElementTag(object.getNavigator().getDefaultParameters().stuckAction() == TeleportStuckAction.INSTANCE);
        });

        // <--[tag]
        // @attribute <NPCTag.script>
        // @returns ScriptTag
        // @deprecated Use 'NPCTag.scripts' (plural) instead.
        // @description
        // Deprecated variant of <@link tag NPCTag.scripts>.
        // -->
        tagProcessor.registerTag(ScriptTag.class, "script", (attribute, object) -> {
            BukkitImplDeprecations.npcScriptSingle.warn(attribute.context);
            NPC citizen = object.getCitizen();
            if (!citizen.hasTrait(AssignmentTrait.class)) {
                return null;
            }
            else {
                for (AssignmentScriptContainer container : citizen.getOrAddTrait(AssignmentTrait.class).containerCache) {
                    if (container != null) {
                        return new ScriptTag(container);
                    }
                }
                return null;
            }
        });

        // <--[tag]
        // @attribute <NPCTag.scripts>
        // @returns ListTag(ScriptTag)
        // @description
        // Returns a list of all assignment scripts on the NPC. Returns null if none.
        //
        // @example
        // # Narrates the names of all assignment scripts assigned to the NPC.
        // - narrate "Assigned scripts: <npc.scripts.parse[name].if_null[none]>"
        // -->
        tagProcessor.registerTag(ListTag.class, "scripts", (attribute, object) -> {
            NPC citizen = object.getCitizen();
            if (!citizen.hasTrait(AssignmentTrait.class)) {
                return null;
            }
            else {
                return new ListTag(citizen.getOrAddTrait(AssignmentTrait.class).containerCache, Objects::nonNull, ScriptTag::new);
            }
        });

        // <--[tag]
        // @attribute <NPCTag.distance_margin>
        // @returns ElementTag(Decimal)
        // @mechanism NPCTag.distance_margin
        // @description
        // Returns the NPC's current pathfinding distance margin. That is, how close it needs to get to its destination (in block-lengths).
        //
        // @example
        // # Displays how close the NPC needs to get to its navigation destination.
        // - narrate "Destination distance margin: <npc.distance_margin> blocks"
        // -->
        tagProcessor.registerTag(ElementTag.class, "distance_margin", (attribute, object) -> {
            return new ElementTag(object.getNavigator().getDefaultParameters().distanceMargin());
        });

        // <--[tag]
        // @attribute <NPCTag.path_distance_margin>
        // @returns ElementTag(Decimal)
        // @mechanism NPCTag.path_distance_margin
        // @description
        // Returns the NPC's current pathfinding distance margin. That is, how close it needs to get to individual points along its path.
        //
        // @example
        // # Displays how close the NPC needs to get to each waypoint along its path.
        // - narrate "Path distance margin: <npc.path_distance_margin> blocks"
        // -->
        tagProcessor.registerTag(ElementTag.class, "path_distance_margin", (attribute, object) -> {
            return new ElementTag(object.getNavigator().getDefaultParameters().pathDistanceMargin());
        });

        // <--[tag]
        // @attribute <NPCTag.use_new_finder>
        // @returns ElementTag(Boolean)
        // @mechanism NPCTag.use_new_finder
        // @description
        // If output is 'true', the NPC uses the 'new' Citizens A-Star pathfinder.
        // if 'false', the NPC uses the 'old' minecraft vanilla mob pathfinder.
        //
        // @example
        // # Checks whether the NPC uses the Citizens A-Star pathfinder.
        // - if <npc.use_new_finder>:
        //     - narrate "<npc.name> uses the Citizens A-Star pathfinder."
        // -->
        tagProcessor.registerTag(ElementTag.class, "use_new_finder", (attribute, object) -> {
            return new ElementTag(object.getNavigator().getDefaultParameters().useNewPathfinder());
        });

        // <--[tag]
        // @attribute <NPCTag.is_navigating>
        // @returns ElementTag(Boolean)
        // @description
        // Returns whether the NPC is currently navigating.
        //
        // @example
        // # Checks whether the NPC is currently navigating somewhere.
        // - if <npc.is_navigating>:
        //     - narrate "<npc.name> is currently walking."
        // -->
        tagProcessor.registerTag(ElementTag.class, "is_navigating", (attribute, object) -> {
            return new ElementTag(object.getNavigator().isNavigating());
        });

        // <--[tag]
        // @attribute <NPCTag.speed>
        // @returns ElementTag(Decimal)
        // @mechanism NPCTag.speed
        // @description
        // Returns the current speed of the NPC.
        //
        // @example
        // # Displays the NPC's current navigation speed.
        // - narrate "NPC speed: <npc.speed>"
        // -->
        tagProcessor.registerTag(ElementTag.class, "speed", (attribute, object) -> {
            return new ElementTag(object.getNavigator().getLocalParameters().speed());
        });

        // <--[tag]
        // @attribute <NPCTag.range>
        // @returns ElementTag(Decimal)
        // @mechanism NPCTag.range
        // @description
        // Returns the NPC's current maximum pathfinding range.
        //
        // @example
        // # Displays the NPC's maximum pathfinding range in blocks.
        // - narrate "Max pathfinding range: <npc.range> blocks"
        // -->
        tagProcessor.registerTag(ElementTag.class, "range", (attribute, object) -> {
            return new ElementTag(object.getNavigator().getLocalParameters().range());
        });

        // <--[tag]
        // @attribute <NPCTag.attack_range>
        // @returns ElementTag(Decimal)
        // @mechanism NPCTag.attack_range
        // @description
        // Returns the NPC's current navigator attack range limit.
        //
        // @example
        // # Displays the NPC's navigator attack range limit.
        // - narrate "Navigator attack range: <npc.attack_range> blocks"
        // -->
        tagProcessor.registerTag(ElementTag.class, "attack_range", (attribute, object) -> {
            return new ElementTag(object.getNavigator().getLocalParameters().attackRange());
        });

        // <--[tag]
        // @attribute <NPCTag.attack_strategy>
        // @returns ElementTag
        // @description
        // Returns the NPC's current navigator attack strategy.
        // Not related to Sentinel combat.
        //
        // @example
        // # Displays the NPC's current navigator attack strategy.
        // - narrate "Attack strategy: <npc.attack_strategy>"
        // -->
        tagProcessor.registerTag(ElementTag.class, "attack_strategy", (attribute, object) -> {
            return new ElementTag(object.getNavigator().getLocalParameters().attackStrategy().toString(), true);
        });

        // <--[tag]
        // @attribute <NPCTag.speed_modifier>
        // @returns ElementTag(Decimal)
        // @description
        // Returns the NPC's current movement speed modifier (a multiplier applied over their base speed).
        //
        // @example
        // # Displays the NPC's current movement speed multiplier.
        // - narrate "Speed modifier: <npc.speed_modifier>x"
        // -->
        tagProcessor.registerTag(ElementTag.class, "speed_modifier", (attribute, object) -> {
            return new ElementTag(object.getNavigator().getLocalParameters().speedModifier());
        });

        // <--[tag]
        // @attribute <NPCTag.base_speed>
        // @returns ElementTag(Decimal)
        // @description
        // Returns the NPC's base navigation speed.
        //
        // @example
        // # Displays the NPC's base navigation speed before modifiers.
        // - narrate "Base speed: <npc.base_speed>"
        // -->
        tagProcessor.registerTag(ElementTag.class, "base_speed", (attribute, object) -> {
            return new ElementTag(object.getNavigator().getLocalParameters().baseSpeed());
        });

        // <--[tag]
        // @attribute <NPCTag.avoid_water>
        // @returns ElementTag(Boolean)
        // @description
        // Returns whether the NPC will avoid water.
        //
        // @example
        // # Checks whether the NPC avoids water while pathfinding.
        // - if <npc.avoid_water>:
        //     - narrate "<npc.name> avoids water."
        // -->
        tagProcessor.registerTag(ElementTag.class, "avoid_water", (attribute, object) -> {
            return new ElementTag(object.getNavigator().getLocalParameters().avoidWater());
        });

        // <--[tag]
        // @attribute <NPCTag.target_location>
        // @returns LocationTag
        // @description
        // Returns the location the NPC is currently navigating towards (if any).
        //
        // @example
        // # Displays the location the NPC is currently navigating towards.
        // - if <npc.target_location.exists>:
        //     - narrate "<npc.name> is heading to <npc.target_location.simple>."
        // -->
        tagProcessor.registerTag(LocationTag.class, "target_location", (attribute, object) -> {
            if (object.getNavigator().getTargetAsLocation() == null) {
                return null;
            }
            return new LocationTag(object.getNavigator().getTargetAsLocation());
        });

        // <--[tag]
        // @attribute <NPCTag.navigator_look_at>
        // @returns LocationTag
        // @mechanism NPCTag.navigator_look_at
        // @description
        // Returns the location the NPC will currently look at while moving, if any.
        //
        // @example
        // # Narrates the location the NPC is currently looking at while moving.
        // - narrate "Looking at: <npc.navigator_look_at>"
        // -->
        tagProcessor.registerTag(LocationTag.class, "navigator_look_at", (attribute, object) -> {
            if (object.getNavigator().getLocalParameters().lookAtFunction() == null) {
                return null;
            }
            Location res = object.getNavigator().getLocalParameters().lookAtFunction().apply(object.getNavigator());
            if (res == null) {
                return null;
            }
            return new LocationTag(res);
        });

        // <--[tag]
        // @attribute <NPCTag.is_fighting>
        // @returns ElementTag(Boolean)
        // @description
        // Returns whether the NPC is currently targeting an entity for the Citizens internal punching pathfinder.
        // Not compatible with Sentinel.
        //
        // @example
        // # Checks whether the NPC is currently targeting an entity for melee fighting.
        // - if <npc.is_fighting>:
        //     - narrate "<npc.name> is currently fighting!"
        // -->
        tagProcessor.registerTag(ElementTag.class, "is_fighting", (attribute, object) -> {
            return new ElementTag(object.getNavigator().getEntityTarget() != null && object.getNavigator().getEntityTarget().isAggressive());
        });

        // <--[tag]
        // @attribute <NPCTag.target_type>
        // @returns ElementTag
        // @description
        // Returns the entity type of the NPC's current navigation target (if any).
        //
        // @example
        // # Narrates the entity type of the NPC's current navigation target.
        // - narrate "Target type: <npc.target_type>"
        // -->
        tagProcessor.registerTag(ElementTag.class, "target_type", (attribute, object) -> {
            if (object.getNavigator().getTargetType() == null) {
                return null;
            }
            return new ElementTag(object.getNavigator().getTargetType().toString(), true);
        });

        // <--[tag]
        // @attribute <NPCTag.target_entity>
        // @returns EntityTag
        // @description
        // Returns the entity being targeted by the NPC's current navigation (if any).
        //
        // @example
        // # Narrates the entity currently targeted by the NPC's navigation.
        // - narrate "Targeting: <npc.target_entity>"
        // -->
        tagProcessor.registerTag(EntityFormObject.class, "target_entity", (attribute, object) -> {
            if (object.getNavigator().getEntityTarget() == null || object.getNavigator().getEntityTarget().getTarget() == null) {
                return null;
            }
            return new EntityTag(object.getNavigator().getEntityTarget().getTarget()).getDenizenObject();
        });

        // <--[tag]
        // @attribute <NPCTag.registry_name>
        // @returns ElementTag
        // @description
        // Returns the name of the registry this NPC came from.
        //
        // @example
        // # Narrates the name of the Citizens registry this NPC belongs to.
        // - narrate "Registry: <npc.registry_name>"
        // -->
        tagProcessor.registerTag(ElementTag.class, "registry_name", (attribute, object) -> {
            return new ElementTag(object.getCitizen().getOwningRegistry().getName(), true);
        });

        // <--[tag]
        // @attribute <NPCTag.citizens_data[<key>]>
        // @returns ElementTag
        // @description
        // Returns the value of a Citizens NPC metadata key.
        //
        // @example
        // # Narrates a Citizens metadata value stored on the NPC.
        // - narrate "Nameplate setting: <npc.citizens_data[nameplate-visible]>"
        // -->
        tagProcessor.registerTag(ElementTag.class, ElementTag.class, "citizens_data", (attribute, object, param) -> {
            Object val = object.getCitizen().data().get(param.asString());
            return val != null ? new ElementTag(val.toString(), true) : null;
        });

        // <--[tag]
        // @attribute <NPCTag.citizens_data_keys>
        // @returns ListTag
        // @description
        // Returns a list of Citizens NPC metadata keys.
        //
        // @example
        // # Narrates all Citizens metadata keys stored on the NPC.
        // - narrate "Metadata keys: <npc.citizens_data_keys>"
        // -->
        tagProcessor.registerTag(ListTag.class, "citizens_data_keys", (attribute, object) -> {
            DataKey holder = new MemoryDataKey();
            object.getCitizen().data().saveTo(holder);
            ListTag result = new ListTag();
            for (DataKey key : holder.getSubKeys()) {
                result.addObject(new ElementTag(key.name(), true));
            }
            return result;
        });

        // <--[tag]
        // @attribute <NPCTag.waypoint_provider>
        // @returns ElementTag
        // @mechanism NPCTag.waypoint_provider
        // @description
        // Returns the NPC's current Waypoint Provider type (default types: linear, wander, guided).
        //
        // @example
        // # Narrates the NPC's current waypoint provider type.
        // - narrate "Waypoint provider: <npc.waypoint_provider>"
        // -->
        tagProcessor.registerTag(ElementTag.class, "waypoint_provider", (attribute, object) -> {
            Waypoints wp = object.getCitizen().getTraitNullable(Waypoints.class);
            if (wp != null) {
                return new ElementTag(wp.getCurrentProviderName(), true);
            }
            return null;
        });

        // <--[tag]
        // @attribute <NPCTag.wander_delay>
        // @returns DurationTag
        // @mechanism NPCTag.wander_delay
        // @description
        // Returns the delay for the NPC's wander Waypoint Provider, if that provider is in use.
        //
        // @example
        // # Narrates the delay duration of the NPC's wander waypoint provider.
        // - narrate "Wander delay: <npc.wander_delay>"
        // -->
        tagProcessor.registerTag(DurationTag.class, "wander_delay", (attribute, object) -> {
            Waypoints wp = object.getCitizen().getTraitNullable(Waypoints.class);
            if (wp != null && wp.getCurrentProvider() instanceof WanderWaypointProvider wanderWaypointProvider) {
                return new DurationTag((long) wanderWaypointProvider.getDelay());
            }
            return null;
        });

        // <--[tag]
        // @attribute <NPCTag.wander_xrange>
        // @returns ElementTag(Number)
        // @mechanism NPCTag.wander_xrange
        // @description
        // Returns the xrange for the NPC's wander Waypoint Provider, if that provider is in use.
        //
        // @example
        // # Narrates the horizontal X range of the NPC's wander waypoint provider.
        // - narrate "Wander X range: <npc.wander_xrange>"
        // -->
        tagProcessor.registerTag(ElementTag.class, "wander_xrange", (attribute, object) -> {
            Waypoints wp = object.getCitizen().getTraitNullable(Waypoints.class);
            if (wp != null && wp.getCurrentProvider() instanceof WanderWaypointProvider wanderWaypointProvider) {
                return new ElementTag(wanderWaypointProvider.getXRange());
            }
            return null;
        });

        // <--[tag]
        // @attribute <NPCTag.wander_yrange>
        // @returns ElementTag(Number)
        // @mechanism NPCTag.wander_yrange
        // @description
        // Returns the yrange for the NPC's wander Waypoint Provider, if that provider is in use.
        //
        // @example
        // # Narrates the vertical Y range of the NPC's wander waypoint provider.
        // - narrate "Wander Y range: <npc.wander_yrange>"
        // -->
        tagProcessor.registerTag(ElementTag.class, "wander_yrange", (attribute, object) -> {
            Waypoints wp = object.getCitizen().getTraitNullable(Waypoints.class);
            if (wp != null && wp.getCurrentProvider() instanceof WanderWaypointProvider wanderWaypointProvider) {
                return new ElementTag(wanderWaypointProvider.getYRange());
            }
            return null;
        });

        // <--[tag]
        // @attribute <NPCTag.can_navigate_to[<location>]>
        // @returns ElementTag(Boolean)
        // @description
        // Returns whether an NPC can navigate to a specified location.
        //
        // @example
        // # Checks whether the NPC can navigate to the player's current location.
        // - if <npc.can_navigate_to[<player.location>]>:
        //     - narrate "<npc.name> can reach your location."
        // -->
        tagProcessor.registerTag(ElementTag.class, LocationTag.class, "can_navigate_to", (attribute, object, param) -> {
            return new ElementTag(object.getCitizen().getNavigator().canNavigateTo(param));
        });

        // <--[mechanism]
        // @object NPCTag
        // @name hologram_lines
        // @input ListTag
        // @description
        // Sets the NPC's hologram lines.
        // Each item in the list can be either:
        // - An ElementTag for a permanent hologram line
        // - A map with "text" (ElementTag) and "duration" (DurationTag) keys for a temporary hologram line that will disappear after the specified duration
        // @tags
        // <NPCTag.hologram_lines>
        //
        // @example
        // # Sets a permanent hologram line and a temporary 10-second line above the NPC.
        // - adjust <npc> hologram_lines:<list[Welcome!|<map[text=Limited Offer!;duration=10s]>]>
        // -->
        tagProcessor.registerMechanism("hologram_lines", false, ObjectTag.class, (object, mechanism, input) -> {
            HologramTrait hologram = object.getCitizen().getOrAddTrait(HologramTrait.class);
            hologram.clear();
            for (ObjectTag value : CoreUtilities.objectToList(input, mechanism.context)) {
                if (!value.canBeType(MapTag.class)) {
                    hologram.addLine(value.toString());
                    continue;
                }
                MapTag map = value.asType(MapTag.class, mechanism.context);
                ElementTag text = map.getElement("text");
                DurationTag duration = map.getObjectAs("duration", DurationTag.class, mechanism.context);
                if (text == null || duration == null) {
                    mechanism.echoError("Invalid temporary hologram line map '" + map + "': 'text' and/or 'duration' keys missing or have invalid values.");
                    continue;
                }
                hologram.addTemporaryLine(text.asString(), duration.getTicksAsInt());
            }
        });

        // <--[mechanism]
        // @object NPCTag
        // @name waypoint_provider
        // @input ElementTag
        // @description
        // Sets the NPC's waypoint provider (default options: linear, wander, guided).
        // @tags
        // <NPCTag.waypoint_provider>
        //
        // @example
        // # Sets the NPC's waypoint provider to wander.
        // - adjust <npc> waypoint_provider:wander
        // -->
        tagProcessor.registerMechanism("waypoint_provider", false, ElementTag.class, (object, mechanism, input) -> {
            Waypoints wp = object.getCitizen().getOrAddTrait(Waypoints.class);
            wp.setWaypointProvider(input.asString());
        });

        // <--[mechanism]
        // @object NPCTag
        // @name wander_delay
        // @input DurationTag
        // @description
        // Sets the delay for an NPC's wander Waypoint Provider.
        // <@link mechanism NPCTag.waypoint_provider> must be set to 'wander' before setting wander_delay.
        // Set to 0 to disable.
        // @tags
        // <NPCTag.wander_delay>
        //
        // @example
        // # Sets the delay for the NPC's wander waypoint provider to 5 seconds.
        // - adjust <npc> wander_delay:5s
        // -->
        tagProcessor.registerMechanism("wander_delay", false, DurationTag.class, (object, mechanism, input) -> {
            Waypoints wp = object.getCitizen().getOrAddTrait(Waypoints.class);
            if (wp.getCurrentProvider() instanceof WanderWaypointProvider wanderWaypointProvider) {
                wanderWaypointProvider.setDelay(input.getTicksAsInt());
            }
            else {
                mechanism.echoError("Must set waypoint_provider to 'wander' before setting wander_delay!");
            }
        });

        // <--[mechanism]
        // @object NPCTag
        // @name wander_xrange
        // @input ElementTag(Number)
        // @description
        // Sets the xrange for an NPC's wander path.
        // <@link mechanism NPCTag.waypoint_provider> must be set to 'wander' before setting wander_xrange.
        // @tags
        // <NPCTag.wander_xrange>
        //
        // @example
        // # Sets the horizontal wander range for the NPC to 15 blocks.
        // - adjust <npc> wander_xrange:15
        // -->
        tagProcessor.registerMechanism("wander_xrange", false, ElementTag.class, (object, mechanism, input) -> {
            if (!mechanism.requireInteger()) {
                return;
            }
            Waypoints wp = object.getCitizen().getOrAddTrait(Waypoints.class);
            if (wp.getCurrentProvider() instanceof WanderWaypointProvider wanderWaypointProvider) {
                wanderWaypointProvider.setXYRange(input.asInt(), wanderWaypointProvider.getYRange());
            }
            else {
                mechanism.echoError("Must set waypoint_provider to 'wander' before setting wander_xrange!");
            }
        });

        // <--[mechanism]
        // @object NPCTag
        // @name wander_yrange
        // @input ElementTag(Number)
        // @description
        // Sets the yrange for an NPC's wander path.
        // <@link mechanism NPCTag.waypoint_provider> must be set to 'wander' before setting wander_yrange.
        // @tags
        // <NPCTag.wander_yrange>
        //
        // @example
        // # Sets the vertical wander range for the NPC to 4 blocks.
        // - adjust <npc> wander_yrange:4
        // -->
        tagProcessor.registerMechanism("wander_yrange", false, ElementTag.class, (object, mechanism, input) -> {
            if (!mechanism.requireInteger()) {
                return;
            }
            Waypoints wp = object.getCitizen().getOrAddTrait(Waypoints.class);
            if (wp.getCurrentProvider() instanceof WanderWaypointProvider wanderWaypointProvider) {
                wanderWaypointProvider.setXYRange(wanderWaypointProvider.getXRange(), input.asInt());
            }
            else {
                mechanism.echoError("Must set waypoint_provider to 'wander' before setting wander_yrange!");
            }
        });

        // TODO: For all the mechanism tags, add the @Mechanism link!

        // <--[mechanism]
        // @object NPCTag
        // @name set_assignment
        // @input ScriptTag
        // @description
        // Sets the NPC's assignment script. Equivalent to 'clear_assignments' + 'add_assignment'.
        // @tags
        // <NPCTag.script>
        //
        // @example
        // # Replaces the NPC's existing assignment scripts with the specified assignment script.
        // - adjust <npc> set_assignment:<script[merchant_assignment]>
        // -->
        tagProcessor.registerMechanism("set_assignment", false, ScriptTag.class, (object, mechanism, input) -> {
            AssignmentTrait trait = object.getCitizen().getOrAddTrait(AssignmentTrait.class);
            trait.clearAssignments(null);
            trait.addAssignmentScript((AssignmentScriptContainer) input.getContainer(), null);
        });

        // <--[mechanism]
        // @object NPCTag
        // @name add_assignment
        // @input ScriptTag
        // @description
        // Adds an assignment script to the NPC.
        // @tags
        // <NPCTag.script>
        //
        // @example
        // # Adds an assignment script to the NPC.
        // - adjust <npc> add_assignment:<script[merchant_assignment]>
        // -->
        tagProcessor.registerMechanism("add_assignment", false, ScriptTag.class, (object, mechanism, input) -> {
            object.getCitizen().getOrAddTrait(AssignmentTrait.class).addAssignmentScript((AssignmentScriptContainer) input.getContainer(), null);
        });

        // <--[mechanism]
        // @object NPCTag
        // @name remove_assignment
        // @input ScriptTag
        // @description
        // Removes an assignment script from the NPC.
        // @tags
        // <NPCTag.script>
        //
        // @example
        // # Removes a specific assignment script from the NPC.
        // - adjust <npc> remove_assignment:<script[merchant_assignment]>
        // -->
        tagProcessor.registerMechanism("remove_assignment", false, (object, mechanism) -> {
            if (!object.getCitizen().hasTrait(AssignmentTrait.class)) {
                return;
            }
            if (mechanism.hasValue()) {
                AssignmentTrait trait = object.getCitizen().getOrAddTrait(AssignmentTrait.class);
                trait.removeAssignmentScript(mechanism.getValue().asString(), null);
                trait.checkAutoRemove();
            }
            else {
                BukkitImplDeprecations.assignmentRemove.warn(mechanism.context);
                object.getCitizen().getOrAddTrait(AssignmentTrait.class).clearAssignments(null);
                object.getCitizen().removeTrait(AssignmentTrait.class);
            }
        });

        // <--[mechanism]
        // @object NPCTag
        // @name clear_assignments
        // @input None
        // @description
        // Removes all the NPC's assignment scripts.
        // @tags
        // <NPCTag.script>
        //
        // @example
        // # Removes all assignment scripts from the NPC.
        // - adjust <npc> clear_assignments
        // -->
        tagProcessor.registerMechanism("clear_assignments", false, (object, mechanism) -> {
            if (object.getCitizen().hasTrait(AssignmentTrait.class)) {
                object.getCitizen().getOrAddTrait(AssignmentTrait.class).clearAssignments(null);
                object.getCitizen().removeTrait(AssignmentTrait.class);
            }
        });

        // <--[mechanism]
        // @object NPCTag
        // @name hologram_direction
        // @input ElementTag
        // @deprecated This was removed from Citizens.
        // @description
        // Sets the NPC's hologram direction, as either BOTTOM_UP or TOP_DOWN.
        // @tags
        // <NPCTag.hologram_direction>
        // -->
        tagProcessor.registerMechanism("hologram_direction", false, (object, mechanism) -> {
            //if (mechanism.requireEnum(HologramTrait.HologramDirection.class)) {
            //HologramTrait hologram = object.getCitizen().getOrAddTrait(HologramTrait.class);
            //hologram.setDirection(HologramTrait.HologramDirection.valueOf(param.asString().toUpperCase()));
            //}
            BukkitImplDeprecations.npcHologramDirection.warn(mechanism.context);
        });

        // <--[mechanism]
        // @object NPCTag
        // @name hologram_line_height
        // @input ElementTag(Decimal)
        // @description
        // Sets the NPC's hologram line height. Can be -1 to indicate a default value.
        // @tags
        // <NPCTag.hologram_line_height>
        //
        // @example
        // # Sets the vertical spacing height between hologram lines above the NPC.
        // - adjust <npc> hologram_line_height:0.3
        // -->
        tagProcessor.registerMechanism("hologram_line_height", false, ElementTag.class, (object, mechanism, input) -> {
            if (mechanism.requireDouble()) {
                object.getCitizen().getOrAddTrait(HologramTrait.class).setLineHeight(input.asDouble());
            }
        });

        // <--[mechanism]
        // @object NPCTag
        // @name set_nickname
        // @input ElementTag
        // @description
        // Sets the NPC's nickname.
        // @tags
        // <NPCTag.nickname>
        //
        // @example
        // # Sets the NPC's nickname.
        // - adjust <npc> set_nickname:Blacksmith
        // -->
        tagProcessor.registerMechanism("set_nickname", false, ElementTag.class, (object, mechanism, input) -> {
            object.getNicknameTrait().setNickname(input.asString());
        });

        // <--[mechanism]
        // @object NPCTag
        // @name remove_nickname
        // @input None
        // @description
        // Removes the NPC's nickname.
        // @tags
        // <NPCTag.has_nickname>
        //
        // @example
        // # Removes the NPC's nickname.
        // - adjust <npc> remove_nickname
        // -->
        tagProcessor.registerMechanism("remove_nickname", false, (object, mechanism) -> {
            object.getNicknameTrait().removeNickname();
        });

        // <--[mechanism]
        // @object NPCTag
        // @name set_entity_type
        // @input EntityTag
        // @description
        // Sets the NPC's entity type.
        // @tags
        // <NPCTag.entity_type>
        //
        // @example
        // # Changes the NPC's entity type to a villager.
        // - adjust <npc> set_entity_type:<entity[villager]>
        // -->
        tagProcessor.registerMechanism("set_entity_type", false, EntityTag.class, (object, mechanism, input) -> {
            object.getCitizen().setBukkitEntityType(input.getBukkitEntityType());
        });

        // <--[mechanism]
        // @object NPCTag
        // @name name
        // @input ElementTag
        // @description
        // Sets the name of the NPC.
        // @tags
        // <NPCTag.name>
        //
        // @example
        // # Sets the name of the NPC.
        // - adjust <npc> name:Merchant
        // -->
        tagProcessor.registerMechanism("name", false, ElementTag.class, (object, mechanism, input) -> {
            object.getCitizen().setName(input.asString().length() > 256 ? input.asString().substring(0, 256) : input.asString());
        }, "set_name");

        // <--[mechanism]
        // @object NPCTag
        // @name owner
        // @input PlayerTag
        // @description
        // Sets the owner of the NPC. Provide no input to set the server as the owner.
        // @tags
        // <NPCTag.owner>
        //
        // @example
        // # Sets the player as the owner of the NPC.
        // - adjust <npc> owner:<player>
        // -->
        tagProcessor.registerMechanism("owner", false, (object, mechanism) -> {
            object.getCitizen().getOrAddTrait(Owner.class).setOwner(mechanism.getValue().canBeType(PlayerTag.class) ? mechanism.valueAsType(PlayerTag.class).getUUID() : null);
        });

        // <--[mechanism]
        // @object NPCTag
        // @name skin_blob
        // @input ElementTag
        // @description
        // Sets the skin blob of an NPC, in the form of "texture;signature;name".
        // Call with no value to clear the custom skin value.
        // See also <@link language Player Entity Skins (Skin Blobs)>.
        // @tags
        // <NPCTag.skin>
        //
        // @example
        // # Applies the player's current skin blob to the NPC.
        // - adjust <npc> skin_blob:<player.skin_blob>;<player.name>
        // -->
        tagProcessor.registerMechanism("skin_blob", false, (object, mechanism) -> {
            if (!mechanism.hasValue()) {
                if (object.getCitizen().hasTrait(SkinTrait.class)) {
                    object.getCitizen().getOrAddTrait(SkinTrait.class).clearTexture();
                    if (object.getCitizen().isSpawned()) {
                        object.getCitizen().despawn(DespawnReason.PENDING_RESPAWN);
                        object.getCitizen().spawn(object.getCitizen().getStoredLocation());
                    }
                }
            }
            else {
                SkinTrait skinTrait = object.getCitizen().getOrAddTrait(SkinTrait.class);
                String[] dat = mechanism.getValue().asString().split(";");
                if (dat.length < 2) {
                    Debug.echoError("Invalid skin_blob input. Must specify texture;signature;name in full.");
                    return;
                }
                skinTrait.setSkinPersistent(dat.length > 2 ? dat[2] : UUID.randomUUID().toString(), dat[1], dat[0]);
                if (object.getCitizen().isSpawned() && object.getCitizen().getEntity() instanceof SkinnableEntity skinnable) {
                    skinnable.getSkinTracker().notifySkinChange(true);
                }
            }
        });

        // <--[mechanism]
        // @object NPCTag
        // @name skin
        // @input ElementTag
        // @description
        // Sets the skin of an NPC by name.
        // Call with no value to clear the custom skin value.
        // See also <@link language Player Entity Skins (Skin Blobs)>.
        // @tags
        // <NPCTag.skin>
        //
        // @example
        // # Sets the NPC's skin by Minecraft username.
        // - adjust <npc> skin:Notch
        // -->
        tagProcessor.registerMechanism("skin", false, (object, mechanism) -> {
            if (!mechanism.hasValue()) {
                if (object.getCitizen().hasTrait(SkinTrait.class)) {
                    object.getCitizen().getOrAddTrait(SkinTrait.class).clearTexture();
                }
            }
            else {
                SkinTrait skinTrait = object.getCitizen().getOrAddTrait(SkinTrait.class);
                skinTrait.setSkinName(mechanism.getValue().asString());
            }
            if (object.getCitizen().isSpawned()) {
                object.getCitizen().despawn(DespawnReason.PENDING_RESPAWN);
                object.getCitizen().spawn(object.getCitizen().getStoredLocation());
            }
        });

        // <--[mechanism]
        // @object NPCTag
        // @name auto_update_skin
        // @input ElementTag(Boolean)
        // @description
        // Sets whether the NPC will automatically update its skin based on the skin name used.
        // If true, the NPC's skin will change when the relevant account owner changes their skin.
        // @tags
        // <NPCTag.auto_update_skin>
        //
        // @example
        // # Enables automatic skin updates when the skin account owner changes their skin.
        // - adjust <npc> auto_update_skin:true
        // -->
        tagProcessor.registerMechanism("auto_update_skin", false, ElementTag.class, (object, mechanism, input) -> {
            if (mechanism.requireBoolean()) {
                object.getCitizen().getOrAddTrait(SkinTrait.class).setShouldUpdateSkins(input.asBoolean());
            }
        });

        // <--[mechanism]
        // @object NPCTag
        // @name item_type
        // @input ItemTag
        // @description
        // Sets the item type of the item.
        //
        // @example
        // # Changes the item displayed by an item-type NPC to a diamond.
        // - adjust <npc> item_type:<item[diamond]>
        // -->
        tagProcessor.registerMechanism("item_type", false, ItemTag.class, (object, mechanism, input) -> {
            Material mat = input.getBukkitMaterial();
            Entity npcEntity = object.getEntity();
            NPC citizen = object.getCitizen();
            if (npcEntity instanceof Item droppedItem) {
                droppedItem.getItemStack().setType(mat);
            }
            else if (npcEntity instanceof ItemFrame itemFrame) {
                itemFrame.getItem().setType(mat);
            }
            else if (npcEntity instanceof FallingBlock) {
                citizen.data().setPersistent(NPC.Metadata.ITEM_ID, mat.name());
                citizen.data().setPersistent(NPC.Metadata.ITEM_DATA, 0);
            }
            else {
                Debug.echoError("NPC is the not an item type!");
            }
            if (citizen.isSpawned()) {
                citizen.despawn();
                citizen.spawn(citizen.getStoredLocation());
            }
        });

        tagProcessor.registerMechanism("spawn", false, (object, mechanism) -> {
            BukkitImplDeprecations.npcSpawnMechanism.warn(mechanism.context);
            if (mechanism.requireObject("Invalid LocationTag specified. Assuming last known NPC location.", LocationTag.class)) {
                object.getCitizen().spawn(mechanism.valueAsType(LocationTag.class));
            }
            else {
                object.getCitizen().spawn(object.getCitizen().getStoredLocation());
            }
        });

        // <--[mechanism]
        // @object NPCTag
        // @name range
        // @input ElementTag(Decimal)
        // @description
        // Sets the maximum movement distance of the NPC.
        // @tags
        // <NPCTag.range>
        //
        // @example
        // # Sets the maximum navigation range of the NPC to 32 blocks.
        // - adjust <npc> range:32
        // -->
        tagProcessor.registerMechanism("range", false, ElementTag.class, (object, mechanism, input) -> {
            if (mechanism.requireFloat()) {
                object.getCitizen().getNavigator().getDefaultParameters().range(input.asFloat());
                object.getCitizen().getNavigator().getLocalParameters().range(input.asFloat());
            }
        });

        // <--[mechanism]
        // @object NPCTag
        // @name attack_range
        // @input ElementTag(Decimal)
        // @description
        // Sets the maximum attack distance of the NPC.
        // @tags
        // <NPCTag.attack_range>
        //
        // @example
        // # Sets the NPC's maximum attack distance to 3.5 blocks.
        // - adjust <npc> attack_range:3.5
        // -->
        tagProcessor.registerMechanism("attack_range", false, ElementTag.class, (object, mechanism, input) -> {
            if (mechanism.requireFloat()) {
                object.getCitizen().getNavigator().getDefaultParameters().attackRange(input.asFloat());
                object.getCitizen().getNavigator().getLocalParameters().attackRange(input.asFloat());
            }
        });

        // <--[mechanism]
        // @object NPCTag
        // @name speed
        // @input ElementTag(Decimal)
        // @description
        // Sets the movement speed of the NPC.
        // @tags
        // <NPCTag.speed>
        //
        // @example
        // # Sets the NPC's movement speed modifier to 1.5.
        // - adjust <npc> speed:1.5
        // -->
        tagProcessor.registerMechanism("speed", false, ElementTag.class, (object, mechanism, input) -> {
            if (mechanism.requireFloat()) {
                object.getCitizen().getNavigator().getDefaultParameters().speedModifier(input.asFloat());
                object.getCitizen().getNavigator().getLocalParameters().speedModifier(input.asFloat());
            }
        });

        tagProcessor.registerMechanism("despawn", false, (object, mechanism) -> {
            BukkitImplDeprecations.npcDespawnMech.warn(mechanism.context);
            object.getCitizen().despawn(DespawnReason.PLUGIN);
        });

        // <--[mechanism]
        // @object NPCTag
        // @name set_sneaking
        // @input ElementTag(Boolean)
        // @description
        // Sets whether the NPC is sneaking or not. Only works for player-type NPCs.
        // @tags
        // <NPCTag.is_sneaking>
        //
        // @example
        // # Makes a player-type NPC start sneaking.
        // - adjust <npc> set_sneaking:true
        // -->
        tagProcessor.registerMechanism("set_sneaking", false, ElementTag.class, (object, mechanism, input) -> {
            if (!mechanism.requireBoolean()) {
                return;
            }
            SneakingTrait trait = object.getCitizen().getOrAddTrait(SneakingTrait.class);
            if (trait.isSneaking() && !input.asBoolean()) {
                trait.stand();
            }
            else if (!trait.isSneaking() && input.asBoolean()) {
                trait.sneak();
            }
        });

        // <--[mechanism]
        // @object NPCTag
        // @name set_protected
        // @input ElementTag(Boolean)
        // @description
        // Sets whether or not the NPC is protected.
        // @tags
        // <NPCTag.is_protected>
        //
        // @example
        // # Marks the NPC as protected so it cannot take damage.
        // - adjust <npc> set_protected:true
        // -->
        tagProcessor.registerMechanism("set_protected", false, ElementTag.class, (object, mechanism, input) -> {
            if (mechanism.requireBoolean()) {
                object.getCitizen().setProtected(input.asBoolean());
            }
        });

        // <--[mechanism]
        // @object NPCTag
        // @name lookclose
        // @input ElementTag(Boolean)
        // @description
        // Sets the NPC's lookclose value.
        // @tags
        // <NPCTag.lookclose>
        //
        // @example
        // # Enables lookclose so the NPC turns to look at nearby players.
        // - adjust <npc> lookclose:true
        // -->
        tagProcessor.registerMechanism("lookclose", false, ElementTag.class, (object, mechanism, input) -> {
            if (mechanism.requireBoolean()) {
                object.getLookCloseTrait().lookClose(input.asBoolean());
            }
        });

        // <--[mechanism]
        // @object NPCTag
        // @name controllable
        // @input ElementTag(Boolean)
        // @description
        // Sets whether the NPC is controllable.
        // @tags
        // <NPCTag.controllable>
        //
        // @example
        // # Enables the controllable trait so players can mount and steer the NPC.
        // - adjust <npc> controllable:true
        // -->
        tagProcessor.registerMechanism("controllable", false, ElementTag.class, (object, mechanism, input) -> {
            if (mechanism.requireBoolean()) {
                object.getCitizen().getOrAddTrait(Controllable.class).setEnabled(input.asBoolean());
            }
        });

        // <--[mechanism]
        // @object NPCTag
        // @name targetable
        // @input ElementTag(Boolean)
        // @description
        // Sets whether the NPC is targetable.
        // @tags
        // <NPCTag.targetable>
        //
        // @example
        // # Sets whether entities can target the NPC.
        // - adjust <npc> targetable:true
        // -->
        tagProcessor.registerMechanism("targetable", false, ElementTag.class, (object, mechanism, input) -> {
            if (mechanism.requireBoolean()) {
                object.getCitizen().getOrAddTrait(TargetableTrait.class).setTargetable(input.asBoolean());
            }
        });

        // <--[mechanism]
        // @object NPCTag
        // @name teleport_on_stuck
        // @input ElementTag(Boolean)
        // @description
        // Sets whether the NPC teleports when it is stuck.
        // @tags
        // <NPCTag.teleport_on_stuck>
        //
        // @example
        // # Configures the NPC to teleport when it gets stuck while navigating.
        // - adjust <npc> teleport_on_stuck:true
        // -->
        tagProcessor.registerMechanism("teleport_on_stuck", false, ElementTag.class, (object, mechanism, input) -> {
            if (mechanism.requireBoolean()) {
                object.getNavigator().getDefaultParameters().stuckAction(input.asBoolean() ? TeleportStuckAction.INSTANCE : null);
            }
        });

        // <--[mechanism]
        // @object NPCTag
        // @name distance_margin
        // @input ElementTag(Decimal)
        // @description
        // Sets the NPC's distance margin.
        // @tags
        // <NPCTag.distance_margin>
        //
        // @example
        // # Sets the NPC's stopping distance margin to 1.5 blocks.
        // - adjust <npc> distance_margin:1.5
        // -->
        tagProcessor.registerMechanism("distance_margin", false, ElementTag.class, (object, mechanism, input) -> {
            if (mechanism.requireDouble()) {
                object.getNavigator().getDefaultParameters().distanceMargin(input.asDouble());
                object.getNavigator().getLocalParameters().distanceMargin(input.asDouble());
            }
        }, "set_distance");

        // <--[mechanism]
        // @object NPCTag
        // @name path_distance_margin
        // @input ElementTag(Decimal)
        // @description
        // Sets the NPC's path distance margin.
        // @tags
        // <NPCTag.path_distance_margin>
        //
        // @example
        // # Sets the NPC's pathfinding waypoint distance margin to 1.0 block.
        // - adjust <npc> path_distance_margin:1.0
        // -->
        tagProcessor.registerMechanism("path_distance_margin", false, ElementTag.class, (object, mechanism, input) -> {
            if (mechanism.requireDouble()) {
                object.getNavigator().getDefaultParameters().pathDistanceMargin(input.asDouble());
                object.getNavigator().getLocalParameters().pathDistanceMargin(input.asDouble());
            }
        });

        // <--[mechanism]
        // @object NPCTag
        // @name use_new_finder
        // @input ElementTag(Boolean)
        // @description
        // If input is 'true', causes the NPC to use the 'new' Citizens A-Star pathfinder.
        // if 'false', causes the NPC to use the 'old' minecraft vanilla mob pathfinder.
        // @tags
        // <NPCTag.use_new_finder>
        //
        // @example
        // # Enables the Citizens A-Star pathfinder for the NPC.
        // - adjust <npc> use_new_finder:true
        // -->
        tagProcessor.registerMechanism("use_new_finder", false, ElementTag.class, (object, mechanism, input) -> {
            if (mechanism.requireBoolean()) {
                object.getNavigator().getDefaultParameters().useNewPathfinder(input.asBoolean());
            }
        });

        // <--[mechanism]
        // @object NPCTag
        // @name navigator_look_at
        // @input LocationTag
        // @description
        // Sets the location the NPC will currently look at while moving.
        // Give no value to let the NPC automatically look where it's going.
        // Should be set after the NPC has started moving.
        // @tags
        // <NPCTag.navigator_look_at>
        //
        // @example
        // # Makes the NPC look toward the player's location while moving.
        // - adjust <npc> navigator_look_at:<player.location>
        // -->
        tagProcessor.registerMechanism("navigator_look_at", false, (object, mechanism) -> {
            if (mechanism.hasValue() && mechanism.requireObject(LocationTag.class)) {
                final LocationTag loc = mechanism.valueAsType(LocationTag.class);
                object.getNavigator().getLocalParameters().lookAtFunction((n) -> loc);
            }
            else {
                object.getNavigator().getLocalParameters().lookAtFunction(null);
            }
        });

        // <--[mechanism]
        // @object NPCTag
        // @name name_visible
        // @input ElementTag
        // @description
        // Sets whether the NPC's nameplate is visible. Input is 'true' (always visible), 'false' (never visible), or 'hover' (only visible while looking at the NPC).
        // @tags
        // TODO
        //
        // @example
        // # Sets the NPC's nameplate to only be visible while a player looks directly at it.
        // - adjust <npc> name_visible:hover
        // -->
        tagProcessor.registerMechanism("name_visible", false, ElementTag.class, (object, mechanism, input) -> {
            object.getCitizen().data().setPersistent(NPC.Metadata.NAMEPLATE_VISIBLE, input.asString());
        });

        // <--[mechanism]
        // @object NPCTag
        // @name glow_color
        // @input ElementTag
        // @description
        // Sets the color the NPC will glow with, when it's glowing. Input must be from <@link url https://hub.spigotmc.org/javadocs/spigot/org/bukkit/ChatColor.html>.
        // @tags
        // TODO
        //
        // @example
        // # Sets the NPC's glowing outline color to gold.
        // - adjust <npc> glow_color:GOLD
        // -->
        tagProcessor.registerMechanism("glow_color", false, ElementTag.class, (object, mechanism, input) -> {
            if (mechanism.requireEnum(ChatColor.class)) {
                object.getCitizen().getOrAddTrait(ScoreboardTrait.class).setColor(input.asEnum(ChatColor.class));
            }
        });

        // <--[mechanism]
        // @object NPCTag
        // @name clear_waypoints
        // @input None
        // @description
        // Clears all waypoint locations in the NPC's path.
        // @tags
        // TODO
        //
        // @example
        // # Clears all waypoint locations from the NPC's path.
        // - adjust <npc> clear_waypoints
        // -->
        tagProcessor.registerMechanism("clear_waypoints", false, (object, mechanism) -> {
            Waypoints wp = object.getCitizen().getOrAddTrait(Waypoints.class);
            if (wp.getCurrentProvider() instanceof WaypointProvider.EnumerableWaypointProvider provider) {
                ((List<Waypoint>) provider.waypoints()).clear();
            }
            else if (wp.getCurrentProvider() instanceof WanderWaypointProvider provider) {
                List<Location> locs = provider.getRegionCentres();
                for (Location loc : locs) {
                    locs.remove(loc); // Manual clear to ensure recalculation for the forwarding list
                }
            }
        });

        // <--[mechanism]
        // @object NPCTag
        // @name add_waypoint
        // @input LocationTag
        // @description
        // Add a waypoint location to the NPC's path.
        // @tags
        // TODO
        //
        // @example
        // # Adds the player's current location as a waypoint on the NPC's path.
        // - adjust <npc> add_waypoint:<player.location>
        // -->
        tagProcessor.registerMechanism("add_waypoint", false, LocationTag.class, (object, mechanism, input) -> {
            Waypoints wp = object.getCitizen().getOrAddTrait(Waypoints.class);
            if (wp.getCurrentProvider() instanceof LinearWaypointProvider provider) {
                provider.addWaypoint(new Waypoint(input));
            }
            else if (wp.getCurrentProvider() instanceof WaypointProvider.EnumerableWaypointProvider provider) {
                ((List<Waypoint>) provider.waypoints()).add(new Waypoint(input));
            }
            else if (wp.getCurrentProvider() instanceof WanderWaypointProvider provider) {
                provider.getRegionCentres().add(input);
            }
        });
    }

    public static ObjectTagProcessor<NPCTag> tagProcessor = new ObjectTagProcessor<>();

    @Override
    public ObjectTag getObjectAttribute(Attribute attribute) {
        return tagProcessor.getObjectAttribute(this, attribute);
    }

    @Override
    public ObjectTag getNextObjectTypeDown() {
        return getEntity() != null ? new EntityTag(this) : new ElementTag(identify());
    }

    public void applyProperty(Mechanism mechanism) {
        mechanism.echoError("Cannot apply properties to an NPC!");
    }

    @Override
    public void adjust(Mechanism mechanism) {
        tagProcessor.processMechanism(this, mechanism);
        // Pass along to EntityTag mechanism handler if not already handled.
        if (!mechanism.fulfilled()) {
            if (isSpawned()) {
                new EntityTag(getEntity()).adjust(mechanism);
            }
        }
    }

    @Override
    public boolean advancedMatches(String matcher, TagContext context) {
        return isSpawned() && getDenizenEntity().tryAdvancedMatcher(matcher, context);
    }

    /**
     * Return an appropriate error-header output for this object, if any.
     */
    @Override
    public String getErrorHeaderContext() {
        return " with NPC '<A>" + debuggable() + "<LR>'";
    }
}