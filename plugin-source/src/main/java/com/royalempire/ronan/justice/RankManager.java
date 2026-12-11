package com.royalempire.ronan.justice;

import com.royalempire.ronan.core.RonanConfig;
import com.royalempire.ronan.security.SecurityGuard;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.scoreboard.Criteria;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.Score;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.Team;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Manages the 20 unique Hex ranks, Royal XP scoreboard objective, and
 * cross-play [JE]/[BE] name tags above heads and in the tab list.
 */
public final class RankManager {

    public record RankDefinition(int number, String title, String color, int xpRequired, String permission) {}

    public static final List<RankDefinition> RANKS = List.of(
            new RankDefinition(1, "مبتدئ", hexRankColor("9E9E9E"), 0, ""),
            new RankDefinition(2, "متدرّب", hexRankColor("D6D6D6"), 25, ""),
            new RankDefinition(3, "هاوٍ", hexRankColor("55FF55"), 60, ""),
            new RankDefinition(4, "عامل", hexRankColor("00AA00"), 100, ""),
            new RankDefinition(5, "بنّاء", hexRankColor("55FFFF"), 160, ""),
            new RankDefinition(6, "مستكشف", hexRankColor("00AAAA"), 230, ""),
            new RankDefinition(7, "مقاتل", hexRankColor("FFFF55"), 320, ""),
            new RankDefinition(8, "حارس", hexRankColor("FFAA00"), 430, ""),
            new RankDefinition(9, "صائد المجرمين", hexRankColor("FF3333"), 0, "ronan.hunter"),
            new RankDefinition(10, "محترف", hexRankColor("FF55FF"), 600, ""),
            new RankDefinition(11, "خبير", hexRankColor("AA00AA"), 800, ""),
            new RankDefinition(12, "نخبة", hexRankColor("5555FF"), 1050, ""),
            new RankDefinition(13, "بطل", hexRankColor("3344AA"), 1350, ""),
            new RankDefinition(14, "فارس", hexRankColor("AA0000"), 1700, ""),
            new RankDefinition(15, "أسطورة", hexRankColor("555555"), 2100, ""),
            new RankDefinition(16, "قائد", hexRankColor("00CC88"), 2600, ""),
            new RankDefinition(17, "مشرف", hexRankColor("3399FF"), 3200, ""),
            new RankDefinition(18, "مدير", hexRankColor("FF6699"), 4000, ""),
            new RankDefinition(19, "أدمن", hexRankColor("FF0000"), 0, "ronan.admin"),
            new RankDefinition(20, "الإمبراطور", hexRankColor("FFD700"), 0, "UUID-only")
    );

    private final RonanConfig config;
    private final SecurityGuard security;
    private final Map<UUID, Integer> displayedRankIds = new ConcurrentHashMap<>();

    public RankManager(RonanConfig config, SecurityGuard security) {
        this.config = config;
        this.security = security;
    }

    private static String hexRankColor(String rgb) {
        StringBuilder out = new StringBuilder("§x");
        for (char ch : rgb.toCharArray()) {
            out.append('§').append(ch);
        }
        return out.toString();
    }

    public void ensureXpObjective() {
        Scoreboard sb = Bukkit.getScoreboardManager().getMainScoreboard();
        if (sb.getObjective("royal_xp") == null) {
            sb.registerNewObjective("royal_xp", Criteria.DUMMY, "§bخبرة الإمبراطورية");
        }
    }

    public int getXp(Player player) {
        ensureXpObjective();
        Objective obj = Bukkit.getScoreboardManager().getMainScoreboard().getObjective("royal_xp");
        if (obj == null) return 0;
        return obj.getScore(player.getName()).getScore();
    }

    public void awardXp(Player player, int amount) {
        if (!config.xpEnabled()) return;
        ensureXpObjective();
        Objective obj = Bukkit.getScoreboardManager().getMainScoreboard().getObjective("royal_xp");
        if (obj != null) {
            Score score = obj.getScore(player.getName());
            score.setScore(score.getScore() + amount);
        }
        updatePlayerDisplayName(player);
    }

    public RankDefinition getPlayerRank(Player player) {
        if (security.isEmperor(player)) return RANKS.get(19);
        if (player.hasPermission("ronan.admin") || player.isOp()) return RANKS.get(18);
        if (player.hasPermission("ronan.hunter")) return RANKS.get(8);
        int xp = getXp(player);
        RankDefinition rank = RANKS.get(0);
        for (RankDefinition candidate : RANKS) {
            if (candidate.number() == 9 || candidate.number() >= 19) continue;
            if (xp >= candidate.xpRequired()) {
                rank = candidate;
            }
        }
        return rank;
    }

    public String getPlayerRankTitle(Player player) {
        RankDefinition rank = getPlayerRank(player);
        return rank.color() + (rank.number() >= 16 ? "§l" : "") + "[" + rank.title() + "]";
    }

    public void updatePlayerDisplayName(Player player) {
        RankDefinition rank = getPlayerRank(player);
        Integer previous = displayedRankIds.put(player.getUniqueId(), rank.number());
        boolean changed = previous == null || previous != rank.number();

        String platform = security.isBedrockPlayer(player) ? "§7[BE]" : "§7[JE]";
        String title = rank.color() + (rank.number() >= 16 ? "§l" : "") + "[" + rank.title() + "]";
        player.setDisplayName(title + " " + platform + " §f" + player.getName());
        player.setPlayerListName(title + " §f" + player.getName());

        Scoreboard board = Bukkit.getScoreboardManager().getMainScoreboard();
        String teamName = "rnr_" + player.getUniqueId().toString().replace("-", "").substring(0, 12);
        Team team = board.getTeam(teamName);
        if (!changed && team != null && team.hasEntry(player.getName())
                && team.getPrefix().equals(title + " ")
                && team.getSuffix().equals(" " + platform)) {
            return;
        }
        if (team == null) {
            team = board.registerNewTeam(teamName);
        }
        for (Team old : board.getTeams()) {
            if (!old.getName().equals(teamName) && old.hasEntry(player.getName())) {
                old.removeEntry(player.getName());
            }
        }
        team.setPrefix(title + " ");
        team.setSuffix(" " + platform);
        team.setOption(Team.Option.NAME_TAG_VISIBILITY, Team.OptionStatus.ALWAYS);
        if (!team.hasEntry(player.getName())) {
            team.addEntry(player.getName());
        }
    }

    public void sendRankInfo(Player player, int captures) {
        RankDefinition rank = getPlayerRank(player);
        player.sendMessage("§6§l[رتبتك] §f" + rank.color() + rank.title()
                + " §7| المستوى " + rank.number() + "/20 §7| XP: §b" + getXp(player));
        player.sendMessage("§7عدد الرتب: §e" + RANKS.size() + " §7| مرات القبض: §6" + captures);
    }

    public void sendAllRanksDirectory(Player player) {
        player.sendMessage("§6§l[سُلّم رتب RONAN] §7عدد الرتب: §e" + RANKS.size());
        for (RankDefinition def : RANKS) {
            String requirement = switch (def.number()) {
                case 20 -> "UUID الإمبراطور";
                case 19 -> "صلاحية ronan.admin";
                case 9 -> "صلاحية ronan.hunter";
                default -> def.xpRequired() + " XP";
            };
            player.sendMessage("§7" + def.number() + ". " + def.color() + "[" + def.title() + "] §8— §f" + requirement);
        }
    }
}
