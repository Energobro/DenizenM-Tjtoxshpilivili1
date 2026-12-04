package com.denizenscript.denizen.objects.properties.trade;

import com.denizenscript.denizen.objects.ItemTag;
import com.denizenscript.denizen.objects.TradeTag;
import com.denizenscript.denizencore.objects.Mechanism;

public class TradeResult extends TradeProperty<ItemTag> {

    // <--[property]
    // @object TradeTag
    // @name result
    // @input ItemTag
    // @description
    // Controls what the trade will give the player.
    //
    // @tag-example
    // # Narrate the result item material of a trade.
    // - narrate "Trade result: <player.target.trades.first.result.material.name>"
    //
    // @mechanism-example
    // # Change the result item of a trade to a netherite ingot.
    // - define trade <trade[result=diamond;inputs=emerald]>
    // - adjust <[trade]> result:<item[netherite_ingot]>
    // -->

    public static boolean describes(TradeTag recipe) {
        return true;
    }

    @Override
    public ItemTag getPropertyValue() {
        return new ItemTag(getRecipe().getResult());
    }

    @Override
    public void setPropertyValue(ItemTag item, Mechanism mechanism) {
        object.setRecipe(TradeTag.duplicateRecipe(item.getItemStack(), getRecipe()));
    }

    @Override
    public String getPropertyId() {
        return "result";
    }

    public static void register() {
        autoRegister("result", TradeResult.class, ItemTag.class, false);
    }
}
