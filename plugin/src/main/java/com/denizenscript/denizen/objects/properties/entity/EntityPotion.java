package com.denizenscript.denizen.objects.properties.entity;

import com.denizenscript.denizen.objects.EntityTag;
import com.denizenscript.denizen.objects.ItemTag;
import com.denizenscript.denizen.utilities.BukkitImplDeprecations;
import com.denizenscript.denizencore.objects.Mechanism;
import com.denizenscript.denizencore.tags.Attribute;
import org.bukkit.Material;
import org.bukkit.entity.Arrow;
import org.bukkit.entity.ThrownPotion;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.PotionMeta;

@Deprecated
public class EntityPotion extends EntityProperty<ItemTag> {

    // <--[property]
    // @object EntityTag
    // @name potion
    // @input ItemTag
    // @deprecated use 'EntityTag.potion_type' for arrows, and 'EntityTag.item' for splash potions.
    // @description
    // Deprecated in favor of <@link property EntityTag.potion_type> for arrows, and <@link property EntityTag.item> for splash potions.
    // -->

    public static boolean describes(EntityTag entity) {
        return entity.getBukkitEntity() instanceof ThrownPotion || entity.getBukkitEntity() instanceof Arrow;
    }

    @Override
    public ItemTag getPropertyValue() {
        if (getEntity() instanceof ThrownPotion thrownPotion) {
            return new ItemTag(thrownPotion.getItem());
        }
        else { // Tipped arrow
            ItemStack refItem = new ItemStack(Material.POTION);
            PotionMeta meta = (PotionMeta) refItem.getItemMeta();
            meta.setBasePotionType(as(Arrow.class).getBasePotionType());
            refItem.setItemMeta(meta);
            return new ItemTag(refItem);
        }
    }

    @Override
    public ItemTag getTagValue(Attribute attribute) {
        if (getEntity() instanceof ThrownPotion) {
            BukkitImplDeprecations.splashPotionItem.warn(attribute.context);
        }
        else {
            BukkitImplDeprecations.arrowBasePotionType.warn(attribute.context);
        }
        return super.getTagValue(attribute);
    }

    @Override
    public void setPropertyValue(ItemTag value, Mechanism mechanism) {
        if (getEntity() instanceof ThrownPotion thrownPotion) {
            thrownPotion.setItem(value.getItemStack());
            BukkitImplDeprecations.splashPotionItem.warn(mechanism.context);
        }
        else { // Tipped arrow
            BukkitImplDeprecations.arrowBasePotionType.warn(mechanism.context);
            as(Arrow.class).setBasePotionType(((PotionMeta) value.getItemMeta()).getBasePotionType());
        }
    }

    @Override
    public String getPropertyId() {
        return "potion";
    }

    public static void register() {
        autoRegister("potion", EntityPotion.class, ItemTag.class, false);
    }
}
