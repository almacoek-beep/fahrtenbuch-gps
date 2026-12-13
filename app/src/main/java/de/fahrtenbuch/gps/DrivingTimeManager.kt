package de.fahrtenbuch.gps

/**
 * Расчётная проверка времени управления автомобилем.
 *
 * Важно:
 * Этот класс является предупреждающей системой.
 * Он не заменяет тахограф, официальные записи или юридическую проверку.
 */
object DrivingTimeManager {

    const val CONTINUOUS_DRIVING_LIMIT_MINUTES = 270
    const val REQUIRED_BREAK_MINUTES = 45

    const val NORMAL_DAILY_LIMIT_MINUTES = 540
    const val EXTENDED_DAILY_LIMIT_MINUTES = 600

    const val MAX_EXTENDED_DAYS_PER_WEEK = 2
    const val WEEKLY_LIMIT_MINUTES = 3360
    const val TWO_WEEK_LIMIT_MINUTES = 5400

    const val CONTINUOUS_WARNING_MINUTES = 240
    const val DAILY_WARNING_MINUTES = 510
    const val WEEKLY_WARNING_MINUTES = 3180
    const val TWO_WEEK_WARNING_MINUTES = 5100

    enum class Status {
        GREEN,
        YELLOW,
        RED
    }

    enum class ActivityType {
        DRIVING,
        OTHER_WORK,
        BREAK,
        REST
    }

    data class ActivityRecord(
        val startMinutes: Int,
        val endMinutes: Int,
        val type: ActivityType,
        val description: String = ""
    ) {
        fun durationMinutes(): Int {
            return (endMinutes - startMinutes).coerceAtLeast(0)
        }
    }

    data class DrivingTimeInput(
        val records: List<ActivityRecord>,

        /**
         * Время управления на текущей неделе до сегодняшнего дня.
         */
        val currentWeekBeforeTodayMinutes: Int = 0,

        /**
         * Общее время управления за предыдущую неделю.
         */
        val previousWeekMinutes: Int = 0,

        /**
         * Сколько дней с управлением более 9 часов
         * уже использовано на текущей неделе до сегодняшнего дня.
         */
        val extendedDaysBeforeToday: Int = 0
    )

    data class DrivingTimeResult(
        val status: Status,

        val drivingTodayMinutes: Int,
        val otherWorkTodayMinutes: Int,
        val breakTodayMinutes: Int,
        val restTodayMinutes: Int,

        val continuousDrivingMinutes: Int,
        val maximumContinuousDrivingMinutes: Int,

        val currentWeekTotalMinutes: Int,
        val twoWeekTotalMinutes: Int,

        val extendedDayUsedToday: Boolean,
        val extendedDaysIncludingToday: Int,

        val warnings: List<String>,
        val violations: List<String>
    ) {
        fun drivingTodayText(): String {
            return formatMinutes(drivingTodayMinutes)
        }

        fun continuousDrivingText(): String {
            return formatMinutes(continuousDrivingMinutes)
        }

        fun currentWeekText(): String {
            return formatMinutes(currentWeekTotalMinutes)
        }

        fun twoWeekText(): String {
            return formatMinutes(twoWeekTotalMinutes)
        }
    }

    fun evaluate(input: DrivingTimeInput): DrivingTimeResult {

        val warnings = mutableListOf<String>()
        val violations = mutableListOf<String>()

        var drivingToday = 0
        var otherWorkToday = 0
        var breakToday = 0
        var restToday = 0

        var continuousDriving = 0
        var maximumContinuousDriving = 0

        val sortedRecords =
            input.records.sortedBy { record ->
                record.startMinutes
            }

        checkRecordTimes(
            records = sortedRecords,
            violations = violations
        )

        sortedRecords.forEach { record ->

            val duration = record.durationMinutes()

            when (record.type) {

                ActivityType.DRIVING -> {
                    drivingToday += duration
                    continuousDriving += duration

                    maximumContinuousDriving =
                        maxOf(
                            maximumContinuousDriving,
                            continuousDriving
                        )
                }

                ActivityType.OTHER_WORK -> {
                    otherWorkToday += duration
                }

                ActivityType.BREAK -> {
                    breakToday += duration

                    if (duration >= REQUIRED_BREAK_MINUTES) {
                        continuousDriving = 0
                    }
                }

                ActivityType.REST -> {
                    restToday += duration

                    if (duration >= REQUIRED_BREAK_MINUTES) {
                        continuousDriving = 0
                    }
                }
            }
        }

        checkContinuousDriving(
            continuousDriving = continuousDriving,
            maximumContinuousDriving = maximumContinuousDriving,
            warnings = warnings,
            violations = violations
        )

        val extendedDaysBeforeToday =
            input.extendedDaysBeforeToday.coerceIn(
                minimumValue = 0,
                maximumValue = MAX_EXTENDED_DAYS_PER_WEEK
            )

        val extendedDayUsedToday =
            drivingToday > NORMAL_DAILY_LIMIT_MINUTES

        val extendedDaysIncludingToday =
            extendedDaysBeforeToday +
                if (extendedDayUsedToday) 1 else 0

        checkDailyDriving(
            drivingToday = drivingToday,
            extendedDaysBeforeToday = extendedDaysBeforeToday,
            warnings = warnings,
            violations = violations
        )

        val currentWeekTotal =
            input.currentWeekBeforeTodayMinutes
                .coerceAtLeast(0) +
                drivingToday

        val twoWeekTotal =
            input.previousWeekMinutes
                .coerceAtLeast(0) +
                currentWeekTotal

        checkWeeklyDriving(
            currentWeekTotal = currentWeekTotal,
            twoWeekTotal = twoWeekTotal,
            warnings = warnings,
            violations = violations
        )

        val status =
            when {
                violations.isNotEmpty() -> Status.RED
                warnings.isNotEmpty() -> Status.YELLOW
                else -> Status.GREEN
            }

        return DrivingTimeResult(
            status = status,

            drivingTodayMinutes = drivingToday,
            otherWorkTodayMinutes = otherWorkToday,
            breakTodayMinutes = breakToday,
            restTodayMinutes = restToday,

            continuousDrivingMinutes = continuousDriving,
            maximumContinuousDrivingMinutes =
                maximumContinuousDriving,

            currentWeekTotalMinutes = currentWeekTotal,
            twoWeekTotalMinutes = twoWeekTotal,

            extendedDayUsedToday = extendedDayUsedToday,
            extendedDaysIncludingToday =
                extendedDaysIncludingToday,

            warnings = warnings,
            violations = violations
        )
    }

