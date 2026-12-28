package info.xcharlottex.playerteams;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.*;

class TeamTest {

    private static final UUID SAM = new UUID(0, 1);
    private static final UUID ALEX = new UUID(0, 2);
    private static final UUID JO = new UUID(0, 3);

    private static Team team(TeamMap teams, String name, UUID leader) {
        Team team = new Team(teams.nextId(), name);
        team.members.put(leader, new Team.Member("Leader", Rank.LEADER));
        teams.add(team);
        return team;
    }

    @Test
    void joiningAndLeaving() {
        TeamMap teams = new TeamMap();
        Team foxes = team(teams, "Foxes", SAM);
        assertFalse(teams.together(SAM, ALEX));
        assertFalse(teams.together(ALEX, JO));
        teams.join(foxes, ALEX, "Alex", Rank.MEMBER);
        assertTrue(teams.together(SAM, ALEX));
        teams.leave(foxes, ALEX);
        assertFalse(teams.together(SAM, ALEX));
        assertNull(teams.of(ALEX));
        assertSame(foxes, teams.named("foxes"));
    }

    @Test
    void whoCanHurtWho() {
        TeamMap teams = new TeamMap();
        Team foxes = team(teams, "Foxes", SAM);
        Team owls = team(teams, "Owls", JO);
        teams.join(foxes, ALEX, "Alex", Rank.MEMBER);
        assertFalse(teams.canHurt(SAM, ALEX, false));
        assertTrue(teams.canHurt(SAM, SAM, false));
        assertTrue(teams.canHurt(SAM, JO, false));
        foxes.pvp = true;
        assertTrue(teams.canHurt(SAM, ALEX, false));
        teams.ally(foxes, owls);
        assertFalse(teams.canHurt(SAM, JO, false));
        assertFalse(teams.canHurt(JO, SAM, false));
        assertTrue(teams.canHurt(SAM, JO, true));
        teams.unally(owls, foxes);
        assertTrue(teams.canHurt(SAM, JO, false));
    }

    @Test
    void disbandingClearsEverything() {
        TeamMap teams = new TeamMap();
        Team foxes = team(teams, "Foxes", SAM);
        Team owls = team(teams, "Owls", JO);
        teams.ally(foxes, owls);
        teams.remove(foxes);
        assertNull(teams.of(SAM));
        assertTrue(owls.allies.isEmpty());
        // ids aren't used again, or an old ally list could point at a new team
        assertEquals(3, teams.nextId());
    }

    @Test
    void handingOver() {
        TeamMap teams = new TeamMap();
        Team foxes = team(teams, "Foxes", SAM);
        teams.join(foxes, ALEX, "Alex", Rank.MEMBER);
        foxes.handOver(ALEX);
        assertEquals(ALEX, foxes.leader());
        assertEquals(Rank.OFFICER, foxes.rank(SAM));
    }

    @Test
    void kicking() {
        assertTrue(TeamRules.canKick(Rank.LEADER, Rank.OFFICER));
        assertTrue(TeamRules.canKick(Rank.OFFICER, Rank.MEMBER));
        assertFalse(TeamRules.canKick(Rank.OFFICER, Rank.OFFICER));
        assertFalse(TeamRules.canKick(Rank.OFFICER, Rank.LEADER));
        assertFalse(TeamRules.canKick(Rank.MEMBER, Rank.MEMBER));
        assertFalse(TeamRules.canKick(Rank.LEADER, Rank.LEADER));
    }

    @Test
    void sizes() {
        TeamMap teams = new TeamMap();
        Team foxes = team(teams, "Foxes", SAM);
        assertEquals(3, foxes.room(4));
        foxes.leaderSize = TeamRules.size(List.of("teams.size.8", "teams.size.lots", "teams.size.6", "teams.use"));
        assertEquals(7, foxes.room(4));
        assertEquals(0, TeamRules.size(List.of("teams.use")));
    }

    @Test
    void names() {
        assertTrue(TeamRules.validName("Red_Foxes-2"));
        assertFalse(TeamRules.validName("A"));
        assertFalse(TeamRules.validName("two words"));
        assertFalse(TeamRules.validName("<red>"));
        assertFalse(TeamRules.validName(null));
    }

    @Test
    void invitesRunOut() {
        AtomicLong now = new AtomicLong();
        Asks<String> asks = new Asks<>(now::get);
        asks.add("alex", 10);
        assertTrue(asks.waiting("alex"));
        now.set(10_001);
        assertFalse(asks.take("alex"));
        asks.add("alex", 10);
        assertTrue(asks.take("alex"));
        assertFalse(asks.take("alex"));
    }

    private static YamlConfiguration config() {
        return YamlConfiguration.loadConfiguration(new InputStreamReader(
                TeamTest.class.getResourceAsStream("/config.yml"), StandardCharsets.UTF_8));
    }

    @Test
    void configHasSensibleDefaults() {
        Settings settings = Settings.from(config());
        assertEquals(4, settings.maxSize());
        assertFalse(settings.pvp());
        assertFalse(settings.allyPvp());
    }

    @Test
    void messagesUseTheTeamColour() {
        Settings settings = Settings.from(config());
        TagResolver tags = TagResolver.resolver(Placeholder.unparsed("team", "Foxes"), Placeholder.unparsed("player", "Sam"),
                Placeholder.styling("team-colour", NamedTextColor.GOLD), Placeholder.styling("join", ClickEvent.runCommand("/team join Foxes")));
        Component invite = settings.message("invite", tags);
        assertEquals("Sam wants you in Foxes. [Join]", PlainTextComponentSerializer.plainText().serialize(invite));
        String saved = MiniMessage.miniMessage().serialize(invite);
        assertTrue(saved.contains("<gold>Foxes"), saved);
        assertTrue(saved.contains("/team join Foxes"), saved);
        assertTrue(PlainTextComponentSerializer.plainText().serialize(settings.message("start")).contains("/team create <name>"));
    }
}
