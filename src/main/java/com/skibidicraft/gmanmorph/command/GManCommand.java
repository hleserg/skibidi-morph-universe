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
                .then(Commands.literal("resetbase").executes(ctx -> {
                    ServerPlayer sp = ctx.getSource().getPlayerOrException();
                    var data = com.skibidicraft.gmanmorph.portal.CityPortalSavedData.get(sp.server.overworld());
                    if (sp.level().dimension().equals(CityPortalManager.LOST_CITY_DIM) && data.cityHq != null) {
                        boolean closerToHq = data.alphaBase == null || !data.alphaInCity
                                || sp.blockPosition().distSqr(data.cityHq) <= sp.blockPosition().distSqr(data.alphaBase);
                        if (closerToHq) {
                            CityPortalManager.resetAllianceHQ(sp);
                            return 1;
                        }
                    }
                    CityPortalManager.resetAlphaHillsBase(sp);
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
