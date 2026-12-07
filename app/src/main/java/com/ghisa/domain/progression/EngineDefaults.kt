package com.ghisa.domain.progression

import com.ghisa.domain.TimeUnits

object EngineDefaults {
    const val QUALITY_FLOOR = 3
    const val RECENT_MEMORY = 10

    /**
     * Back-off = this fraction (90%) of the weight the latest working set implies at the target
     * reps. Coaching convention, not user setting.
     */
    const val BACK_OFF_FRACTION = 0.9f

    /**
     * No back-off is suggested while every set of the session is below this fraction of the
     * target weight: such a set is almost surely an unflagged warm-up.
     */
    const val BACK_OFF_MIN_WEIGHT_FRACTION = 0.6f

    /** A back-off is at least this many steps below the latest working set. */
    const val BACK_OFF_MIN_STEPS = 2

    /**
     * A session at least this much lighter than the last normal session is not used as the
     * reference. One step back on a light exercise can reach 20%, so this stays above that.
     */
    const val LIGHTER_SESSION_DROP = 0.25f

    /** How long after the last normal session a lighter session can be skipped. */
    const val LIGHTER_SESSION_WINDOW_MS = 14 * TimeUnits.DAY_MS

    /**
     * Duration in milliseconds (15 minutes) for active rest timer display and smart session resume.
     */
    const val REST_TIMER_ACTIVE_WINDOW_MS = 15 * TimeUnits.MINUTE_MS

    /**
     * Reps-only and timed targets rebase after this many finished sessions in a row below the target: the
     * target becomes the best of those sessions plus one step, so a lasting drop (an injury, a long break)
     * becomes the new baseline, like a lower weight does. One or two bad days change nothing.
     */
    const val REBASE_AFTER_MISSED_SESSIONS = 3

    /** How many seconds a timed exercise's target rises after a session that cleared it. */
    const val TIMED_STEP_SECONDS = 5

    /**
     * Exercise suggestions weigh each past session by this factor per session back (the newest counts 1, the one
     * before 0.93, and so on), so a routine change shows within a few weeks instead of dozens of sessions.
     */
    const val SUGGESTION_RECENCY_DECAY = 0.93f

    /**
     * Between sessions, a past session that came right after one starting like your last session counts this
     * much extra (4x in total), so a rotation suggests the next day of the cycle.
     */
    const val SUGGESTION_ROTATION_BONUS = 3f

    /** Gap between consecutive sets that starts a new session; it is not a maximum workout length. */
    const val SESSION_THRESHOLD_MS = 4 * TimeUnits.HOUR_MS

    /**
     * How far back counts as recent on Stats: the best recent set, and which exercises the New targets and
     * Same target lists include.
     */
    const val RECENT_WINDOW_DAYS = 90

    /** Weights closer than this are equal; floats do not survive unit conversions exactly. */
    const val WEIGHT_EPSILON = 0.001f

    /** Above this many reps the 1RM formulas are not trusted, so no estimate is made. */
    const val MAX_ESTIMATE_REPS = 36

    /**
     * Overall trend v2 (TrendEngine): each lift's best estimated 1RM per session over the last
     * [TREND_WINDOW_DAYS] days gets a trend line, in percent per week, and the overall trend is the
     * session-weighted median of those rates.
     */
    const val TREND_WINDOW_DAYS = 56L

    /** A lift needs this many sessions in the window, spread over at least [TREND_MIN_SPAN_DAYS] days. */
    const val TREND_MIN_SESSIONS = 3
    const val TREND_MIN_SPAN_DAYS = 14L

    /** A lift whose latest session is older than this no longer says anything about now. */
    const val TREND_RECENT_DAYS = 21L

    /**
     * Reps that give a trustworthy 1RM estimate: fewer is a single or a double, more is endurance work.
     * The same quality floor as progression at the bottom; 15 at the top because some lifts target 15.
     */
    const val TREND_MIN_REPS = QUALITY_FLOOR
    const val TREND_MAX_REPS = 15

    /** The overall trend and the strength curve need at least this many lifts that qualify; fewer would say nothing about the whole. */
    const val TREND_MIN_LIFTS = 3

    /** One lift's weekly change is capped at this fraction, so a lift cannot dominate. */
    const val TREND_MAX_WEEKLY_CHANGE = 0.08f

    /** A lift counts for at most this many sessions when the median is weighted. */
    const val TREND_WEIGHT_CAP = 8

    /** Overall trend v2: the median weekly change (fraction per week) at which the status steps. */
    const val TREND_STRONG_DECREASE = -0.010f
    const val TREND_DECREASE = -0.003f
    const val TREND_INCREASE = 0.003f
    const val TREND_STRONG_INCREASE = 0.015f
    const val TREND_LARGE_INCREASE = 0.040f

    /** The strength card's longer range ([StrengthRange]): this many finished weeks, about six months. */
    const val STRENGTH_SIX_MONTH_WEEKS = 26L

    /** The strength card's shortest range, in finished weeks. */
    const val STRENGTH_SHORT_RANGE_WEEKS = 8L

    /** A shorter range is offered only with at least this many weeks of counted sessions in it. */
    const val STRENGTH_RANGE_MIN_WEEKS = 5

    /** The curve needs at least this many weeks with counted sessions before it is shown. */
    const val STRENGTH_MIN_WEEKS = 8

    /** The curve's zero is the average level of its first this many weeks, so one week cannot set it. */
    const val STRENGTH_BASELINE_WEEKS = 3

    /** Two points this many weeks apart or more are not joined by a solid line: nothing counted in between. */
    const val STRENGTH_GAP_WEEKS = 3

    /**
     * How strongly neighbouring weeks of the curve are linked, in "sessions" of weight for weeks one apart
     * (weaker the further apart). Stronger links calm thin weeks but hold back real changes: at 3, someone
     * with four lifts lost over 4 points of a 10% rise in the latest week, at 1 about 2.
     */
    const val STRENGTH_SMOOTHING = 1.0

    /** Huber cut-off: sessions further from the fit than this many standard deviations count less. */
    const val STRENGTH_OUTLIER_CUTOFF = 1.345

    /**
     * The least session-to-session spread the outlier weights assume (0.03 is about 3% of a 1RM). Without
     * it, very steady lifting would make a real jump look like noise.
     */
    const val STRENGTH_MIN_SPREAD = 0.03

    /** Rounds of fitting, far more than it takes to settle; the first few ignore the outlier weights. */
    const val STRENGTH_ITERATIONS = 100
    const val STRENGTH_PLAIN_ITERATIONS = 4

    /** A lift logged within this many days counts as active; none at all makes the overall trend read "Resting". */
    const val RESTING_WINDOW_DAYS = 7L
}
