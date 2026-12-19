package org.agmas.redpriest;

import io.wifi.starrailexpress.api.data.RoleDataContext;
import io.wifi.starrailexpress.api.impl.SimpleRoleData;
import io.wifi.starrailexpress.cca.SREGameWorldComponent;
import io.wifi.starrailexpress.cca.SREPlayerMoodComponent;
import io.wifi.starrailexpress.cca.SREPlayerPsychoComponent;
import io.wifi.starrailexpress.game.GameUtils;
import net.exmo.sre.meeting.MeetingApi;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import org.agmas.noellesroles.init.ModEffects;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * 绾㈢キ鍙告暟鎹細鍙€滆€呮爣璁般€佸悡姝诲垽瀹氥€佹垬浜夊鍒や笌缁堟瀬鎴樹簤銆? */
public class RedPriestRoleData extends SimpleRoleData {

    public static final int MARK_COOLDOWN_TICKS = 90 * 20;
    public static final int FEAR_CHECK_TICKS = 60 * 20;
    public static final int JUDGMENT_DURATION_TICKS = 8 * 20;
    public static final int JUDGMENT_COOLDOWN_TICKS = 200 * 20;
    public static final int DEAF_TICKS = 5 * 20;

    public static final ResourceLocation SCARED_TO_DEATH = ResourceLocation.fromNamespaceAndPath(
            RedPriestAddon.MOD_ID, "scared_to_death");
    public static final ResourceLocation MYSTERIOUS_KILL = ResourceLocation.fromNamespaceAndPath(
            RedPriestAddon.MOD_ID, "mysterious_kill");

    /** 宸茶鏍囪鐨勫彲鎬滆€咃紙姘镐箙锛屼笉鍙噸澶嶉€夛級銆?*/
    private final Set<UUID> pitiful = new HashSet<>();
    private final Map<UUID, Float> lastMood = new HashMap<>();

    private long nextMarkAt = 0;
    private long nextFearCheckAt = 0;
    private long judgmentEndAt = 0;
    private long nextJudgmentAt = 0;
    /** 鏄惁宸插垏鎹㈠埌绗簩鎶€鑳姐€岀粓鏋佹垬浜夈€嶃€?*/
    private boolean secondSkill = false;
    /** 缁堟瀬鎴樹簤鏁村眬鍙兘浣跨敤涓€娆°€?*/
    private boolean ultimateUsed = false;
    /** HUD 用：剩余冷却（tick），服务端周期同步。 */
    public int markCooldownRemaining = 0;
    public int judgmentCooldownRemaining = 0;
    public int judgmentRemaining = 0;
    private int cooldownSyncCounter = 0;

    public RedPriestRoleData(RoleDataContext context) {
        super(context);
    }

    @Override
    public boolean shouldSyncWith(ServerPlayer target) {
        return target == player;
    }

    private long now() {
        return GameUtils.getTicksFromGameStart(player.level());
    }

    /** 给红祭司本人的反馈消息。 */
    private void tell(String key, Object... args) {
        if (player instanceof ServerPlayer sp) {
            sp.displayClientMessage(Component.translatable(key, args).withStyle(ChatFormatting.DARK_RED), false);
        }
    }

    public boolean isSecondSkill() {
        return secondSkill;
    }

    public boolean isUltimateUsed() {
        return ultimateUsed;
    }

    public boolean isPitiful(UUID uuid) {
        return pitiful.contains(uuid);
    }

    public int getPitifulCount() {
        return pitiful.size();
    }

    public boolean isJudgmentActive() {
        return now() < judgmentEndAt;
    }

    /** 璇ョ帺瀹舵鍒绘槸鍚﹀浜庡够瑙嗭紙琚爣璁?+ 鎴樹簤瀹″垽杩涜涓級銆?*/
    public boolean isHallucinating(Player p) {
        return p != null && pitiful.contains(p.getUUID()) && isJudgmentActive();
    }

    /** Y 閿細闅忔椂鍒囨崲鎶€鑳姐€?*/
    public void toggleSkill() {
        secondSkill = !secondSkill;
        tell(secondSkill ? "message.noellesroles.red_priest.skill_second"
                : "message.noellesroles.red_priest.skill_first");
        sync();
    }

