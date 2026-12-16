package com.abstory;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.inventory.SimpleInventory;
import net.minecraft.item.ArmorItem;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.ItemScatterer;
import net.minecraft.entity.ai.goal.*;
import net.minecraft.entity.ai.pathing.MobNavigation;
import net.minecraft.entity.attribute.DefaultAttributeContainer;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.mob.CreeperEntity;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.mob.PathAwareEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.world.World;

public class CompanionEntity extends PathAwareEntity {
    private String replyTopic;
    private int replyDelay;
    private long hurtLineAt;
    private final Deque<String> script = new ArrayDeque<>();
    private int scriptDelay;
    private int stallTicks;
    private String lastLine;
    private int talkCooldown;
    private int hunger = 20;
    private final SimpleInventory inventory = new SimpleInventory(18);

    public CompanionEntity(net.minecraft.entity.EntityType<? extends PathAwareEntity> type, World world) {
        super(type, world);
        setPersistent();
        ((MobNavigation) getNavigation()).setCanPathThroughDoors(true);
        inventory.addStack(new ItemStack(Items.BREAD, 8));
        // Công cụ B tự lấy ra không rơi khi chết, tránh nhân đồ
        setEquipmentDropChance(EquipmentSlot.MAINHAND, 0f);
    }

    public static DefaultAttributeContainer.Builder createAttributes() {
        return MobEntity.createMobAttributes()
                .add(EntityAttributes.GENERIC_MAX_HEALTH, 20)
                .add(EntityAttributes.GENERIC_MOVEMENT_SPEED, 0.3)
                .add(EntityAttributes.GENERIC_ATTACK_DAMAGE, 4)
                .add(EntityAttributes.GENERIC_FOLLOW_RANGE, 32);
    }

    @Override
    protected void initGoals() {
        // Số nhỏ = ưu tiên cao
        goalSelector.add(0, new SwimGoal(this));
        goalSelector.add(1, new FleeEntityGoal<>(this, CreeperEntity.class, 8f, 1.0, 1.3));
        goalSelector.add(2, new MeleeAttackGoal(this, 1.2, true));
        goalSelector.add(3, new LongDoorInteractGoal(this, true));
        goalSelector.add(4, new SleepGoal(this));
        goalSelector.add(5, new GoHomeGoal(this));
        goalSelector.add(6, new BuildGoal(this));
        goalSelector.add(6, new FarmGoal(this));
        goalSelector.add(7, new ChopWoodGoal(this));
        goalSelector.add(8, new VisitFlowerGoal(this));
        goalSelector.add(9, new VisitPlayerGoal(this));
        goalSelector.add(10, new WanderAroundFarGoal(this, 0.8));
        goalSelector.add(11, new LookAtEntityGoal(this, PlayerEntity.class, 8f));
        goalSelector.add(12, new LookAroundGoal(this));
        targetSelector.add(1, new ActiveTargetGoal<>(this, HostileEntity.class, 10, true, false,
                e -> !(e instanceof CreeperEntity)));
    }

    @Override
    public void tickMovement() {
        tickHandSwing();
        super.tickMovement();
        if (getWorld().isClient) return;
        if (age % 100 == 0 && getTarget() == null && hunger > 6) heal(1);
        if (age % 1200 == 0 && hunger > 0) hunger--;
        if (age % 40 == 0) eat();
        if (getTarget() != null && !getMainHandStack().isOf(Items.IRON_SWORD)) {
            equipStack(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SWORD));
        } else if (getTarget() == null && getMainHandStack().isOf(Items.IRON_SWORD)) {
            equipStack(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        }
        if (talkCooldown > 0) talkCooldown--;
        if (stallTicks > 0) {
            stallTicks--;
            getNavigation().stop();
        }
        if (!script.isEmpty()) {
            talkCooldown = 600;
            if (--scriptDelay <= 0 && getWorld().getClosestPlayer(this, 32) instanceof ServerPlayerEntity p) {
                p.sendMessage(Text.literal("<B> " + script.poll()), false);
                scriptDelay = 60;
            }
        }
        // Thỉnh thoảng tự bắt chuyện khi người chơi ở gần
        if (talkCooldown == 0 && !isSleeping() && random.nextInt(600) == 0
                && getWorld().getClosestPlayer(this, 8) instanceof ServerPlayerEntity p) {
            chat(p);
        }
        if (replyTopic != null && --replyDelay <= 0) {
            if (getWorld().getClosestPlayer(this, 24) instanceof ServerPlayerEntity p) say(p, replyTopic);
            replyTopic = null;
        }
    }

