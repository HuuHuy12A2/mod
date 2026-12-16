package com.abstory;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityCombatEvents;
import net.fabricmc.fabric.api.message.v1.ServerMessageEvents;
import net.minecraft.entity.mob.MobEntity;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricEntityTypeBuilder;
import net.minecraft.entity.EntityDimensions;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.Heightmap;

public class AbStory implements ModInitializer {
    public static final EntityType<CompanionEntity> COMPANION = Registry.register(
            Registries.ENTITY_TYPE, new Identifier("abstory", "companion"),
            FabricEntityTypeBuilder.<CompanionEntity>create(SpawnGroup.CREATURE, CompanionEntity::new)
                    .dimensions(EntityDimensions.fixed(0.6f, 1.8f))
                    .build());

    @Override
    public void onInitialize() {
        FabricDefaultAttributeRegistry.register(COMPANION, CompanionEntity.createAttributes());
        Epilogue.register();
        ServerTickEvents.END_SERVER_TICK.register(AbStory::tick);
        // Gõ chat bình thường khi đứng gần B thì B trả lời
        ServerMessageEvents.CHAT_MESSAGE.register((message, sender, params) -> {
            for (CompanionEntity b : sender.getServerWorld().getEntitiesByType(COMPANION, e -> e.isAlive())) {
                if (b.squaredDistanceTo(sender) <= 256) b.replyLater(Conversations.topicOf(message.getContent().getString()));
            }
        });
        // A hạ quái đang tấn công B
        ServerEntityCombatEvents.AFTER_KILLED_OTHER_ENTITY.register((world, killer, killed) -> {
            if (killer instanceof ServerPlayerEntity p && killed instanceof MobEntity mob
                    && mob.getTarget() instanceof CompanionEntity b) {
                StoryState state = StoryState.get(world.getServer());
                state.addAffection(4);
                state.remember("saved", "", world.getTimeOfDay() / 24000);
                b.say(p, "saved");
            }
        });
        // Nhập mã xác nhận đọc được trong tài liệu
        CommandRegistrationCallback.EVENT.register((dispatcher, access, env) ->
                dispatcher.register(CommandManager.literal("bfile")
                        .then(CommandManager.argument("code", StringArgumentType.word()).executes(ctx -> {
                            ServerPlayerEntity player = ctx.getSource().getPlayerOrThrow();
                            StoryState s = StoryState.get(player.getServer());
                            boolean ok = s.chapter == 3
                                    && StringArgumentType.getString(ctx, "code").equalsIgnoreCase("CANPHONGTRANG");
                            if (ok) {
                                s.dossier = true;
                                s.markDirty();
                            }
                            player.sendMessage(Text.literal(ok
                                    ? "Bạn đã nắm được hồ sơ. Có lẽ nên hỏi B."
                                    : "Không có gì xảy ra."), false);
                            return 1;
                        }))));
        // Lệnh thử nghiệm, cần bật cheat
        CommandRegistrationCallback.EVENT.register((dispatcher, access, env) ->
                dispatcher.register(CommandManager.literal("bstory")
                        .requires(src -> src.hasPermissionLevel(2))
                        .then(CommandManager.literal("next").executes(ctx -> {
                            MinecraftServer server = ctx.getSource().getServer();
                            int c = StoryState.get(server).chapter;
                            if (c < 5) Story.setChapter(server, c + 1);
                            return 1;
                        }))
                        .then(CommandManager.literal("dossier").executes(ctx -> {
                            StoryState s = StoryState.get(ctx.getSource().getServer());
                            s.dossier = true;
                            s.markDirty();
                            return 1;
                        }))));
        CommandRegistrationCallback.EVENT.register((dispatcher, access, env) ->
                dispatcher.register(CommandManager.literal("breply")
                        .then(CommandManager.argument("question", IntegerArgumentType.integer(0))
                                .then(CommandManager.argument("choice", IntegerArgumentType.integer(0))
                                        .executes(ctx -> {
                                            Conversations.answer(ctx.getSource().getPlayerOrThrow(),
                                                    IntegerArgumentType.getInteger(ctx, "question"),
                                                    IntegerArgumentType.getInteger(ctx, "choice"));
                                            return 1;
                                        })))));
        CommandRegistrationCallback.EVENT.register((dispatcher, access, env) ->
                dispatcher.register(CommandManager.literal("bhome").executes(ctx -> {
                    ServerPlayerEntity player = ctx.getSource().getPlayerOrThrow();
                    if (player.getServerWorld() != player.getServer().getOverworld()) {
                        player.sendMessage(Text.literal("Nhà của B phải ở Overworld."), false);
                        return 0;
                    }
                    StoryState state = StoryState.get(player.getServer());
                    state.home = player.getBlockPos();
                    state.markDirty();
                    player.sendMessage(Text.literal("<B> Vậy đây là nhà mình nhé!"), false);
                    return 1;
                })));
    }

    /** Tạo B lần đầu, và hồi sinh B sau khi chết. */
    private static void tick(MinecraftServer server) {
        if (server.getTicks() % 20 != 0) return;
        ServerWorld world = server.getOverworld();
        if (world.getPlayers().isEmpty()) return;
        StoryState state = StoryState.get(server);
        if (state.chapterDay < 0) {
            state.chapterDay = Story.day(world);
            state.markDirty();
        }
        Story.tick(server);
        Clues.tick(server);
        if (state.chapter >= 6) return;
        boolean firstTime = !state.spawned;
        boolean respawn = state.respawnAt > 0 && world.getTime() >= state.respawnAt;
        if (!firstTime && !respawn) return;

        ServerPlayerEntity player = world.getPlayers().get(0);
        if (firstTime) state.home = player.getBlockPos();
        // Chờ đến khi người chơi ở gần để khu vực nhà đã được tải
        if (!player.getBlockPos().isWithinDistance(state.home, 96)) return;

        BlockPos pos = firstTime ? state.home.add(2, 0, 2) : state.home;
        if (!world.getBlockState(pos).getCollisionShape(world, pos).isEmpty()
                || !world.getBlockState(pos.up()).getCollisionShape(world, pos.up()).isEmpty()) {
            pos = world.getTopPosition(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, pos);
        }
        CompanionEntity b = COMPANION.create(world);
        if (b == null) return;
        boolean reconnect = state.savedB != null;
        if (reconnect) {
            b.readNbt(state.savedB);
            state.savedB = null;
        }
        b.refreshPositionAndAngles(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 0, 0);
        b.setCustomName(Text.literal("B"));
        b.setCustomNameVisible(true);
        if (!world.spawnEntity(b)) return;

        state.spawned = true;
        state.respawnAt = 0;
        state.markDirty();
        if (reconnect) {
            player.sendMessage(Text.literal("B đã tham gia trò chơi").formatted(Formatting.YELLOW), false);
            b.script("Xin lỗi... mình hơi mệt.");
        } else {
            b.say(player, firstTime ? "hello" : state.chapter == 5 ? "confused" : "respawn");
        }
    }
}
