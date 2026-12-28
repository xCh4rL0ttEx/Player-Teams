<img src="images/banner.png" alt="Player Teams: stick together">

# Player Teams

A Minecraft Java plugin for Paper servers. Players make a team with their friends, talk in their own chat, stop hurting each other, and share their land and homes.

It works on its own, and does more with [Player Claims](https://github.com/xCh4rL0ttEx/Player-Claims) and [Player Homes](https://github.com/xCh4rL0ttEx/Player-Homes). Players don't need to install anything.

## What it does

- `/team create` makes a team, and `/team invite` sends a friend an invite they can click
- Teams of up to 4 by default, with more through the config or permissions like `teams.size.8`
- `/team` opens a menu with everyone's heads, their rank and who's online, plus the team's settings
- Leader, officer and member ranks
- `/tc` talks to just your team
- Teammates can't hurt each other, including with arrows, potions and TNT. The leader can turn that off
- Allies, so two teams can be friendly without joining up
- The team's name shows in front of players' names, in a colour the leader picks
- Teams are saved after every change, with a backup of the save before

<img src="images/chat.png" alt="Making a team, inviting a friend and talking in team chat">

This is a drawn preview with made-up players, so it may look slightly different in the game.

## With Player Claims

With [Player Claims](https://github.com/xCh4rL0ttEx/Player-Claims) 0.2.0 or newer:

- Teammates can use doors, crafting tables, anvils, furnaces and brewing stands in each other's claims
- Chests, animals and building stay locked until the owner allows them with `/claim team`
- `/claim team none` keeps a claim private from the team
- It stops as soon as someone leaves or gets kicked

## With Player Homes

With [Player Homes](https://github.com/xCh4rL0ttEx/Player-Homes) 0.3.0 or newer:

- `/team home` takes anyone in the team to a shared home, with the same wait and cooldown as their own
- Shift-left-click one of your homes in `/homes` to share it with the team

The team home needs Player Homes. Everything else works without it.

## Installing

You need a [Paper](https://papermc.io) 26.3 server with Java 25.

1. Download the `.jar` from [Releases](https://github.com/xCh4rL0ttEx/Player-Teams/releases)
2. Put it in your server's `plugins` folder
3. Restart the server
4. Edit `plugins/PlayerTeams/config.yml`, then run `/team reload`

This is an early version, so try it with a friend before relying on it.

## Commands

| Command | What it does | Who can use it |
|---|---|---|
| `/team` | Opens your team's menu | Everyone |
| `/team create <name>` | Makes a team | Everyone |
| `/team join <team>` | Joins a team that invited you | Everyone |
| `/team leave` | Leaves your team | Members and officers |
| `/team info [team]` | Shows who's in a team and its allies | Everyone |
| `/tc <message>` | Talks to just your team | Members |
| `/tc` | Switches your chat to the team and back | Members |
| `/team home` | Goes to the team home | Members |
| `/team invite <player>` | Invites someone | Officers |
| `/team kick <player>` | Kicks a member | Officers |
| `/team sethome`, `/team delhome` | Sets or deletes the team home | Officers |
| `/team promote <player>`, `/team demote <player>` | Makes someone an officer or a member | Leader |
| `/team leader <player>` | Hands the team over | Leader |
| `/team ally <team>`, `/team unally <team>` | Asks another team to be allies, or stops | Leader |
| `/team pvp` | Lets teammates hurt each other, or not | Leader |
| `/team rename <name>`, `/team colour <colour>` | Changes the name or colour | Leader |
| `/team disband` | Gets rid of the team, once you type it twice | Leader |
| `/team delete <team>` | Gets rid of any team | Operators |
| `/team reload` | Reloads the config | Operators |

Officers can do everything members can, and the leader can do everything. Minecraft has its own `/team` command for scoreboards, which is still there as `/minecraft:team`.

## Permissions

| Permission | What it's for | Default |
|---|---|---|
| `teams.use` | Make and join teams | Everyone |
| `teams.size.<number>` | Lets a leader have a team that big | Nobody |
| `teams.admin` | `/team delete` and `/team reload` | Operators |

## Config

Everything is in `config.yml`: the team size, how many allies a team can have, how long invites last, whether teammates and allies can hurt each other, the names above players' heads, and every message. Messages use colours like `<gray>`, `<white>` or `<#9ca3af>`.

Teams are kept in `plugins/PlayerTeams/teams.yml`, with the save before in `teams-backup.yml`.

## Good to know

- Team chat shows in the server console, so staff can look back at it if someone reports it
- If another plugin already puts names or colours on players with scoreboard teams, those are left alone. Turn ours off with `name-tags: false`
- A leader has to hand the team over or disband it before leaving

## Building it

You need Java 25.

```
./gradlew build
```

The `.jar` will be in `build/libs`. GitHub also builds it after every change, and you can download it from the Actions tab.

Not an official Minecraft product. Not approved by or associated with Mojang or Microsoft.

See [LICENSE](LICENSE) for what you can do with the code.
