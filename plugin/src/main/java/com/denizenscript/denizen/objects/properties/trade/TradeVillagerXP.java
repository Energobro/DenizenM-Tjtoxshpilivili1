package com.denizenscript.denizen.objects.properties.trade;

import com.denizenscript.denizen.objects.TradeTag;
import com.denizenscript.denizencore.objects.Mechanism;
import com.denizenscript.denizencore.objects.core.ElementTag;

public class TradeVillagerXP extends TradeProperty<ElementTag> {

    // <--[property]
    // @object TradeTag
    // @name villager_xp
    // @input ElementTag(Number)
    // @description
    // Controls the amount of experience a villager gains from this trade.
    //
    // @tag-example
    // # Narrate how much experience a villager gains from a trade.
    // - narrate "Villager XP: <player.target.trades.first.villager_xp>"
    //
    // @mechanism-example
    // # Set the experience a villager gains from a trade to 10.
    // - define trade <trade[result=diamond;inputs=emerald]>
    // - adjust <[trade]> villager_xp:10
    // -->

    public static boolean describes(TradeTag recipe) {
        return true;
    }

    @Override
    public ElementTag getPropertyValue() {
        return new ElementTag(getRecipe().getVillagerExperience());
    }

    @Override
    public void setPropertyValue(ElementTag val, Mechanism mechanism) {
        if (mechanism.requireInteger()) {
            getRecipe().setVillagerExperience(mechanism.getValue().asInt());
        }
    }

    @Override
    public String getPropertyId() {
        return "villager_xp";
    }

    public static void register() {
        autoRegister("villager_xp", TradeVillagerXP.class, ElementTag.class, false);
    }
}
