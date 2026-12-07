package jd.mg.ships.measure

import kotlin.time.Duration

/** One solo run: the shots the shooter needed to sink the fleet and its slowest call. */
internal data class SoloRun(val shots: Int, val slowestCall: Duration)
