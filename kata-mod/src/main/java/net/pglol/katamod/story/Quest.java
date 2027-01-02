package net.pglol.katamod.story;

import java.util.List;

/**
 * Something to see through. Its steps are numbered from 1; 0 is not begun, and one past the last is done (see Story, which keeps
 * how far each character has got). impact: HIGH is the story itself, LOW the small things people ask of you. needs: the quests
 * that have to be done before it. about: what it is, in their own words.
 */
public record Quest(String id, String title, String about, Impact impact, List<Step> steps, List<String> needs, Reward reward) {
    public enum Impact { HIGH, LOW }

    /** One thing to do; objective: how it's put to the player (empty: it says for itself); note: what they'd write about it after (see the log). */
    public record Step(String id, String objective, String note) { }

    /** What they get at the end: yen, and things for the wardrobe ("id:which colour"). */
    public record Reward(long yen, List<String> clothes) {
        public static final Reward NONE = new Reward(0, List.of());
    }

    /** The step's number once it's all done. */
    public int over() {
        return steps.size() + 1;
    }

    public Step step(int n) {
        return n < 1 || n > steps.size() ? null : steps.get(n - 1);
    }
}
