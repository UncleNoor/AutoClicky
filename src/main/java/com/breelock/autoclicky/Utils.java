package com.breelock.autoclicky;

import java.util.Random;

public class Utils {
    private static final Random random = new Random();

    public static int randint(int min, int max) {
        if (min == max)
            return min;

        if (min > max) {
            min = min + max;
            max = min - max;
            min = min - max;
        }

        return random.nextInt(max - min + 1) + min;
    }
}
