package com.golemmancy;

import org.slf4j.Logger;

import com.golemmancy.entity.BaseGolem;
import com.golemmancy.entity.ClayGolem;
import com.golemmancy.entity.CopperGolem;
import com.golemmancy.entity.FleshBlob;
import com.golemmancy.entity.IronGolem;
import com.golemmancy.entity.MotherGolem;
import com.golemmancy.entity.StoneGolem;
import com.golemmancy.entity.StrawGolem;
import com.golemmancy.entity.WoodGolem;
import com.golemmancy.entity.WoolGolem;
import com.golemmancy.entity.ai.AnimalHusbandryGoal;
import com.golemmancy.entity.ai.CollectGroundItemsGoal;
import com.golemmancy.entity.ai.WorldBlockWorkGoal;
import com.golemmancy.network.ModNetwork;
import com.golemmancy.registry.ModBlockEntities;
import com.golemmancy.registry.ModBlocks;
import com.golemmancy.registry.ModCreativeTabs;
import com.golemmancy.registry.ModDataComponents;
import com.golemmancy.registry.ModEntities;
import com.golemmancy.registry.ModFluids;
import com.golemmancy.registry.ModItems;
import com.golemmancy.registry.ModMenus;
import com.golemmancy.registry.ModRecipes;
import com.golemmancy.research.ResearchSavedData;
import com.golemmancy.structure.MultiblockDefinitions;
import com.mojang.logging.LogUtils;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

/**
 * Ponto de entrada do mod. O NeoForge cria esta classe quando o jogo carrega o Golemmancy.
 * Aqui registramos tudo o que o mod adiciona: golems, itens, abas do modo criativo...
 */
@Mod(Golemmancy.MODID)
public class Golemmancy {
    /** Identificador do mod: aparece em tudo que ele registra, ex.: "golemmancy:straw_hat". */
    public static final String MODID = "golemmancy";
    public static final Logger LOGGER = LogUtils.getLogger();