    /** E 澶村儚锛氭爣璁板彲鎬滆€咃紙90 绉?CD锛屾案涔咃紝涓嶈兘閲嶅閫夛級銆?*/
    public boolean markPitiful(ServerPlayer target) {
        if (target == null || target == player) {
            return false;
        }
        if (now() < nextMarkAt) {
            tell("message.noellesroles.red_priest.mark_cooldown", (nextMarkAt - now() + 19) / 20);
            return false;
        }
        if (pitiful.contains(target.getUUID())) {
            tell("message.noellesroles.red_priest.mark_duplicate");
            return false;
        }
        pitiful.add(target.getUUID());
        nextMarkAt = now() + MARK_COOLDOWN_TICKS;
        tell("message.noellesroles.red_priest.mark_ok", target.getDisplayName());
        sync();
        return true;
    }

    /** G 閿細绗竴鎶€鑳姐€屾垬浜夊鍒ゃ€嶁€斺€旈渶瑕佽嚦灏戜竴涓彲鎬滅殑鍙€滆€呫€?*/
    public boolean useJudgment() {
        if (pitiful.isEmpty()) {
            tell("message.noellesroles.red_priest.no_pitiful");
            return false;
        }
        if (now() < nextJudgmentAt) {
            tell("message.noellesroles.red_priest.judgment_cooldown", (nextJudgmentAt - now() + 19) / 20);
            return false;
        }
        judgmentEndAt = now() + JUDGMENT_DURATION_TICKS;
        nextJudgmentAt = now() + JUDGMENT_COOLDOWN_TICKS;
        tell("message.noellesroles.red_priest.judgment_cast");
        // 只发给被标记的可怜者：只有他们本人才会看到幻视
        if (player instanceof ServerPlayer sp) {
            for (UUID id : pitiful) {
                ServerPlayer p = sp.getServer().getPlayerList().getPlayer(id);
                if (p != null) {
                    net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.send(p,
                            new RedPriestHallucinationS2CPacket(JUDGMENT_DURATION_TICKS));
                    // 致聋/静语 5 秒：只在发动时加一次，不被每 tick 刷新成 8 秒
                    p.addEffect(new MobEffectInstance(ModEffects.VOICE_SILENCE, DEAF_TICKS, 0, false, false, false));
                    p.addEffect(new MobEffectInstance(ModEffects.CHAT_BAN, DEAF_TICKS, 0, false, false, false));
                }
            }
        }
        sync();
        return true;
    }

    /** G 閿細绗簩鎶€鑳姐€岀粓鏋佹垬浜夈€嶁€斺€斾粎浼氳鏈熼棿銆佷粎鍙備細鑰呫€佷粎涓€娆★紱鍑绘潃骞剁珛鍗崇粨鏉熶細璁€?*/
    public boolean useUltimate(ServerPlayer target) {
        if (!secondSkill) {
            tell("message.noellesroles.red_priest.ultimate_not_second");
            return false;
        }
        if (ultimateUsed) {
            tell("message.noellesroles.red_priest.ultimate_used");
            return false;
        }
        if (target == null || target == player) {
            return false;
        }
        if (!MeetingApi.isMeetingActive()) {
            tell("message.noellesroles.red_priest.ultimate_not_meeting");
            return false;
        }
        if (!MeetingApi.isParticipant(target.getUUID())) {
            tell("message.noellesroles.red_priest.ultimate_not_participant");
            return false;
        }
        ultimateUsed = true;
        GameUtils.forceKillPlayer(target, true, player instanceof ServerPlayer sp ? sp : null, MYSTERIOUS_KILL);
        MeetingApi.endMeeting();
        tell("message.noellesroles.red_priest.ultimate_done", target.getDisplayName());
        sync();
        return true;
    }

