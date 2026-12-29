package su.mya.mocklock

import org.junit.Assert.assertEquals
import org.junit.Test

class PlaybackPlannerTest {
	private fun point(
		latitude: Double = 0.0,
		longitude: Double = 0.0,
		timeMillis: Long = 0L
	) = GpxPoint(latitude = latitude, longitude = longitude, timeMillis = timeMillis)

	@Test
	fun offAdvancesUntilTheEndThenStops() {
		assertEquals(PlaybackDecision.Advance(2, 1), PlaybackPlanner.decide(1, 1, 3, LoopMode.OFF))
		assertEquals(PlaybackDecision.Stop, PlaybackPlanner.decide(2, 1, 3, LoopMode.OFF))
	}

	@Test
	fun restartWrapsAtEitherEnd() {
		assertEquals(PlaybackDecision.Restart, PlaybackPlanner.decide(2, 1, 3, LoopMode.RESTART))
		assertEquals(PlaybackDecision.Restart, PlaybackPlanner.decide(0, -1, 3, LoopMode.RESTART))
	}

	@Test
	fun reverseFlipsDirectionAtTheEnds() {
		assertEquals(PlaybackDecision.Advance(1, -1), PlaybackPlanner.decide(2, 1, 3, LoopMode.REVERSE))
		assertEquals(PlaybackDecision.Advance(1, 1), PlaybackPlanner.decide(0, -1, 3, LoopMode.REVERSE))
		assertEquals(PlaybackDecision.Advance(2, 1), PlaybackPlanner.decide(1, 1, 3, LoopMode.REVERSE))
	}

	@Test
	fun reverseWithOnePointRepeatsAfterOneSecond() {
		assertEquals(PlaybackDecision.Repeat(1000L), PlaybackPlanner.decide(0, 1, 1, LoopMode.REVERSE))
	}

	@Test
	fun invalidIndexOrEmptyTrackStops() {
		assertEquals(PlaybackDecision.Stop, PlaybackPlanner.decide(0, 1, 0, LoopMode.REVERSE))
		assertEquals(PlaybackDecision.Stop, PlaybackPlanner.decide(-1, 1, 3, LoopMode.RESTART))
		assertEquals(PlaybackDecision.Stop, PlaybackPlanner.decide(3, 1, 3, LoopMode.REVERSE))
	}

	@Test
	fun fixedSpeedUsesDistanceAndKmh() {
		val from = point(latitude = 0.0, longitude = 0.0)
		val to = point(latitude = 0.0, longitude = 0.01)
		val expected = (
			DistanceUtils.getDistance(from.latitude, from.longitude, to.latitude, to.longitude) /
				(36 / 3.6) * 1000.0
			).toLong()

		assertEquals(expected, PlaybackPlanner.interval(from, to, 36))
	}

	@Test
	fun fixedSpeedWithZeroDistanceUsesMinimumInterval() {
		val from = point(timeMillis = 1000)
		val to = point(timeMillis = 5000)

		assertEquals(1L, PlaybackPlanner.interval(from, to, 20))
	}

	@Test
	fun gpxTimestampsUseAbsoluteDeltaAndClampShortIntervals() {
		val earlier = point(timeMillis = 1000)
		val later = point(timeMillis = 6000)
		val shortEnd = point(timeMillis = 1010)

		assertEquals(5000L, PlaybackPlanner.interval(earlier, later, null))
		assertEquals(5000L, PlaybackPlanner.interval(later, earlier, null))
		assertEquals(100L, PlaybackPlanner.interval(earlier, shortEnd, null))
	}

	@Test
	fun missingTimestampsFallBackToOneSecond() {
		val first = point(timeMillis = 0)
		val second = point(timeMillis = 0)

		assertEquals(1000L, PlaybackPlanner.interval(first, second, null))
	}

	@Test
	fun loadingAPointPreservesLoopModeAndSpeed() {
		PlaybackStateHolder.setLoopMode(LoopMode.REVERSE)
		PlaybackStateHolder.setPlaybackSpeedKmh(42)
		PlaybackStateHolder.setPoints(listOf(point(timeMillis = 0), point(timeMillis = 1000)))

		assertEquals(LoopMode.REVERSE, PlaybackStateHolder.uiState.value.loopMode)
		assertEquals(42, PlaybackStateHolder.uiState.value.playbackSpeedKmh)

		PlaybackStateHolder.setLoopMode(LoopMode.OFF)
		PlaybackStateHolder.setPlaybackSpeedKmh(null)
	}
}
