package com.skibidicraft.gmanmorph.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.skibidicraft.gmanmorph.battle.TitanBattleManager;
import com.skibidicraft.gmanmorph.invasion.InvasionManager;
import com.skibidicraft.gmanmorph.morph.*;
import com.skibidicraft.gmanmorph.network.GManNetwork;
import com.skibidicraft.gmanmorph.network.S2COpenDirectorPacket;
import com.skibidicraft.gmanmorph.network.S2COpenMenuPacket;
import com.skibidicraft.gmanmorph.portal.AlphaHillsBaseBuilder;
import com.skibidicraft.gmanmorph.portal.CityHQBuilder;
import com.skibidicraft.gmanmorph.portal.CityPortalManager;
import com.skibidicraft.gmanmorph.portal.LandmarkKind;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public final class GManCommand {
    private static final Random RND = new Random();

    private GManCommand() {}

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(buildRoot("morph"));
        dispatcher.register(buildRoot("skibidi"));
        dispatcher.register(buildRoot("gman"));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> buildRoot(String name) {
        return Commands.literal(name)
                .requires(src -> src.hasPermission(0))
                .executes(ctx -> {
                    ServerPlayer sp = ctx.getSource().getPlayerOrException();
                    GManNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> sp), new S2COpenMenuPacket());
                    return 1;
                })
                .then(Commands.literal("menu").executes(ctx -> {
                    ServerPlayer sp = ctx.getSource().getPlayerOrException();
                    GManNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> sp), new S2COpenMenuPacket());
                    return 1;
                }))
                .then(Commands.literal("kit").executes(ctx -> {
                    ServerPlayer sp = ctx.getSource().getPlayerOrException();
                    GManAbilities.giveSkillHotbar(sp);
                    return 1;
                }))
                .then(Commands.literal("portal")
                        .executes(ctx -> {
                            ServerPlayer sp = ctx.getSource().getPlayerOrException();
                            CityPortalManager.teleportToOverworldArch(sp);
                            return 1;
                        })
                        .then(Commands.literal("tp").executes(ctx -> {
                            ServerPlayer sp = ctx.getSource().getPlayerOrException();
                            CityPortalManager.teleportToOverworldArch(sp);
                            return 1;
                        }))
                        .then(Commands.literal("build").executes(ctx -> {
                            ServerPlayer sp = ctx.getSource().getPlayerOrException();
                            CityPortalManager.buildPortalNearPlayer(sp);
                            return 1;
                        }))
                        .then(Commands.literal("reset").executes(ctx -> {
                            CityPortalManager.resetOverworldPortal(ctx.getSource().getPlayerOrException());
                            return 1;
                        })))
                .then(Commands.literal("city").executes(ctx -> {
                    ServerPlayer sp = ctx.getSource().getPlayerOrException();
                    CityPortalManager.teleportThroughPortal(sp, sp.blockPosition());
                    return 1;
                }))
                .then(Commands.literal("battle")
                        .executes(ctx -> {
                            ServerPlayer sp = ctx.getSource().getPlayerOrException();
                            GManNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> sp), new S2COpenDirectorPacket());
                            return 1;
                        })
                        .then(Commands.literal("random").executes(ctx -> {
                            TitanBattleManager.startRandomBattle(ctx.getSource().getPlayerOrException());
                            return 1;
                        })))
                .then(Commands.literal("dummy").executes(ctx -> {
                    ServerPlayer sp = ctx.getSource().getPlayerOrException();
                    TitanBattleManager.spawnTrainingDummy(sp, sp.blockPosition());
                    return 1;
                }))
                .then(Commands.literal("base").executes(ctx -> {
                    CityPortalManager.teleportToAllianceHQ(ctx.getSource().getPlayerOrException());
                    return 1;
                }))
                .then(Commands.literal("gmanbase").executes(ctx -> {
                    CityPortalManager.teleportToAlphaHills(ctx.getSource().getPlayerOrException());
                    return 1;
                }))
                .then(Commands.literal("alpha")
                        .executes(ctx -> {
                            CityPortalManager.teleportToAlphaHills(ctx.getSource().getPlayerOrException());
                            return 1;
                        })
                        .then(Commands.literal("tp").executes(ctx -> {
                            CityPortalManager.teleportToAlphaHills(ctx.getSource().getPlayerOrException());
                            return 1;
                        }))
                        .then(Commands.literal("build").executes(ctx -> {
                            AlphaHillsBaseBuilder.buildNearPlayer(ctx.getSource().getPlayerOrException());
                            return 1;
                        }))
                        .then(Commands.literal("reset").executes(ctx -> {
                            CityPortalManager.resetAlphaHillsBase(ctx.getSource().getPlayerOrException());
                            return 1;
                        })))
                .then(Commands.literal("loc")
                        .then(Commands.argument("id", StringArgumentType.word())
                                .suggests((ctx, b) -> SharedSuggestionProvider.suggest(
                                        java.util.Arrays.stream(LandmarkKind.values()).map(k -> k.id).toList(), b))
                                .executes(ctx -> {
                                    LandmarkKind k = LandmarkKind.byId(StringArgumentType.getString(ctx, "id"));
                                    if (k == null) return 0;
                                    CityPortalManager.teleportToLandmark(ctx.getSource().getPlayerOrException(), k);
                                    return 1;
                                })
                                .then(Commands.literal("tp").executes(ctx -> {
                                    LandmarkKind k = LandmarkKind.byId(StringArgumentType.getString(ctx, "id"));
                                    if (k == null) return 0;
                                    CityPortalManager.teleportToLandmark(ctx.getSource().getPlayerOrException(), k);
                                    return 1;
                                }))
                                .then(Commands.literal("build").executes(ctx -> {
                                    LandmarkKind k = LandmarkKind.byId(StringArgumentType.getString(ctx, "id"));
                                    if (k == null) return 0;
                                    CityPortalManager.buildLandmarkNearPlayer(ctx.getSource().getPlayerOrException(), k);
                                    return 1;
                                }))
                                .then(Commands.literal("reset").executes(ctx -> {
                                    LandmarkKind k = LandmarkKind.byId(StringArgumentType.getString(ctx, "id"));
                                    if (k == null) return 0;
                                    CityPortalManager.resetLandmark(ctx.getSource().getPlayerOrException(), k);
                                    return 1;
                                }))))
                .then(Commands.literal("resetbase").executes(ctx -> {
                    ServerPlayer sp = ctx.getSource().getPlayerOrException();
                    var data = com.skibidicraft.gmanmorph.portal.CityPortalSavedData.get(sp.server.overworld());
                    boolean inCity = sp.level().dimension().equals(CityPortalManager.LOST_CITY_DIM);
                    double bestDistSq = 64.0 * 64.0;
                    String bestKind = null;
                    if (data.alphaBase != null && data.alphaInCity == inCity) {
                        double d = sp.blockPosition().distSqr(data.alphaBase);
                        if (d < bestDistSq) { bestDistSq = d; bestKind = "alpha"; }
                    }
                    net.minecraft.core.BlockPos hqPos = inCity ? data.cityHq : (data.overworldHq != null ? data.overworldHq : data.standaloneHqPos);
                    if (hqPos != null) {
                        double d = sp.blockPosition().distSqr(hqPos);
                        if (d < bestDistSq) { bestDistSq = d; bestKind = "hq"; }
                    }
                    for (var e : data.landmarks.entrySet()) {
                        if (e.getValue().inCity == inCity) {
                            double d = sp.blockPosition().distSqr(e.getValue().pos);
                            if (d < bestDistSq) { bestDistSq = d; bestKind = e.getKey(); }
                        }
                    }
                    if ("hq".equals(bestKind)) {
                        CityPortalManager.resetAllianceHQ(sp);
                    } else if (bestKind != null && !"alpha".equals(bestKind)) {
                        LandmarkKind lk = LandmarkKind.byId(bestKind);
                        if (lk != null) CityPortalManager.resetLandmark(sp, lk);
                    } else {
                        CityPortalManager.resetAlphaHillsBase(sp);
                    }
                    return 1;
                }))
                .then(Commands.literal("hq")
                        .executes(ctx -> {
                            ServerPlayer sp = ctx.getSource().getPlayerOrException();
                            CityHQBuilder.buildNearPlayer(sp);
                            return 1;
                        })
                        .then(Commands.literal("tp").executes(ctx -> {
                            CityPortalManager.teleportToAllianceHQ(ctx.getSource().getPlayerOrException());
                            return 1;
                        }))
                        .then(Commands.literal("build").executes(ctx -> {
                            CityHQBuilder.buildNearPlayer(ctx.getSource().getPlayerOrException());
                            return 1;
                        }))
                        .then(Commands.literal("reset").executes(ctx -> {
                            CityPortalManager.resetAllianceHQ(ctx.getSource().getPlayerOrException());
                            return 1;
                        })))
                .then(Commands.literal("invasion")
                        .then(Commands.literal("alliance").executes(ctx -> {
                            InvasionManager.startInvasion(ctx.getSource().getPlayerOrException(), InvasionManager.Side.DEFEND_ALLIANCE);
                            return 1;
                        }))
                        .then(Commands.literal("astro").executes(ctx -> {
                            InvasionManager.startInvasion(ctx.getSource().getPlayerOrException(), InvasionManager.Side.LEAD_ASTRO);
                            return 1;
                        }))
                        .then(Commands.literal("gman").executes(ctx -> {
                            InvasionManager.startInvasion(ctx.getSource().getPlayerOrException(), InvasionManager.Side.LEAD_GMAN);
                            return 1;
                        }))
                        .then(Commands.literal("stop").executes(ctx -> {
                            ServerPlayer sp = ctx.getSource().getPlayerOrException();
                            InvasionManager.stopInvasion(sp.serverLevel(), sp);
                            return 1;
                        })))
                .then(Commands.literal("evolution")
                        .then(Commands.literal("on").executes(ctx -> {
                            EvolutionManager.setEvolutionMode(ctx.getSource().getPlayerOrException(), true);
                            return 1;
                        }))
                        .then(Commands.literal("off").executes(ctx -> {
                            EvolutionManager.setEvolutionMode(ctx.getSource().getPlayerOrException(), false);
                            return 1;
                        }))
                        .then(Commands.literal("upgrade").executes(ctx -> {
                            EvolutionManager.forceUpgrade(ctx.getSource().getPlayerOrException());
                            return 1;
                        })))
                .then(Commands.literal("weapons").executes(ctx -> {
                    ServerPlayer sp = ctx.getSource().getPlayerOrException();
                    GManAbilities.giveWeaponKit(sp);
                    return 1;
                }))
                .then(Commands.literal("fun").executes(ctx -> {
                    ServerPlayer sp = ctx.getSource().getPlayerOrException();
                    GManAbilities.giveFunKit(sp);
                    return 1;
                }))
                .then(Commands.literal("soviet").executes(ctx -> {
                    CityPortalManager.teleportToLandmark(ctx.getSource().getPlayerOrException(), LandmarkKind.SOVIET_SILO);
                    return 1;
                }))
                .then(Commands.literal("nuke")
                        .executes(ctx -> {
                            ServerPlayer sp = ctx.getSource().getPlayerOrException();
                            com.skibidicraft.gmanmorph.nuke.NukeMissileManager.launchFromSilo(
                                    sp, sp.blockPosition(), com.skibidicraft.gmanmorph.nuke.NukeMissileManager.Warhead.TSAR_BOMBA,
                                    115, 0, true);
                            return 1;
                        })
                        .then(Commands.literal("tsar").executes(ctx -> {
                            ServerPlayer sp = ctx.getSource().getPlayerOrException();
                            com.skibidicraft.gmanmorph.nuke.NukeMissileManager.launchFromSilo(
                                    sp, sp.blockPosition(), com.skibidicraft.gmanmorph.nuke.NukeMissileManager.Warhead.TSAR_BOMBA,
                                    115, 3, true);
                            return 1;
                        }))
                        .then(Commands.literal("tactical").executes(ctx -> {
                            ServerPlayer sp = ctx.getSource().getPlayerOrException();
                            com.skibidicraft.gmanmorph.nuke.NukeMissileManager.launchFromSilo(
                                    sp, sp.blockPosition(), com.skibidicraft.gmanmorph.nuke.NukeMissileManager.Warhead.TACTICAL,
                                    95, 3, true);
                            return 1;
                        }))
                        .then(Commands.literal("plasma").executes(ctx -> {
                            ServerPlayer sp = ctx.getSource().getPlayerOrException();
                            com.skibidicraft.gmanmorph.nuke.NukeMissileManager.launchFromSilo(
                                    sp, sp.blockPosition(), com.skibidicraft.gmanmorph.nuke.NukeMissileManager.Warhead.PLASMA,
                                    115, 3, true);
                            return 1;
                        }))
                        .then(Commands.literal("salvo").executes(ctx -> {
                            ServerPlayer sp = ctx.getSource().getPlayerOrException();
                            com.skibidicraft.gmanmorph.nuke.NukeMissileManager.launchFromSilo(
                                    sp, sp.blockPosition(), com.skibidicraft.gmanmorph.nuke.NukeMissileManager.Warhead.SALVO_3,
                                    115, 3, true);
                            return 1;
                        }))
                        .then(Commands.literal("briefcase").executes(ctx -> {
                            com.skibidicraft.gmanmorph.nuke.NukeMissileManager.giveObserverKit(ctx.getSource().getPlayerOrException());
                            return 1;
                        }))
                        .then(Commands.literal("heal").executes(ctx -> {
                            ServerPlayer sp = ctx.getSource().getPlayerOrException();
                            com.skibidicraft.gmanmorph.nuke.NukeMissileManager.healCraters(sp, sp.blockPosition());
                            return 1;
                        })))
                .then(Commands.literal("siege")
                        .then(Commands.literal("astro").executes(ctx -> {
                            com.skibidicraft.gmanmorph.invasion.WorldSiegeManager.startFactionSiege(
                                    ctx.getSource().getPlayerOrException(), com.skibidicraft.gmanmorph.invasion.WorldSiegeManager.SiegeFaction.ASTRO);
                            return 1;
                        }))
                        .then(Commands.literal("alliance").executes(ctx -> {
                            com.skibidicraft.gmanmorph.invasion.WorldSiegeManager.startFactionSiege(
                                    ctx.getSource().getPlayerOrException(), com.skibidicraft.gmanmorph.invasion.WorldSiegeManager.SiegeFaction.ALLIANCE);
                            return 1;
                        }))
                        .then(Commands.literal("skibidi").executes(ctx -> {
                            com.skibidicraft.gmanmorph.invasion.WorldSiegeManager.startFactionSiege(
                                    ctx.getSource().getPlayerOrException(), com.skibidicraft.gmanmorph.invasion.WorldSiegeManager.SiegeFaction.SKIBIDI);
                            return 1;
                        }))
                        .then(Commands.literal("total").executes(ctx -> {
                            com.skibidicraft.gmanmorph.invasion.WorldSiegeManager.startTotalWar(ctx.getSource().getPlayerOrException());
                            return 1;
                        }))
                        .then(Commands.literal("clear").executes(ctx -> {
                            com.skibidicraft.gmanmorph.invasion.WorldSiegeManager.clearAllSieges(ctx.getSource().getPlayerOrException());
                            return 1;
                        }))
                        .then(Commands.literal("restore").executes(ctx -> {
                            com.skibidicraft.gmanmorph.invasion.WorldSiegeManager.restoreWorld(ctx.getSource().getPlayerOrException());
                            return 1;
                        }))
                        .then(Commands.literal("bombard").executes(ctx -> {
                            com.skibidicraft.gmanmorph.invasion.WorldSiegeManager.triggerBombardment(ctx.getSource().getPlayerOrException());
                            return 1;
                        }))
                        .then(Commands.literal("here").executes(ctx -> {
                            com.skibidicraft.gmanmorph.invasion.WorldSiegeManager.moveAnchorNearPlayer(ctx.getSource().getPlayerOrException());
                            return 1;
                        }))
                        .then(Commands.literal("player")
                                .then(Commands.literal("safe").executes(ctx -> {
                                    com.skibidicraft.gmanmorph.invasion.WorldSiegeManager.setIgnorePlayer(ctx.getSource().getPlayerOrException(), true);
                                    return 1;
                                }))
                                .then(Commands.literal("faction").executes(ctx -> {
                                    com.skibidicraft.gmanmorph.invasion.WorldSiegeManager.setIgnorePlayer(ctx.getSource().getPlayerOrException(), false);
                                    return 1;
                                })))
                        .then(Commands.literal("blocks")
                                .then(Commands.literal("on").executes(ctx -> {
                                    com.skibidicraft.gmanmorph.invasion.WorldSiegeManager.setBreakWorld(ctx.getSource().getPlayerOrException(), true);
                                    return 1;
                                }))
                                .then(Commands.literal("off").executes(ctx -> {
                                    com.skibidicraft.gmanmorph.invasion.WorldSiegeManager.setBreakWorld(ctx.getSource().getPlayerOrException(), false);
                                    return 1;
                                }))))
                .then(Commands.literal("mybase")
                        .then(Commands.literal("save")
                                .executes(ctx -> {
                                    com.skibidicraft.gmanmorph.portal.PlayerBaseManager.saveBase(ctx.getSource().getPlayerOrException(), 32);
                                    return 1;
                                })
                                .then(Commands.argument("radius", com.mojang.brigadier.arguments.IntegerArgumentType.integer(12, 48))
                                        .executes(ctx -> {
                                            int r = com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(ctx, "radius");
                                            com.skibidicraft.gmanmorph.portal.PlayerBaseManager.saveBase(ctx.getSource().getPlayerOrException(), r);
                                            return 1;
                                        })))
                        .then(Commands.literal("restore").executes(ctx -> {
                            com.skibidicraft.gmanmorph.portal.PlayerBaseManager.restoreBase(ctx.getSource().getPlayerOrException());
                            return 1;
                        }))
                        .then(Commands.literal("tp").executes(ctx -> {
                            com.skibidicraft.gmanmorph.portal.PlayerBaseManager.teleportToBase(ctx.getSource().getPlayerOrException());
                            return 1;
                        }))
                        .then(Commands.literal("autosave").executes(ctx -> {
                            com.skibidicraft.gmanmorph.portal.PlayerBaseManager.toggleAutoSave(ctx.getSource().getPlayerOrException());
                            return 1;
                        })))
                .then(Commands.literal("clearmobs").executes(ctx -> {
                    CityPortalManager.clearWildSkibidiMobs(ctx.getSource().getPlayerOrException());
                    return 1;
                }))
                .then(Commands.literal("killwild").executes(ctx -> {
                    CityPortalManager.clearWildSkibidiMobs(ctx.getSource().getPlayerOrException());
                    return 1;
                }))
                .then(Commands.literal("spawns")
                        .executes(ctx -> {
                            CityPortalManager.toggleWildSpawns(ctx.getSource().getPlayerOrException());
                            return 1;
                        })
                        .then(Commands.literal("toggle").executes(ctx -> {
                            CityPortalManager.toggleWildSpawns(ctx.getSource().getPlayerOrException());
                            return 1;
                        }))
                        .then(Commands.literal("on").executes(ctx -> {
                            CityPortalManager.setWildSpawnsDisabled(ctx.getSource().getPlayerOrException(), false);
                            return 1;
                        }))
                        .then(Commands.literal("off").executes(ctx -> {
                            CityPortalManager.setWildSpawnsDisabled(ctx.getSource().getPlayerOrException(), true);
                            return 1;
                        })))
                .then(Commands.literal("random").executes(ctx -> {
                    ServerPlayer sp = ctx.getSource().getPlayerOrException();
                    MorphManager.setForm(sp, CharacterRegistry.randomAvailable(RND), true);
                    return 1;
                }))
                .then(Commands.literal("breakblocks")
                        .then(Commands.argument("enabled", BoolArgumentType.bool()).executes(ctx -> {
                            ServerPlayer sp = ctx.getSource().getPlayerOrException();
                            MorphManager.setBreakBlocks(sp, BoolArgumentType.getBool(ctx, "enabled"));
                            return 1;
                        })))
                .then(Commands.literal("size")
                        .then(Commands.argument("tier", StringArgumentType.word())
                                .suggests((ctx, b) -> SharedSuggestionProvider.suggest(List.of("auto", "normal", "large", "titan"), b))
                                .executes(ctx -> {
                                    ServerPlayer sp = ctx.getSource().getPlayerOrException();
                                    MorphManager.setSize(sp, SizeTier.byId(StringArgumentType.getString(ctx, "tier")));
                                    return 1;
                                })))
                .then(Commands.literal("morph")
                        .then(Commands.argument("form", StringArgumentType.word())
                                .suggests((ctx, b) -> {
                                    List<String> ids = new ArrayList<>();
                                    for (CharacterDef d : CharacterRegistry.available(true)) ids.add(d.id);
                                    ids.add("random");
                                    ids.add("next");
                                    ids.add("prev");
                                    return SharedSuggestionProvider.suggest(ids, b);
                                })
                                .executes(ctx -> {
                                    ServerPlayer sp = ctx.getSource().getPlayerOrException();
                                    String arg = StringArgumentType.getString(ctx, "form");
                                    if ("random".equalsIgnoreCase(arg)) {
                                        MorphManager.setForm(sp, CharacterRegistry.randomAvailable(RND), true);
                                        return 1;
                                    }
                                    if ("next".equalsIgnoreCase(arg)) {
                                        MorphManager.setForm(sp, CharacterRegistry.nextAvailable(MorphManager.get(sp).def()), true);
                                        return 1;
                                    }
                                    if ("prev".equalsIgnoreCase(arg)) {
                                        MorphManager.setForm(sp, CharacterRegistry.prevAvailable(MorphManager.get(sp).def()), true);
                                        return 1;
                                    }
                                    CharacterDef d = CharacterRegistry.byIdOrNull(arg);
                                    if (d == null) {
                                        sp.displayClientMessage(Component.translatable("msg.gman_morph.unknown_form", arg), false);
                                        return 0;
                                    }
                                    MorphManager.setForm(sp, d, true);
                                    return 1;
                                })));
    }
}
