package su.mya.mocklock

import kotlin.math.abs

sealed interface PlaybackDecision {
	data class Advance(val nextIndex: Int, val nextDirection: Int) : PlaybackDecision
	data object Restart : PlaybackDecision
	data class Repeat(val delayMillis: Long) : PlaybackDecision
	data object Stop : PlaybackDecision
}

object PlaybackPlanner {
	fun decide(
		index: Int,
		direction: Int,
		pointCount: Int,
		loopMode: LoopMode
	): PlaybackDecision {
		if (pointCount <= 0 || index !in 0 until pointCount) {
			return PlaybackDecision.Stop
		}

		val nextIndex = index + direction
		if (nextIndex in 0 until pointCount) {
			return PlaybackDecision.Advance(nextIndex, direction)
		}

		return when (loopMode) {
			LoopMode.OFF -> PlaybackDecision.Stop
			LoopMode.RESTART -> PlaybackDecision.Restart
			LoopMode.REVERSE -> {
				if (pointCount == 1) {
					PlaybackDecision.Repeat(1000L)
				} else {
					val nextDirection = -direction
					PlaybackDecision.Advance(index + nextDirection, nextDirection)
				}
			}
		}
	}

	fun interval(from: GpxPoint, to: GpxPoint, speedKmh: Int?): Long {
		if (speedKmh != null) {
			val speed = speedKmh.coerceAtLeast(1)
			val distanceMeters = DistanceUtils.getDistance(
				from.latitude,
				from.longitude,
				to.latitude,
				to.longitude
			)
			val metersPerSecond = speed / 3.6
			return (distanceMeters / metersPerSecond * 1000.0).toLong().coerceAtLeast(1L)
		}

		val timeDelta = abs(to.timeMillis - from.timeMillis)
		return if (timeDelta > 0) timeDelta.coerceAtLeast(100L) else 1000L
	}
}
