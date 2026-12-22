package com.xlrrr8.pycore;

public class RatingTest {
    public static void main(String[] args) {
        assert Rating.update(1000, 1000, true) == 1020;
        assert Rating.update(1000, 1000, false) == 980;
        assert Rating.update(1000, 1050, true) > 1020;
        assert Rating.update(1000, 950, false) < 980;
        int r = 1000;
        for (int i = 0; i < 50; i++) {
            int next = Rating.update(r, Rating.difficulty(r, i), true);
            assert next > r;
            if (Rating.tier(next) != Rating.tier(r))
                System.out.println(Rating.LEVEL[Rating.tier(next)] + " on day " + (i+1));
            r = next;
        }
        assert Rating.tier(r) == 3;
        assert Rating.tier(Rating.update(1100, 1200, false)) == 0;
    }
}
