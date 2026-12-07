package jd.mg.ships.measure

/** The outcome of one acceptance rule for the candidate, with the numbers behind it. */
internal data class Verdict(val rule: String, val passed: Boolean, val detail: String)