    public Golemmancy(IEventBus modEventBus, ModContainer modContainer) {
        ModDataComponents.DATA_COMPONENTS.register(modEventBus);
        ModFluids.FLUID_TYPES.register(modEventBus);
        ModFluids.FLUIDS.register(modEventBus);
        ModBlocks.BLOCKS.register(modEventBus);
        ModBlockEntities.BLOCK_ENTITIES.register(modEventBus);
        ModEntities.ENTITY_TYPES.register(modEventBus);
        ModItems.ITEMS.register(modEventBus);
        ModMenus.MENUS.register(modEventBus);
        ModRecipes.RECIPE_TYPES.register(modEventBus);
        ModRecipes.RECIPE_SERIALIZERS.register(modEventBus);
        ModCreativeTabs.CREATIVE_TABS.register(modEventBus);

        modEventBus.addListener(this::commonSetup);
        modEventBus.addListener(this::registerAttributes);
        modEventBus.addListener(ModBlockEntities::registerCapabilities);
        NeoForge.EVENT_BUS.addListener(MultiblockDefinitions::onAddReloadListeners);
        com.golemmancy.research.ResearchNodes.registerData();
        com.golemmancy.progress.ProgressMilestones.registerData();
        NeoForge.EVENT_BUS.addListener(com.golemmancy.data.SyncedJsonData::onAddReloadListeners);
        modEventBus.addListener(ModNetwork::register);
        modEventBus.addListener(com.golemmancy.registry.ModDataMaps::register);
        modEventBus.addListener(com.golemmancy.compat.CreateCompat::registerGameTests);
        NeoForge.EVENT_BUS.addListener(ModNetwork::onDatapackSync);
        // Golems andam pela plantação sem pisotear a terra arada.
        NeoForge.EVENT_BUS.addListener((BlockEvent.FarmlandTrampleEvent event) -> {
            if (event.getEntity() instanceof BaseGolem) event.setCanceled(true);
        });
        // Entrega grátis o Livro Guia e de Pesquisa na primeira vez que o jogador entra no mundo.
        NeoForge.EVENT_BUS.addListener(Golemmancy::giveStarterGuideBook);
        // Progresso do Livro: um golem que entra no mundo marca o ponto "despertar este golem".
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.entity.EntityJoinLevelEvent event) -> {
            if (event.getEntity() instanceof com.golemmancy.entity.BaseGolem golem
                    && event.getLevel() instanceof net.minecraft.server.level.ServerLevel serverLevel) {
                com.golemmancy.progress.ProgressSavedData.trigger(serverLevel, "golem:"
                        + net.minecraft.world.entity.EntityType.getKey(golem.getType()).getPath());
            }
        });
        // Caches estáticos do servidor: carregados ao abrir o mundo e zerados ao fechar. No jogo de um
        // jogador só, o mesmo programa abre vários mundos; nada de um mundo pode vazar para o outro.
        NeoForge.EVENT_BUS.addListener((ServerStartedEvent event) -> ResearchSavedData.onServerStarted(event.getServer()));
        com.golemmancy.research.ResearchLocks.init();
        // Interface de desenvolvedor: valores em config/golemmancy/values.json, receitas num pacote sempre ligado.
        NeoForge.EVENT_BUS.addListener(com.golemmancy.dev.DevAccess::onRegisterCommands);
        modEventBus.addListener(com.golemmancy.dev.DevRecipes::onAddPackFinders);
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.server.ServerAboutToStartEvent event) ->
                com.golemmancy.dev.DevValues.load());
        NeoForge.EVENT_BUS.addListener((ServerStartedEvent event) ->
                com.golemmancy.dev.DevValues.registerDefaults(event.getServer().overworld()));
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedInEvent event) -> {
            if (event.getEntity() instanceof net.minecraft.server.level.ServerPlayer p) {
                net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(p, com.golemmancy.dev.DevValues.syncPayload());
            }
        });
        // Os testes automáticos rodam sem travas de pesquisa (os testes das travas ligam a regra só para eles).
        NeoForge.EVENT_BUS.addListener((ServerStartedEvent event) -> {
            if (event.getServer() instanceof net.minecraft.gametest.framework.GameTestServer) {
                event.getServer().overworld().getGameRules().getRule(com.golemmancy.research.ResearchLocks.RULE)
                        .set(false, event.getServer());
            }
        });
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent event) -> {
            ResearchSavedData.onServerStopped();
            WorldBlockWorkGoal.clearReservations();
            CollectGroundItemsGoal.clearReservations();
            AnimalHusbandryGoal.clearReservations();
        });
    }

    private static final String STARTER_BOOK_TAG = "golemmancy_received_guide";

    public static void giveStarterGuideBook(PlayerEvent.PlayerLoggedInEvent event) {
        Player player = event.getEntity();
        if (player.level().isClientSide) return;
        if (player.getPersistentData().getBoolean(STARTER_BOOK_TAG)) return;
        player.getPersistentData().putBoolean(STARTER_BOOK_TAG, true);

        ItemStack book = new ItemStack(ModItems.RESEARCH_BOOK.get());
        if (!player.getInventory().add(book)) {
            player.drop(book, false);
        }
        player.sendSystemMessage(Component.translatable("golemmancy.message.welcome_guide")
                .withStyle(ChatFormatting.GOLD));
    }

    /** Cria um identificador dentro do mod, ex.: id("straw_hat") = "golemmancy:straw_hat". */
    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MODID, path);
    }

    private void commonSetup(FMLCommonSetupEvent event) {
        LOGGER.info("Golemmancy carregado: os golems estão acordando.");
    }

    /** Vida, velocidade etc. de cada golem. */
    private void registerAttributes(EntityAttributeCreationEvent event) {
        event.put(ModEntities.STRAW_GOLEM.get(), StrawGolem.createAttributes().build());
        event.put(ModEntities.WOOL_GOLEM.get(), WoolGolem.createAttributes().build());
        event.put(ModEntities.WOOD_GOLEM.get(), WoodGolem.createAttributes().build());
        event.put(ModEntities.CLAY_GOLEM.get(), ClayGolem.createAttributes().build());
        event.put(ModEntities.COPPER_GOLEM.get(), CopperGolem.createAttributes().build());
        event.put(ModEntities.STONE_GOLEM.get(), StoneGolem.createAttributes().build());
        event.put(ModEntities.IRON_GOLEM.get(), IronGolem.createAttributes().build());
        event.put(ModEntities.FLESH_BLOB.get(), FleshBlob.createAttributes().build());
        event.put(ModEntities.MOTHER_GOLEM.get(), MotherGolem.createAttributes().build());
    }
}
