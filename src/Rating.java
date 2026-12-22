package com.xlrrr8.pycore;

final class Rating {
    static final String[] LEVEL = {"Beginner", "Intermediate", "Advanced", "Expert"};

    static int tier(int rating) {
        return Math.max(0, Math.min(3, (rating - 900) / 200));
    }

    static int difficulty(int before, long day) {
        return 1000 + 200 * tier(before) + 25 * (Math.floorMod((int) day, 5) - 2);
    }

    static int update(int before, int difficulty, boolean correct) {
        double expected = 1 / (1 + Math.pow(10, (difficulty - before) / 400.0));
        return Math.max(100, before + (int) Math.round(40 * ((correct ? 1 : 0) - expected)));
    }
}