    @Override
    public void serverTick() {
        if (!(player instanceof ServerPlayer sp)) {
            return;
        }
        SREGameWorldComponent game = SREGameWorldComponent.KEY.get(sp.level());
        if (!game.isRole(sp, RedPriestAddon.RED_PRIEST)) {
            return;
        }
        if (!game.isRunning() || !GameUtils.isPlayerAliveAndSurvival(sp)) {
            return;
        }

        // 疯魔（购买后）：全场看到红祭司高亮
        SREPlayerPsychoComponent psycho = SREPlayerPsychoComponent.KEY.get(sp);
        if (psycho != null && psycho.getPsychoTicks() > 0 && !sp.hasEffect(MobEffects.GLOWING)) {
            sp.addEffect(new MobEffectInstance(MobEffects.GLOWING, 40, 0, false, false, false));
        }

        // 鍙€滆€咃細姣?60 绉?3% 姒傜巼琚悡姝伙紙鎶ょ浘鎸′笉浣忥級
        if (now() >= nextFearCheckAt) {
            nextFearCheckAt = now() + FEAR_CHECK_TICKS;
            for (UUID id : new ArrayList<>(pitiful)) {
                ServerPlayer p = sp.getServer().getPlayerList().getPlayer(id);
                if (p != null && GameUtils.isPlayerAliveAndSurvival(p)
                        && sp.getRandom().nextFloat() < 0.03f) {
                    GameUtils.forceKillPlayer(p, true, sp, SCARED_TO_DEATH);
                }
            }
        }

        // 鍙€滆€呭績鎯呮崯澶?脳2
        for (UUID id : pitiful) {
            ServerPlayer p = sp.getServer().getPlayerList().getPlayer(id);
            if (p == null || !GameUtils.isPlayerAliveAndSurvival(p)) {
                lastMood.remove(id);
                continue;
            }
            SREPlayerMoodComponent mood = SREPlayerMoodComponent.KEY.get(p);
            float current = mood.getMood();
            Float prev = lastMood.get(id);
            if (prev != null && current < prev) {
                float extra = prev - current;
                mood.setMood(Math.max(0f, current - extra));
                current = mood.getMood();
            }
            lastMood.put(id, current);
        }

        // HUD 冷却剩余（每 20 tick 同步一次）
        long nowTicks = now();
        int prevMarkCd = markCooldownRemaining;
        int prevJudgmentCd = judgmentCooldownRemaining;
        int prevJudgmentRem = judgmentRemaining;
        markCooldownRemaining = (int) Math.max(0, nextMarkAt - nowTicks);
        judgmentCooldownRemaining = (int) Math.max(0, nextJudgmentAt - nowTicks);
        judgmentRemaining = (int) Math.max(0, judgmentEndAt - nowTicks);
        if (markCooldownRemaining > 0 || judgmentCooldownRemaining > 0 || judgmentRemaining > 0
                || prevMarkCd > 0 || prevJudgmentCd > 0 || prevJudgmentRem > 0) {
            cooldownSyncCounter++;
            if (cooldownSyncCounter % 20 == 0) {
                sync();
            }
        }
    }

    @Override
    public void writeToSyncNbt(@NotNull CompoundTag tag, HolderLookup.Provider provider) {
        ListTag list = new ListTag();
        for (UUID id : pitiful) {
            CompoundTag c = new CompoundTag();
            c.putUUID("id", id);
            list.add(c);
        }
        tag.put("pitiful", list);
        tag.putBoolean("secondSkill", secondSkill);
        tag.putBoolean("ultimateUsed", ultimateUsed);
        tag.putLong("judgmentEndAt", judgmentEndAt);
        tag.putLong("nextJudgmentAt", nextJudgmentAt);
        tag.putLong("nextMarkAt", nextMarkAt);
        tag.putInt("markCd", markCooldownRemaining);
        tag.putInt("judgmentCd", judgmentCooldownRemaining);
        tag.putInt("judgmentRem", judgmentRemaining);
    }

    @Override
    public void readFromSyncNbt(@NotNull CompoundTag tag, HolderLookup.Provider provider) {
        pitiful.clear();
        ListTag list = tag.getList("pitiful", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            pitiful.add(list.getCompound(i).getUUID("id"));
        }
        secondSkill = tag.getBoolean("secondSkill");
        ultimateUsed = tag.getBoolean("ultimateUsed");
        judgmentEndAt = tag.getLong("judgmentEndAt");
        nextJudgmentAt = tag.getLong("nextJudgmentAt");
        nextMarkAt = tag.getLong("nextMarkAt");
        markCooldownRemaining = tag.getInt("markCd");
        judgmentCooldownRemaining = tag.getInt("judgmentCd");
        judgmentRemaining = tag.getInt("judgmentRem");
    }
}
