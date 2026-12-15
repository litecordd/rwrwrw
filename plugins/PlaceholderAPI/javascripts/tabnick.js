var faction = "%essentials_nickname%";
var playerName = "%player_name%";

function check() {
    if (faction === "" || faction === playerName) {
        return "%player_name%";
    } else {
        return "&o%essentials_nickname%";
    }
}
check();