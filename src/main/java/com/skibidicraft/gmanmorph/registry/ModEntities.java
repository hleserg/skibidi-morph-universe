package com.skibidicraft.gmanmorph.registry;

import com.skibidicraft.gmanmorph.GManMorphMod;
import com.skibidicraft.gmanmorph.entity.AstroEntity;
import com.skibidicraft.gmanmorph.entity.AstroKind;
import com.skibidicraft.gmanmorph.entity.BaseNpcEntity;
import com.skibidicraft.gmanmorph.entity.GManEnergyOrbEntity;
import com.skibidicraft.gmanmorph.entity.ThrownFigure;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.event.entity.SpawnPlacementRegisterEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, GManMorphMod.MOD_ID);

    public static final RegistryObject<EntityType<ThrownFigure>> THROWN_FIGURE = ENTITIES.register(
            "thrown_figure",
            () -> EntityType.Builder.<ThrownFigure>of(ThrownFigure::new, MobCategory.MISC)
                    .sized(0.35f, 0.35f)
                    .clientTrackingRange(6)
                    .updateInterval(1)
                    .build("thrown_figure")
    );

    public static final RegistryObject<EntityType<GManEnergyOrbEntity>> ENERGY_ORB = ENTITIES.register(
            "energy_orb",
            () -> EntityType.Builder.<GManEnergyOrbEntity>of(GManEnergyOrbEntity::new, MobCategory.MISC)
                    .sized(0.9f, 0.9f)
                    .clientTrackingRange(80)
                    .updateInterval(2)
                    .build("energy_orb")
    );

    public static final RegistryObject<EntityType<AstroEntity>> ASTRO_BASTION = registerAstro(AstroKind.BASTION);
    public static final RegistryObject<EntityType<AstroEntity>> ASTRO_INTERCEPTOR = registerAstro(AstroKind.INTERCEPTOR);
    public static final RegistryObject<EntityType<AstroEntity>> ASTRO_OBLITERATOR = registerAstro(AstroKind.OBLITERATOR);
    public static final RegistryObject<EntityType<AstroEntity>> ASTRO_DUCHESS = registerAstro(AstroKind.DUCHESS);
    public static final RegistryObject<EntityType<AstroEntity>> ASTRO_CARRIER = registerAstro(AstroKind.CARRIER);
    public static final RegistryObject<EntityType<AstroEntity>> TITAN_ASTRO_DUCHESS = registerAstro(AstroKind.TITAN_DUCHESS);
    public static final RegistryObject<EntityType<AstroEntity>> ASTRO_MOTHERSHIP = registerAstro(AstroKind.MOTHERSHIP);
    public static final RegistryObject<EntityType<AstroEntity>> WATCHMAN = registerAstro(AstroKind.WATCHMAN);
    public static final RegistryObject<EntityType<AstroEntity>> REAPER = registerAstro(AstroKind.REAPER);
    public static final RegistryObject<EntityType<AstroEntity>> PRISM = registerAstro(AstroKind.PRISM);
    public static final RegistryObject<EntityType<AstroEntity>> WALKER = registerAstro(AstroKind.WALKER);
    public static final RegistryObject<EntityType<AstroEntity>> SENTRY = registerAstro(AstroKind.SENTRY);

    public static final RegistryObject<EntityType<BaseNpcEntity>> BASE_NPC = ENTITIES.register(
            "base_npc",
            () -> EntityType.Builder.<BaseNpcEntity>of(BaseNpcEntity::new, MobCategory.MISC)
                    .sized(1.8f, 3.2f)
                    .clientTrackingRange(96)
                    .updateInterval(3)
                    .fireImmune()
                    .build("base_npc")
    );

    private static RegistryObject<EntityType<AstroEntity>> registerAstro(AstroKind kind) {
        return ENTITIES.register(kind.id, () -> {
            EntityType.Builder<AstroEntity> b = EntityType.Builder.<AstroEntity>of(
                            (type, level) -> new AstroEntity(type, level, kind),
                            MobCategory.MONSTER)
                    .sized(kind.hitboxW, kind.hitboxH)
                    .clientTrackingRange(128)
                    .updateInterval(2);
            if (kind.fireImmune) {
                b.fireImmune();
            }
            return b.build(kind.id);
        });
    }

    public static void onAttributes(EntityAttributeCreationEvent event) {
        event.put(ASTRO_BASTION.get(), AstroEntity.createAttributes(AstroKind.BASTION).build());
        event.put(ASTRO_INTERCEPTOR.get(), AstroEntity.createAttributes(AstroKind.INTERCEPTOR).build());
        event.put(ASTRO_OBLITERATOR.get(), AstroEntity.createAttributes(AstroKind.OBLITERATOR).build());
        event.put(ASTRO_DUCHESS.get(), AstroEntity.createAttributes(AstroKind.DUCHESS).build());
        event.put(ASTRO_CARRIER.get(), AstroEntity.createAttributes(AstroKind.CARRIER).build());
        event.put(TITAN_ASTRO_DUCHESS.get(), AstroEntity.createAttributes(AstroKind.TITAN_DUCHESS).build());
        event.put(ASTRO_MOTHERSHIP.get(), AstroEntity.createAttributes(AstroKind.MOTHERSHIP).build());
        event.put(WATCHMAN.get(), AstroEntity.createAttributes(AstroKind.WATCHMAN).build());
        event.put(REAPER.get(), AstroEntity.createAttributes(AstroKind.REAPER).build());
        event.put(PRISM.get(), AstroEntity.createAttributes(AstroKind.PRISM).build());
        event.put(WALKER.get(), AstroEntity.createAttributes(AstroKind.WALKER).build());
        event.put(SENTRY.get(), AstroEntity.createAttributes(AstroKind.SENTRY).build());
        event.put(BASE_NPC.get(), BaseNpcEntity.createAttributes().build());
    }

    public static void onSpawnPlacements(SpawnPlacementRegisterEvent event) {
        registerPlacement(event, ASTRO_INTERCEPTOR.get(), AstroKind.INTERCEPTOR);
        registerPlacement(event, ASTRO_OBLITERATOR.get(), AstroKind.OBLITERATOR);
        registerPlacement(event, ASTRO_DUCHESS.get(), AstroKind.DUCHESS);
        registerPlacement(event, ASTRO_CARRIER.get(), AstroKind.CARRIER);
        registerPlacement(event, TITAN_ASTRO_DUCHESS.get(), AstroKind.TITAN_DUCHESS);
        registerPlacement(event, ASTRO_MOTHERSHIP.get(), AstroKind.MOTHERSHIP);
    }

    private static void registerPlacement(SpawnPlacementRegisterEvent event, EntityType<AstroEntity> type, AstroKind kind) {
        event.register(
                type,
                SpawnPlacements.Type.NO_RESTRICTIONS,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                (t, lvl, reason, pos, rnd) -> AstroEntity.checkAstroSpawnRules(t, lvl, reason, pos, rnd, kind),
                SpawnPlacementRegisterEvent.Operation.REPLACE
        );
    }

    private ModEntities() {}

    public static void register(IEventBus bus) {
        ENTITIES.register(bus);
    }
}