    private fun checkContinuousDriving(
        continuousDriving: Int,
        maximumContinuousDriving: Int,
        warnings: MutableList<String>,
        violations: MutableList<String>
    ) {

        if (
            maximumContinuousDriving >
            CONTINUOUS_DRIVING_LIMIT_MINUTES
        ) {
            violations.add(
                "Превышено 4:30 управления без " +
                    "достаточного перерыва."
            )
        } else if (
            continuousDriving >=
            CONTINUOUS_WARNING_MINUTES
        ) {
            val remaining =
                CONTINUOUS_DRIVING_LIMIT_MINUTES -
                    continuousDriving

            warnings.add(
                "Приближается обязательный перерыв. " +
                    "До 4:30 осталось ${formatMinutes(remaining)}."
            )
        }
    }

    private fun checkDailyDriving(
        drivingToday: Int,
        extendedDaysBeforeToday: Int,
        warnings: MutableList<String>,
        violations: MutableList<String>
    ) {

        when {
            drivingToday >
                EXTENDED_DAILY_LIMIT_MINUTES -> {

                violations.add(
                    "Дневное время управления превышает 10:00."
                )
            }

            drivingToday >
                NORMAL_DAILY_LIMIT_MINUTES &&
                extendedDaysBeforeToday >=
                MAX_EXTENDED_DAYS_PER_WEEK -> {

                violations.add(
                    "Превышено 9:00, но два продления " +
                        "до 10 часов уже использованы на этой неделе."
                )
            }

            drivingToday >
                NORMAL_DAILY_LIMIT_MINUTES -> {

                warnings.add(
                    "Сегодня используется продление времени " +
                        "управления свыше 9:00."
                )
            }

            drivingToday >= DAILY_WARNING_MINUTES -> {

                val remaining =
                    NORMAL_DAILY_LIMIT_MINUTES -
                        drivingToday

                warnings.add(
                    "Приближается дневной предел 9:00. " +
                        "Осталось ${formatMinutes(remaining)}."
                )
            }
        }
    }

    private fun checkWeeklyDriving(
        currentWeekTotal: Int,
        twoWeekTotal: Int,
        warnings: MutableList<String>,
        violations: MutableList<String>
    ) {

        if (currentWeekTotal > WEEKLY_LIMIT_MINUTES) {
            violations.add(
                "Время управления за неделю превышает 56:00."
            )
        } else if (
            currentWeekTotal >= WEEKLY_WARNING_MINUTES
        ) {
            val remaining =
                WEEKLY_LIMIT_MINUTES -
                    currentWeekTotal

            warnings.add(
                "Приближается недельный предел 56:00. " +
                    "Осталось ${formatMinutes(remaining)}."
            )
        }

        if (twoWeekTotal > TWO_WEEK_LIMIT_MINUTES) {
            violations.add(
                "Время управления за две последовательные " +
                    "недели превышает 90:00."
            )
        } else if (
            twoWeekTotal >= TWO_WEEK_WARNING_MINUTES
        ) {
            val remaining =
                TWO_WEEK_LIMIT_MINUTES -
                    twoWeekTotal

            warnings.add(
                "Приближается предел 90:00 за две недели. " +
                    "Осталось ${formatMinutes(remaining)}."
            )
        }
    }

    private fun checkRecordTimes(
        records: List<ActivityRecord>,
        violations: MutableList<String>
    ) {

        var previousEnd: Int? = null

        records.forEachIndexed { index, record ->

            if (
                record.startMinutes !in 0..1439 ||
                record.endMinutes !in 0..1440
            ) {
                violations.add(
                    "Запись ${index + 1}: указано " +
                        "некорректное время."
                )
            }

            if (record.endMinutes <= record.startMinutes) {
                violations.add(
                    "Запись ${index + 1}: время окончания " +
                        "должно быть позже времени начала."
                )
            }

            val lastEnd = previousEnd

            if (
                lastEnd != null &&
                record.startMinutes < lastEnd
            ) {
                violations.add(
                    "Запись ${index + 1} пересекается " +
                        "с предыдущей записью."
                )
            }

            previousEnd =
                maxOf(
                    previousEnd ?: 0,
                    record.endMinutes
                )
        }
    }

    fun timeToMinutes(time: String): Int? {

        val parts = time.trim().split(":")

        if (parts.size != 2) {
            return null
        }

        val hours =
            parts[0].toIntOrNull() ?: return null

        val minutes =
            parts[1].toIntOrNull() ?: return null

        if (
            hours !in 0..23 ||
            minutes !in 0..59
        ) {
            return null
        }

        return hours * 60 + minutes
    }

    fun formatMinutes(totalMinutes: Int): String {

        val safeMinutes =
            totalMinutes.coerceAtLeast(0)

        val hours =
            safeMinutes / 60

        val minutes =
            safeMinutes % 60

        return String.format(
            "%d:%02d",
            hours,
            minutes
        )
    }
}
