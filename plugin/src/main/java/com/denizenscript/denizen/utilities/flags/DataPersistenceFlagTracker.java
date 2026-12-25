package com.denizenscript.denizen.utilities.flags;

import com.denizenscript.denizen.Denizen;
import com.denizenscript.denizen.nms.NMSHandler;
import com.denizenscript.denizen.objects.ItemTag;
import com.denizenscript.denizen.objects.LocationTag;
import com.denizenscript.denizen.objects.MaterialTag;
import com.denizenscript.denizen.objects.PlayerTag;
import com.denizenscript.denizen.utilities.DataPersistenceHelper;
import com.denizenscript.denizencore.flags.MapTagBasedFlagTracker;
import com.denizenscript.denizencore.objects.ObjectFetcher;
import com.denizenscript.denizencore.objects.ObjectTag;
import com.denizenscript.denizencore.objects.core.BinaryTag;
import com.denizenscript.denizencore.objects.core.ColorTag;
import com.denizenscript.denizencore.objects.core.DurationTag;
import com.denizenscript.denizencore.objects.core.ElementTag;
import com.denizenscript.denizencore.objects.core.ListTag;
import com.denizenscript.denizencore.objects.core.MapTag;
import com.denizenscript.denizencore.objects.core.QuaternionTag;
import com.denizenscript.denizencore.objects.core.TimeTag;
import com.denizenscript.denizencore.objects.notable.NoteManager;
import com.denizenscript.denizencore.utilities.AsciiMatcher;
import com.denizenscript.denizencore.utilities.CoreUtilities;
import org.bukkit.NamespacedKey;
import org.bukkit.persistence.PersistentDataHolder;
import org.bukkit.persistence.PersistentDataType;

import java.util.Collection;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

public class DataPersistenceFlagTracker extends MapTagBasedFlagTracker {

    public DataPersistenceFlagTracker(PersistentDataHolder holder) {
        this.holder = holder;
    }

    public DataPersistenceFlagTracker(PersistentDataHolder holder, String keyPrefix) {
        this.holder = holder;
        this.keyPrefix = keyPrefix;
    }

    public PersistentDataHolder holder;

    public String keyPrefix = "flag_";

    public static AsciiMatcher allowedKeyText = new AsciiMatcher(AsciiMatcher.LETTERS_LOWER + AsciiMatcher.DIGITS + "_/.-");

    public static String cleanKeyName(String input) {
        return allowedKeyText.trimToMatches(CoreUtilities.toLowerCase(input));
    }

    private static final int PARSED_ROOT_MAPS_LIMIT = 4096;

    private static final long PARSED_ROOT_MAPS_CHARS_LIMIT = 4_000_000;

    private static final ConcurrentHashMap<String, MapTag> parsedRootMaps = new ConcurrentHashMap<>();

    private static final AtomicLong parsedRootMapsChars = new AtomicLong();

    private static boolean isSelfContained(ObjectTag value) {
        if (value instanceof ElementTag element) {
            return !CoreUtilities.contains(element.asString(), '@');
        }
        if (value instanceof MapTag map) {
            for (ObjectTag entry : map.values()) {
                if (!isSelfContained(entry)) {
                    return false;
                }
            }
            return true;
        }
        if (value instanceof ListTag list) {
            for (ObjectTag entry : list.objectForms) {
                if (!isSelfContained(entry)) {
                    return false;
                }
            }
            return true;
        }
        if (value instanceof LocationTag location) {
            return NoteManager.getSavedId(location) == null;
        }
        return value instanceof TimeTag || value instanceof DurationTag || value instanceof ItemTag || value instanceof MaterialTag
                || value instanceof PlayerTag || value instanceof ColorTag || value instanceof QuaternionTag || value instanceof BinaryTag;
    }