    /** B tự bắt chuyện: hỏi, nhắc kỷ niệm hoặc nói theo hoàn cảnh. */
    private void chat(ServerPlayerEntity player) {
        String topic = topic();
        if (topic.equals("day") || topic.equals("night")) {
            StoryState state = StoryState.get(getServer());
            int roll = random.nextInt(4);
            if (roll == 0 && Conversations.ask(player, state)) {
                talkCooldown = 1200;
                return;
            }
            if (roll == 1) topic = "recall";
            else if (roll == 2 && state.affection >= 40) topic = "close";
        }
        say(player, topic);
    }

    public void replyLater(String topic) {
        replyTopic = topic;
        replyDelay = 20 + 30 * Story.decline(StoryState.get(getServer()), getWorld().getTimeOfDay() / 24000);
    }

    /** Lời thoại cốt truyện, không bị ảnh hưởng bởi suy giảm. */
    public void script(String... lines) {
        script.addAll(List.of(lines));
    }

    public void stall(int ticks) {
        stallTicks = ticks;
    }

    private void record(String type, int affection) {
        StoryState state = StoryState.get(getServer());
        state.addAffection(affection);
        state.remember(type, "", getWorld().getTimeOfDay() / 24000);
    }

    @Override
    public boolean damage(DamageSource source, float amount) {
        boolean hurt = super.damage(source, amount);
        if (hurt && source.getAttacker() instanceof ServerPlayerEntity p && getWorld().getTime() >= hurtLineAt) {
            hurtLineAt = getWorld().getTime() + 100;
            StoryState.get(getServer()).addAffection(-2);
            say(p, "hurt");
        }
        return hurt;
    }

    private String topic() {
        if (getTarget() != null) return "danger";
        if (getWorld().isRaining()) return "rain";
        if (hunger <= 6) return "hungry";
        return getWorld().isNight() ? "night" : "day";
    }

    public void say(PlayerEntity player, String topic) {
        if (getServer() == null) return;
        StoryState state = StoryState.get(getServer());
        String line = null;
        if (topic.equals("recall")) {
            line = state.recall(new java.util.Random(), getWorld().getTimeOfDay() / 24000);
            if (line == null) topic = "norecall";
        }
        if (line == null) line = Dialogue.pick(topic, state.recentLines);
        // Suy giảm: lặp lại câu cũ, quên giữa chừng
        int decline = Story.decline(state, getWorld().getTimeOfDay() / 24000);
        if (lastLine != null && random.nextInt(10) < decline * 2) line = lastLine;
        else if (decline >= 2 && topic.equals("recall") && random.nextBoolean()) line = "Hôm đó mình với bạn... mình quên mất rồi.";
        else if (decline == 3 && random.nextInt(3) == 0) line = "...Bạn vừa nói gì cơ?";
        lastLine = line;
        state.markDirty();
        player.sendMessage(Text.literal("<B> " + line), false);
        talkCooldown = 600;
    }

