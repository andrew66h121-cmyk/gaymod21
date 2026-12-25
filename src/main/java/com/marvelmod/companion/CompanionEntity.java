package com.marvelmod.companion;

import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowOwnerGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.OpenDoorGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.SitWhenOrderedToGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.OwnerHurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.OwnerHurtTargetGoal;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

/** Adult human companion. Baby state is blocked everywhere it can be set. */
public class CompanionEntity extends TamableAnimal {
    public static final int OUTFITS = 3;
    public static final int EMOTE_NONE = 0;
    public static final int EMOTE_WAVE = 1;
    public static final int EMOTE_HUG = 2;

    private static final EntityDataAccessor<Integer> POINTS = SynchedEntityData.defineId(CompanionEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> OUTFIT = SynchedEntityData.defineId(CompanionEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> EMOTE = SynchedEntityData.defineId(CompanionEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> FOLLOWING = SynchedEntityData.defineId(CompanionEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> PERK = SynchedEntityData.defineId(CompanionEntity.class, EntityDataSerializers.BOOLEAN);

    private static final int GIFT_WAIT = 1200;
    private static final int TALK_WAIT = 6000;
    private static final int HUG_WAIT = 6000;
    private static final int NIGHT_WAIT = 24000;
    /** Long enough that night vision does not blink before the next refresh. */
    private static final int PERK_TICKS = 300;
    private static final int BED_RANGE = 6;
    private static final double REACH = 8.0;

    private final CompanionKind kind;
    private int giftWait;
    private int talkWait;
    private int hugWait;
    private int nightWait;
    private int emoteTicks;
    /** Ticks left of the running fade. Not saved: leaving mid-scene just ends it. */
    private int nightTicks;

    public CompanionEntity(EntityType<? extends CompanionEntity> type, Level level, CompanionKind kind) {
        super(type, level);
        this.kind = kind;
        if (getNavigation() instanceof GroundPathNavigation nav) {
            nav.setCanOpenDoors(true);
        }
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
            .add(Attributes.MAX_HEALTH, 40.0)
            .add(Attributes.MOVEMENT_SPEED, 0.3)
            .add(Attributes.ATTACK_DAMAGE, 4.0)
            .add(Attributes.FOLLOW_RANGE, 32.0);
    }

    public CompanionKind kind() {
        return kind;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(POINTS, 0);
        builder.define(OUTFIT, 0);
        builder.define(EMOTE, EMOTE_NONE);
        builder.define(FOLLOWING, false);
        builder.define(PERK, false);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new SitWhenOrderedToGoal(this));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.2, true));
        goalSelector.addGoal(3, new FollowGoal(this));
        goalSelector.addGoal(4, new OpenDoorGoal(this, true));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new OwnerHurtByTargetGoal(this));
        targetSelector.addGoal(2, new OwnerHurtTargetGoal(this));
    }

    // Always an adult, never breeds.

    @Override
    public boolean isBaby() {
        return false;
    }

    @Override
    public void setBaby(boolean baby) {
    }

    @Override
    public void setAge(int age) {
        super.setAge(Math.max(0, age));
    }

    @Override
    public boolean canMate(Animal other) {
        return false;
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return false;
    }

