package me.thanhtnt2.nrcompat.api.tag;

import me.thanhtnt2.nrcompat.NuclearRadiationCompatibility;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;

public final class NrcTags {
    private NrcTags() {}

    public static final class EntityTypes {
        /** Entities Nuclear Radiation does not simulate at all (saves server time on mob farms). */
        public static final TagKey<EntityType<?>> NR_SKIPPED = TagKey.create(Registries.ENTITY_TYPE, id("nr_skipped_entities"));

        /** Entities that mark a nuclear detonation the moment they appear, for example the explosion entity of a bomb mod. Addons add their own through JSON. */
        public static final TagKey<EntityType<?>> NUCLEAR_EXPLOSIONS = TagKey.create(Registries.ENTITY_TYPE, id("nuclear_explosions"));

        private EntityTypes() {}
    }

    public static final class Items {
        /** HBM items that must never get an automatic Nuclear Radiation binding. */
        public static final TagKey<Item> BINDING_EXCLUDED = TagKey.create(Registries.ITEM, id("binding_excluded"));

        private Items() {}
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(NuclearRadiationCompatibility.MODID, path);
    }
}