    @Override
    protected ActionResult interactMob(PlayerEntity player, Hand hand) {
        if (hand != Hand.MAIN_HAND) return ActionResult.PASS;
        if (player instanceof ServerPlayerEntity server) {
            ItemStack stack = player.getStackInHand(hand);
            StoryState story = StoryState.get(server.getServer());
            if (story.chapter == 3 && story.dossier && stack.isEmpty()) {
                if (player.isSneaking()) Story.confront(this);
                else player.sendMessage(Text.literal("(Cúi người và chuột phải để hỏi B về hồ sơ)"), false);
                return ActionResult.SUCCESS;
            }
            if (stack.isIn(ItemTags.FLOWERS)) {
                StoryState state = StoryState.get(server.getServer());
                state.flowers++;
                state.markDirty();
                record("flower", 3);
                if (!player.getAbilities().creativeMode) stack.decrement(1);
                say(player, state.flowers >= 5 ? "manyflowers" : "flower");
            } else if (stack.isFood()) {
                ItemStack gift = stack.copyWithCount(1);
                if (inventory.canInsert(gift)) {
                    inventory.addStack(gift);
                    if (!player.getAbilities().creativeMode) stack.decrement(1);
                    record("food", 2);
                    say(player, "food");
                }
            } else if (stack.getItem() instanceof ArmorItem armor) {
                EquipmentSlot slot = armor.getSlotType();
                ItemStack old = getEquippedStack(slot);
                if (!old.isEmpty()) dropStack(old.copy());
                equipStack(slot, stack.copyWithCount(1));
                setEquipmentDropChance(slot, 2f);
                if (!player.getAbilities().creativeMode) stack.decrement(1);
                record("armor", 3);
                say(player, "armor");
            } else if (isSleeping()) {
                say(player, "sleep");
            } else {
                say(player, topic());
            }
        }
        return ActionResult.success(getWorld().isClient);
    }

    @Override
    public void onDeath(DamageSource source) {
        super.onDeath(source);
        if (!getWorld().isClient) {
            ItemScatterer.spawn(getWorld(), this, inventory);
            inventory.clear();
        }
        if (getServer() != null) {
            StoryState state = StoryState.get(getServer());
            state.deaths++;
            state.respawnAt = getServer().getOverworld().getTime() + 200; // 10 giây
            state.markDirty();
        }
    }

    private void eat() {
        if (hunger > 14) return;
        for (int i = 0; i < inventory.size(); i++) {
            ItemStack stack = inventory.getStack(i);
            if (!stack.isFood()) continue;
            hunger = Math.min(20, hunger + stack.getItem().getFoodComponent().getHunger());
            stack.decrement(1);
            playSound(SoundEvents.ENTITY_GENERIC_EAT, 1f, 1f);
            return;
        }
    }

    /** Cất đồ vào túi, đầy thì thả ra đất. */
    public void store(ItemStack stack) {
        ItemStack left = inventory.addStack(stack);
        if (!left.isEmpty()) dropStack(left);
    }

    public int count(TagKey<Item> tag) {
        int total = 0;
        for (int i = 0; i < inventory.size(); i++) {
            if (inventory.getStack(i).isIn(tag)) total += inventory.getStack(i).getCount();
        }
        return total;
    }

    public void announce(String topic) {
        if (talkCooldown == 0 && getWorld().getClosestPlayer(this, 12) instanceof ServerPlayerEntity p) say(p, topic);
    }

    @Override
    public void writeCustomDataToNbt(NbtCompound nbt) {
        super.writeCustomDataToNbt(nbt);
        nbt.putInt("Hunger", hunger);
        NbtList list = new NbtList();
        for (int i = 0; i < inventory.size(); i++) {
            if (!inventory.getStack(i).isEmpty()) list.add(inventory.getStack(i).writeNbt(new NbtCompound()));
        }
        nbt.put("BagItems", list);
    }

    @Override
    public void readCustomDataFromNbt(NbtCompound nbt) {
        super.readCustomDataFromNbt(nbt);
        if (!nbt.contains("Hunger")) return; // B từ Phần 1 giữ giá trị mặc định
        hunger = nbt.getInt("Hunger");
        inventory.clear();
        for (NbtElement e : nbt.getList("BagItems", NbtElement.COMPOUND_TYPE)) {
            inventory.addStack(ItemStack.fromNbt((NbtCompound) e));
        }
    }

    @Override
    public boolean canUsePortals() {
        return false;
    }

    @Override
    public boolean cannotDespawn() {
        return true;
    }
}
