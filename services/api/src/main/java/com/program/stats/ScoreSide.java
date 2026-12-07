package com.program.stats;

import java.util.List;

public record ScoreSide(String teamName, int score, boolean userTeam, List<ScoreLine> players) {
}