    @Override
    public MapTag getRootMap(String key) {
        String keyName = keyPrefix + cleanKeyName(key);
        String raw;
        try {
            raw = NMSHandler.instance.containerGetString(holder.getPersistentDataContainer(), "denizen:" + keyName);
        }
        catch (IllegalArgumentException ex) {
            return (MapTag) DataPersistenceHelper.getDenizenKey(holder, keyName);
        }
        if (raw == null) {
            return null;
        }
        MapTag cached = parsedRootMaps.get(raw);
        if (cached != null) {
            return cached;
        }
        ObjectTag parsed;
        try {
            parsed = ObjectFetcher.pickObjectFor(raw, CoreUtilities.noDebugContext);
        }
        catch (IllegalArgumentException ex) {
            return (MapTag) DataPersistenceHelper.getDenizenKey(holder, keyName);
        }
        if (!(parsed instanceof MapTag map)) {
            return (MapTag) parsed;
        }
        if (!isSelfContained(map)) {
            return map;
        }
        if (parsedRootMaps.size() >= PARSED_ROOT_MAPS_LIMIT || parsedRootMapsChars.addAndGet(raw.length()) > PARSED_ROOT_MAPS_CHARS_LIMIT) {
            parsedRootMaps.clear();
            parsedRootMapsChars.set(raw.length());
        }
        parsedRootMaps.put(raw, map);
        return map;
    }

    @Override
    public boolean setDeepFlagInPlace(FlagPath path, MapTag resultMap) {
        return false;
    }

    @Override
    public boolean setDeepFlagInPlace(List<String> splitKey, MapTag resultMap) {
        return false;
    }

    @Override
    public void setRootMap(String key, MapTag map) {
        if (map == null) {
            DataPersistenceHelper.removeDenizenKey(holder, keyPrefix + cleanKeyName(key));
            return;
        }
        if (map.containsKey(expirationString) || map.getObject(valueString) instanceof MapTag) {
            holder.getPersistentDataContainer().set(expireNeededKey, PersistentDataType.STRING, "true");
        }
        DataPersistenceHelper.setDenizenKey(holder, keyPrefix + cleanKeyName(key), map);
    }

    @Override
    public Collection<String> listAllFlags() {
        return NMSHandler.instance.containerListFlags(holder.getPersistentDataContainer(), keyPrefix);
    }

    public static NamespacedKey expireNeededKey = new NamespacedKey(Denizen.getInstance(), "expire_flag_check_needed");

    @Override
    public void doTotalClean() {
        if (!holder.getPersistentDataContainer().has(expireNeededKey, PersistentDataType.STRING)) {
            return;
        }
        boolean containsAnyToCheck = false;
        for (NamespacedKey key : holder.getPersistentDataContainer().getKeys()) {
            if (!key.getNamespace().equals("denizen") || !key.getKey().startsWith("flag_")) {
                continue;
            }
            ObjectTag map = DataPersistenceHelper.getDenizenKey(holder, key.getKey());
            if (!(map instanceof MapTag)) {
                continue;
            }
            ObjectTag expiration = ((MapTag) map).getObject(expirationString);
            if (expiration != null) {
                if (isExpired(expiration)) {
                    holder.getPersistentDataContainer().remove(key);
                    continue;
                }
                containsAnyToCheck = true;
            }
            ObjectTag subValue = ((MapTag) map).getObject(valueString);
            if (subValue instanceof MapTag) {
                MapTag cleaned = cleanedCopy((MapTag) subValue);
                if (cleaned != null) {
                    // This map was just deserialized out of the data container, so nobody else holds it - storing the cleaned copy back is all that is needed.
                    ((MapTag) map).putObject(valueString, cleaned);
                    holder.getPersistentDataContainer().set(key, DataPersistenceHelper.PERSISTER_TYPE, map);
                }
                containsAnyToCheck = true;
            }
        }
        if (!containsAnyToCheck) {
            holder.getPersistentDataContainer().remove(expireNeededKey);
        }
    }
}
