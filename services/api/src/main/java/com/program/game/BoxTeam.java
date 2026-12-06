package com.program.game;

import java.util.List;

public record BoxTeam(String teamName, boolean userTeam, int score, List<BoxPlayer> players) {
}
