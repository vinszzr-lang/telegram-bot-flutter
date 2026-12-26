package com.muslimapk.app

import java.util.Calendar
import java.util.TimeZone
import kotlin.math.*

/**
 * Offline prayer-time calculation using the Indonesian Kemenag angle convention
 * (Fajr 20°, Isha 18°), local device timezone and solar-position equations.
 */
object PrayerTimesCalculator {
    private const val RAD = Math.PI / 180.0
    private fun norm(x: Double): Double = ((x % 360.0) + 360.0) % 360.0
    private fun dayOfYear(c: Calendar) = c.get(Calendar.DAY_OF_YEAR).toDouble()
    private fun declination(n: Double): Double {
        val g = 2.0 * Math.PI / 365.0 * (n - 1.0)
        return 0.006918 - 0.399912*cos(g) + 0.070257*sin(g) - 0.006758*cos(2*g) +
            0.000907*sin(2*g) - 0.002697*cos(3*g) + 0.00148*sin(3*g)
    }
    private fun equationOfTime(n: Double): Double {
        val g = 2.0 * Math.PI / 365.0 * (n - 1.0)
        return 229.18 * (0.000075 + 0.001868*cos(g) - 0.032077*sin(g) -
            0.014615*cos(2*g) - 0.040849*sin(2*g))
    }
    private fun hourAngle(lat: Double, dec: Double, altitude: Double): Double {
        val numerator = sin(altitude*RAD) - sin(lat*RAD)*sin(dec*RAD)
        val denominator = cos(lat*RAD)*cos(dec*RAD)
        return acos((numerator / denominator).coerceIn(-1.0, 1.0)) / RAD
    }
    fun calculate(latitude: Double, longitude: Double, date: Calendar = Calendar.getInstance()): Map<String,String> {
        val n = dayOfYear(date)
        val lat = latitude.coerceIn(-89.8, 89.8)
        val dec = declination(n) / RAD
        val eot = equationOfTime(n)
        val tz = date.timeZone.getOffset(date.timeInMillis) / 3_600_000.0
        val noon = 12.0 + tz - longitude/15.0 - eot/60.0
        val sunriseAngle = hourAngle(lat, dec, -0.833)
        val asrAltitude = atan(1.0 / (1.0 + tan(abs(lat-dec)*RAD))) / RAD
        val asrAngle = hourAngle(lat, dec, asrAltitude)
        val fajrAngle = hourAngle(lat, dec, -20.0)
        val ishaAngle = hourAngle(lat, dec, -18.0)
        fun fmt(hours: Double): String {
            val total = ((hours * 60.0).roundToInt() + 1440) % 1440
            return "%02d:%02d".format(total/60,total%60)
        }
        val sunrise = noon - sunriseAngle/15.0
        val sunset = noon + sunriseAngle/15.0
        return linkedMapOf(
            "imsyak" to fmt(noon - fajrAngle/15.0 - 10.0/60.0),
            "subuh" to fmt(noon - fajrAngle/15.0),
            "terbit" to fmt(sunrise),
            "dhuha" to fmt(sunrise + 20.0/60.0),
            "dzuhur" to fmt(noon + 2.0/60.0),
            "ashar" to fmt(noon + asrAngle/15.0),
            "maghrib" to fmt(sunset + 1.0/60.0),
            "isya" to fmt(noon + ishaAngle/15.0)
        )
    }
}
