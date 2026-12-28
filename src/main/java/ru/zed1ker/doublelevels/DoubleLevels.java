package ru.zed1ker.doublelevels;

import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.particle.v1.FabricParticleTypes;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ItemStack;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.Registry;
import net.minecraft.server.MinecraftServer;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.stats.Stats;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.ChatFormatting;
import net.minecraft.resources.Identifier;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.world.level.Level;

import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import static net.minecraft.commands.Commands.argument;
import static net.minecraft.commands.Commands.literal;

/**
 * Double Levels 2.0. All progression is stored on the logical server, so the
 * same rules work in singleplayer and on a dedicated multiplayer server.
 */
public final class DoubleLevels implements ModInitializer {
    public static final String MOD_ID = "doublelevels";
    public static final SimpleParticleType LEVEL_SPARK = FabricParticleTypes.simple(true);
    public static final Identifier UI_HOVER_ID = Identifier.fromNamespaceAndPath(MOD_ID, "ui.hover");
    public static final Identifier UI_CLICK_ID = Identifier.fromNamespaceAndPath(MOD_ID, "ui.click");
    public static final Identifier UI_PURCHASE_ID = Identifier.fromNamespaceAndPath(MOD_ID, "ui.purchase");
    public static final Identifier UI_SUCCESS_ID = Identifier.fromNamespaceAndPath(MOD_ID, "ui.success");
    public static final Identifier UI_ERROR_ID = Identifier.fromNamespaceAndPath(MOD_ID, "ui.error");
    public static final SoundEvent UI_HOVER = SoundEvent.createVariableRangeEvent(UI_HOVER_ID);
    public static final SoundEvent UI_CLICK = SoundEvent.createVariableRangeEvent(UI_CLICK_ID);
    public static final SoundEvent UI_PURCHASE = SoundEvent.createVariableRangeEvent(UI_PURCHASE_ID);
    public static final SoundEvent UI_SUCCESS = SoundEvent.createVariableRangeEvent(UI_SUCCESS_ID);
    public static final SoundEvent UI_ERROR = SoundEvent.createVariableRangeEvent(UI_ERROR_ID);
    private static final String POINTS = "dl_points";
    private static final String LIFETIME_POINTS = "dl_lifetime";
    private static final String ACHIEVEMENT_PREFIX = "dl_ach_";
    private static final Map<UUID, Long> LAST_MENU_TICK = new ConcurrentHashMap<>();
    private static final Map<UUID, Boolean> LAST_SPRINTING = new ConcurrentHashMap<>();
    private static final ThreadLocal<Boolean> VEIN_GUARD = ThreadLocal.withInitial(() -> false);
    private static final ProgressStore STORE = new ProgressStore();

    private static final Identifier[] MODIFIER_IDS = {
            Identifier.fromNamespaceAndPath(MOD_ID, "titan_health"), Identifier.fromNamespaceAndPath(MOD_ID, "titan_armor"), Identifier.fromNamespaceAndPath(MOD_ID, "titan_knockback"),
            Identifier.fromNamespaceAndPath(MOD_ID, "ether_speed"), Identifier.fromNamespaceAndPath(MOD_ID, "berserk_attack_speed"),
            Identifier.fromNamespaceAndPath(MOD_ID, "berserk_damage"), Identifier.fromNamespaceAndPath(MOD_ID, "fortune_luck")
    };

    private static final Map<String, String> ACHIEVEMENTS = Map.of(
            "diamond", "story/mine_diamond",
            "nether", "story/enter_the_nether",
            "debris", "nether/obtain_ancient_debris",
            "elytra", "end/elytra",
            "boss", "nether/summon_wither",
            "adventurer", "adventure/adventuring_time"
    );