    @Nullable
    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob other) {
        return null;
    }

    @Override
    public boolean wantsToAttack(LivingEntity target, LivingEntity owner) {
        if (target instanceof Player || target instanceof Creeper) {
            return false;
        }
        return !(target instanceof TamableAnimal pet && pet.isTame());
    }

    public int points() {
        return entityData.get(POINTS);
    }

    public int bondLevel() {
        return Bond.levelOf(points());
    }

    public int outfit() {
        return Math.floorMod(entityData.get(OUTFIT), OUTFITS);
    }

    public int emote() {
        return entityData.get(EMOTE);
    }

    public boolean isFollowing() {
        return entityData.get(FOLLOWING);
    }

    public boolean isPerkOn() {
        return entityData.get(PERK);
    }

    private void addPoints(int amount) {
        int before = bondLevel();
        entityData.set(POINTS, Math.min(Bond.pointsFor(Bond.MAX_LEVEL), points() + amount));
        hearts(3);
        if (bondLevel() > before && getOwner() instanceof ServerPlayer owner) {
            hearts(10);
            level().playSound(null, blockPosition(), SoundEvents.PLAYER_LEVELUP, getSoundSource(), 0.6F, 1.4F);
            tell(owner, Component.translatable("message.anto_companions.level_up", getDisplayName(), bondLevel()));
        }
    }

    private void hearts(int count) {
        if (level() instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.HEART, getX(), getY() + 1.7, getZ(), count, 0.35, 0.3, 0.35, 0.0);
        }
    }

    private void play(int emote, int ticks) {
        entityData.set(EMOTE, emote);
        emoteTicks = ticks;
    }

    private static void tell(ServerPlayer player, Component text) {
        player.displayClientMessage(text, false);
    }

    private void say(ServerPlayer player, String line) {
        tell(player, Component.translatable("message.anto_companions.says", getDisplayName(), Component.translatable(line)));
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) {
            return InteractionResult.PASS;
        }
        if (!(player instanceof ServerPlayer server)) {
            return InteractionResult.SUCCESS;
        }
        ItemStack held = player.getItemInHand(hand);
        int value = kind.giftValue(held);
        if (isTame() && !isOwnedBy(player)) {
            say(server, "dialog.anto_companions.taken");
        } else if (value > 0) {
            gift(server, held, value);
        } else if (!isTame()) {
            play(EMOTE_WAVE, 40);
            say(server, "dialog.anto_companions." + kind.id() + ".meet");
        } else {
            PacketDistributor.sendToPlayer(server, new CompanionPayloads.OpenMenu(getId()));
        }
        return InteractionResult.CONSUME;
    }

    private void gift(ServerPlayer player, ItemStack stack, int value) {
        if (isTame() && giftWait > 0) {
            say(player, "dialog.anto_companions.gift_wait");
            return;
        }
        stack.consume(1, player);
        giftWait = GIFT_WAIT;
        if (!isTame()) {
            tame(player);
            entityData.set(FOLLOWING, true);
        }
        play(EMOTE_WAVE, 40);
        say(player, value == 3 ? "dialog.anto_companions.gift_favourite" : "dialog.anto_companions.gift");
        addPoints(value);
    }

    /** Runs a menu action. Everything the client sent is checked again here. */
    public void act(ServerPlayer player, CompanionAction action) {
        if (!isAlive() || !isOwnedBy(player) || player.level() != level() || player.distanceToSqr(this) > REACH * REACH
            || bondLevel() < action.level || nightTicks > 0) {
            return;
        }
        switch (action) {
            case TALK -> {
                say(player, "dialog.anto_companions." + kind.sex() + "." + Bond.tier(bondLevel()) + "." + random.nextInt(3));
                if (talkWait == 0) {
                    talkWait = TALK_WAIT;
                    addPoints(1);
                }
            }
            case FOLLOW -> {
                entityData.set(FOLLOWING, !isFollowing());
                setOrderedToSit(false);
                navigation.stop();
            }
            case SIT -> {
                setOrderedToSit(!isOrderedToSit());
                navigation.stop();
                setTarget(null);
            }
            case OUTFIT -> {
                entityData.set(OUTFIT, (outfit() + 1) % OUTFITS);
                level().playSound(null, blockPosition(), SoundEvents.ARMOR_EQUIP_LEATHER.value(), getSoundSource(), 0.8F, 1.0F);
            }
            case HUG -> {
                getLookControl().setLookAt(player);
                play(EMOTE_HUG, 50);
                hearts(4);
                if (hugWait == 0) {
                    hugWait = HUG_WAIT;
                    addPoints(1);
                }
            }
            case PERK -> togglePerk(player);
            case NIGHT -> startNight(player);
        }
    }

    /** Only one companion per owner can have its perk on. */
    private void togglePerk(ServerPlayer player) {
        boolean on = !isPerkOn();
        if (on) {
            UUID owner = player.getUUID();
            for (ServerLevel world : player.server.getAllLevels()) {
                for (Entity e : world.getAllEntities()) {
                    if (e instanceof CompanionEntity other && other != this && owner.equals(other.getOwnerUUID())) {
                        other.entityData.set(PERK, false);
                    }
                }
            }
        }
        entityData.set(PERK, on);
        level().playSound(null, blockPosition(), SoundEvents.AMETHYST_CLUSTER_BREAK, getSoundSource(), 1.0F, 1.0F);
    }

    private void startNight(ServerPlayer player) {
        if (nightWait > 0) {
            say(player, "dialog.anto_companions.night_wait");
        } else if (player.getLastHurtByMob() != null && player.tickCount - player.getLastHurtByMobTimestamp() < 200) {
            say(player, "dialog.anto_companions.night_danger");
        } else if (findBed() == null) {
            say(player, "dialog.anto_companions.night_no_bed");
        } else {
            nightTicks = CompanionPayloads.FADE_TICKS;
            nightWait = NIGHT_WAIT;
            navigation.stop();
            say(player, "dialog.anto_companions." + kind.id() + ".night");
            PacketDistributor.sendToPlayer(player, new CompanionPayloads.Fade(getId()));
        }
    }

    @Nullable
    private BlockPos findBed() {
        return BlockPos.findClosestMatch(blockPosition(), BED_RANGE, 2, p -> level().getBlockState(p).is(BlockTags.BEDS)).orElse(null);
    }

    private void tickNight(ServerLevel server) {
        nightTicks--;
        navigation.stop();
        if (nightTicks != CompanionPayloads.FADE_TICKS / 2) {
            return;
        }
        if (!(getOwner() instanceof ServerPlayer owner) || owner.level() != server || owner.distanceToSqr(this) > 256.0) {
            nightTicks = 0;
            return;
        }
        // The screen is black here. Time only moves when nobody else shares the world.
        if (server.dimensionType().natural() && server.isNight() && server.players().size() == 1) {
            server.setDayTime((server.getDayTime() / 24000L + 1L) * 24000L);
        }
        owner.heal(owner.getMaxHealth());
        heal(getMaxHealth());
        owner.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 600, 0));
        owner.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 6000, 0));
        addPoints(5);
        say(owner, "dialog.anto_companions." + kind.sex() + ".morning");
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!(level() instanceof ServerLevel server)) {
            return;
        }
        giftWait = Math.max(0, giftWait - 1);
        talkWait = Math.max(0, talkWait - 1);
        hugWait = Math.max(0, hugWait - 1);
        nightWait = Math.max(0, nightWait - 1);
        if (emoteTicks > 0 && --emoteTicks == 0) {
            entityData.set(EMOTE, EMOTE_NONE);
        }
        if (nightTicks > 0) {
            tickNight(server);
        }
        if (isPerkOn() && tickCount % 80 == 0 && getOwner() instanceof ServerPlayer owner && owner.level() == server
            && owner.distanceToSqr(this) < 256.0) {
            owner.addEffect(new MobEffectInstance(kind.perk, PERK_TICKS, 0, true, false, true));
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("BondPoints", points());
        tag.putInt("Outfit", outfit());
        tag.putBoolean("Following", isFollowing());
        tag.putBoolean("Perk", isPerkOn());
        tag.putInt("GiftWait", giftWait);
        tag.putInt("TalkWait", talkWait);
        tag.putInt("HugWait", hugWait);
        tag.putInt("NightWait", nightWait);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        entityData.set(POINTS, Math.max(0, Math.min(Bond.pointsFor(Bond.MAX_LEVEL), tag.getInt("BondPoints"))));
        entityData.set(OUTFIT, Math.floorMod(tag.getInt("Outfit"), OUTFITS));
        entityData.set(FOLLOWING, tag.getBoolean("Following"));
        entityData.set(PERK, tag.getBoolean("Perk"));
        giftWait = Math.max(0, tag.getInt("GiftWait"));
        talkWait = Math.max(0, tag.getInt("TalkWait"));
        hugWait = Math.max(0, tag.getInt("HugWait"));
        nightWait = Math.max(0, tag.getInt("NightWait"));
    }

    private static final class FollowGoal extends FollowOwnerGoal {
        private final CompanionEntity companion;

        FollowGoal(CompanionEntity companion) {
            super(companion, 1.1, 5.0F, 2.5F);
            this.companion = companion;
        }

        @Override
        public boolean canUse() {
            return companion.isFollowing() && super.canUse();
        }

        @Override
        public boolean canContinueToUse() {
            return companion.isFollowing() && super.canContinueToUse();
        }
    }
}
