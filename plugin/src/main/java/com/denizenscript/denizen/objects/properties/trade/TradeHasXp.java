package com.denizenscript.denizen.objects.properties.trade;

import com.denizenscript.denizen.objects.TradeTag;
import com.denizenscript.denizencore.objects.Mechanism;
import com.denizenscript.denizencore.objects.core.ElementTag;

public class TradeHasXp extends TradeProperty<ElementTag> {

    // <--[property]
    // @object TradeTag
    // @name has_xp
    // @input ElementTag(Boolean)
    // @description
    // Controls whether this trade will reward XP upon successful trading.
    //
    // @tag-example
    // # Check whether a trade rewards experience points.
    // - if <player.target.trades.first.has_xp>:
    //     - narrate "This trade awards XP."
    //
    // @mechanism-example
    // # Disable experience point rewards for a trade.
    // - define trade <trade[result=diamond;inputs=emerald]>
    // - adjust <[trade]> has_xp:false
    // -->

    public static boolean describes(TradeTag recipe) {
        return true;
    }

    @Override
    public ElementTag getPropertyValue() {
        return new ElementTag(getRecipe().hasExperienceReward());
    }

    @Override
    public void setPropertyValue(ElementTag val, Mechanism mechanism) {
        if (mechanism.requireBoolean()) {
            getRecipe().setExperienceReward(mechanism.getValue().asBoolean());
        }
    }

    @Override
    public String getPropertyId() {
        return "has_xp";
    }

    public static void register() {
        autoRegister("has_xp", TradeHasXp.class, ElementTag.class, false);
    }
}