    @Override
    public void onInitialize() {
        Registry.register(BuiltInRegistries.PARTICLE_TYPE, Identifier.fromNamespaceAndPath(MOD_ID, "level_spark"), LEVEL_SPARK);
        registerSoundEvents();
        PayloadTypeRegistry.serverboundPlay().register(DoubleLevelsPayloads.Action.TYPE, DoubleLevelsPayloads.Action.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(DoubleLevelsPayloads.Progress.TYPE, DoubleLevelsPayloads.Progress.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(DoubleLevelsPayloads.Action.TYPE, (payload, context) ->
                context.server().execute(() -> handleMenuAction(context.player(), payload.value())));
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> registerCommands(dispatcher));
        ServerLifecycleEvents.SERVER_STARTING.register(server -> STORE.load());
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> STORE.save());
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            ServerPlayer player = handler.getPlayer();
            initializePlayer(player);
            applyUpgrades(player);
            sendProgress(player, "");
        });
        PlayerBlockBreakEvents.AFTER.register((world, player, pos, state, blockEntity) -> {
            if (world instanceof ServerLevel serverWorld && player instanceof ServerPlayer serverPlayer) {
                int reward = blockReward(state);
                if (reward > 0) award(serverPlayer, reward, "блок");
                applyMiningBonuses(serverWorld, serverPlayer, pos, state);
                tryReplant(serverWorld, serverPlayer, pos, state);
            }
        });
        ServerLivingEntityEvents.AFTER_DEATH.register((entity, damageSource) -> {
            if (!(damageSource.getEntity() instanceof ServerPlayer player)) return;
            if (entity instanceof Player) {
                award(player, 8, "победа над игроком");
            } else if (entity instanceof Monster hostile) {
                award(player, hostileReward(hostile), "победа над мобом");
            }
        });
        ServerTickEvents.END_SERVER_TICK.register(DoubleLevels::serverTick);
    }

    private static void registerSoundEvents() {
        Registry.register(BuiltInRegistries.SOUND_EVENT, UI_HOVER_ID, UI_HOVER);
        Registry.register(BuiltInRegistries.SOUND_EVENT, UI_CLICK_ID, UI_CLICK);
        Registry.register(BuiltInRegistries.SOUND_EVENT, UI_PURCHASE_ID, UI_PURCHASE);
        Registry.register(BuiltInRegistries.SOUND_EVENT, UI_SUCCESS_ID, UI_SUCCESS);
        Registry.register(BuiltInRegistries.SOUND_EVENT, UI_ERROR_ID, UI_ERROR);
    }

    private static void initializePlayer(ServerPlayer player) {
        // Missing values are created lazily by ProgressStore. This method exists
        // as a lifecycle hook so reconnects can re-apply all attribute modifiers.
    }

    private static void serverTick(MinecraftServer server) {
        long tick = server.getTickCount();
        if (tick % 20 != 0) return;
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            initializePlayer(player);
            applyPassiveEffects(player);
            runBranchMaintenance(player, tick);
            checkAchievements(player);
        }
        if (tick % 100 == 0) STORE.saveIfDirty();
    }

    private static int get(ServerPlayer player, String objective) {
        return STORE.get(player, objective);
    }

    private static void set(ServerPlayer player, String objective, int value) {
        STORE.set(player, objective, value);
    }

    private static void add(ServerPlayer player, String objective, int amount) {
        STORE.add(player, objective, amount);
    }
    private static void registerCommands(com.mojang.brigadier.CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(literal("dl")
                .executes(context -> openMenu(context.getSource()))
                .then(literal("menu").executes(context -> openMenu(context.getSource())))
                .then(literal("stats").executes(context -> showStats(context.getSource())))
                .then(literal("buy")
                        .then(argument("upgrade", StringArgumentType.word())
                                .suggests((context, builder) -> {
                                    for (UpgradeType type : UpgradeType.values()) builder.suggest(type.id());
                                    return builder.buildFuture();
                                })
                                .executes(context -> buy(context.getSource(), StringArgumentType.getString(context, "upgrade")))))
                .then(literal("help").executes(context -> showHelp(context.getSource()))));
    }

    private static ServerPlayer player(CommandSourceStack source) {
        return source.getEntity() instanceof ServerPlayer p ? p : null;
    }

    private static int openMenu(CommandSourceStack source) {
        ServerPlayer player = player(source);
        if (player == null) {
            source.sendFailure(Component.literal("Команда доступна только игроку."));
            return 0;
        }
        sendProgress(player, "");
        return 1;
    }

    private static void sendProgress(ServerPlayer player, String notice) {
        int[] levels = new int[UpgradeType.values().length];
        for (int i = 0; i < levels.length; i++) levels[i] = get(player, UpgradeType.values()[i].id());
        if (ServerPlayNetworking.canSend(player, DoubleLevelsPayloads.Progress.TYPE)) {
            ServerPlayNetworking.send(player, new DoubleLevelsPayloads.Progress(get(player, POINTS), get(player, LIFETIME_POINTS), levels, notice == null ? "" : notice));
        }
    }

    private static void handleMenuAction(ServerPlayer player, String action) {
        if (action.equals("sync") || action.equals("open")) {
            sendProgress(player, "");
            return;
        }
        if (action.startsWith("buy:")) {
            String notice = purchase(player, action.substring(4), false);
            sendProgress(player, notice);
        }
    }

    private static void sendUpgradeRow(ServerPlayer player, UpgradeType type) {
        int level = get(player, type.id());
        int cost = type.costForNextLevel(level);
        String bar = progressBar(level, type.maxLevel());
        MutableComponent line = Component.literal("  " + type.icon() + " ").withStyle(ChatFormatting.GOLD)
                .append(Component.literal(type.displayName()).withStyle(ChatFormatting.WHITE, ChatFormatting.BOLD))
                .append(Component.literal("  " + bar + "  ").withStyle(level == type.maxLevel() ? ChatFormatting.GOLD : ChatFormatting.GREEN));
        if (cost < 0) {
            line.append(Component.literal("[ МАКС ]").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        } else {
            line.append(clickable("[ + " + cost + " очк. ]", "/dl buy " + type.id(), get(player, POINTS) >= cost ? ChatFormatting.GREEN : ChatFormatting.DARK_GRAY));
        }
        player.sendSystemMessage(line, false);
        player.sendSystemMessage(Component.literal("      " + type.description()).withStyle(ChatFormatting.DARK_GRAY), false);
    }

    private static int showStats(CommandSourceStack source) {
        ServerPlayer player = player(source);
        if (player == null) return 0;
        player.sendSystemMessage(Component.literal("✦ Double Levels — статистика").withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD), false);
        player.sendSystemMessage(Component.literal("Очки: ").withStyle(ChatFormatting.GRAY)
                .append(Component.literal(String.valueOf(get(player, POINTS))).withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD))
                .append(Component.literal("  |  Всего: ").withStyle(ChatFormatting.GRAY))
                .append(Component.literal(String.valueOf(get(player, LIFETIME_POINTS))).withStyle(ChatFormatting.YELLOW)), false);
        for (UpgradeType type : UpgradeType.values()) {
            player.sendSystemMessage(Component.literal(type.icon() + " " + type.displayName() + ": ")
                    .withStyle(ChatFormatting.GRAY).append(Component.literal(get(player, type.id()) + "/" + type.maxLevel()).withStyle(ChatFormatting.WHITE)), false);
        }
        return 1;
    }

    private static int showHelp(CommandSourceStack source) {
        ServerPlayer player = player(source);
        if (player == null) return 0;
        player.sendSystemMessage(Component.literal("Double Levels получает очки автоматически:").withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD), false);
        player.sendSystemMessage(Component.literal("• добыча обычных блоков и руд").withStyle(ChatFormatting.GRAY), false);
        player.sendSystemMessage(Component.literal("• победа над враждебными мобами").withStyle(ChatFormatting.GRAY), false);
        player.sendSystemMessage(Component.literal("• важные достижения Minecraft").withStyle(ChatFormatting.GRAY), false);
        player.sendSystemMessage(Component.literal("Команды: ").withStyle(ChatFormatting.GRAY)
                .append(clickable("/dl menu", "/dl menu", ChatFormatting.AQUA)).append(Component.literal("  "))
                .append(clickable("/dl stats", "/dl stats", ChatFormatting.AQUA)), false);
        return 1;
    }

    private static int buy(CommandSourceStack source, String rawType) {
        ServerPlayer player = player(source);
        if (player == null) return 0;
        return buy(player, rawType);
    }

    private static int buy(ServerPlayer player, String rawType) {
        String message = purchase(player, rawType, true);
        return message.startsWith("Улучшение") || message.contains("максимума") ? 1 : 0;
    }

    private static String purchase(ServerPlayer player, String rawType, boolean sendChat) {
        UpgradeType type = UpgradeType.byId(rawType);
        if (type == null) {
            String message = "Неизвестное улучшение";
            if (sendChat) player.sendSystemMessage(Component.literal(message + ". Открой меню паузы.").withStyle(ChatFormatting.RED), false);
            return message;
        }
        int level = get(player, type.id());
        int cost = type.costForNextLevel(level);
        if (cost < 0) {
            String message = type.displayName() + " уже достиг максимума";
            if (sendChat) player.sendSystemMessage(Component.literal(message + ".").withStyle(ChatFormatting.GOLD), false);
            maxEffect(player);
            return message;
        }
        int points = get(player, POINTS);
        if (points < cost) {
            String message = "Нужно ещё " + (cost - points) + " очков развития";
            if (sendChat) player.sendSystemMessage(Component.literal(message + ".").withStyle(ChatFormatting.RED), false);
            return message;
        }
        set(player, POINTS, points - cost);
        set(player, type.id(), level + 1);
        applyUpgrades(player);
        upgradeEffect(player, type, level + 1);
        String message = "Улучшение «" + type.displayName() + "» повышено до " + (level + 1) + "/" + type.maxLevel() + "!";
        if (sendChat) player.sendSystemMessage(Component.literal(message).withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD), false);
        return message;
    }

    private static Component clickable(String label, String command, ChatFormatting color) {
        return Component.literal(label).withStyle(style -> style.withColor(color)
                .withBold(true)
                .withClickEvent(new ClickEvent.RunCommand(command))
                .withHoverEvent(new HoverEvent.ShowText(Component.literal("Нажми, чтобы выполнить " + command))));
    }

    private static String progressBar(int level, int max) {
        StringBuilder builder = new StringBuilder("[");
        for (int i = 0; i < max; i++) builder.append(i < level ? "■" : "□");
        return builder.append("]").toString();
    }

    private static void applyMiningBonuses(ServerLevel world, ServerPlayer player, BlockPos origin, BlockState state) {
        int miner = get(player, UpgradeType.DEEP_MINER.id());
        if (miner >= 4 && isOre(state) && !VEIN_GUARD.get()) {
            VEIN_GUARD.set(true);
            try {
                int broken = 0;
                for (BlockPos pos : BlockPos.betweenClosed(origin.offset(-1, -1, -1), origin.offset(1, 1, 1))) {
                    if (broken >= Math.min(8, miner - 1) || pos.equals(origin)) continue;
                    BlockState neighbor = world.getBlockState(pos);
                    if (neighbor.is(state.getBlock())) {
                        world.destroyBlock(pos, true, player, 512);
                        broken++;
                    }
                }
            } finally {
                VEIN_GUARD.set(false);
            }
        }
        int fortune = get(player, UpgradeType.FORTUNE.id());
        if (fortune > 0 && isOre(state) && world.getRandom().nextFloat() < 0.08f * fortune) {
            award(player, Math.max(1, fortune / 2), "бонус Фортуны");
        }
    }

    private static void tryReplant(ServerLevel world, ServerPlayer player, BlockPos pos, BlockState harvested) {
        if (get(player, UpgradeType.AGRONOMIST.id()) < 3 || !(harvested.getBlock() instanceof CropBlock crop)
                || !crop.isMaxAge(harvested)) return;
        net.minecraft.world.item.Item seed = null;
        if (harvested.is(Blocks.WHEAT)) seed = Items.WHEAT_SEEDS;
        else if (harvested.is(Blocks.CARROTS)) seed = Items.CARROT;
        else if (harvested.is(Blocks.POTATOES)) seed = Items.POTATO;
        else if (harvested.is(Blocks.BEETROOTS)) seed = Items.BEETROOT_SEEDS;
        if (seed == null) return;
        int slot = player.getInventory().findSlotMatchingItem(new ItemStack(seed));
        if (slot < 0) return;
        ItemStack stack = player.getInventory().getItem(slot);
        stack.shrink(1);
        world.setBlockAndUpdate(pos, crop.getStateForAge(0));
    }

    private static boolean isOre(BlockState state) {
        return state.is(Blocks.COAL_ORE) || state.is(Blocks.DEEPSLATE_COAL_ORE)
                || state.is(Blocks.IRON_ORE) || state.is(Blocks.DEEPSLATE_IRON_ORE)
                || state.is(Blocks.COPPER_ORE) || state.is(Blocks.DEEPSLATE_COPPER_ORE)
                || state.is(Blocks.GOLD_ORE) || state.is(Blocks.DEEPSLATE_GOLD_ORE)
                || state.is(Blocks.REDSTONE_ORE) || state.is(Blocks.DEEPSLATE_REDSTONE_ORE)
                || state.is(Blocks.LAPIS_ORE) || state.is(Blocks.DEEPSLATE_LAPIS_ORE)
                || state.is(Blocks.DIAMOND_ORE) || state.is(Blocks.DEEPSLATE_DIAMOND_ORE)
                || state.is(Blocks.EMERALD_ORE) || state.is(Blocks.DEEPSLATE_EMERALD_ORE)
                || state.is(Blocks.NETHER_QUARTZ_ORE) || state.is(Blocks.NETHER_GOLD_ORE)
                || state.is(Blocks.ANCIENT_DEBRIS);
    }

    private static int blockReward(BlockState state) {
        if (state.is(Blocks.DIAMOND_ORE) || state.is(Blocks.DEEPSLATE_DIAMOND_ORE)) return 8;
        if (state.is(Blocks.EMERALD_ORE) || state.is(Blocks.DEEPSLATE_EMERALD_ORE)) return 7;
        if (state.is(Blocks.GOLD_ORE) || state.is(Blocks.DEEPSLATE_GOLD_ORE)) return 4;
        if (state.is(Blocks.IRON_ORE) || state.is(Blocks.DEEPSLATE_IRON_ORE)) return 3;
        if (state.is(Blocks.COPPER_ORE) || state.is(Blocks.DEEPSLATE_COPPER_ORE)) return 2;
        if (state.is(Blocks.REDSTONE_ORE) || state.is(Blocks.DEEPSLATE_REDSTONE_ORE)
                || state.is(Blocks.LAPIS_ORE) || state.is(Blocks.DEEPSLATE_LAPIS_ORE)) return 3;
        if (state.is(Blocks.COAL_ORE) || state.is(Blocks.DEEPSLATE_COAL_ORE)) return 2;
        if (state.is(Blocks.ANCIENT_DEBRIS)) return 12;
        if (state.is(Blocks.NETHER_QUARTZ_ORE) || state.is(Blocks.NETHER_GOLD_ORE)) return 2;
        if (state.is(Blocks.STONE) || state.is(Blocks.DEEPSLATE) || state.is(Blocks.NETHERRACK)
                || state.is(Blocks.END_STONE)) return 1;
        return 0;
    }

    private static int hostileReward(Monster hostile) {
        String type = EntityType.getKey(hostile.getType()).getPath();
        if (type.equals("ender_dragon")) return 100;
        if (type.equals("wither")) return 60;
        if (type.equals("warden")) return 40;
        if (type.equals("elder_guardian")) return 30;
        if (type.equals("ravager") || type.equals("piglin_brute")) return 15;
        if (type.equals("enderman") || type.equals("blaze") || type.equals("ghast")) return 8;
        return 2;
    }

    private static void award(ServerPlayer player, int amount, String source) {
        if (amount <= 0) return;
        add(player, POINTS, amount);
        add(player, LIFETIME_POINTS, amount);
        ServerLevel world = player.level();
        
        world.sendParticles(LEVEL_SPARK, player.getX(), player.getY() + 1.0, player.getZ(), Math.min(12, amount + 2), 0.35, 0.55, 0.35, 0.02);
        sendProgress(player, "✦ +" + amount + " очков · " + source);
    }

    private static void upgradeEffect(ServerPlayer player, UpgradeType type, int level) {
        ServerLevel world = player.level();
        world.sendParticles(LEVEL_SPARK, player.getX(), player.getY() + 1.0, player.getZ(), 28, 0.55, 0.9, 0.55, 0.025);
        world.sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 1.0, player.getZ(), 12, 0.55, 1.0, 0.55, 0.04);
        
    }

    private static void maxEffect(ServerPlayer player) {
        player.level().sendParticles(ParticleTypes.WAX_ON, player.getX(), player.getY() + 1.0, player.getZ(), 18, 0.4, 0.8, 0.4, 0.03);
    }

    private static void applyUpgrades(ServerPlayer player) {
        int tank = get(player, UpgradeType.TITAN.id());
        int agility = get(player, UpgradeType.ETHER_STEP.id());
        int strength = get(player, UpgradeType.BERSERK.id());
        int fortune = get(player, UpgradeType.FORTUNE.id());

        applyModifier(player, Attributes.MAX_HEALTH, MODIFIER_IDS[0], tank * 0.10, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        applyModifier(player, Attributes.ARMOR, MODIFIER_IDS[1], tank * 1.0, AttributeModifier.Operation.ADD_VALUE);
        applyModifier(player, Attributes.KNOCKBACK_RESISTANCE, MODIFIER_IDS[2], tank * 0.04, AttributeModifier.Operation.ADD_VALUE);
        applyModifier(player, Attributes.MOVEMENT_SPEED, MODIFIER_IDS[3], agility * 0.035, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        applyModifier(player, Attributes.ATTACK_SPEED, MODIFIER_IDS[4], agility * 0.045, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        applyModifier(player, Attributes.ATTACK_DAMAGE, MODIFIER_IDS[5], strength * 0.06, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        applyModifier(player, Attributes.LUCK, MODIFIER_IDS[6], fortune * 1.0, AttributeModifier.Operation.ADD_VALUE);
        player.setHealth(Math.min(player.getMaxHealth(), player.getHealth()));
    }

    private static void applyModifier(ServerPlayer player, net.minecraft.core.Holder<Attribute> attribute,
                                      Identifier id, double value, AttributeModifier.Operation operation) {
        AttributeInstance instance = player.getAttribute(attribute);
        if (instance == null) return;
        instance.removeModifier(id);
        if (value > 0) instance.addOrReplacePermanentModifier(new AttributeModifier(id, value, operation));
    }

    private static void applyPassiveEffects(ServerPlayer player) {
        int miner = get(player, UpgradeType.DEEP_MINER.id());
        if (miner > 0) {
            player.addEffect(new MobEffectInstance(MobEffects.HASTE, 45, Math.min(3, (miner - 1) / 2), true, false, true));
            if (miner >= 2) player.addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING, 45, 0, true, false, true));
            if (miner >= 4) player.addEffect(new MobEffectInstance(MobEffects.DOLPHINS_GRACE, 45, 0, true, false, true));
        }
        int berserk = get(player, UpgradeType.BERSERK.id());
        if (berserk >= 3 && player.getHealth() <= player.getMaxHealth() * 0.30f) {
            player.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 45, Math.min(2, berserk / 3), true, false, true));
            player.addEffect(new MobEffectInstance(MobEffects.SPEED, 45, 0, true, false, true));
        }
        int ether = get(player, UpgradeType.ETHER_STEP.id());
        boolean sprinting = player.isSprinting();
        boolean wasSprinting = LAST_SPRINTING.getOrDefault(player.getUUID(), false);
        if (ether >= 4 && sprinting && !wasSprinting) {
            player.setDeltaMovement(player.getDeltaMovement().multiply(1.35, 1.0, 1.35));
            player.level().sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 0.2, player.getZ(), 12, 0.25, 0.1, 0.25, 0.03);
        }
        LAST_SPRINTING.put(player.getUUID(), sprinting);
        int beastmaster = get(player, UpgradeType.BEASTMASTER.id());
        if (beastmaster > 0) applyPetEffects(player, beastmaster);
        int alchemist = get(player, UpgradeType.ALCHEMIST.id());
        if (alchemist >= 5) player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 45, 0, true, false, true));
        if (get(player, UpgradeType.SHADOW.id()) >= 3 && player.isCrouching()) {
            player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 25, 0, true, false, false));
        }
    }

    private static void applyPetEffects(ServerPlayer player, int level) {
        for (TamableAnimal pet : player.level().getEntitiesOfClass(TamableAnimal.class,
                player.getBoundingBox().inflate(32), animal -> animal.getOwnerReference() != null
                        && player.getUUID().equals(animal.getOwnerReference().getUUID()))) {
            pet.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 45, Math.min(1, (level - 1) / 3), true, false, true));
            if (level >= 2) pet.addEffect(new MobEffectInstance(MobEffects.SPEED, 45, Math.min(1, (level - 2) / 3), true, false, true));
            if (level >= 4) pet.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 45, 0, true, false, true));
        }
    }

    private static void runBranchMaintenance(ServerPlayer player, long tick) {
        int agronomist = get(player, UpgradeType.AGRONOMIST.id());
        if (agronomist > 0) growNearbyCrops(player, agronomist);

        int miner = get(player, UpgradeType.DEEP_MINER.id());
        if (miner >= 3 && tick % 40 == 0) revealNearbyOres(player, miner);

        int runesmith = get(player, UpgradeType.RUNESMITH.id());
        if (runesmith >= 3 && tick % Math.max(20, 140 - runesmith * 15) == 0) {
            repairRuneItem(player.getMainHandItem());
            repairRuneItem(player.getOffhandItem());
        }

        int alchemist = get(player, UpgradeType.ALCHEMIST.id());
        if (alchemist > 0) extendHelpfulEffects(player, alchemist);

        int engineer = get(player, UpgradeType.ENGINEER.id());
        if (engineer >= 2 && tick % 20 == 0) accelerateBaseMachines(player, engineer);
    }

    private static void revealNearbyOres(ServerPlayer player, int level) {
        ServerLevel world = player.level();
        BlockPos center = player.blockPosition();
        int radius = Math.min(7, 3 + level / 2);
        int shown = 0;
        for (int x = -radius; x <= radius && shown < 12; x++) for (int y = -radius; y <= radius && shown < 12; y++) for (int z = -radius; z <= radius && shown < 12; z++) {
            BlockPos pos = center.offset(x, y, z);
            if (isOre(world.getBlockState(pos))) {
                world.sendParticles(ParticleTypes.WAX_ON, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 2, 0.15, 0.15, 0.15, 0.01);
                shown++;
            }
        }
    }

    private static void growNearbyCrops(ServerPlayer player, int level) {
        ServerLevel world = player.level();
        BlockPos center = player.blockPosition();
        for (int x = -2; x <= 2; x++) for (int y = -1; y <= 2; y++) for (int z = -2; z <= 2; z++) {
            BlockPos pos = center.offset(x, y, z);
            BlockState state = world.getBlockState(pos);
            if (state.getBlock() instanceof CropBlock crop && !crop.isMaxAge(state)
                    && world.getRandom().nextFloat() < 0.06f + level * 0.025f) {
                world.setBlockAndUpdate(pos, crop.getStateForAge(Math.min(crop.getMaxAge(), crop.getAge(state) + 1)));
            }
        }
    }

    private static void repairRuneItem(net.minecraft.world.item.ItemStack stack) {
        if (stack.isDamageableItem() && stack.isDamaged() && stack.isEnchanted()) {
            stack.setDamageValue(Math.max(0, stack.getDamageValue() - 1));
        }
    }

    private static void extendHelpfulEffects(ServerPlayer player, int level) {
        var effects = player.getActiveEffects().toArray(new MobEffectInstance[0]);
        for (MobEffectInstance effect : effects) {
            if (effect.getDuration() > 80 || !isHelpful(effect)) continue;
            int amplifier = effect.getAmplifier() + (level >= 5 ? 1 : 0);
            player.addEffect(new MobEffectInstance(effect.getEffect(), 80 + level * 20, amplifier,
                    effect.isAmbient(), effect.isVisible(), effect.showIcon()));
        }
    }

    private static boolean isHelpful(MobEffectInstance effect) {
        return effect.is(MobEffects.SPEED) || effect.is(MobEffects.STRENGTH)
                || effect.is(MobEffects.REGENERATION) || effect.is(MobEffects.FIRE_RESISTANCE)
                || effect.is(MobEffects.WATER_BREATHING) || effect.is(MobEffects.NIGHT_VISION)
                || effect.is(MobEffects.HASTE) || effect.is(MobEffects.RESISTANCE)
                || effect.is(MobEffects.JUMP_BOOST);
    }

    private static void accelerateBaseMachines(ServerPlayer player, int level) {
        ServerLevel world = player.level();
        BlockPos center = player.blockPosition();
        int radius = Math.min(5, 2 + level / 2);
        for (int x = -radius; x <= radius; x++) for (int y = -2; y <= 2; y++) for (int z = -radius; z <= radius; z++) {
            BlockEntity blockEntity = world.getBlockEntity(center.offset(x, y, z));
            if (blockEntity instanceof AbstractFurnaceBlockEntity furnace) {
                AbstractFurnaceBlockEntity.serverTick(world, furnace.getBlockPos(), furnace.getBlockState(), furnace);
            } else if (level >= 4 && blockEntity instanceof HopperBlockEntity hopper) {
                HopperBlockEntity.pushItemsTick(world, hopper.getBlockPos(), hopper.getBlockState(), hopper);
            }
        }
    }

    private static void checkAchievements(ServerPlayer player) {
        MinecraftServer server = player.level().getServer();
        if (server == null) return;
        for (Map.Entry<String, String> entry : ACHIEVEMENTS.entrySet()) {
            String key = ACHIEVEMENT_PREFIX + entry.getKey();
            if (STORE.hasAchievement(player, key)) continue;
            AdvancementHolder advancement = server.getAdvancements().get(Identifier.fromNamespaceAndPath("minecraft", entry.getValue()));
            if (advancement != null && player.getAdvancements().getOrStartProgress(advancement).isDone()) {
                STORE.markAchievement(player, key);
                award(player, 15, "достижение");
            }
        }
    }
}
















