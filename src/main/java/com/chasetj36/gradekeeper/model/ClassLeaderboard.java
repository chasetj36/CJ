package com.chasetj36.gradekeeper.model;

import java.util.List;

/** Published results that the requesting student is allowed to see. */
public record ClassLeaderboard(String courseName, String className, List<Row> rows) {

    public record Row(int position, boolean tied, String studentName, String score, boolean ownResult) {}
}
